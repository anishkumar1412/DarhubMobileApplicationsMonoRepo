package com.darhub.darhubpilot.ui.fragments

import android.graphics.Bitmap
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.utils.showLoading
import com.darhub.darhubpilot.data.auth.AuthResult
import com.darhub.darhubpilot.data.mapper.AssignmentMapper
import com.darhub.darhubpilot.data.model.ActiveDailyLog
import com.darhub.darhubpilot.data.model.FertilizerInput
import com.darhub.darhubpilot.data.model.TimelineStep
import com.darhub.darhubpilot.data.repository.MissionRepository
import com.darhub.darhubpilot.data.repository.PilotWork
import com.darhub.darhubpilot.ui.adapter.FertilizerInputAdapter
import com.darhub.darhubpilot.ui.auth.toUserMessage
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

class ActiveDailyLogFragment : Fragment(R.layout.fragment_active_daily_log) {

    private lateinit var workspaceData: ActiveDailyLog
    private lateinit var chemAdapter: FertilizerInputAdapter
    private lateinit var missionId: String

    private lateinit var btnAdvanceTimeline: MaterialButton
    private lateinit var btnFetchLocation: MaterialButton
    private lateinit var btnCaptureImage: MaterialButton
    private lateinit var ivFieldProofPreview: ImageView

    /** The photo taken for today's proof; uploaded when the day is submitted. */
    private var capturedPhoto: Bitmap? = null
    private var submitting = false

    private val takePictureLauncher = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
        if (bitmap != null) {
            capturedPhoto = bitmap
            workspaceData.fieldImageProofPath = "bitmap_captured_in_memory"
            ivFieldProofPreview.setImageBitmap(bitmap)
            ivFieldProofPreview.visibility = View.VISIBLE
            btnCaptureImage.text = getString(R.string.msg_image_captured)
            btnCaptureImage.setIconResource(R.drawable.ic_check)
            btnCaptureImage.backgroundTintList = ContextCompat.getColorStateList(requireContext(), R.color.bg_payment_green)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener { parentFragmentManager.popBackStack() }

        missionId = arguments?.getString("MISSION_ID") ?: "Unknown"
        workspaceData = MissionRepository.getWorkspaceForMission(missionId)

        initUI(view)
        setupTimelineEngine()
        setupFieldProofs()
        setupChemicalInputForm(view)
    }

    private fun initUI(view: View) {
        btnAdvanceTimeline = view.findViewById(R.id.btnAdvanceTimeline)
        btnFetchLocation = view.findViewById(R.id.btnFetchLocation)
        btnCaptureImage = view.findViewById(R.id.btnCaptureImage)
        ivFieldProofPreview = view.findViewById(R.id.ivFieldProofPreview)
    }

    private fun setupTimelineEngine() {
        updateTimelineButtonUI()

        btnAdvanceTimeline.setOnClickListener {
            when (workspaceData.currentTimelineStep) {
                TimelineStep.NOT_STARTED -> {
                    workspaceData.currentTimelineStep = TimelineStep.ARRIVED
                    Toast.makeText(requireContext(), "Arrival Confirmed!", Toast.LENGTH_SHORT).show()
                    updateTimelineButtonUI()
                }
                TimelineStep.ARRIVED -> {
                    workspaceData.currentTimelineStep = TimelineStep.FLIGHT_STARTED
                    Toast.makeText(requireContext(), "Flight Started! Fly Safe.", Toast.LENGTH_SHORT).show()
                    updateTimelineButtonUI()
                }
                TimelineStep.FLIGHT_STARTED -> {
                    workspaceData.currentTimelineStep = TimelineStep.FLIGHT_COMPLETED
                    Toast.makeText(requireContext(), "Flight Ended. Please submit proofs.", Toast.LENGTH_SHORT).show()
                    updateTimelineButtonUI()
                }
                TimelineStep.FLIGHT_COMPLETED -> {
                    // CRITICAL FIX: The Auto-Save Safety Net for Fertilizers!
                    val etName = view?.findViewById<TextInputEditText>(R.id.etChemName)
                    val etQty = view?.findViewById<TextInputEditText>(R.id.etChemQty)
                    val name = etName?.text?.toString()?.trim() ?: ""
                    val qty = etQty?.text?.toString()?.trim() ?: ""

                    if (name.isNotEmpty() && qty.isNotEmpty()) {
                        workspaceData.fertilizersAdded.add(FertilizerInput(name, qty, "Bottle/Bag", "Unit"))
                        etName?.text?.clear()
                        etQty?.text?.clear()
                    }

                    showSubmitLogDialog()
                }
                TimelineStep.LOG_SUBMITTED -> { }
            }
        }
    }

    /** Asks for today's acres and cash, then saves the work, uploads the photo and ends the day on the backend. */
    private fun showSubmitLogDialog() {
        if (submitting) return
        val assignment = PilotWork.repository.get(missionId)
        val day = assignment?.let(AssignmentMapper::runningDay)
        if (day == null) {
            Toast.makeText(requireContext(), R.string.msg_nothing_to_start, Toast.LENGTH_LONG).show()
            return
        }

        val padding = (16 * resources.displayMetrics.density).toInt()
        fun numberField(hintRes: Int, prefill: String = "") = EditText(requireContext()).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            hint = getString(hintRes)
            setText(prefill)
            setPadding(padding, padding, padding, padding)
        }

        // The pilot types what was really sprayed: nothing is pre-filled, and it cannot exceed what is left on the booking
        val remaining = (assignment.landInAcres - assignment.days.filter { it.dayStatus == "completed" }.sumOf { it.acresCompleted })
            .coerceAtLeast(0.0)
        val etAcres = numberField(R.string.hint_acres_covered)
        val etCash = numberField(R.string.hint_cash_collected)
        val form = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            addView(etAcres)
            addView(etCash)
        }

        AlertDialog.Builder(requireContext())
            .setTitle(R.string.title_submit_log)
            .setView(form)
            .setPositiveButton(R.string.action_submit_log) { _, _ ->
                val acres = etAcres.text.toString().trim().toDoubleOrNull()
                if (acres == null || acres <= 0.0) {
                    Toast.makeText(requireContext(), R.string.error_acres_required, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (acres > remaining + 0.001) {
                    Toast.makeText(requireContext(), getString(R.string.error_acres_exceeds, remaining.toString()), Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                if (capturedPhoto == null) {
                    Toast.makeText(requireContext(), R.string.error_field_photo_required, Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                val cash = etCash.text.toString().trim().toDoubleOrNull() ?: 0.0
                if (cash < 0.0) {
                    Toast.makeText(requireContext(), R.string.error_cash_negative, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                submitDay(day.logId, day.date, acres, cash)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun submitDay(logId: Int, date: String, acres: Double, cash: Double) {
        submitting = true
        val idleLabel = btnAdvanceTimeline.text
        btnAdvanceTimeline.showLoading(true, getString(R.string.msg_submitting), idleLabel)

        // The workspace state is only for the screen; what goes to the server is exactly what was entered
        workspaceData.acresCoveredToday = acres
        workspaceData.cashCollectedToday = cash

        viewLifecycleOwner.lifecycleScope.launch {
            val photo = capturedPhoto?.let {
                ByteArrayOutputStream().also { out -> it.compress(Bitmap.CompressFormat.JPEG, 85, out) }.toByteArray()
            }
            val result = PilotWork.repository.submitDay(
                bookingId = missionId,
                logId = logId,
                date = date,
                acresCovered = acres,
                chemicals = workspaceData.fertilizersAdded.toList(),
                cashCollected = cash,
                fieldPhotoJpeg = photo
            )
            submitting = false
            if (!isAdded) return@launch
            btnAdvanceTimeline.showLoading(false, getString(R.string.msg_submitting), idleLabel)

            when (result) {
                is AuthResult.Success -> {
                    workspaceData.currentTimelineStep = TimelineStep.LOG_SUBMITTED
                    MissionRepository.clearWorkspace(missionId)
                    PilotWork.repository.loadDetail(missionId)
                    Toast.makeText(requireContext(), R.string.msg_log_submitted, Toast.LENGTH_LONG).show()
                    parentFragmentManager.popBackStack()
                }
                // nothing was lost: every step can be repeated, so the pilot just taps Submit again
                is AuthResult.Failure ->
                    Toast.makeText(requireContext(), result.error.toUserMessage(requireContext()), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun updateTimelineButtonUI() {
        // 1. Restore our custom colors!
        val colorGreen = ContextCompat.getColorStateList(requireContext(), R.color.brand_green)
        val colorBlue = ContextCompat.getColorStateList(requireContext(), R.color.brand_dark_blue)
        val colorPending = ContextCompat.getColorStateList(requireContext(), R.color.status_pending)

        // 2. Apply the colors based on the current step
        when (workspaceData.currentTimelineStep) {
            TimelineStep.NOT_STARTED -> {
                btnAdvanceTimeline.text = getString(R.string.action_confirm_arrival)
                btnAdvanceTimeline.backgroundTintList = colorBlue
            }
            TimelineStep.ARRIVED -> {
                btnAdvanceTimeline.text = getString(R.string.action_start_flight)
                btnAdvanceTimeline.backgroundTintList = colorGreen
            }
            TimelineStep.FLIGHT_STARTED -> {
                btnAdvanceTimeline.text = getString(R.string.action_end_flight)
                btnAdvanceTimeline.backgroundTintList = colorPending
            }
            TimelineStep.FLIGHT_COMPLETED -> {
                btnAdvanceTimeline.text = getString(R.string.action_submit_log)
                btnAdvanceTimeline.backgroundTintList = colorBlue
            }
            TimelineStep.LOG_SUBMITTED -> {}
        }
    }

    private fun setupFieldProofs() {
        btnFetchLocation.setOnClickListener {
            workspaceData.isLocationShared = true
            btnFetchLocation.text = getString(R.string.msg_location_fetched, "19.8762° N, 75.3433° E")
            btnFetchLocation.setIconResource(R.drawable.ic_check)
            btnFetchLocation.backgroundTintList = ContextCompat.getColorStateList(requireContext(), R.color.bg_payment_green)
        }
        btnCaptureImage.setOnClickListener { takePictureLauncher.launch(null) }
    }

    private fun setupChemicalInputForm(view: View) {
        val rvChemicals = view.findViewById<RecyclerView>(R.id.rvChemicals)
        val etName = view.findViewById<TextInputEditText>(R.id.etChemName)
        val etQty = view.findViewById<TextInputEditText>(R.id.etChemQty)
        val btnAdd = view.findViewById<MaterialButton>(R.id.btnAddChemical)

        chemAdapter = FertilizerInputAdapter(workspaceData.fertilizersAdded) { index ->
            workspaceData.fertilizersAdded.removeAt(index)
            chemAdapter.notifyItemRemoved(index)
        }
        rvChemicals.layoutManager = LinearLayoutManager(requireContext())
        rvChemicals.adapter = chemAdapter

        btnAdd.setOnClickListener {
            val name = etName.text.toString().trim()
            val qty = etQty.text.toString().trim()
            if (name.isNotEmpty() && qty.isNotEmpty()) {
                workspaceData.fertilizersAdded.add(FertilizerInput(name, qty, "Bottle/Bag", "Unit"))
                chemAdapter.notifyItemInserted(workspaceData.fertilizersAdded.size - 1)
                etName.text?.clear()
                etQty.text?.clear()
            }
        }
    }
}