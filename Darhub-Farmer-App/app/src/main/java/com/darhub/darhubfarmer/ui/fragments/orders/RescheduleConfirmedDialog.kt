package com.darhub.darhubfarmer.ui.fragments.orders

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.DialogFragment
import com.darhub.darhubfarmer.R

class RescheduleConfirmedDialog : DialogFragment() {

    companion object {
        fun newInstance(
            bookingId: String,
            oldDate: String, oldTime: String,
            newDate: String, newTime: String,
            amount: String
        ): RescheduleConfirmedDialog {
            val args = Bundle().apply {
                putString("ID", bookingId)
                putString("OLD_DATE", oldDate)
                putString("OLD_TIME", oldTime)
                putString("NEW_DATE", newDate)
                putString("NEW_TIME", newTime)
                putString("AMOUNT", amount)
            }
            val fragment = RescheduleConfirmedDialog()
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.dialog_reschedule_confirmed, container, false)
    }

    override fun onStart() {
        super.onStart()
        // Makes the dialog wide but keeps the transparent background so rounded corners work
        dialog?.window?.apply {
            setLayout(
                (resources.displayMetrics.widthPixels * 0.90).toInt(), // 90% of screen width
                WindowManager.LayoutParams.WRAP_CONTENT
            )
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. Populate passed data
        arguments?.let {
            view.findViewById<TextView>(R.id.tvDialogBookingId).text = it.getString("ID")
            view.findViewById<TextView>(R.id.tvOldDate).text = it.getString("OLD_DATE")
            view.findViewById<TextView>(R.id.tvOldTime).text = it.getString("OLD_TIME")
            view.findViewById<TextView>(R.id.tvNewDate).text = it.getString("NEW_DATE")
            view.findViewById<TextView>(R.id.tvNewTime).text = it.getString("NEW_TIME")
            view.findViewById<TextView>(R.id.tvDialogAmount).text = it.getString("AMOUNT")
        }

        // 2. Setup Click Listeners
        view.findViewById<ImageView>(R.id.btnClose).setOnClickListener {
            dismiss()
        }

        view.findViewById<View>(R.id.btnViewUpdated).setOnClickListener {
            dismiss()
            parentFragmentManager.popBackStack() // Pops RescheduleFragment, goes back to Details
        }

        view.findViewById<View>(R.id.btnBackToBookings).setOnClickListener {
            dismiss()
            // Clear the backstack to go all the way back to the main tabs
            parentFragmentManager.popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE)
        }
    }
}