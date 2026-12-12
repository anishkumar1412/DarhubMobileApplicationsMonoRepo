package com.darhub.darhubpilot.ui.fragments

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.repository.MissionRepository
import com.google.android.material.button.MaterialButton
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class OrderPlacedSuccessFragment : Fragment(R.layout.activity_order_placed_success) {

    companion object {
        private const val ARG_ITEM_ID = "EXTRA_ITEM_ID"
        private const val ARG_QTY_ORDERED = "EXTRA_QTY_ORDERED"
        private const val ARG_UNIT_COST = "EXTRA_UNIT_COST"
        private const val ARG_TOTAL_COST = "EXTRA_TOTAL_COST"
        private const val ARG_VENDOR = "EXTRA_VENDOR"
        private const val ARG_LOCATION = "EXTRA_LOCATION"
        private const val ARG_EXP_DATE = "EXTRA_EXP_DATE"
        private const val ARG_NOTES = "EXTRA_NOTES"

        fun newInstance(
            itemId: String,
            qtyOrdered: Int,
            unitCost: Double,
            totalCost: Double,
            vendor: String,
            location: String,
            expDate: String,
            notes: String
        ): OrderPlacedSuccessFragment {
            val fragment = OrderPlacedSuccessFragment()
            val args = Bundle()
            args.putString(ARG_ITEM_ID, itemId)
            args.putInt(ARG_QTY_ORDERED, qtyOrdered)
            args.putDouble(ARG_UNIT_COST, unitCost)
            args.putDouble(ARG_TOTAL_COST, totalCost)
            args.putString(ARG_VENDOR, vendor)
            args.putString(ARG_LOCATION, location)
            args.putString(ARG_EXP_DATE, expDate)
            args.putString(ARG_NOTES, notes)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupHeader(view)
        loadDataAndSetupUI(view)
        setupRoutingActions(view)
    }

    private fun setupHeader(view: View) {
        view.findViewById<ImageView>(R.id.btnBackOrderSuccess).setOnClickListener {
            navigateBackToDashboard()
        }
    }

    @SuppressLint("SetTextI18n")
    private fun loadDataAndSetupUI(view: View) {
        val itemId = arguments?.getString(ARG_ITEM_ID) ?: "INV-002"
        val qtyOrdered = arguments?.getInt(ARG_QTY_ORDERED, 0) ?: 0
        val unitCost = arguments?.getDouble(ARG_UNIT_COST, 0.0) ?: 0.0
        val totalCost = arguments?.getDouble(ARG_TOTAL_COST, 0.0) ?: 0.0
        val vendor = arguments?.getString(ARG_VENDOR) ?: "N/A"
        val location = arguments?.getString(ARG_LOCATION) ?: "N/A"
        val expDate = arguments?.getString(ARG_EXP_DATE) ?: "N/A"
        val notes = arguments?.getString(ARG_NOTES) ?: "No additional notes."

        val item = MissionRepository.getInventoryItemById(itemId)
        if (item != null) {
            val currencyFormat = NumberFormat.getCurrencyInstance(Locale.US)

            val randomSuffix = String.format("%05d", Random.nextInt(10000, 99999))
            view.findViewById<TextView>(R.id.tvSuccessOrderNumber).text = "PO-2026-$randomSuffix"

            val dateFormatter = SimpleDateFormat("MMM dd, yyyy | hh:mm a", Locale.ENGLISH)
            view.findViewById<TextView>(R.id.tvSuccessOrderDate).text = dateFormatter.format(Date())
            view.findViewById<TextView>(R.id.tvSuccessExpectedDelivery).text = expDate

            view.findViewById<TextView>(R.id.tvSuccessOrderedName).text = item.name
            view.findViewById<TextView>(R.id.tvSuccessOrderedSku).text = "SKU: ${item.sku}"
            view.findViewById<TextView>(R.id.tvSuccessOrderedLocation).text = "Storage Location: ${item.location}"
            view.findViewById<TextView>(R.id.tvSuccessQtyOrdered).text = getString(R.string.label_units_format, qtyOrdered.toString())
            view.findViewById<TextView>(R.id.tvSuccessUnitCost).text = currencyFormat.format(unitCost)

            val formattedUnitCost = currencyFormat.format(unitCost)
            view.findViewById<TextView>(R.id.tvSuccessSubtotalLabel).text = getString(R.string.format_subtotal_calc, qtyOrdered, formattedUnitCost)

            val formattedTotal = currencyFormat.format(totalCost)
            view.findViewById<TextView>(R.id.tvSuccessSubtotalVal).text = formattedTotal
            view.findViewById<TextView>(R.id.tvSuccessTotalAmount).text = formattedTotal

            view.findViewById<TextView>(R.id.tvSuccessDetailVendor).text = vendor
            view.findViewById<TextView>(R.id.tvSuccessDetailLocation).text = location
            view.findViewById<TextView>(R.id.tvSuccessDetailNotes).text = notes.ifEmpty { "None" }
        }
    }

    private fun setupRoutingActions(view: View) {
        view.findViewById<MaterialButton>(R.id.btnViewOrderBottom).setOnClickListener {
            navigateBackToDashboard()
        }

        view.findViewById<MaterialButton>(R.id.btnBackToDashboardBottom).setOnClickListener {
            navigateBackToDashboard()
        }
    }

    private fun navigateBackToDashboard() {
        // Pop all backstack to return to the base inventory dashboard or home
        parentFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
    }
}
