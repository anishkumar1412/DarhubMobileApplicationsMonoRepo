package com.darhub.darhubpilot.ui.fragments

import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.repository.MissionRepository
import com.google.android.material.button.MaterialButton
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ReorderStockFragment : Fragment(R.layout.activity_reorder_stock) {

    private var quantityToOrder: Int = 25
    private var unitPrice: Double = 0.0
    private lateinit var etQtyInput: EditText
    private lateinit var tvTotalReorderCost: TextView
    private var selectedImageUri: Uri? = null
    private var itemId: String? = null

    private val pickSingleImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            selectedImageUri = uri
            updateImageUI(view ?: return@registerForActivityResult)
        }
    }

    private val takePicture = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) {
            val file = File(requireContext().cacheDir, "camera_reorder_image_${System.currentTimeMillis()}.jpg")
            file.outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out)
                out.flush()
            }
            selectedImageUri = Uri.fromFile(file)
            updateImageUI(view ?: return@registerForActivityResult)
        }
    }

    companion object {
        private const val ARG_ITEM_ID = "EXTRA_ITEM_ID"
        fun newInstance(itemId: String): ReorderStockFragment {
            val fragment = ReorderStockFragment()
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
        loadDataAndSetupUI(view)
        setupDatePicker(view)
        setupNotesCounter(view)
        setupImageUploader(view)
        setupBottomActions(view)
    }

    private fun setupHeader(view: View) {
        view.findViewById<ImageView>(R.id.btnBackReorder).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
    }

    @SuppressLint("SetTextI18n")
    private fun loadDataAndSetupUI(view: View) {
        val id = itemId ?: "INV-002"
        val item = MissionRepository.getInventoryItemById(id)
        val refData = MissionRepository.getAddStockReferenceData()

        if (item != null) {
            unitPrice = item.unitPrice
            view.findViewById<TextView>(R.id.tvReorderItemName).text = item.name
            view.findViewById<TextView>(R.id.tvReorderItemSku).text = "SKU: ${item.sku}"
            view.findViewById<TextView>(R.id.tvReorderItemLocation).text = "Storage Location: ${item.location}"
            view.findViewById<TextView>(R.id.tvReorderCurrentStock).text = getString(R.string.label_units_format, item.quantity.toString())

            val tvBadge = view.findViewById<TextView>(R.id.tvLowStockBadge)
            if (item.quantity <= item.lowStockThreshold) {
                tvBadge.text = getString(R.string.badge_low_stock)
                tvBadge.setTextColor(Color.parseColor("#D32F2F"))
                tvBadge.setBackgroundColor(Color.parseColor("#FFEBEE"))
            } else {
                tvBadge.text = getString(R.string.badge_in_stock)
                tvBadge.setTextColor(Color.parseColor("#2E7D32"))
                tvBadge.setBackgroundColor(Color.parseColor("#E8F5E9"))
            }

            val format = NumberFormat.getCurrencyInstance(Locale.US)
            view.findViewById<TextView>(R.id.tvEstUnitCost).text = format.format(unitPrice)

            setupStepper(view)

            view.findViewById<AutoCompleteTextView>(R.id.spinReorderVendor).apply {
                setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, refData.vendors))
                setText(refData.vendors[0], false)
            }

            view.findViewById<AutoCompleteTextView>(R.id.spinReorderLocation).apply {
                setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, refData.storageLocations))
                setText(refData.storageLocations[0], false)
            }
        } else {
            Toast.makeText(requireContext(), "Item Data Error", Toast.LENGTH_SHORT).show()
            parentFragmentManager.popBackStack()
        }
    }

    private fun setupStepper(view: View) {
        etQtyInput = view.findViewById(R.id.etReorderQtyInput)
        tvTotalReorderCost = view.findViewById(R.id.tvTotalReorderCost)
        val btnMinus = view.findViewById<TextView>(R.id.btnReorderMinus)
        val btnPlus = view.findViewById<TextView>(R.id.btnReorderPlus)

        etQtyInput.setText(quantityToOrder.toString())
        calculateTotalCost()

        btnMinus.setOnClickListener {
            if (quantityToOrder > 1) {
                quantityToOrder--
                etQtyInput.setText(quantityToOrder.toString())
            }
        }

        btnPlus.setOnClickListener {
            quantityToOrder++
            etQtyInput.setText(quantityToOrder.toString())
        }

        etQtyInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val input = s.toString()
                quantityToOrder = if (input.isNotEmpty()) input.toInt() else 0
                calculateTotalCost()
            }
        })
    }

    private fun calculateTotalCost() {
        val total = quantityToOrder * unitPrice
        val format = NumberFormat.getCurrencyInstance(Locale.US)
        tvTotalReorderCost.text = format.format(total)
    }

    private fun setupDatePicker(view: View) {
        val etDeliveryDate = view.findViewById<EditText>(R.id.etExpectedDelivery)
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, 14)
        val format = SimpleDateFormat("MMM dd, yyyy", Locale.ENGLISH)
        etDeliveryDate.setText(format.format(calendar.time))

        etDeliveryDate.setOnClickListener {
            DatePickerDialog(requireContext(), { _, year, monthOfYear, dayOfMonth ->
                calendar.set(year, monthOfYear, dayOfMonth)
                etDeliveryDate.setText(format.format(calendar.time))
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
        }
    }

    @SuppressLint("SetTextI18n")
    private fun setupNotesCounter(view: View) {
        val etNotes = view.findViewById<EditText>(R.id.etReorderNotes)
        val tvCharCount = view.findViewById<TextView>(R.id.tvReorderCharCount)
        etNotes.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                tvCharCount.text = "${s?.length ?: 0}/250"
            }
        })
    }

    private fun setupImageUploader(view: View) {
        view.findViewById<View>(R.id.btnUploadReorderFiles)?.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Add Invoice / Quote")
                .setItems(arrayOf("Take Photo", "Choose from Gallery")) { _, which ->
                    when (which) {
                        0 -> takePicture.launch(null)
                        1 -> pickSingleImage.launch("image/*")
                    }
                }
                .show()
        }

        view.findViewById<View>(R.id.btnRemoveSinglePreview)?.setOnClickListener {
            selectedImageUri = null
            updateImageUI(view)
        }
    }

    private fun updateImageUI(view: View) {
        val layoutPreview = view.findViewById<View>(R.id.layoutSinglePreview)
        val btnAdd = view.findViewById<View>(R.id.btnUploadReorderFiles)
        val ivPreview = view.findViewById<ImageView>(R.id.ivSinglePreview)

        if (selectedImageUri != null) {
            ivPreview?.setImageURI(selectedImageUri)
            layoutPreview?.visibility = View.VISIBLE
            btnAdd?.visibility = View.GONE
        } else {
            ivPreview?.setImageURI(null)
            layoutPreview?.visibility = View.GONE
            btnAdd?.visibility = View.VISIBLE
        }
    }

    private fun setupBottomActions(view: View) {
        view.findViewById<MaterialButton>(R.id.btnCancelReorder).setOnClickListener { parentFragmentManager.popBackStack() }
        view.findViewById<MaterialButton>(R.id.btnSubmitReorder).setOnClickListener {
            if (quantityToOrder > 0) {
                val vendor = view.findViewById<AutoCompleteTextView>(R.id.spinReorderVendor).text.toString()
                val location = view.findViewById<AutoCompleteTextView>(R.id.spinReorderLocation).text.toString()
                val expDate = view.findViewById<EditText>(R.id.etExpectedDelivery).text.toString()
                val notes = view.findViewById<EditText>(R.id.etReorderNotes).text.toString()
                val totalCost = quantityToOrder * unitPrice

                (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                    OrderPlacedSuccessFragment.newInstance(
                        itemId ?: "INV-002",
                        quantityToOrder,
                        unitPrice,
                        totalCost,
                        vendor,
                        location,
                        expDate,
                        notes
                    )
                )
            } else {
                Toast.makeText(requireContext(), "Please specify a valid order quantity.", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
