package com.darhub.krishikart.ui.view

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModelProvider
import com.darhub.krishikart.R
import com.darhub.krishikart.ui.viewmodel.AppViewModel
import com.darhub.krishikart.ui.viewmodel.ProfileViewModel
import com.darhub.krishikart.data.network.models.Field
import com.darhub.krishikart.ui.util.ProfileDataUtils
import com.darhub.krishikart.ui.util.SessionManager
import com.google.android.material.button.MaterialButton
import androidx.navigation.fragment.findNavController

class FarmInformationFragment : Fragment(R.layout.fragment_farm_information) {

    companion object {
        private const val ARG_FARM_INDEX = "farm_index"
        
        fun newInstance(index: Int): FarmInformationFragment {
            val fragment = FarmInformationFragment()
            val args = Bundle()
            args.putInt(ARG_FARM_INDEX, index)
            fragment.arguments = args
            return fragment
        }
    }

    private lateinit var appViewModel: AppViewModel
    private val profileViewModel: ProfileViewModel by viewModels()
    private lateinit var sessionManager: SessionManager
    private var currentFarmIndex: Int = 0

    // Overview Header
    private lateinit var tvOverviewFarmName: TextView
    private lateinit var tvOverviewLocation: TextView
    private lateinit var tvOverviewEstablished: TextView
    private lateinit var tvOverviewType: TextView
    private lateinit var tvStatAcres: TextView
    private lateinit var tvStatCrops: TextView
    private lateinit var tvStatFields: TextView
    private lateinit var tvStatBookings: TextView
    private lateinit var tvPrimaryBadge: TextView

    // Details Form
    private lateinit var etFarmName: EditText
    private lateinit var etTotalLand: EditText

    // Address Form
    private lateinit var etAddress: EditText
    private lateinit var etPincode: EditText
    private lateinit var etVillageCity: EditText
    private lateinit var dropdownState: AutoCompleteTextView
    private lateinit var dropdownDistrict: AutoCompleteTextView
    private lateinit var dropdownTaluka: AutoCompleteTextView

    private lateinit var layoutFieldsContainer: LinearLayout

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        currentFarmIndex = arguments?.getInt(ARG_FARM_INDEX, 0) ?: 0
        
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]
        sessionManager = SessionManager(requireContext())

        initViews(view)
        setupDropdowns()
        setupClickListeners(view)
        setupObservers()
        loadFarmData()
        populateOtherFarmsList()
    }

    private fun setupObservers() {
        profileViewModel.farmProfileData.observe(viewLifecycleOwner) { data ->
            if (data.farms.isNotEmpty() && currentFarmIndex < data.farms.size) {
                val farm = data.farms[currentFarmIndex]
                
                tvOverviewFarmName.text = farm.farmName
                tvOverviewLocation.text = "${ProfileDataUtils.getDistrictName(farm.address.district)}, ${ProfileDataUtils.getStateName(farm.address.state)}"
                tvOverviewType.text = "Farm: ${farm.farmName}"

                tvStatAcres.text = farm.totalLandOwned.toString()
                tvStatFields.text = farm.fields.size.toString()
                
                etFarmName.setText(farm.farmName)
                etTotalLand.setText(farm.totalLandOwned.toString())

                etAddress.setText(farm.address.lane1)
                etVillageCity.setText(farm.address.village)
                etPincode.setText(farm.address.pincode)
                
                // Explicitly set names for dropdowns
                val stateName = ProfileDataUtils.getStateName(farm.address.state)
                val districtName = ProfileDataUtils.getDistrictName(farm.address.district)
                val talukaName = ProfileDataUtils.getBlockName(farm.address.block)

                dropdownState.setText(stateName, false)
                dropdownDistrict.setText(districtName, false)
                dropdownTaluka.setText(talukaName, false)
                
                populateFieldsList(farm.fields)
            }
        }
    }

    private fun populateFieldsList(fields: List<Field>) {
        layoutFieldsContainer.removeAllViews()
        fields.forEach { field ->
            val fieldView = LayoutInflater.from(requireContext()).inflate(R.layout.item_farm_field, layoutFieldsContainer, false)
            
            fieldView.findViewById<TextView>(R.id.tvFieldName).text = field.name
            fieldView.findViewById<TextView>(R.id.tvFieldSizeBadge).text = "${field.acres} Acres"
            fieldView.findViewById<TextView>(R.id.tvFieldDetails).text = "Soil: ${field.soilType} • Irrigation: ${field.irrigation}"
            
            layoutFieldsContainer.addView(fieldView)
        }
    }

    private fun initViews(view: View) {
        tvOverviewFarmName = view.findViewById(R.id.tvOverviewFarmName)
        tvOverviewLocation = view.findViewById(R.id.tvOverviewLocation)
        tvOverviewEstablished = view.findViewById(R.id.tvOverviewEstablished)
        tvOverviewType = view.findViewById(R.id.tvOverviewType)
        tvStatAcres = view.findViewById(R.id.tvStatAcres)
        tvStatCrops = view.findViewById(R.id.tvStatCrops)
        tvStatFields = view.findViewById(R.id.tvStatFields)
        tvStatBookings = view.findViewById(R.id.tvStatBookings)
        tvPrimaryBadge = view.findViewById(R.id.tvPrimaryBadge)

        etFarmName = view.findViewById(R.id.etFarmName)
        etTotalLand = view.findViewById(R.id.etTotalLand)

        etAddress = view.findViewById(R.id.etAddress)
        etPincode = view.findViewById(R.id.etPincode)
        etVillageCity = view.findViewById(R.id.etVillageCity)
        dropdownState = view.findViewById(R.id.dropdownState)
        dropdownDistrict = view.findViewById(R.id.dropdownDistrict)
        dropdownTaluka = view.findViewById(R.id.dropdownTaluka)

        layoutFieldsContainer = view.findViewById(R.id.layoutFieldsContainer)
    }

    private fun setupDropdowns() {
        val states = arrayOf("Gujarat", "Maharashtra", "Punjab", "Rajasthan")
        dropdownState.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, states))

        val districts = arrayOf("Rajkot", "Ahmedabad", "Surat", "Pune")
        dropdownDistrict.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, districts))

        val talukas = arrayOf("Gondal", "Jetpur", "Morbi")
        dropdownTaluka.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, talukas))
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            findNavController().popBackStack()
        }

        tvPrimaryBadge.setOnClickListener {
            val list = appViewModel.farmProfiles.value ?: return@setOnClickListener
            if (currentFarmIndex < list.size) {
                appViewModel.setPrimaryFarm(currentFarmIndex)
                updatePrimaryBadge(true)
            } else {
                // If it's a new farm being added
                val isPrimary = tvPrimaryBadge.text == getString(R.string.badge_primary_farm)
                updatePrimaryBadge(!isPrimary)
            }
        }

        view.findViewById<View>(R.id.btnEditFarmOverview).setOnClickListener {
            etFarmName.requestFocus()
            Toast.makeText(requireContext(), "Edit mode enabled", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.btnAddFarm).setOnClickListener {
            val currentCount = appViewModel.farmProfiles.value?.size ?: 0
            if (currentCount >= 5) {
                Toast.makeText(requireContext(), "Maximum 5 farms allowed", Toast.LENGTH_SHORT).show()
            } else {
                parentFragmentManager.beginTransaction()
                    .replace(R.id.nav_host_fragment, newInstance(currentCount))
                    .addToBackStack(null)
                    .commit()
            }
        }

        view.findViewById<MaterialButton>(R.id.btnSaveChanges).setOnClickListener {
            saveFarmData()
            Toast.makeText(requireContext(), "Farm settings saved!", Toast.LENGTH_SHORT).show()
            findNavController().popBackStack()
        }
    }

    private fun updatePrimaryBadge(isPrimary: Boolean) {
        if (isPrimary) {
            tvPrimaryBadge.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#E8F5E9"))
            tvPrimaryBadge.setTextColor(Color.parseColor("#006837"))
            tvPrimaryBadge.text = getString(R.string.badge_primary_farm)
            tvPrimaryBadge.alpha = 1.0f
        } else {
            tvPrimaryBadge.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EEEEEE"))
            tvPrimaryBadge.setTextColor(Color.GRAY)
            tvPrimaryBadge.text = "Set as Primary"
            tvPrimaryBadge.alpha = 0.8f
        }
    }

    private fun saveFarmData() {
        val isPrimary = tvPrimaryBadge.text == getString(R.string.badge_primary_farm)
        
        val profile = AppViewModel.FarmProfile(
            name = etFarmName.text.toString(),
            type = "Owner", // Default or keep existing
            landSize = etTotalLand.text.toString(),
            irrigation = "",
            soil = "",
            water = "",
            description = "",
            address = etAddress.text.toString(),
            state = dropdownState.text.toString(),
            district = dropdownDistrict.text.toString(),
            pincode = etPincode.text.toString(),
            village = etVillageCity.text.toString(),
            taluka = dropdownTaluka.text.toString(),
            isPrimary = isPrimary
        )
        
        appViewModel.updateFarmProfile(currentFarmIndex, profile)
    }

    private fun loadFarmData() {
        val token = "YOUR_JWT_TOKEN"
        profileViewModel.loadProfileData(token, "farm")
    }

    private fun populateOtherFarmsList() {
        layoutFieldsContainer.removeAllViews()
        val list = appViewModel.farmProfiles.value ?: return
        
        list.forEachIndexed { index, farm ->
            // In the "Fields" list, we show all farms EXCEPT the one we are currently viewing
            if (index != currentFarmIndex) {
                val fieldView = LayoutInflater.from(requireContext()).inflate(R.layout.item_farm_field, layoutFieldsContainer, false)
                
                val tvName = fieldView.findViewById<TextView>(R.id.tvFieldName)
                val tvBadge = fieldView.findViewById<TextView>(R.id.tvFieldSizeBadge)
                val tvDetails = fieldView.findViewById<TextView>(R.id.tvFieldDetails)
                val tvEndSize = fieldView.findViewById<TextView>(R.id.tvFieldSizeEnd)
                val btnEdit = fieldView.findViewById<ImageView>(R.id.btnEditField)

                tvName.text = farm.name.ifEmpty { "Farm ${index + 1}" }
                val acresText = "${farm.landSize} Acres"
                tvBadge.text = acresText
                tvEndSize.text = acresText
                tvDetails.text = "Soil: ${farm.soil} • Irrigation: ${farm.irrigation}"

                if (farm.isPrimary) {
                    tvName.text = "${tvName.text} (Primary)"
                }

                fieldView.setOnClickListener {
                    parentFragmentManager.beginTransaction()
                        .replace(R.id.nav_host_fragment, newInstance(index))
                        .addToBackStack(null)
                        .commit()
                }
                
                btnEdit.setOnClickListener {
                    parentFragmentManager.beginTransaction()
                        .replace(R.id.nav_host_fragment, newInstance(index))
                        .addToBackStack(null)
                        .commit()
                }

                layoutFieldsContainer.addView(fieldView)
                
                // Add divider
                if (index < list.size - 1) {
                    val divider = View(requireContext())
                    val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1)
                    params.setMargins(130, 0, 0, 0) // Margin to align with text
                    divider.layoutParams = params
                    divider.setBackgroundColor(Color.parseColor("#F0F0F0"))
                    layoutFieldsContainer.addView(divider)
                }
            }
        }
    }
}
