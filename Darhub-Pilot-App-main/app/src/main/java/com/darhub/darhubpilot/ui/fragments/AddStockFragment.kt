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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class AddStockFragment : Fragment(R.layout.activity_add_stock) {

    private var currentStockQuantity: Int = 0
    private var quantityToAdd: Int = 25
    private lateinit var etQtyInput: EditText
    private lateinit var tvNewStockPreview: TextView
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
            val file = File(requireContext().cacheDir, "camera_image_${System.currentTimeMillis()}.jpg")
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
        fun newInstance(itemId: String): AddStockFragment {
            val fragment = AddStockFragment()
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
        setupImageUploader(view)
        setupBottomActions(view)
    }

    private fun setupHeader(view: View) {
        view.findViewById<ImageView>(R.id.btnBackAddStock).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
    }

    @SuppressLint("SetTextI18n")
    private fun loadDataAndSetupUI(view: View) {
        val id = itemId ?: "INV-002"
        val item = MissionRepository.getInventoryItemById(id)
        val refData = MissionRepository.getAddStockReferenceData()

        if (item != null) {
            currentStockQuantity = item.quantity
            view.findViewById<TextView>(R.id.tvAddStockName).text = item.name
            view.findViewById<TextView>(R.id.tvAddStockSku).text = "SKU: ${item.sku}"
            view.findViewById<TextView>(R.id.tvAddStockLocation).text = "Storage Location: ${item.location}"
            view.findViewById<TextView>(R.id.tvCurrentStockBadge).text = getString(R.string.label_units_format, currentStockQuantity.toString())

            val dateFormatter = SimpleDateFormat("MMM dd, yyyy\nhh:mm a", Locale.ENGLISH)
            view.findViewById<TextView>(R.id.tvLastUpdated).text = dateFormatter.format(Date())

            setupStepper(view)

            view.findViewById<AutoCompleteTextView>(R.id.spinSource).apply {
                setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, refData.sources))
                setText(refData.sources[0], false)
            }

            view.findViewById<AutoCompleteTextView>(R.id.spinVendor).apply {
                setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, refData.vendors))
                setText(refData.vendors[0], false)
            }

            view.findViewById<AutoCompleteTextView>(R.id.spinLocation).apply {
                setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, refData.storageLocations))
                setText(item.location, false)
            }

            val shortDateFormatter = SimpleDateFormat("MMM dd, yyyy", Locale.ENGLISH)
            view.findViewById<EditText>(R.id.etReceivedDate).setText(shortDateFormatter.format(Date()))
        } else {
            Toast.makeText(requireContext(), "Item Data Error", Toast.LENGTH_SHORT).show()
            parentFragmentManager.popBackStack()
        }
    }

    private fun setupStepper(view: View) {
        etQtyInput = view.findViewById(R.id.etQtyInput)
        tvNewStockPreview = view.findViewById(R.id.tvNewStockPreview)
        val btnMinus = view.findViewById<TextView>(R.id.btnQtyMinus)
        val btnPlus = view.findViewById<TextView>(R.id.btnQtyPlus)

        etQtyInput.setText(quantityToAdd.toString())
        updatePreview()

        btnMinus.setOnClickListener {
            if (quantityToAdd > 0) {
                quantityToAdd--
                etQtyInput.setText(quantityToAdd.toString())
            }
        }

        btnPlus.setOnClickListener {
            quantityToAdd++
            etQtyInput.setText(quantityToAdd.toString())
        }

        etQtyInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val input = s.toString()
                quantityToAdd = if (input.isNotEmpty()) input.toInt() else 0
                updatePreview()
            }
        })
    }

    private fun updatePreview() {
        val newTotal = currentStockQuantity + quantityToAdd
        tvNewStockPreview.text = getString(R.string.label_units_format, newTotal.toString())
    }

    private fun setupDatePicker(view: View) {
        val etReceivedDate = view.findViewById<EditText>(R.id.etReceivedDate)
        val calendar = Calendar.getInstance()

        etReceivedDate.setOnClickListener {
            DatePickerDialog(requireContext(), { _, year, monthOfYear, dayOfMonth ->
                calendar.set(year, monthOfYear, dayOfMonth)
                val format = SimpleDateFormat("MMM dd, yyyy", Locale.ENGLISH)
                etReceivedDate.setText(format.format(calendar.time))
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
        }
    }

    private fun setupImageUploader(view: View) {
        view.findViewById<View>(R.id.btnAddPhotos)?.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Add Document / Photo")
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
        val btnAdd = view.findViewById<View>(R.id.btnAddPhotos)
        val ivPreview = view.findViewById<ImageView>(R.id.ivSinglePreview)

        if (selectedImageUri != null) {
            ivPreview.setImageURI(selectedImageUri)
            layoutPreview.visibility = View.VISIBLE
            btnAdd.visibility = View.GONE
        } else {
            ivPreview.setImageURI(null)
            layoutPreview.visibility = View.GONE
            btnAdd.visibility = View.VISIBLE
        }
    }

    private fun setupBottomActions(view: View) {
        view.findViewById<MaterialButton>(R.id.btnCancelAddStock).setOnClickListener { parentFragmentManager.popBackStack() }
        view.findViewById<MaterialButton>(R.id.btnSubmitAddStock).setOnClickListener {
            if (quantityToAdd > 0) {
                val refNo = view.findViewById<EditText>(R.id.etReference).text.toString()
                val vendor = view.findViewById<AutoCompleteTextView>(R.id.spinVendor).text.toString()
                val date = view.findViewById<EditText>(R.id.etReceivedDate).text.toString()
                val location = view.findViewById<AutoCompleteTextView>(R.id.spinLocation).text.toString()

                (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                    StockSuccessFragment.newInstance(
                        itemId ?: "INV-002",
                        quantityToAdd,
                        currentStockQuantity,
                        currentStockQuantity + quantityToAdd,
                        refNo.ifEmpty { "PO-Generated" },
                        vendor,
                        date,
                        location
                    )
                )
            } else {
                Toast.makeText(requireContext(), "Please enter a valid quantity.", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
