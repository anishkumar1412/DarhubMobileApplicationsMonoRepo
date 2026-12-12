package com.darhub.darhubfarmer.ui.common

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Parcelable
import android.util.AttributeSet
import android.util.SparseArray
import android.view.LayoutInflater
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.OrderRepository
import com.darhub.darhubfarmer.databinding.ViewLocationPickerBinding
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** What the farmer picked. An id of 0 means "not chosen". The ids come from the server lists, never from positions. */
data class LocationSelection(
    val stateId: Int = 0, val stateName: String = "",
    val districtId: Int = 0, val districtName: String = "",
    val blockId: Int = 0, val blockName: String = "",
    val panchayatId: Int = 0, val panchayatName: String = ""
) {
    /** State, district and block are what the server needs; the panchayat / village is optional. */
    val isComplete get() = stateId != 0 && districtId != 0 && blockId != 0
}

/**
 * The one State -> District -> Block / Taluka -> Panchayat / Village picker used everywhere in the app (sign-up,
 * booking, saved farms, profile addresses), so every screen looks and behaves the same:
 *  - each level loads from the server when the level above it is chosen, and choosing a level clears the ones below;
 *  - a level is greyed out until the one above it is chosen, shows "Loading…", "None found" or "Tap to retry";
 *  - the farmer can only pick from the lists, so the ids sent to the server are always real.
 *
 * Usage:
 *   <com.darhub.darhubfarmer.ui.common.LocationPickerView android:id="@+id/locationPicker" app:showPanchayat="false" .../>
 *   picker.onSelectionChanged = { sel -> ... }                  // after every change by the farmer or by code
 *   picker.setSelection(LocationSelection(...))                 // pre-fill from saved ids (edit screens, saved farms)
 *   picker.setSelectionByNames("Gujarat", "Rajkot", "Gondal")   // pre-fill from names (GPS address, old saved data)
 *   picker.validationMessage()                                  // null when valid, otherwise what to tell the farmer
 *   picker.selection                                            // ids + names
 *   picker.useCurrentLocation()                                 // what the built-in "Use current location" button does
 *   picker.onGpsPlaceFound = { place -> ... }                   // the raw place names, e.g. to fill a village field
 *
 * It loads its own lists (no ViewModel to wire up), keeps its choice across rotation, and stops loading when removed.
 */
class LocationPickerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private data class Option(val id: Int, val name: String)

    /** One dropdown and everything it needs to know about itself. */
    private inner class Level(
        val til: TextInputLayout,
        val field: AutoCompleteTextView,
        val hint: Int,
        val index: Int
    ) {
        var options: List<Option> = emptyList()
        var chosen: Option? = null
        var loading = false
        var failed = false
        var loaded = false          // the list was fetched successfully (an empty list is a valid answer)
        var requestId = 0           // answers to older requests are ignored
        var pendingName: String? = null
        private var adapterFor: List<Option>? = null

        val parentChosen get() = index == 0 || levels[index - 1].chosen != null

        fun render() {
            if (adapterFor !== options) {
                adapterFor = options
                field.setAdapter(ArrayAdapter(context, R.layout.item_dropdown_option, options.map { it.name }))
            }
            val (enabled, hintRes) = when {
                !parentChosen -> false to hint
                loading -> false to R.string.hint_loading
                failed -> true to R.string.hint_tap_to_retry          // enabled, so the tap can retry
                options.isEmpty() && chosen == null -> false to R.string.hint_none_found
                else -> true to hint
            }
            til.isEnabled = enabled
            til.alpha = if (enabled) 1f else 0.6f
            field.hint = context.getString(hintRes)
            if (field.text.toString() != (chosen?.name ?: "")) field.setText(chosen?.name ?: "", false)
        }
    }

    private val binding = ViewLocationPickerBinding.inflate(LayoutInflater.from(context), this)
    private val repository = OrderRepository()
    private val levels: List<Level>
    private var job: Job = SupervisorJob()
    private val scope get() = CoroutineScope(job + Dispatchers.Main.immediate)

    /** Called after every change: by the farmer, or by [setSelection] / [setSelectionByNames]. */
    var onSelectionChanged: ((LocationSelection) -> Unit)? = null

    var showPanchayat: Boolean = true
        set(value) {
            field = value
            binding.colPanchayat.visibility = if (value) VISIBLE else GONE
            // without the village the block takes the whole row
            val lp = binding.colBlock.layoutParams as LayoutParams
            lp.weight = if (value) 1f else 2f
            lp.marginEnd = if (value) 6.dp() else 0
            binding.colBlock.layoutParams = lp
        }

    /** When true the Panchayat / Village must be chosen too (see [validationMessage]). */
    var requirePanchayat: Boolean = false

    /** The "Use current location" button above the dropdowns (screens with their own GPS card turn it off). */
    var showGpsButton: Boolean = true
        set(value) {
            field = value
            binding.btnUseLocation.visibility = if (value) VISIBLE else GONE
        }

    /** Called when the phone's GPS gave a place name, before it is matched against our lists. */
    var onGpsPlaceFound: ((GpsPlace) -> Unit)? = null

    private var gpsJob: Job? = null

    val selection: LocationSelection
        get() {
            val (s, d, b, p) = levels.map { it.chosen }
            return LocationSelection(
                s?.id ?: 0, s?.name.orEmpty(), d?.id ?: 0, d?.name.orEmpty(),
                b?.id ?: 0, b?.name.orEmpty(), p?.id ?: 0, p?.name.orEmpty()
            )
        }

    init {
        orientation = VERTICAL
        levels = listOf(
            Level(binding.tilState, binding.fieldState, R.string.hint_select_state, 0),
            Level(binding.tilDistrict, binding.fieldDistrict, R.string.hint_select_district, 1),
            Level(binding.tilBlock, binding.fieldBlock, R.string.hint_select_block, 2),
            Level(binding.tilPanchayat, binding.fieldPanchayat, R.string.hint_select_panchayat, 3)
        )

        val styled = context.obtainStyledAttributes(attrs, R.styleable.LocationPickerView)
        try {
            showPanchayat = styled.getBoolean(R.styleable.LocationPickerView_showPanchayat, true)
            requirePanchayat = styled.getBoolean(R.styleable.LocationPickerView_requirePanchayat, false)
            showGpsButton = styled.getBoolean(R.styleable.LocationPickerView_showGpsButton, true)
        } finally {
            styled.recycle()
        }

        levels.forEach { level ->
            level.field.setOnItemClickListener { _, _, position, _ ->
                level.options.getOrNull(position)?.let { choose(level.index, it) }
            }
            level.field.setOnClickListener { if (level.failed) reload(level.index) }
        }
        levels.forEach { it.render() }
        binding.btnUseLocation.setOnClickListener { useCurrentLocation() }
    }

    // ── Public API ────────────────────────────────────────────────

    /** Null when the choice is valid; otherwise the message to show the farmer. */
    fun validationMessage(): String? = when {
        selection.stateId == 0 -> context.getString(R.string.msg_pick_state)
        selection.districtId == 0 -> context.getString(R.string.msg_pick_district)
        selection.blockId == 0 -> context.getString(R.string.msg_pick_block)
        showPanchayat && requirePanchayat && selection.panchayatId == 0 -> context.getString(R.string.msg_pick_panchayat)
        else -> null
    }

    /** Shows [validationMessage] as a toast; true when the choice is valid. */
    fun validateWithToast(): Boolean {
        val message = validationMessage() ?: return true
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        return false
    }

    /** Pre-fills from ids (what the server stored): the choice shows at once, the lists load behind it. */
    fun setSelection(value: LocationSelection) {
        levels.forEach { clearLevel(it); it.pendingName = null }
        val chosen = listOf(
            value.stateId to value.stateName, value.districtId to value.districtName,
            value.blockId to value.blockName, value.panchayatId to value.panchayatName
        )
        for ((i, pair) in chosen.withIndex()) {
            if (pair.first == 0 || (i == 3 && !showPanchayat)) break
            levels[i].chosen = Option(pair.first, pair.second)
        }
        levels.forEach { it.render() }
        loadAll()
        notifyChanged()
    }

    /**
     * Pre-fills from names (a GPS address, farms saved by older versions): each name is matched against the real
     * list as it loads. A name that does not match stops the cascade there and the farmer picks the rest.
     */
    fun setSelectionByNames(state: String?, district: String? = null, block: String? = null, panchayat: String? = null) {
        levels.forEach { clearLevel(it) }
        levels[0].pendingName = state?.takeIf { it.isNotBlank() }
        levels[1].pendingName = district?.takeIf { it.isNotBlank() }
        levels[2].pendingName = block?.takeIf { it.isNotBlank() }
        levels[3].pendingName = panchayat?.takeIf { it.isNotBlank() && showPanchayat }
        levels.forEach { it.render() }
        notifyChanged()
        if (levels[0].loaded) applyPending(0) else if (!levels[0].loading) reload(0)
    }

    /** Forgets the choice (the state list stays). */
    fun clear() {
        levels.forEach { clearLevel(it); it.pendingName = null; it.render() }
        notifyChanged()
    }

    // ── "Use current location" ────────────────────────────────────

    /**
     * Fills the lists from the phone's GPS: asks for the location permission if needed, reads the position, looks up
     * the place names on the device, asks the server which of our rows those names are, and selects them. A level
     * that cannot be matched with confidence is left for the farmer to pick (nothing is guessed). Only names leave
     * the phone, never coordinates.
     */
    fun useCurrentLocation() {
        if (gpsJob?.isActive == true) return                      // a second tap while it is working
        if (hasLocationPermission()) startGps() else askLocationPermission { startGps() }
    }

    private fun hasLocationPermission() =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun askLocationPermission(onGranted: () -> Unit) {
        val activity = generateSequence(context) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<ComponentActivity>().firstOrNull()
        if (activity == null) {
            Toast.makeText(context, R.string.msg_gps_failed, Toast.LENGTH_SHORT).show()
            return
        }
        var launcher: ActivityResultLauncher<Array<String>>? = null
        // registered on demand (a View cannot register before the screen starts); removed as soon as it has answered
        launcher = activity.activityResultRegistry.register(
            "location_picker_permission_${nextRequest++}", ActivityResultContracts.RequestMultiplePermissions()
        ) { result ->
            launcher?.unregister()
            if (result.values.any { it }) onGranted()
            else Toast.makeText(context, R.string.msg_gps_permission_denied, Toast.LENGTH_LONG).show()
        }
        launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    private fun setGpsBusy(busy: Boolean) {
        binding.btnUseLocation.isEnabled = !busy
        binding.btnUseLocation.setText(if (busy) R.string.msg_gps_finding else R.string.action_use_current_location)
    }

    private fun startGps() {
        setGpsBusy(true)
        gpsJob = scope.launch {
            try {
                when (val found = CurrentLocationFinder.find(context)) {
                    is GpsResult.Found -> applyGpsPlace(found.place)
                    GpsResult.LocationOff -> toast(R.string.msg_gps_off)
                    GpsResult.NoFix -> toast(R.string.msg_gps_no_fix)
                    GpsResult.NoAddress -> toast(R.string.msg_gps_no_address)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(R.string.msg_gps_failed)
            } finally {
                setGpsBusy(false)
            }
        }
    }

    private suspend fun applyGpsPlace(place: GpsPlace) {
        onGpsPlaceFound?.invoke(place)
        val response = repository.matchLocation(place.state, place.district, place.places)
        val matched = response.takeIf { it.isSuccessful }?.body()
        if (matched?.state == null) {
            Toast.makeText(context, context.getString(R.string.msg_gps_not_matched, place.label), Toast.LENGTH_LONG).show()
            return
        }
        setSelection(LocationSelection(
            matched.state.id, matched.state.name,
            matched.district?.id ?: 0, matched.district?.name.orEmpty(),
            matched.block?.id ?: 0, matched.block?.name.orEmpty(),
            matched.panchayat?.id ?: 0, matched.panchayat?.name.orEmpty()
        ))
        val found = listOfNotNull(matched.block?.name ?: matched.district?.name, matched.state.name).joinToString(", ")
        Toast.makeText(
            context,
            context.getString(if (matched.complete) R.string.msg_gps_found_all else R.string.msg_gps_partial, found),
            Toast.LENGTH_LONG
        ).show()
    }

    private fun toast(message: Int) = Toast.makeText(context, message, Toast.LENGTH_LONG).show()

    // ── Choosing and loading ──────────────────────────────────────

    private fun choose(index: Int, option: Option) {
        levels[index].chosen = option
        levels[index].pendingName = null
        for (below in index + 1 until levels.size) { clearLevel(levels[below]); levels[below].pendingName = null }
        levels.forEach { it.render() }
        if (index + 1 < levels.size && (index + 1 < 3 || showPanchayat)) reload(index + 1, option.id)
        notifyChanged()
    }

    private fun clearLevel(level: Level) {
        level.requestId++            // an answer still on its way belongs to a choice that no longer exists
        level.chosen = null
        level.options = emptyList()
        level.loading = false
        level.failed = false
        level.loaded = false
    }

    /** The parent's id is what the next list is loaded for. */
    private fun parentIdOf(index: Int) = if (index == 0) 0 else levels[index - 1].chosen?.id ?: 0

    private fun reload(index: Int, parentId: Int = parentIdOf(index)) {
        if (index > 0 && parentId == 0) return
        val level = levels[index]
        val request = ++level.requestId
        level.loading = true
        level.failed = false
        level.render()
        scope.launch {
            val result = try {
                fetch(index, parentId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            if (request != level.requestId) return@launch          // superseded
            level.loading = false
            if (result == null) {
                level.failed = true
                Toast.makeText(context, R.string.msg_locations_failed, Toast.LENGTH_SHORT).show()
            } else {
                level.options = result
                level.loaded = true
            }
            level.render()
            applyPending(index)
        }
    }

    private suspend fun fetch(index: Int, parentId: Int): List<Option>? = when (index) {
        0 -> repository.getStates().takeIf { it.isSuccessful }?.body()?.map { Option(it.id, it.name) }
        1 -> repository.getDistricts(parentId).takeIf { it.isSuccessful }?.body()?.map { Option(it.id, it.name) }
        2 -> repository.getBlocks(parentId).takeIf { it.isSuccessful }?.body()?.map { Option(it.id, it.name) }
        else -> repository.getPanchayats(parentId).takeIf { it.isSuccessful }?.body()
            ?.map { Option(it.id, it.name) }?.filter { it.name.isNotBlank() }   // many blocks list unnamed rows
    }

    /** Loads every list the current choice needs (the top list, and one per chosen level). */
    private fun loadAll() {
        reload(0)
        for (i in 1 until levels.size) {
            val parent = levels[i - 1].chosen ?: break
            if (i == 3 && !showPanchayat) break
            reload(i, parent.id)
        }
    }

    /** Applies a name waiting for this level's list, which then triggers the next level's load. */
    private fun applyPending(index: Int) {
        val level = levels[index]
        val wanted = level.pendingName ?: return
        level.pendingName = null
        val match = level.options.firstOrNull { it.name.trim().equals(wanted.trim(), ignoreCase = true) }
        if (match == null) {
            for (below in index + 1 until levels.size) levels[below].pendingName = null
            return
        }
        choose(index, match)
    }

    private fun notifyChanged() = onSelectionChanged?.invoke(selection)

    private fun Int.dp() = (this * resources.displayMetrics.density).toInt()

    // ── Lifecycle ─────────────────────────────────────────────────

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!job.isActive) job = SupervisorJob()
        // Whatever was cut off by a detach, or has not been asked for yet, loads now
        levels.forEach { level ->
            if (level.parentChosen && !level.loaded && !level.loading && !level.failed) {
                if (level.index == 3 && !showPanchayat) return@forEach
                reload(level.index)
            }
        }
    }

    override fun onDetachedFromWindow() {
        job.cancel()
        binding.btnUseLocation.isEnabled = true
        binding.btnUseLocation.setText(R.string.action_use_current_location)
        levels.forEach { if (it.loading) { it.loading = false; it.requestId++; it.render() } }
        super.onDetachedFromWindow()
    }

    // The four dropdowns' own text must not be saved by Android (several pickers on one screen would share ids);
    // the choice is saved here instead and restored through setSelection.
    override fun dispatchSaveInstanceState(container: SparseArray<Parcelable>) = dispatchFreezeSelfOnly(container)
    override fun dispatchRestoreInstanceState(container: SparseArray<Parcelable>) = dispatchThawSelfOnly(container)

    override fun onSaveInstanceState(): Parcelable = Bundle().apply {
        putParcelable(KEY_SUPER, super.onSaveInstanceState())
        val s = selection
        putIntArray(KEY_IDS, intArrayOf(s.stateId, s.districtId, s.blockId, s.panchayatId))
        putStringArray(KEY_NAMES, arrayOf(s.stateName, s.districtName, s.blockName, s.panchayatName))
    }

    @Suppress("DEPRECATION")
    override fun onRestoreInstanceState(state: Parcelable?) {
        if (state !is Bundle) return super.onRestoreInstanceState(state)
        super.onRestoreInstanceState(state.getParcelable(KEY_SUPER))
        val ids = state.getIntArray(KEY_IDS) ?: return
        val names = state.getStringArray(KEY_NAMES) ?: return
        if (ids.all { it == 0 }) return
        setSelection(LocationSelection(ids[0], names[0], ids[1], names[1], ids[2], names[2], ids[3], names[3]))
    }

    private companion object {
        var nextRequest = 0
        const val KEY_SUPER = "super"
        const val KEY_IDS = "ids"
        const val KEY_NAMES = "names"
    }
}
