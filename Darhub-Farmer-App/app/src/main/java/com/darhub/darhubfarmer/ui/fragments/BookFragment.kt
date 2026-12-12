package com.darhub.darhubfarmer.ui.home.booking

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.databinding.FragmentBookBinding

/**
 * Parent orchestrator for the Drone Booking Flow.
 * Manages the persistent Toolbar, the Stepper UI state, and internal fragment navigation.
 */
class BookFragment : Fragment() {

    private var _binding: FragmentBookBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBookBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupToolbar()
        setupBackNavigation()

        // Initialize the flow with Step 1 only on fresh creation
        if (savedInstanceState == null) {
            loadStepFragment(BookStep1Fragment())
            updateStepperUI(currentStep = 1)
        }
    }

    /**
     * Initializes the static top navigation bar.
     */
    private fun setupToolbar() {
        binding.toolbarBookDrone.tvToolbarTitle.text = getString(R.string.title_for_book_top_bar)
    }

    /**
     * Unifies back navigation for both the custom Toolbar and the Android system back gesture.
     * Ensures the internal backstack is popped and the 4-step progress indicator is decremented correctly.
     */
    private fun setupBackNavigation() {
        val backCallback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (childFragmentManager.backStackEntryCount > 0) {
                    // Pop the internal step fragment
                    childFragmentManager.popBackStackImmediate()

                    // The base step is 1. Any entry in the backstack represents Step 2, 3, or 4.
                    val activeStepNumber = childFragmentManager.backStackEntryCount + 1
                    updateStepperUI(activeStepNumber)
                } else {
                    // If we are on Step 1, delegate back to the main Activity to exit the flow
                    isEnabled = false
                    requireActivity().onBackPressedDispatcher.onBackPressed()
                    isEnabled = true
                }
            }
        }

        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, backCallback)

        // Route the Toolbar back button to use the exact same unified logic
        binding.toolbarBookDrone.btnToolbarBack.setOnClickListener {
            backCallback.handleOnBackPressed()
        }
    }

    /**
     * Replaces the current step inside the container with the requested step.
     * * @param fragment The fragment representing the specific booking step.
     * @param addToBackStack Set to true for Steps 2, 3, and 4 to allow reverse navigation.
     */
    fun loadStepFragment(fragment: Fragment, addToBackStack: Boolean = false) {
        val transaction = childFragmentManager.beginTransaction()
            .replace(R.id.bookingStepContainer, fragment)

        if (addToBackStack) {
            transaction.addToBackStack(null)
        }

        transaction.commit()
    }

    /**
     * Dynamically updates the color and state of the 4-step progress indicator.
     * Active steps display a number. Completed steps display a checkmark.
     * * @param currentStep The active step number (1 to 4).
     */
    fun updateStepperUI(currentStep: Int) {
        val stepper = binding.stepperBooking
        val context = requireContext()

        // Core Colors & Resources
        val activeColor = ContextCompat.getColor(context, R.color.brand_green)
        val inactiveColor = ContextCompat.getColor(context, R.color.text_secondary)
        val inactiveLineColor = ContextCompat.getColor(context, R.color.stepper_line_inactive)

        val activeBg = ContextCompat.getDrawable(context, R.drawable.bg_circle_green)
        val inactiveBg = ContextCompat.getDrawable(context, R.drawable.bg_circle_gray)
        val completedBg = ContextCompat.getDrawable(context, R.drawable.ic_check_circle_green)

        // Helper: Format a step as Upcoming/Inactive
        fun setInactive(tvIcon: TextView, tvLabel: TextView, stepNum: String) {
            tvIcon.background = inactiveBg
            tvIcon.text = stepNum
            tvLabel.setTextColor(inactiveColor)
        }

        // Helper: Format a step as Currently Active
        fun setActive(tvIcon: TextView, tvLabel: TextView, stepNum: String) {
            tvIcon.background = activeBg
            tvIcon.text = stepNum
            tvLabel.setTextColor(activeColor)
        }

        // Helper: Format a step as Completed
        fun setCompleted(tvIcon: TextView, tvLabel: TextView) {
            tvIcon.background = completedBg
            tvIcon.text = ""
            tvLabel.setTextColor(activeColor)
        }

        // 1. Reset all elements to a baseline inactive state to prevent artifacting
        setInactive(stepper.ivStep1, stepper.tvStep1Label, "1")
        setInactive(stepper.ivStep2, stepper.tvStep2Label, "2")
        setInactive(stepper.ivStep3, stepper.tvStep3Label, "3")
        setInactive(stepper.ivStep4, stepper.tvStep4Label, "4")
        stepper.lineStep1To2.setBackgroundColor(inactiveLineColor)
        stepper.lineStep2To3.setBackgroundColor(inactiveLineColor)
        stepper.lineStep3To4.setBackgroundColor(inactiveLineColor)

        // 2. Iteratively build the UI state up to the current position
        when (currentStep) {
            1 -> {
                setActive(stepper.ivStep1, stepper.tvStep1Label, "1")
            }
            2 -> {
                setCompleted(stepper.ivStep1, stepper.tvStep1Label)
                stepper.lineStep1To2.setBackgroundColor(activeColor)

                setActive(stepper.ivStep2, stepper.tvStep2Label, "2")
            }
            3 -> {
                setCompleted(stepper.ivStep1, stepper.tvStep1Label)
                stepper.lineStep1To2.setBackgroundColor(activeColor)

                setCompleted(stepper.ivStep2, stepper.tvStep2Label)
                stepper.lineStep2To3.setBackgroundColor(activeColor)

                setActive(stepper.ivStep3, stepper.tvStep3Label, "3")
            }
            4 -> {
                setCompleted(stepper.ivStep1, stepper.tvStep1Label)
                stepper.lineStep1To2.setBackgroundColor(activeColor)

                setCompleted(stepper.ivStep2, stepper.tvStep2Label)
                stepper.lineStep2To3.setBackgroundColor(activeColor)

                setCompleted(stepper.ivStep3, stepper.tvStep3Label)
                stepper.lineStep3To4.setBackgroundColor(activeColor)

                setActive(stepper.ivStep4, stepper.tvStep4Label, "4")
            }
        }
    }

    /**
     * Called by the Success screen to hide the persistent navigation elements
     * once a booking is finalized.
     */
    fun hideHeaderAndStepper() {
        binding.toolbarBookDrone.root.visibility = View.GONE
        binding.stepperBooking.root.visibility = View.GONE
    }

    /**
     * Called when returning from the Success screen to restart the flow.
     * Makes the persistent navigation elements visible again.
     */
    fun showHeaderAndStepper() {
        binding.toolbarBookDrone.root.visibility = View.VISIBLE
        binding.stepperBooking.root.visibility = View.VISIBLE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}