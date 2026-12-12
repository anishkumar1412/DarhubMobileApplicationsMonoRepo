package com.darhub.darhubpilot.ui.fragments

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.repository.MissionRepository
import com.google.android.material.button.MaterialButton
import java.text.NumberFormat
import java.util.Locale

class AccessoryDetailsFragment : Fragment(R.layout.activity_accessory_details) {

    private lateinit var currentItemId: String

    companion object {
        private const val ARG_ITEM_ID = "EXTRA_ITEM_ID"
        fun newInstance(itemId: String): AccessoryDetailsFragment {
            val fragment = AccessoryDetailsFragment()
            val args = Bundle()
            args.putString(ARG_ITEM_ID, itemId)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        currentItemId = arguments?.getString(ARG_ITEM_ID) ?: "INV-002"

        setupHeader(view)
        loadAccessoryData(view)
        setupActionButtons(view)
    }

    private fun setupHeader(view: View) {
        view.findViewById<ImageView>(R.id.btnBackDetails).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
    }

    @SuppressLint("SetTextI18n")
    private fun loadAccessoryData(view: View) {
        val item = MissionRepository.getAccessoryDetails(currentItemId)

        if (item != null) {
            val currencyFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))

            view.findViewById<TextView>(R.id.tvDetailName).text = item.name
            view.findViewById<TextView>(R.id.tvDetailSku).text = item.sku
            view.findViewById<TextView>(R.id.tvDetailCategory).text = item.category
            view.findViewById<TextView>(R.id.tvDetailBrand).text = item.brand
            view.findViewById<TextView>(R.id.tvDetailStockQty).text = item.stockQuantity.toString()
            view.findViewById<TextView>(R.id.tvDetailReorder).text = item.reorderLevel.toString()

            val tvStatus = view.findViewById<TextView>(R.id.tvDetailStatus)
            tvStatus.text = item.status
            if (item.status == "Out of Stock") {
                tvStatus.setTextColor(Color.parseColor("#D32F2F"))
                tvStatus.setBackgroundColor(Color.parseColor("#FFEBEE"))
            }

            view.findViewById<TextView>(R.id.tvPurchasePrice).text = currencyFormat.format(item.purchasePrice)
            view.findViewById<TextView>(R.id.tvSalesPrice).text = currencyFormat.format(item.salesPrice)
            view.findViewById<TextView>(R.id.tvMrp).text = currencyFormat.format(item.mrp)
            view.findViewById<TextView>(R.id.tvTaxRate).text = item.taxRate
            view.findViewById<TextView>(R.id.tvHsnCode).text = item.hsnCode

            view.findViewById<TextView>(R.id.tvUnit).text = item.unit
            view.findViewById<TextView>(R.id.tvOpeningStock).text = "${item.openingStock} ${item.unit}"
            view.findViewById<TextView>(R.id.tvCreatedOn).text = item.createdOn
            view.findViewById<TextView>(R.id.tvLastUpdated).text = item.lastUpdated

            val tvInfoStatus = view.findViewById<TextView>(R.id.tvInfoStatus)
            tvInfoStatus.text = item.status
            if (item.status == "Out of Stock") {
                tvInfoStatus.setTextColor(Color.parseColor("#D32F2F"))
                tvInfoStatus.setBackgroundColor(Color.parseColor("#FFEBEE"))
            }

            view.findViewById<TextView>(R.id.tvDescription).text = item.description
            view.findViewById<TextView>(R.id.tvWeight).text = item.weight
            view.findViewById<TextView>(R.id.tvDimensions).text = item.dimensions
            view.findViewById<TextView>(R.id.tvWarranty).text = item.warranty

            view.findViewById<TextView>(R.id.tvCurrentStockSummary).text = item.stockQuantity.toString()
            view.findViewById<TextView>(R.id.tvReservedStock).text = item.reservedStock.toString()
            view.findViewById<TextView>(R.id.tvAvailableStock).text = item.availableStock.toString()
            view.findViewById<TextView>(R.id.tvReorderSummary).text = item.reorderLevel.toString()

        } else {
            Toast.makeText(requireContext(), "Error loading item details.", Toast.LENGTH_SHORT).show()
            parentFragmentManager.popBackStack()
        }
    }

    private fun setupActionButtons(view: View) {
        view.findViewById<MaterialButton>(R.id.btnEditAccessory).setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                AddNewAccessoryFragment.newInstance(isEditMode = true, itemId = currentItemId)
            )
        }

        view.findViewById<MaterialButton>(R.id.btnDeleteAccessory).setOnClickListener {
            Toast.makeText(requireContext(), "Accessory Deleted", Toast.LENGTH_SHORT).show()
            parentFragmentManager.popBackStack()
        }
    }
}
