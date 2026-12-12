package com.darhub.darhubpilot.ui.fragments

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.repository.MissionRepository
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StockSuccessFragment : Fragment(R.layout.activity_stock_success) {

    private lateinit var itemId: String

    companion object {
        private const val ARG_ITEM_ID = "EXTRA_ITEM_ID"
        private const val ARG_QTY_ADDED = "EXTRA_QTY_ADDED"
        private const val ARG_PREV_STOCK = "EXTRA_PREV_STOCK"
        private const val ARG_NEW_STOCK = "EXTRA_NEW_STOCK"
        private const val ARG_REF_NO = "EXTRA_REF_NO"
        private const val ARG_VENDOR = "EXTRA_VENDOR"
        private const val ARG_DATE = "EXTRA_DATE"
        private const val ARG_LOCATION = "EXTRA_LOCATION"

        fun newInstance(
            itemId: String,
            qtyAdded: Int,
            prevStock: Int,
            newStock: Int,
            refNo: String,
            vendor: String,
            date: String,
            location: String
        ): StockSuccessFragment {
            val fragment = StockSuccessFragment()
            val args = Bundle()
            args.putString(ARG_ITEM_ID, itemId)
            args.putInt(ARG_QTY_ADDED, qtyAdded)
            args.putInt(ARG_PREV_STOCK, prevStock)
            args.putInt(ARG_NEW_STOCK, newStock)
            args.putString(ARG_REF_NO, refNo)
            args.putString(ARG_VENDOR, vendor)
            args.putString(ARG_DATE, date)
            args.putString(ARG_LOCATION, location)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        itemId = arguments?.getString(ARG_ITEM_ID) ?: "INV-002"

        setupHeader(view)
        loadDataAndSetupUI(view)
        setupRoutingActions(view)
    }

    private fun setupHeader(view: View) {
        view.findViewById<ImageView>(R.id.btnBackSuccess).setOnClickListener {
            navigateBackToItemDetails()
        }
    }

    @SuppressLint("SetTextI18n")
    private fun loadDataAndSetupUI(view: View) {
        val qtyAdded = arguments?.getInt(ARG_QTY_ADDED, 0) ?: 0
        val prevStock = arguments?.getInt(ARG_PREV_STOCK, 0) ?: 0
        val newStock = arguments?.getInt(ARG_NEW_STOCK, 0) ?: 0
        val refNo = arguments?.getString(ARG_REF_NO) ?: "N/A"
        val vendor = arguments?.getString(ARG_VENDOR) ?: "N/A"
        val receivedDate = arguments?.getString(ARG_DATE) ?: "N/A"
        val location = arguments?.getString(ARG_LOCATION) ?: "N/A"

        val item = MissionRepository.getInventoryItemById(itemId)
        if (item != null) {
            view.findViewById<TextView>(R.id.tvSuccessItemName).text = item.name
            view.findViewById<TextView>(R.id.tvSuccessItemSku).text = "SKU: ${item.sku}"
            view.findViewById<TextView>(R.id.tvSuccessItemLocation).text = "Storage Location: $location"
            view.findViewById<TextView>(R.id.tvSuccessCurrentStock).text = getString(R.string.label_units_format, newStock.toString())

            val dateFormatter = SimpleDateFormat("MMM dd, yyyy\nhh:mm a", Locale.ENGLISH)
            view.findViewById<TextView>(R.id.tvSuccessLastUpdated).text = dateFormatter.format(Date())

            view.findViewById<TextView>(R.id.tvSumQtyAdded).text = getString(R.string.label_units_format, qtyAdded.toString())
            view.findViewById<TextView>(R.id.tvSumPrevStock).text = getString(R.string.label_units_format, prevStock.toString())
            view.findViewById<TextView>(R.id.tvSumNewStock).text = getString(R.string.label_units_format, newStock.toString())

            view.findViewById<TextView>(R.id.tvSumRef).text = refNo
            view.findViewById<TextView>(R.id.tvSumVendor).text = vendor
            view.findViewById<TextView>(R.id.tvSumDate).text = receivedDate
            view.findViewById<TextView>(R.id.tvSumLocation).text = location
        }
    }

    private fun setupRoutingActions(view: View) {
        val viewDetailsAction = { navigateBackToItemDetails() }
        view.findViewById<LinearLayout>(R.id.actionViewStock).setOnClickListener { viewDetailsAction() }
        view.findViewById<MaterialButton>(R.id.btnViewDetailsBottom).setOnClickListener { viewDetailsAction() }

        view.findViewById<LinearLayout>(R.id.actionAddAnother).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        val goInventoryAction = {
            // Pop everything until InventoryDashboardFragment
            parentFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
             // Then re-load InventoryDashboardFragment (or just pop until it if we know where it is)
             // For simplicity, let's just go back to Home or the Dashboard tab
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottom_navigation)?.selectedItemId = R.id.nav_home
        }
        view.findViewById<LinearLayout>(R.id.actionGoInventory).setOnClickListener { goInventoryAction() }
        view.findViewById<MaterialButton>(R.id.btnBackToInventoryBottom).setOnClickListener { goInventoryAction() }
    }

    private fun navigateBackToItemDetails() {
        // Pop twice to get back to ItemDetails (AddStock -> Success)
        parentFragmentManager.popBackStack() // Pops Success
        parentFragmentManager.popBackStack() // Pops AddStock
    }
}
