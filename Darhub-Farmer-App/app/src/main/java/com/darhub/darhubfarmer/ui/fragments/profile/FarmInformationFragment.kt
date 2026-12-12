package com.darhub.darhubfarmer.ui.fragments.profile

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
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.ui.common.LocationPickerView
import com.darhub.darhubfarmer.ui.common.LocationSelection
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import com.darhub.darhubfarmer.ui.viewmodels.ProfileViewModel
import com.darhub.darhubfarmer.utils.ProfileDataUtils
import com.darhub.darhubfarmer.utils.SessionManager
import com.google.android.material.button.MaterialButton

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
    private lateinit var locationPicker: LocationPickerView

    private lateinit var layoutFieldsContainer: LinearLayout

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        currentFarmIndex = arguments?.getInt(ARG_FARM_INDEX, 0) ?: 0
        
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]
        sessionManager = SessionManager(requireContext())

        initViews(view)
        setupClickListeners(view)
        setupObservers()
        loadFarmData()
    }

    private fun setupObservers() {
        profileViewModel.farmProfileData.observe(viewLifecycleOwner) { data ->
            if (data.farms.isNotEmpty() && currentFarmIndex < data.farms.size) {
                val farm = data.farms[currentFarmIndex]
                
                tvOverviewFarmName.text = farm.farmName
                tvOverviewLocation.text = listOfNotNull(farm.address.districtName, farm.address.stateName).joinToString(", ")
                tvOverviewType.text = "Farm: ${farm.farmName}"

                tvStatAcres.text = farm.totalLandOwned.toString()
                tvStatFields.text = farm.fields.size.toString()
                
                etFarmName.setText(farm.farmName)
                etTotalLand.setText(farm.totalLandOwned.toString())

                etAddress.setText(farm.address.lane1)
                etVillageCity.setText(farm.address.village)
                etPincode.setText(farm.address.pincode)
                
                // The farm's place shows at once; the lists load behind it so it can be changed
                locationPicker.setSelection(LocationSelection(
                    farm.address.state, farm.address.stateName.orEmpty(),
                    farm.address.district, farm.address.districtName.orEmpty(),
                    farm.address.block, farm.address.blockName.orEmpty()
                ))

                populateFieldsList(farm.fields)
            }
        }
    }

    private fun populateFieldsList(fields: List<com.darhub.darhubfarmer.data.network.models.FieldDetail>) {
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
        locationPicker = view.findViewById(R.id.locationPicker)

        layoutFieldsContainer = view.findViewById(R.id.layoutFieldsContainer)
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        tvPrimaryBadge.setOnClickListener {
            Toast.makeText(requireContext(), "Farm updates are not available yet", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.btnEditFarmOverview).setOnClickListener {
            etFarmName.requestFocus()
            Toast.makeText(requireContext(), "Edit mode enabled", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.btnAddFarm).setOnClickListener {
            Toast.makeText(requireContext(), "Farm updates are not available yet", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<MaterialButton>(R.id.btnSaveChanges).setOnClickListener {
            Toast.makeText(requireContext(), "Farm updates are not available yet", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updatePrimaryBadge(isPrimary: Boolean) {
        if (isPrimary) {
            tvPrimaryBadge.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#E8F5E9"))
            tvPrimaryBadge.setTextColor(Color.parseColor("#00A859"))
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
            state = locationPicker.selection.stateName,
            district = locationPicker.selection.districtName,
            pincode = etPincode.text.toString(),
            village = etVillageCity.text.toString(),
            taluka = locationPicker.selection.blockName,
            isPrimary = isPrimary
        )
        
        appViewModel.updateFarmProfile(currentFarmIndex, profile)
    }

    private fun loadFarmData() {
        val sessionManager = SessionManager(requireContext())
        val token = sessionManager.getAccessToken() ?: ""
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
                        .replace(R.id.fragmentContainer, newInstance(index))
                        .addToBackStack(null)
                        .commit()
                }
                
                btnEdit.setOnClickListener {
                    parentFragmentManager.beginTransaction()
                        .replace(R.id.fragmentContainer, newInstance(index))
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
