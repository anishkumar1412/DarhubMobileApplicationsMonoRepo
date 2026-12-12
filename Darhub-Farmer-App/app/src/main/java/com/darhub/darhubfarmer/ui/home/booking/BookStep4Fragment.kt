package com.darhub.darhubfarmer.ui.home.booking

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.databinding.FragmentBookStep4Binding
import com.darhub.darhubfarmer.ui.home.MainActivity
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Final step of the Drone Booking Flow.
 * Displays the success state, hides parent navigation, generates the booking ID,
 * and handles routing out of the booking flow.
 */
class BookStep4Fragment : Fragment() {

    private var _binding: FragmentBookStep4Binding? = null
    private val binding get() = _binding!!

    private lateinit var appViewModel: AppViewModel
    private var generatedBookingId: String = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBookStep4Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        lockParentNavigation()
        generateAndDisplayBookingHeader()
        populateBookingDetails()
        setupClickActions()
    }

    /**
     * Because this is a success screen, the user should not be able to go "back"
     * to the review screen or see the booking progress stepper anymore.
     */
    private fun lockParentNavigation() {
        // Hide the parent toolbar and stepper
        val parent = parentFragment as? BookFragment
        parent?.hideHeaderAndStepper() // Note: You will need to add this helper function to BookFragment!

        // Intercept the physical back button to route to Home instead of Step 3
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    returnToHome()
                }
            }
        )
    }

    /**
     * Shows the real booking ID the server returned and timestamps the moment of success.
     */
    private fun generateAndDisplayBookingHeader() {
        generatedBookingId = appViewModel.bookingIdFromServer.value.orEmpty()
        binding.tvBookingId.text = generatedBookingId.ifEmpty { "-" }

        // Format current exact time
        val currentDateTime = SimpleDateFormat("dd MMMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
        binding.tvBookingTimestamp.text = currentDateTime
    }

    private fun parseAmount(amount: String?): Double {
        if (amount.isNullOrEmpty()) return 0.0
        return amount.replace("[^0-9.]".toRegex(), "").toDoubleOrNull() ?: 0.0
    }

    /**
     * Pulls the final committed data from the Central Brain (AppViewModel).
     */
    private fun populateBookingDetails() {
        binding.tvFinalCrop.text = appViewModel.bookingCrop.value ?: "N/A"
        binding.tvFinalArea.text = getString(R.string.format_calc_area, appViewModel.bookingFarmArea.value ?: "0")
        binding.tvFinalTimeSlot.text = appViewModel.bookingTimeSlot.value ?: "N/A"

        // Match descriptions based on slot name
        binding.tvFinalTimeDesc.text = when (appViewModel.bookingTimeSlot.value) {
            getString(R.string.time_slot_early) -> getString(R.string.time_desc_early)
            getString(R.string.time_slot_morning) -> getString(R.string.time_desc_morning)
            getString(R.string.time_slot_afternoon) -> getString(R.string.time_desc_afternoon)
            else -> ""
        }

        // Format Date
        try {
            val inputFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val outputFormat = SimpleDateFormat("dd MMMM yyyy (EEEE)", Locale.getDefault())
            val dateValue = appViewModel.bookingDate.value ?: ""
            val date = inputFormat.parse(dateValue)
            binding.tvFinalDate.text = date?.let { outputFormat.format(it) } ?: dateValue
        } catch (e: Exception) {
            binding.tvFinalDate.text = appViewModel.bookingDate.value ?: "N/A"
        }

        // Format Location String
        val locParts = listOf(
            appViewModel.bookingVillage.value ?: "",
            appViewModel.bookingPanchayat.value ?: "",
            appViewModel.bookingDistrict.value ?: "",
            appViewModel.bookingState.value ?: ""
        ).filter { it.isNotEmpty() }
        binding.tvFinalLocation.text = locParts.joinToString(", ")

        // Format Cost
        val format = NumberFormat.getNumberInstance(Locale("en", "IN"))
        val totalCost = parseAmount(appViewModel.bookingTotalCost.value)
        binding.tvFinalCost.text = getString(R.string.format_calc_currency, format.format(totalCost))
    }

    /**
     * Attaches logic to the action buttons.
     */
    private fun setupClickActions() {
        // Copy ID to Clipboard
        binding.btnCopyId.setOnClickListener {
            val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("Booking ID", generatedBookingId)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(requireContext(), getString(R.string.msg_booking_id_copied), Toast.LENGTH_SHORT).show()
        }

        // Share Intent
        binding.btnShareBooking.setOnClickListener {
            val shareText = "My Drone Spraying Booking is confirmed!\nID: $generatedBookingId\nCrop: ${appViewModel.bookingCrop.value}\nDate: ${binding.tvFinalDate.text}"
            val sendIntent: Intent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, shareText)
                type = "text/plain"
            }
            startActivity(Intent.createChooser(sendIntent, "Share Booking via"))
        }

        // Exit flows
        binding.btnViewBookings.setOnClickListener {
            appViewModel.clearBookingState()
            
            // Switch Bottom Navigation to Orders tab
            val activity = requireActivity() as? MainActivity
            activity?.findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottomNavigationView)?.selectedItemId = R.id.nav_orders
        }

        binding.btnBackToHome.setOnClickListener {
            appViewModel.clearBookingState()
            
            // Switch Bottom Navigation to Home tab
            val activity = requireActivity() as? MainActivity
            activity?.findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottomNavigationView)?.selectedItemId = R.id.nav_home
        }
    }

    private fun returnToHome() {
        // 1. Clear the saved data
        appViewModel.clearBookingState()

        val parent = parentFragment as? BookFragment
        if (parent != null) {
            // 2. Clear the internal backstack (removes Steps 2 and 3 from memory)
            parent.childFragmentManager.popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE)

            // 3. Bring back the top toolbar and stepper
            parent.showHeaderAndStepper()

            // 4. Reload Step 1 cleanly
            parent.loadStepFragment(BookStep1Fragment(), addToBackStack = false)
            parent.updateStepperUI(currentStep = 1)
        } else {
            // Absolute fallback if parent is somehow detached
            requireActivity().finish()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}