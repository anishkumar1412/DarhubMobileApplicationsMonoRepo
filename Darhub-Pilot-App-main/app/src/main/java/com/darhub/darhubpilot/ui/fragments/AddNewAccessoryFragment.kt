package com.darhub.darhubpilot.ui.fragments

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.Window
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.repository.MissionRepository
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AddNewAccessoryFragment : Fragment(R.layout.activity_add_new_accessory) {

    private var isInStockSelected = true
    private lateinit var ivImagePreview: ImageView
    private lateinit var layoutUploadPlaceholder: LinearLayout
    private var isEditMode = false
    private var editItemId: String? = null

    private val imagePickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            ivImagePreview.setImageURI(uri)
            ivImagePreview.visibility = View.VISIBLE
            layoutUploadPlaceholder.visibility = View.GONE
        }
    }

    companion object {
        private const val ARG_IS_EDIT_MODE = "EXTRA_IS_EDIT_MODE"
        private const val ARG_ITEM_ID = "EXTRA_ITEM_ID"

        fun newInstance(isEditMode: Boolean = false, itemId: String? = null): AddNewAccessoryFragment {
            val fragment = AddNewAccessoryFragment()
            val args = Bundle()
            args.putBoolean(ARG_IS_EDIT_MODE, isEditMode)
            args.putString(ARG_ITEM_ID, itemId)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        isEditMode = arguments?.getBoolean(ARG_IS_EDIT_MODE, false) ?: false
        editItemId = arguments?.getString(ARG_ITEM_ID)

        setupHeader(view)
        setupImageUpload(view)
        setupDropdowns(view)
        setupCharacterCounter(view)
        setupStatusToggle(view)
        setupActionButtons(view)

        if (isEditMode) {
            editItemId?.let { populateFormForEdit(view, it) }
        }
    }

    private fun setupHeader(view: View) {
        view.findViewById<ImageView>(R.id.btnBackAddAccessory).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
    }

    private fun populateFormForEdit(view: View, itemId: String) {
        val item = MissionRepository.getAccessoryDetails(itemId) ?: return

        view.findViewById<EditText>(R.id.etItemName).setText(item.name)
        view.findViewById<EditText>(R.id.etSku).setText(item.sku)
        view.findViewById<EditText>(R.id.etBrand).setText(item.brand)
        view.findViewById<EditText>(R.id.etHsn).setText(item.hsnCode)
        view.findViewById<EditText>(R.id.etPurchasePrice).setText(item.purchasePrice.toString())
        view.findViewById<EditText>(R.id.etSalesPrice).setText(item.salesPrice.toString())
        view.findViewById<EditText>(R.id.etMrp).setText(item.mrp.toString())
        view.findViewById<EditText>(R.id.etOpeningStock).setText(item.openingStock.toString())
        view.findViewById<EditText>(R.id.etReorderLevel).setText(item.reorderLevel.toString())
        view.findViewById<EditText>(R.id.etDescription).setText(item.description)

        view.findViewById<AutoCompleteTextView>(R.id.spinCategory).setText(item.category, false)
        view.findViewById<AutoCompleteTextView>(R.id.spinUnit).setText(item.unit, false)
        view.findViewById<AutoCompleteTextView>(R.id.spinTaxRate).setText(item.taxRate, false)

        isInStockSelected = item.status != "Out of Stock"
        updateToggleUI(view)
    }

    private fun setupImageUpload(view: View) {
        ivImagePreview = view.findViewById(R.id.ivImagePreview)
        layoutUploadPlaceholder = view.findViewById(R.id.layoutUploadPlaceholder)
        view.findViewById<FrameLayout>(R.id.btnUploadImageContainer).setOnClickListener {
            imagePickerLauncher.launch("image/*")
        }
    }

    private fun setupDropdowns(view: View) {
        val referenceData = MissionRepository.getAccessoryReferenceData()
        view.findViewById<AutoCompleteTextView>(R.id.spinCategory).setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, referenceData.categories))
        view.findViewById<AutoCompleteTextView>(R.id.spinUnit).setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, referenceData.units))
        view.findViewById<AutoCompleteTextView>(R.id.spinTaxRate).setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, referenceData.taxRates))
    }

    private fun setupCharacterCounter(view: View) {
        val etDescription = view.findViewById<EditText>(R.id.etDescription)
        val tvCharCount = view.findViewById<TextView>(R.id.tvCharCount)
        etDescription.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val length = s?.length ?: 0
                tvCharCount.text = "$length/200"
                tvCharCount.setTextColor(if (length > 200) Color.RED else Color.parseColor("#9AADBE"))
            }
        })
    }

    private fun updateToggleUI(view: View) {
        val ivIconInStock = view.findViewById<ImageView>(R.id.ivIconInStock)
        val tvLabelInStock = view.findViewById<TextView>(R.id.tvLabelInStock)
        val ivIconOutStock = view.findViewById<ImageView>(R.id.ivIconOutStock)
        val tvLabelOutStock = view.findViewById<TextView>(R.id.tvLabelOutStock)

        if (isInStockSelected) {
            ivIconInStock.setImageResource(android.R.drawable.presence_online)
            ivIconInStock.setColorFilter(Color.parseColor("#4CAF50"))
            tvLabelInStock.setTextColor(Color.parseColor("#4CAF50"))
            ivIconOutStock.setImageResource(android.R.drawable.presence_invisible)
            ivIconOutStock.setColorFilter(Color.parseColor("#9AADBE"))
            tvLabelOutStock.setTextColor(Color.parseColor("#9AADBE"))
        } else {
            ivIconOutStock.setImageResource(android.R.drawable.presence_busy)
            ivIconOutStock.setColorFilter(Color.parseColor("#D32F2F"))
            tvLabelOutStock.setTextColor(Color.parseColor("#D32F2F"))
            ivIconInStock.setImageResource(android.R.drawable.presence_invisible)
            ivIconInStock.setColorFilter(Color.parseColor("#9AADBE"))
            tvLabelInStock.setTextColor(Color.parseColor("#9AADBE"))
        }
    }

    private fun setupStatusToggle(view: View) {
        val btnInStock = view.findViewById<LinearLayout>(R.id.btnStatusInStock)
        val btnOutStock = view.findViewById<LinearLayout>(R.id.btnStatusOutStock)

        btnInStock.setOnClickListener {
            if (!isInStockSelected) {
                isInStockSelected = true
                updateToggleUI(view)
            }
        }
        btnOutStock.setOnClickListener {
            if (isInStockSelected) {
                isInStockSelected = false
                updateToggleUI(view)
            }
        }
    }

    private fun setupActionButtons(view: View) {
        view.findViewById<MaterialButton>(R.id.btnCancelAccessory).setOnClickListener { parentFragmentManager.popBackStack() }

        view.findViewById<MaterialButton>(R.id.btnSaveAccessory).setOnClickListener {
            val itemName = view.findViewById<EditText>(R.id.etItemName).text.toString()
            val sku = view.findViewById<EditText>(R.id.etSku).text.toString()

            if (itemName.isBlank() || sku.isBlank()) {
                Toast.makeText(requireContext(), "Please fill in all mandatory (*) fields.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val category = view.findViewById<AutoCompleteTextView>(R.id.spinCategory).text.toString().ifEmpty { "Uncategorized" }
            val brand = view.findViewById<EditText>(R.id.etBrand).text.toString().ifEmpty { "N/A" }
            val unit = view.findViewById<AutoCompleteTextView>(R.id.spinUnit).text.toString().ifEmpty { "Unit" }
            val hsnCode = view.findViewById<EditText>(R.id.etHsn).text.toString().ifEmpty { "N/A" }
            val description = view.findViewById<EditText>(R.id.etDescription).text.toString().ifEmpty { "No description provided." }

            val purchasePrice = view.findViewById<EditText>(R.id.etPurchasePrice).text.toString().toDoubleOrNull() ?: 0.0
            val salesPrice = view.findViewById<EditText>(R.id.etSalesPrice).text.toString().toDoubleOrNull() ?: 0.0
            val mrp = view.findViewById<EditText>(R.id.etMrp).text.toString().toDoubleOrNull() ?: 0.0
            val taxRate = view.findViewById<AutoCompleteTextView>(R.id.spinTaxRate).text.toString().ifEmpty { "0%" }
            val openingStock = view.findViewById<EditText>(R.id.etOpeningStock).text.toString().toIntOrNull() ?: 0
            val reorderLevel = view.findViewById<EditText>(R.id.etReorderLevel).text.toString().toIntOrNull() ?: 0

            val statusStr = if (isInStockSelected) "In Stock" else "Out of Stock"
            val currentTime = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date())

            val newAccessory = MissionRepository.AccessoryDetails(
                id = if (isEditMode) editItemId!! else "",
                name = itemName,
                sku = sku,
                category = category,
                brand = brand,
                stockQuantity = openingStock,
                reorderLevel = reorderLevel,
                purchasePrice = purchasePrice,
                salesPrice = salesPrice,
                mrp = mrp,
                taxRate = taxRate,
                hsnCode = hsnCode,
                unit = unit,
                openingStock = openingStock,
                status = statusStr,
                createdOn = currentTime,
                lastUpdated = currentTime,
                description = description,
                weight = "N/A",
                dimensions = "N/A",
                warranty = "N/A",
                reservedStock = 0,
                availableStock = openingStock
            )

            val generatedId = if (isEditMode) editItemId!! else MissionRepository.saveNewAccessory(newAccessory)
            showSuccessDialog(view, itemName, generatedId)
        }
    }

    private fun showSuccessDialog(view: View, itemName: String, generatedId: String) {
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_accessory_saved)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        dialog.setCancelable(false)

        val dialogText = if (isEditMode) "Successfully updated!" else getString(R.string.dialog_desc_accessory_saved, itemName)
        dialog.findViewById<TextView>(R.id.tvDialogSubtitle).text = dialogText

        dialog.findViewById<ImageView>(R.id.btnCloseDialog).setOnClickListener {
            dialog.dismiss()
            parentFragmentManager.popBackStack()
        }

        dialog.findViewById<MaterialButton>(R.id.btnViewAccessory).setOnClickListener {
            dialog.dismiss()
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                AccessoryDetailsFragment.newInstance(generatedId)
            )
        }

        val btnAddAnother = dialog.findViewById<MaterialButton>(R.id.btnAddAnother)
        if (isEditMode) {
            btnAddAnother.visibility = View.GONE
        } else {
            btnAddAnother.setOnClickListener {
                dialog.dismiss()
                clearForm(view)
            }
        }

        dialog.show()
    }

    private fun clearForm(view: View) {
        view.findViewById<EditText>(R.id.etItemName).text.clear()
        view.findViewById<EditText>(R.id.etSku).text.clear()
        view.findViewById<EditText>(R.id.etBrand).text.clear()
        view.findViewById<EditText>(R.id.etHsn).text.clear()
        view.findViewById<EditText>(R.id.etPurchasePrice).text.clear()
        view.findViewById<EditText>(R.id.etSalesPrice).text.clear()
        view.findViewById<EditText>(R.id.etMrp).text.clear()
        view.findViewById<EditText>(R.id.etOpeningStock).text.clear()
        view.findViewById<EditText>(R.id.etReorderLevel).text.clear()
        view.findViewById<EditText>(R.id.etDescription).text.clear()

        view.findViewById<AutoCompleteTextView>(R.id.spinCategory).text.clear()
        view.findViewById<AutoCompleteTextView>(R.id.spinUnit).text.clear()
        view.findViewById<AutoCompleteTextView>(R.id.spinTaxRate).text.clear()

        ivImagePreview.visibility = View.GONE
        ivImagePreview.setImageDrawable(null)
        layoutUploadPlaceholder.visibility = View.VISIBLE

        isInStockSelected = true
        updateToggleUI(view)
        view.findViewById<EditText>(R.id.etItemName).requestFocus()
    }
}
