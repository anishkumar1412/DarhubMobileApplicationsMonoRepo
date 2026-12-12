package com.darhub.darhubfarmer.ui.home.booking

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubfarmer.BuildConfig
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.databinding.FragmentBookStep2Binding
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import com.google.android.material.card.MaterialCardView
import com.prolificinteractive.materialcalendarview.CalendarDay
import java.text.NumberFormat
import java.util.Locale

/**
 * Fragment handling Step 2 of the Drone Booking Flow: Crop, Date & Time.
 * Incorporates a dynamic live cost calculator relying on the acreage defined in Step 1.
 */
class BookStep2Fragment : Fragment() {

    private var _binding: FragmentBookStep2Binding? = null
    private val binding get() = _binding!!

    private lateinit var appViewModel: AppViewModel
    private lateinit var bookingViewModel: BookingViewModel

    private var cropsList: List<com.darhub.darhubfarmer.data.network.models.CropModel> = emptyList()

    // Internal state variables for calculator and validation
    private var selectedCropId: Int? = null
    private var selectedCropName: String = ""
    private var selectedCropRate: Double = 0.0
    private var selectedDateUI: String = ""
    private var selectedTimeSlot: String = ""
    private var calculatedTotalCost: Double = 0.0

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBookStep2Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]
        bookingViewModel = ViewModelProvider(this)[BookingViewModel::class.java]

        setupCalendar()
        setupTimeSlots()
        observeCrops()
        observeQuote()
        setupClickActions()

        // Fetch crops from API
        loadCrops()
    }

    /** Spinner in place of the crop cards while the list loads (the layout's placeholder cards are fake). */
    private fun loadCrops() {
        val container = binding.layoutCropContainer
        container.removeAllViews()
        container.addView(
            android.widget.LinearLayout(requireContext()).apply {
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding(24, 32, 24, 32)
                addView(android.widget.ProgressBar(requireContext()).apply { isIndeterminate = true })
                addView(TextView(requireContext()).apply {
                    setText(R.string.msg_loading_crops)
                    setPadding(24, 0, 0, 0)
                })
            }
        )
        bookingViewModel.fetchCrops()
    }

    private fun observeCrops() {
        bookingViewModel.crops.observe(viewLifecycleOwner) { crops ->
            cropsList = crops
            populateCropCards(crops)
        }

        bookingViewModel.error.observe(viewLifecycleOwner) { msg ->
            if (msg != null) Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
            // No crops arrived: replace the spinner with a tap-to-retry line instead of spinning forever
            if (msg != null && cropsList.isEmpty()) {
                binding.layoutCropContainer.removeAllViews()
                binding.layoutCropContainer.addView(TextView(requireContext()).apply {
                    setText(R.string.msg_crops_failed_retry)
                    setPadding(24, 32, 24, 32)
                    setOnClickListener { loadCrops() }
                })
            }
        }
    }

    private fun populateCropCards(crops: List<com.darhub.darhubfarmer.data.network.models.CropModel>) {
        val container = binding.layoutCropContainer
        container.removeAllViews()

        val inflater = LayoutInflater.from(requireContext())

        for (crop in crops) {
            val cropView = inflater.inflate(R.layout.item_crop_card, container, false)
            val card = cropView.findViewById<MaterialCardView>(R.id.rootCropCard)
            val tvName = cropView.findViewById<TextView>(R.id.tvCropName)
            val tvPrice = cropView.findViewById<TextView>(R.id.tvCropPrice)
            val ivIcon = cropView.findViewById<ImageView>(R.id.ivCropIcon)
            val ivTick = cropView.findViewById<ImageView>(R.id.ivCropTick)

            tvName.text = crop.name
            tvPrice.text = getString(R.string.rate_per_acre, crop.pricePerAcre.toInt())
            
            // Map icons based on names or use a default
            val iconRes = when(crop.name.lowercase()) {
                "rice" -> R.drawable.ic_rice_crop
                "sugarcane" -> R.drawable.ic_sugarcane_crop
                "cotton" -> R.drawable.ic_cotton_crop
                "corn" -> R.drawable.ic_corn_crop
                "groundnut" -> R.drawable.ic_groundnut_crop
                else -> R.drawable.ic_leaf
            }
            ivIcon.setImageResource(iconRes)

            card.setOnClickListener {
                // Clear others
                for (i in 0 until container.childCount) {
                    val child = container.getChildAt(i)
                    child.findViewById<MaterialCardView>(R.id.rootCropCard).strokeWidth = 0
                    child.findViewById<ImageView>(R.id.ivCropTick).visibility = View.GONE
                }

                // Select this
                card.strokeWidth = (2 * resources.displayMetrics.density).toInt()
                ivTick.visibility = View.VISIBLE

                selectedCropId = crop.id
                selectedCropName = crop.name
                selectedCropRate = crop.pricePerAcre
                updateCostCalculator()
            }

            container.addView(cropView)
        }

        // Auto-select first crop
        if (crops.isNotEmpty()) {
            container.getChildAt(0).performClick()
        }
    }

    /**
     * Configures the ProlificInteractive MaterialCalendarView.
     * Restricts past dates and formats the selected date for the UI.
     */
    private fun setupCalendar() {
        // Past the configured cutoff (BuildConfig.SAME_DAY_BOOKING_CUTOFF) a drone can't be arranged for today
        val today = CalendarDay.today()
        val earliest = if (isSameDayBookingClosed()) {
            val c = java.util.Calendar.getInstance().apply { add(java.util.Calendar.DAY_OF_MONTH, 1) }
            CalendarDay.from(c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH) + 1, c.get(java.util.Calendar.DAY_OF_MONTH))
        } else today

        binding.calendarViewBooking.state().edit().setMinimumDate(earliest).commit()
        binding.calendarViewBooking.selectedDate = earliest
        formatAndSaveDate(earliest)

        if (earliest != today) {
            Toast.makeText(
                requireContext(),
                getString(R.string.msg_same_day_closed, BuildConfig.SAME_DAY_BOOKING_CUTOFF),
                Toast.LENGTH_LONG
            ).show()
        }

        binding.calendarViewBooking.setOnDateChangedListener { _, date, _ ->
            if (date.isBefore(earliest)) {
                binding.calendarViewBooking.selectedDate = earliest
                formatAndSaveDate(earliest)
            } else {
                formatAndSaveDate(date)
            }
        }
    }

    /** True when the current local time is at or after the configured same-day cutoff. */
    private fun isSameDayBookingClosed(): Boolean {
        val parts = BuildConfig.SAME_DAY_BOOKING_CUTOFF.split(":")
        val cutoffMinutes = (parts.getOrNull(0)?.toIntOrNull() ?: 15) * 60 + (parts.getOrNull(1)?.toIntOrNull() ?: 0)
        val now = java.util.Calendar.getInstance()
        return now.get(java.util.Calendar.HOUR_OF_DAY) * 60 + now.get(java.util.Calendar.MINUTE) >= cutoffMinutes
    }

    private fun formatAndSaveDate(date: CalendarDay) {
        selectedDateUI = String.format(Locale.getDefault(), "%02d/%02d/%04d", date.day, date.month, date.year)
        // Format for backend: YYYY-MM-DD
        val backendDate = String.format(Locale.getDefault(), "%04d-%02d-%02d", date.year, date.month, date.day)
        appViewModel.bookingDate.value = selectedDateUI
        appViewModel.bookingDateBackend.value = backendDate
    }

    /**
     * Initializes the time slot cards with single-choice selection logic.
     */
    private fun setupTimeSlots() {
        // Setup text data
        binding.cardTimeEarly.tvTimeName.text = getString(R.string.time_slot_early)
        binding.cardTimeEarly.tvTimeDesc.text = getString(R.string.time_desc_early)
        binding.cardTimeEarly.ivTimeIcon.setColorFilter(android.graphics.Color.parseColor("#FFB300"))

        binding.cardTimeMorning.tvTimeName.text = getString(R.string.time_slot_morning)
        binding.cardTimeMorning.tvTimeDesc.text = getString(R.string.time_desc_morning)
        binding.cardTimeMorning.ivTimeIcon.setColorFilter(android.graphics.Color.parseColor("#FFC107"))

        binding.cardTimeAfternoon.tvTimeName.text = getString(R.string.time_slot_afternoon)
        binding.cardTimeAfternoon.tvTimeDesc.text = getString(R.string.time_desc_afternoon)
        binding.cardTimeAfternoon.ivTimeIcon.setColorFilter(android.graphics.Color.parseColor("#FF8F00"))

        fun selectTime(card: MaterialCardView, tick: ImageView, timeName: String) {
            // Reset all
            val cards = listOf(binding.cardTimeEarly.root, binding.cardTimeMorning.root, binding.cardTimeAfternoon.root) as List<MaterialCardView>
            val ticks = listOf(binding.cardTimeEarly.ivTimeTick, binding.cardTimeMorning.ivTimeTick, binding.cardTimeAfternoon.ivTimeTick)

            cards.forEach { it.strokeWidth = 0 }
            ticks.forEach { it.visibility = View.GONE }

            // Highlight selected
            card.strokeWidth = (2 * resources.displayMetrics.density).toInt()
            tick.visibility = View.VISIBLE
            selectedTimeSlot = timeName
        }

        binding.cardTimeEarly.root.setOnClickListener { selectTime(it as MaterialCardView, binding.cardTimeEarly.ivTimeTick, getString(R.string.time_slot_early)) }

        // Only Early Morning is available: other slots are disabled and dimmed
        listOf(binding.cardTimeMorning.root, binding.cardTimeAfternoon.root).forEach {
            it.isEnabled = false
            it.isClickable = false
            it.alpha = 0.4f
        }

        // Default selection
        binding.cardTimeEarly.root.performClick()
    }

    /**
     * Recalculates the total cost dynamically based on the acreage fetched from the AppViewModel.
     */
    private fun updateCostCalculator() {
        // Fetch the acreage typed in Step 1 from the Central Brain
        val acreageString = appViewModel.bookingFarmArea.value ?: "0"
        val acreage = acreageString.toDoubleOrNull() ?: 0.0

        // The amount comes from the server (order/quote): nothing is calculated on the phone. Until it arrives the
        // total shows a dash and the Next button stays blocked.
        calculatedTotalCost = 0.0
        appViewModel.bookingCropId.value = selectedCropId
        appViewModel.bookingCrop.value = selectedCropName
        appViewModel.bookingRate.value = selectedCropRate.toInt().toString()
        appViewModel.bookingTotalCost.value = ""
        appViewModel.bookingServiceCost.value = ""
        appViewModel.bookingTax.value = 0.0
        appViewModel.bookingDiscount.value = 0.0
        bookingViewModel.requestQuote(selectedCropId ?: 0, acreage, appViewModel.bookingDateBackend.value)

        binding.tvCalcArea.text = getString(R.string.format_calc_area, acreageString)
        binding.tvCalcRateLabel.text = getString(R.string.label_calc_rate, selectedCropName)
        binding.tvCalcRateAmount.text = getString(R.string.rate_per_acre, selectedCropRate.toInt())
        binding.tvCalcTotalCost.text = "–"
    }

    /** Shows the server's quote and keeps it for the review and confirmation screens. */
    private fun observeQuote() {
        bookingViewModel.quote.observe(viewLifecycleOwner) { quote ->
            if (quote == null) return@observe
            val format = NumberFormat.getNumberInstance(Locale("en", "IN"))
            calculatedTotalCost = quote.totalPrice
            appViewModel.bookingServiceCost.value = quote.price.toString()
            appViewModel.bookingTax.value = quote.tax
            appViewModel.bookingDiscount.value = quote.discount
            appViewModel.bookingTotalCost.value = quote.totalPrice.toString()
            binding.tvCalcTotalCost.text = getString(R.string.format_calc_currency, format.format(quote.totalPrice))
        }
    }

    /**
     * Validates input, updates the Central Brain, and triggers parent navigation to Step 3.
     */
    private fun setupClickActions() {
        binding.btnBookingStep2Next.setOnClickListener {
            if (selectedCropName.isEmpty() || selectedDateUI.isEmpty() || selectedTimeSlot.isEmpty()) {
                Toast.makeText(requireContext(), "Please ensure crop, date, and time are selected.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (bookingViewModel.quote.value == null) {
                Toast.makeText(requireContext(), R.string.msg_price_loading, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Screen may have been left open past the cutoff: re-check a same-day selection
            val todayBackend = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(java.util.Date())
            if (appViewModel.bookingDateBackend.value == todayBackend && isSameDayBookingClosed()) {
                Toast.makeText(
                    requireContext(),
                    getString(R.string.msg_same_day_closed, BuildConfig.SAME_DAY_BOOKING_CUTOFF),
                    Toast.LENGTH_LONG
                ).show()
                setupCalendar()
                return@setOnClickListener
            }

            // Sync with Central Brain
            appViewModel.apply {
                bookingCrop.value = selectedCropName
                bookingRate.value = selectedCropRate.toString()
                bookingDate.value = selectedDateUI
                bookingTimeSlot.value = selectedTimeSlot
            }

            // Trigger Parent Navigation (BookFragment) to load Step 3
            val parent = parentFragment as? BookFragment
            if (parent != null) {
                parent.loadStepFragment(BookStep3Fragment(), addToBackStack = true)
                parent.updateStepperUI(currentStep = 3)
            } else {
                Toast.makeText(requireContext(), "Error: Parent routing failed.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}