package com.darhub.krishikart.ui.view

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.ui.util.SessionManager
import com.darhub.krishikart.ui.viewmodel.AppViewModel
import com.darhub.krishikart.ui.viewmodel.ProfileViewModel
import com.google.android.material.card.MaterialCardView

class SelectDeliveryAddressFragment : Fragment() {

    private lateinit var appViewModel: AppViewModel
    private val profileViewModel: ProfileViewModel by viewModels()
    private lateinit var sessionManager: SessionManager
    private lateinit var layoutAddressListContainer: LinearLayout

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_select_delivery_address, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sessionManager = SessionManager(requireContext())
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]
        layoutAddressListContainer = view.findViewById(R.id.layoutAddressListContainer)

        setupClickListeners(view)
        setupObservers()

        val userId = sessionManager.getUserId()
        profileViewModel.fetchSavedAddresses(userId)
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            findNavController().popBackStack()
        }

        view.findViewById<View>(R.id.btnAddNewAddressCard)?.setOnClickListener {
            findNavController().navigate(R.id.addAddressFragment)
        }

        view.findViewById<View>(R.id.btnUseCurrentLocationCard)?.setOnClickListener {
            val userDetails = sessionManager.getUserDetails()
            val currentLocationAddr = AppViewModel.UserAddress(
                id = "loc_current",
                title = "Current Location",
                name = userDetails.name.ifBlank { "Farmer User" },
                fullAddress = "Detecting Current Location...\nBhubaneswar, Odisha - 751001",
                village = "Bhubaneswar",
                taluka = "Bhubaneswar",
                district = "Khordha",
                state = "Odisha",
                pincode = "751001",
                phone = userDetails.phone.ifBlank { "+91 98765 43210" },
                isPrimary = false,
                isSelected = true
            )
            appViewModel.selectDeliveryAddress(currentLocationAddr)
            Toast.makeText(requireContext(), "Selected Current Location", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.btnDeliverHere)?.setOnClickListener {
            val selected = appViewModel.selectedDeliveryAddress.value 
                ?: appViewModel.userAddresses.value?.find { it.isSelected }
                ?: appViewModel.userAddresses.value?.firstOrNull()

            if (selected != null) {
                appViewModel.selectDeliveryAddress(selected)
                val displayName = if (selected.name.isNotBlank()) selected.name else selected.title
                Toast.makeText(requireContext(), "Delivering to $displayName", Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
            } else {
                Toast.makeText(requireContext(), "Please select an address", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupObservers() {
        appViewModel.userAddresses.observe(viewLifecycleOwner) { addresses ->
            renderAddresses(addresses)
        }

        appViewModel.selectedDeliveryAddress.observe(viewLifecycleOwner) {
            val currentList = appViewModel.userAddresses.value ?: emptyList()
            if (currentList.isNotEmpty()) {
                renderAddresses(currentList)
            }
        }

        profileViewModel.apiSavedAddresses.observe(viewLifecycleOwner) { apiList ->
            if (!apiList.isNullOrEmpty()) {
                val mapped = apiList.map { api ->
                    val iconRes = when (api.addressType) {
                        "Home" -> R.drawable.ic_home_filled
                        "Work" -> R.drawable.ic_domain
                        else -> R.drawable.ic_location_pin
                    }
                    val badgeTextRes = when (api.addressType) {
                        "Home" -> R.string.badge_home_address
                        "Work" -> R.string.badge_office_address
                        else -> R.string.badge_warehouse_address
                    }
                    val fullAddr = listOfNotNull(
                        api.flatHouseNoPlotNo?.ifBlank { null },
                        api.areaStreetLocality?.ifBlank { null },
                        api.cityDistrict?.ifBlank { null },
                        api.state?.ifBlank { null },
                        api.pincode?.ifBlank { null }
                    ).joinToString(", ")

                    AppViewModel.UserAddress(
                        id = api.id?.toString() ?: "",
                        title = api.addressType ?: "Home",
                        fullAddress = fullAddr,
                        village = api.areaStreetLocality ?: "",
                        taluka = api.cityDistrict ?: "",
                        district = api.cityDistrict ?: "",
                        state = api.state ?: "",
                        pincode = api.pincode ?: "",
                        isPrimary = api.isDefault == true,
                        typeBadgeRes = iconRes,
                        typeBadgeTextRes = badgeTextRes,
                        name = api.fullName ?: "",
                        phone = api.phoneNumber ?: ""
                    )
                }
                renderAddresses(mapped)
            }
        }
    }

    private fun renderAddresses(addresses: List<AppViewModel.UserAddress>) {
        layoutAddressListContainer.removeAllViews()
        val inflater = LayoutInflater.from(requireContext())
        val selectedAddress = appViewModel.selectedDeliveryAddress.value
        val userId = sessionManager.getUserId()

        if (addresses.isEmpty()) {
            val emptyCard = MaterialCardView(requireContext()).apply {
                radius = (12 * resources.displayMetrics.density)
                strokeWidth = (1 * resources.displayMetrics.density).toInt()
                setStrokeColor(ContextCompat.getColor(context, R.color.divider_gray))
                setCardBackgroundColor(ContextCompat.getColor(context, R.color.white))
                cardElevation = 0f
                val padding = (20 * resources.displayMetrics.density).toInt()
                val container = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(padding, padding, padding, padding)
                }

                val tvMessage = TextView(context).apply {
                    text = "No saved delivery addresses.\nTap '+ Add New Address' below to set your address."
                    textSize = 12f
                    gravity = Gravity.CENTER
                    setTextColor(ContextCompat.getColor(context, R.color.black))
                }

                container.addView(tvMessage)
                addView(container)
            }
            layoutAddressListContainer.addView(emptyCard)
            return
        }

        val userDetails = sessionManager.getUserDetails()
        val regName = userDetails.name.ifBlank { "Farmer User" }
        val regPhone = userDetails.phone.ifBlank { "9876543210" }

        for (address in addresses) {
            val cardView = inflater.inflate(
                R.layout.item_select_delivery_address_card,
                layoutAddressListContainer,
                false
            )

            val isSelected = (selectedAddress != null && selectedAddress.id == address.id) ||
                    (selectedAddress == null && address.isSelected) ||
                    (selectedAddress == null && address.isPrimary)

            val cardContainer = cardView.findViewById<View>(R.id.cardAddressContainer)
            val ivRadio = cardView.findViewById<ImageView>(R.id.ivSelectionRadio)
            val tvName = cardView.findViewById<TextView>(R.id.tvAddressName)
            val layoutDefaultBadge = cardView.findViewById<View>(R.id.layoutDefaultBadge)
            val tvFullAddress = cardView.findViewById<TextView>(R.id.tvFullAddressDetails)
            val tvPhone = cardView.findViewById<TextView>(R.id.tvPhoneDetails)

            cardContainer.setBackgroundResource(
                if (isSelected) R.drawable.bg_card_selected else R.drawable.bg_card_unselected
            )
            ivRadio.setImageResource(
                if (isSelected) R.drawable.ic_check_circle_green else R.drawable.ic_radio_unselected
            )

            val displayName = if (address.name.isNotBlank() && address.name != "Rajendra Das" && address.name != "Rajesh Kumar") {
                address.name
            } else {
                regName
            }
            val displayPhone = if (address.phone.isNotBlank() && address.phone != "+91 98765 43210" && address.phone != "+91 91234 56789") {
                address.phone
            } else {
                if (regPhone.startsWith("+91")) regPhone else "+91 $regPhone"
            }

            tvName.text = displayName
            layoutDefaultBadge.visibility = if (address.isPrimary) View.VISIBLE else View.GONE
            tvFullAddress.text = address.fullAddress
            tvPhone.text = displayPhone

            cardContainer.setOnClickListener {
                appViewModel.selectDeliveryAddress(address)
            }

            cardView.findViewById<View>(R.id.btnEditAddressItem)?.setOnClickListener {
                val bundle = Bundle().apply {
                    putString("address_id", address.id)
                }
                findNavController().navigate(R.id.addAddressFragment, bundle)
            }

            cardView.findViewById<View>(R.id.btnDeleteAddressItem)?.setOnClickListener {
                profileViewModel.deleteSavedAddress(address.id, userId)
                appViewModel.deleteAddress(address.id)
                Toast.makeText(requireContext(), "Address deleted", Toast.LENGTH_SHORT).show()
            }

            layoutAddressListContainer.addView(cardView)
        }
    }
}
