package com.darhub.darhubpilot.ui.fragments

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.repository.MissionRepository
import com.google.android.material.card.MaterialCardView

class ItemDetailsFragment : Fragment(R.layout.activity_item_details) {

    private var currentStockQuantity: Int = 0
    private lateinit var tvCurrentStockLevel: TextView
    private var itemId: String? = null

    companion object {
        private const val ARG_ITEM_ID = "EXTRA_ITEM_ID"

        fun newInstance(itemId: String): ItemDetailsFragment {
            val fragment = ItemDetailsFragment()
            val args = Bundle()
            args.putString(ARG_ITEM_ID, itemId)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        itemId = arguments?.getString(ARG_ITEM_ID)
        
        setupHeader(view)
        loadItemData(view)
    }

    private fun setupHeader(view: View) {
        view.findViewById<ImageView>(R.id.btnMenu).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
    }

    @SuppressLint("SetTextI18n")
    private fun loadItemData(view: View) {
        val id = itemId ?: "INV-002"
        val item = MissionRepository.getInventoryItemById(id)

        if (item != null) {
            bindItemProfile(view, item)
            setupStockStepper(view, item.quantity)
        } else {
            Toast.makeText(requireContext(), "Error: Item not found", Toast.LENGTH_SHORT).show()
            parentFragmentManager.popBackStack()
        }

        bindQuickOverview(view)
    }

    @SuppressLint("SetTextI18n")
    private fun bindItemProfile(view: View, item: MissionRepository.InventoryItem) {
        view.findViewById<TextView>(R.id.tvItemName).text = item.name
        view.findViewById<TextView>(R.id.tvItemSku).text = "SKU\t\t\t\t\t\t\t\t${item.sku}"
        view.findViewById<TextView>(R.id.tvItemLocation).text = "Storage Location\t\t\t\t\t\t\t\t${item.location}"
        view.findViewById<TextView>(R.id.tvInDroneCount).text = item.inDroneCount.toString()
        view.findViewById<TextView>(R.id.tvAlertThreshold).text = item.lowStockThreshold.toString()
    }

    private fun setupStockStepper(view: View, initialQuantity: Int) {
        currentStockQuantity = initialQuantity
        tvCurrentStockLevel = view.findViewById(R.id.tvCurrentStockLevel)
        tvCurrentStockLevel.text = currentStockQuantity.toString()

        val btnAdd = view.findViewById<MaterialCardView>(R.id.btnStepperMinus)
        val btnSubtract = view.findViewById<MaterialCardView>(R.id.btnStepperPlus)

        btnAdd.setOnClickListener {
            currentStockQuantity++
            tvCurrentStockLevel.text = currentStockQuantity.toString()
        }

        btnSubtract.setOnClickListener {
            if (currentStockQuantity > 0) {
                currentStockQuantity--
                tvCurrentStockLevel.text = currentStockQuantity.toString()
            }
        }

        view.findViewById<View>(R.id.btnAddStock).setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                AddStockFragment.newInstance(itemId ?: "INV-002")
            )
        }

        view.findViewById<View>(R.id.btnRemoveStock).setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                RemoveStockFragment.newInstance(itemId ?: "INV-002")
            )
        }

        view.findViewById<View>(R.id.actionReorderButton)?.setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                ReorderStockFragment.newInstance(itemId ?: "INV-002")
            )
        }
    }

    private fun bindQuickOverview(view: View) {
        val summary = MissionRepository.getInventorySummary()
        view.findViewById<TextView>(R.id.tvOverviewTotal).text = summary.totalItems.toString()
        view.findViewById<TextView>(R.id.tvOverviewInStock).text = summary.inStockCount.toString()
        view.findViewById<TextView>(R.id.tvOverviewInDrone).text = summary.totalInDroneCount.toString()
        view.findViewById<TextView>(R.id.tvOverviewLowStock).text = summary.lowStockCount.toString()
    }
}
