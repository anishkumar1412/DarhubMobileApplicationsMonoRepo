package com.darhub.darhubpilot.ui.fragments

import android.annotation.SuppressLint
import android.graphics.Bitmap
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

class RemoveStockFragment : Fragment(R.layout.activity_remove_stock) {

    private var currentStockQuantity: Int = 0
    private var quantityToRemove: Int = 1
    private lateinit var etQtyInput: EditText
    private lateinit var tvRemoveCurrentStock: TextView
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
            val file = File(requireContext().cacheDir, "camera_damage_image_${System.currentTimeMillis()}.jpg")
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
        fun newInstance(itemId: String): RemoveStockFragment {
            val fragment = RemoveStockFragment()
            val args = Bundle()
            args.putString(ARG_ITEM_ID, itemId)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        itemId = arguments?.getString(ARG_ITEM_ID)

        initViews(view)
        setupHeader(view)
        loadDataAndSetupUI(view)
        setupNotesCounter(view)
        setupImageUploader(view)
        setupBottomActions(view)
    }

    private fun initViews(view: View) {
        etQtyInput = view.findViewById(R.id.etRemoveQtyInput)
        tvRemoveCurrentStock = view.findViewById(R.id.tvRemoveCurrentStock)
    }

    private fun setupHeader(view: View) {
        view.findViewById<ImageView>(R.id.btnBackRemoveStock).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
    }

    @SuppressLint("SetTextI18n")
    private fun loadDataAndSetupUI(view: View) {
        val id = itemId ?: "INV-002"
        val item = MissionRepository.getInventoryItemById(id)
        val refData = MissionRepository.getRemoveStockReferenceData()

        if (item != null) {
            currentStockQuantity = item.quantity
            view.findViewById<TextView>(R.id.tvRemoveStockName).text = item.name
            view.findViewById<TextView>(R.id.tvRemoveStockSku).text = "SKU: ${item.sku}"
            view.findViewById<TextView>(R.id.tvRemoveStockLocation).text = "Storage Location: ${item.location}"
            tvRemoveCurrentStock.text = getString(R.string.label_units_format, currentStockQuantity.toString())

            view.findViewById<AutoCompleteTextView>(R.id.spinAssociatedOrder).apply {
                setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, refData.associatedOrders))
                setText(refData.associatedOrders[0], false)
            }

            view.findViewById<AutoCompleteTextView>(R.id.spinReason).apply {
                setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, refData.removalReasons))
                setText(refData.removalReasons[0], false)
            }

            setupStepper(view)
        } else {
            Toast.makeText(requireContext(), "Item Data Error", Toast.LENGTH_SHORT).show()
            parentFragmentManager.popBackStack()
        }
    }

    @SuppressLint("SetTextI18n")
    private fun setupStepper(view: View) {
        val btnMinus = view.findViewById<TextView>(R.id.btnRemoveMinus)
        val btnPlus = view.findViewById<TextView>(R.id.btnRemovePlus)

        etQtyInput.setText("-$quantityToRemove")

        btnMinus.setOnClickListener {
            if (quantityToRemove > 1) {
                quantityToRemove--
                etQtyInput.setText("-$quantityToRemove")
            }
        }

        btnPlus.setOnClickListener {
            if (quantityToRemove < currentStockQuantity) {
                quantityToRemove++
                etQtyInput.setText("-$quantityToRemove")
            } else {
                Toast.makeText(requireContext(), "Cannot remove more than current stock", Toast.LENGTH_SHORT).show()
            }
        }

        etQtyInput.isFocusable = false
        etQtyInput.isClickable = false
    }

    @SuppressLint("SetTextI18n")
    private fun setupNotesCounter(view: View) {
        val etNotes = view.findViewById<EditText>(R.id.etRemoveNotes)
        val tvCharCount = view.findViewById<TextView>(R.id.tvRemoveCharCount)

        etNotes.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                tvCharCount.text = "${s?.length ?: 0}/250"
            }
        })
    }

    private fun setupImageUploader(view: View) {
        view.findViewById<View>(R.id.btnUploadDamagePhoto)?.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Add Damage Photo")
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
        val btnAdd = view.findViewById<View>(R.id.btnUploadDamagePhoto)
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
        view.findViewById<MaterialButton>(R.id.btnCancelRemoveStock).setOnClickListener { parentFragmentManager.popBackStack() }
        view.findViewById<MaterialButton>(R.id.btnSubmitRemoveStock).setOnClickListener {
            if (quantityToRemove > 0 && quantityToRemove <= currentStockQuantity) {
                Toast.makeText(requireContext(), "Successfully removed $quantityToRemove units.", Toast.LENGTH_LONG).show()
                parentFragmentManager.popBackStack()
            } else {
                Toast.makeText(requireContext(), "Invalid removal amount.", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
