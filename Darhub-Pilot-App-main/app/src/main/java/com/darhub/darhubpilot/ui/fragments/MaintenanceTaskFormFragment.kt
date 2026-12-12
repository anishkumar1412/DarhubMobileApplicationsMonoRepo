package com.darhub.darhubpilot.ui.fragments

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.graphics.toColorInt
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.repository.MissionRepository
import com.darhub.darhubpilot.ui.adapter.AttachmentAdapter
import com.darhub.darhubpilot.ui.adapter.ChecklistAdapter
import com.google.android.material.card.MaterialCardView
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.android.material.textfield.TextInputEditText
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MaintenanceTaskFormFragment : Fragment(R.layout.activity_maintenance_task_form) {

    private lateinit var rvChecklist: RecyclerView
    private lateinit var adapter: ChecklistAdapter
    private lateinit var formData: MissionRepository.TaskFormData
    private lateinit var rvAttachments: RecyclerView
    private lateinit var attachmentAdapter: AttachmentAdapter
    private val selectedImages = mutableListOf<Uri>()

    private val pickMultipleImages =
        registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
            if (uris.isNotEmpty()) {
                selectedImages.addAll(uris)
                attachmentAdapter.notifyDataSetChanged()
            }
        }

    private val takePicture =
        registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
            if (bitmap != null) {
                val file = File(requireContext().cacheDir, "camera_image_${System.currentTimeMillis()}.jpg")
                file.outputStream().use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out)
                    out.flush()
                }
                selectedImages.add(Uri.fromFile(file))
                attachmentAdapter.notifyDataSetChanged()
            }
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupHeader(view)
        loadDataAndSetupUI(view)
        setupStatusCards(view)
        setupDatePickers(view)
        setupLiveNotesCounter(view)
        setupImageUploader(view)
    }

    private fun setupHeader(view: View) {
        view.findViewById<ImageView>(R.id.btnBackForm).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
        view.findViewById<View>(R.id.btnSaveDraft)?.setOnClickListener {
            Toast.makeText(requireContext(), "Draft Saved Successfully!", Toast.LENGTH_SHORT).show()
            parentFragmentManager.popBackStack()
        }
        view.findViewById<View>(R.id.btnSubmitReport)?.setOnClickListener {
            Toast.makeText(requireContext(), "Maintenance Report Submitted!", Toast.LENGTH_LONG).show()
            parentFragmentManager.popBackStack()
        }
    }

    @SuppressLint("SetTextI18n")
    private fun loadDataAndSetupUI(view: View) {
        formData = MissionRepository.getTaskFormData()

        view.findViewById<TextView>(R.id.tvFormDroneModel).text = formData.profile.modelName
        val tvStatusPill = view.findViewById<TextView>(R.id.tvFormDroneStatus)
        tvStatusPill.text = formData.profile.status.label
        tvStatusPill.setTextColor(formData.profile.status.colorHex.toColorInt())
        tvStatusPill.setBackgroundColor(formData.profile.status.bgHex.toColorInt())

        view.findViewById<TextView>(R.id.tvFormDroneId).text = formData.profile.droneId
        view.findViewById<TextView>(R.id.tvFormFlightTime).text = formData.profile.totalFlightTime
        view.findViewById<TextView>(R.id.tvFormTotalFlights).text = formData.profile.totalFlights.toString()

        val progressDonut = view.findViewById<CircularProgressIndicator>(R.id.progressHealthDonut)
        progressDonut.progress = formData.profile.healthScore
        view.findViewById<TextView>(R.id.tvHealthScoreValue).text = "${formData.profile.healthScore}%"

        view.findViewById<AutoCompleteTextView>(R.id.spinMaintType).apply {
            setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, formData.maintenanceTypes))
            setText(formData.maintenanceTypes[0], false)
        }

        view.findViewById<AutoCompleteTextView>(R.id.spinTaskName).apply {
            setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, formData.taskNames))
            setText(formData.taskNames[0], false)
        }

        view.findViewById<AutoCompleteTextView>(R.id.spinEngineer).apply {
            setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, formData.engineers))
            setText(formData.engineers[0], false)
        }

        view.findViewById<TextInputEditText>(R.id.etSchedDate).setText(formData.scheduledDate)
        view.findViewById<TextInputEditText>(R.id.etActualDate).setText(formData.actualDate)
        view.findViewById<TextInputEditText>(R.id.etEngineerNotes).setText(formData.engineerNotes)
        view.findViewById<TextInputEditText>(R.id.etNextDate)?.setText(formData.nextRecommendedDate)
        view.findViewById<TextInputEditText>(R.id.etEstHours)?.setText(formData.estFlightHours)
        view.findViewById<TextInputEditText>(R.id.etPolicyNote)?.setText(formData.policyNote)

        rvChecklist = view.findViewById(R.id.rvChecklist)
        rvChecklist.layoutManager = LinearLayoutManager(requireContext())
        adapter = ChecklistAdapter(formData.checklist)
        rvChecklist.adapter = adapter
    }

    private fun setupDatePickers(view: View) {
        val dateFields = listOf(R.id.etSchedDate, R.id.etActualDate, R.id.etNextDate)
        val format = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        for (id in dateFields) {
            view.findViewById<TextInputEditText>(id)?.setOnClickListener {
                val picker = MaterialDatePicker.Builder.datePicker()
                    .setTitleText("Select Date")
                    .setSelection(MaterialDatePicker.todayInUtcMilliseconds())
                    .build()
                picker.addOnPositiveButtonClickListener { selection ->
                    (it as TextInputEditText).setText(format.format(Date(selection)))
                }
                picker.show(parentFragmentManager, "DATE_PICKER_$id")
            }
        }
    }

    private fun setupLiveNotesCounter(view: View) {
        val etNotes = view.findViewById<TextInputEditText>(R.id.etEngineerNotes)
        val tvCounter = view.findViewById<TextView>(R.id.tvNotesCounter)

        tvCounter.text = "${etNotes.text?.length ?: 0} / 500"

        etNotes.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val length = s?.length ?: 0
                tvCounter.text = "$length / 500"
                tvCounter.setTextColor(
                    if (length >= 500) Color.RED
                    else ContextCompat.getColor(requireContext(), R.color.text_secondary)
                )
            }
        })
    }

    private fun setupImageUploader(view: View) {
        rvAttachments = view.findViewById(R.id.rvAttachments)
        rvAttachments.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)

        attachmentAdapter = AttachmentAdapter(selectedImages) { index ->
            selectedImages.removeAt(index)
            attachmentAdapter.notifyDataSetChanged()
        }
        rvAttachments.adapter = attachmentAdapter

        view.findViewById<View>(R.id.btnAddPhotos)?.setOnClickListener {
            if (selectedImages.size >= 5) {
                Toast.makeText(requireContext(), "Maximum 5 attachments allowed", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            AlertDialog.Builder(requireContext())
                .setTitle("Add Attachment")
                .setItems(arrayOf("Take Photo", "Choose from Gallery")) { _, which ->
                    when (which) {
                        0 -> takePicture.launch(null)
                        1 -> pickMultipleImages.launch("image/*")
                    }
                }
                .show()
        }
    }

    private fun setupStatusCards(view: View) {
        val cards = arrayOf(
            view.findViewById<MaterialCardView>(R.id.cardStatusGood),
            view.findViewById<MaterialCardView>(R.id.cardStatusMinor),
            view.findViewById<MaterialCardView>(R.id.cardStatusMajor),
            view.findViewById<MaterialCardView>(R.id.cardStatusCritical)
        )
        val icons = arrayOf(
            view.findViewById<ImageView>(R.id.ivRadioGood),
            view.findViewById<ImageView>(R.id.ivRadioMinor),
            view.findViewById<ImageView>(R.id.ivRadioMajor),
            view.findViewById<ImageView>(R.id.ivRadioCritical)
        )
        val activeStrokes = arrayOf("#4CAF50", "#F57C00", "#D32F2F", "#D32F2F")
        val activeBgs     = arrayOf("#E8F5E9", "#FFF3E0", "#FFEBEE", "#FFEBEE")

        cards.forEachIndexed { index, card ->
            card?.setOnClickListener {
                cards.forEachIndexed { i, c ->
                    c?.strokeColor = "#E0E0E0".toColorInt()
                    c?.setCardBackgroundColor(Color.WHITE)
                    icons[i]?.setImageResource(android.R.drawable.presence_invisible)
                    icons[i]?.setColorFilter("#BDBDBD".toColorInt())
                }
                card.strokeColor = activeStrokes[index].toColorInt()
                card.setCardBackgroundColor(activeBgs[index].toColorInt())
                icons[index]?.setImageResource(android.R.drawable.presence_online)
                icons[index]?.setColorFilter(activeStrokes[index].toColorInt())
            }
        }
        cards[0]?.performClick()
    }
}
