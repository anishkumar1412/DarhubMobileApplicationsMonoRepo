package com.darhub.krishikart.ui.view

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.ui.util.SessionManager
import com.darhub.krishikart.ui.viewmodel.AppViewModel
import com.darhub.krishikart.ui.viewmodel.ProfileViewModel
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class AddressManagementFragment : Fragment(R.layout.fragment_address_management) {

    private lateinit var appViewModel: AppViewModel
    private val profileViewModel: ProfileViewModel by viewModels()
    private lateinit var sessionManager: SessionManager
    private lateinit var layoutAddressListContainer: LinearLayout

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]
        sessionManager = SessionManager(requireContext())
        layoutAddressListContainer = view.findViewById(R.id.layoutAddressListContainer)

        setupClickListeners(view)
        setupObservers()

        // Fetch backend saved addresses
        val userId = sessionManager.getUserId()
        profileViewModel.fetchSavedAddresses(userId)
    }

    private fun setupObservers() {
        appViewModel.userAddresses.observe(viewLifecycleOwner) { addresses ->
            renderAddressCards(addresses)
        }

        // Backend saved address observer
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
                renderAddressCards(mapped)
            }
        }
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            findNavController().popBackStack()
        }

        view.findViewById<View>(R.id.btnAddNewAddress).setOnClickListener {
            findNavController().navigate(R.id.action_addressManagementFragment_to_addAddressFragment)
        }
    }

    private fun renderAddressCards(addressList: List<AppViewModel.UserAddress>) {
        layoutAddressListContainer.removeAllViews()
        val inflater = LayoutInflater.from(requireContext())
        val userId = sessionManager.getUserId()

        if (addressList.isEmpty()) {
            val emptyCard = MaterialCardView(requireContext()).apply {
                radius = (12 * resources.displayMetrics.density)
                strokeWidth = (1 * resources.displayMetrics.density).toInt()
                setStrokeColor(ContextCompat.getColor(context, R.color.divider_gray))
                setCardBackgroundColor(ContextCompat.getColor(context, R.color.white))
                cardElevation = 0f
                val padding = (24 * resources.displayMetrics.density).toInt()
                val container = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(padding, padding, padding, padding)
                }

                val ivIcon = ImageView(context).apply {
                    setImageResource(R.drawable.ic_location_pin)
                    setColorFilter(ContextCompat.getColor(context, R.color.primary_green))
                    layoutParams = LinearLayout.LayoutParams((48 * resources.displayMetrics.density).toInt(), (48 * resources.displayMetrics.density).toInt())
                }

                val tvMessage = TextView(context).apply {
                    text = "No saved addresses found.\nTap '+ Add New Address' to set your address."
                    textSize = 13f
                    gravity = Gravity.CENTER
                    setTextColor(ContextCompat.getColor(context, R.color.black))
                    val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                    params.setMargins(0, (16 * resources.displayMetrics.density).toInt(), 0, (16 * resources.displayMetrics.density).toInt())
                    layoutParams = params
                }

                val btnAdd = MaterialButton(context).apply {
                    text = "+ Add New Address"
                    setTextColor(ContextCompat.getColor(context, R.color.white))
                    setBackgroundColor(ContextCompat.getColor(context, R.color.primary_green))
                    cornerRadius = (8 * resources.displayMetrics.density).toInt()
                    setOnClickListener {
                        findNavController().navigate(R.id.action_addressManagementFragment_to_addAddressFragment)
                    }
                }

                container.addView(ivIcon)
                container.addView(tvMessage)
                container.addView(btnAdd)
                addView(container)
            }
            layoutAddressListContainer.addView(emptyCard)
            return
        }

        for (address in addressList) {
            val cardView = inflater.inflate(R.layout.item_address_card, layoutAddressListContainer, false) as MaterialCardView

            // Bind Core Data
            if (address.typeBadgeRes != 0) {
                cardView.findViewById<ImageView>(R.id.ivBadgeIcon).setImageResource(address.typeBadgeRes)
            } else {
                cardView.findViewById<ImageView>(R.id.ivBadgeIcon).setImageResource(R.drawable.ic_home_filled)
            }

            if (address.typeBadgeTextRes != 0) {
                cardView.findViewById<TextView>(R.id.tvBadgeText).setText(address.typeBadgeTextRes)
            } else {
                cardView.findViewById<TextView>(R.id.tvBadgeText).text = address.title.ifEmpty { "Home Address" }
            }

            cardView.findViewById<TextView>(R.id.tvAddressTitle).text = address.title
            cardView.findViewById<TextView>(R.id.tvFullAddress).text = address.fullAddress

            cardView.findViewById<TextView>(R.id.tvGridVillage).text = address.village
            cardView.findViewById<TextView>(R.id.tvGridTaluka).text = address.taluka
            cardView.findViewById<TextView>(R.id.tvGridDistrict).text = address.district
            cardView.findViewById<TextView>(R.id.tvGridState).text = address.state
            cardView.findViewById<TextView>(R.id.tvGridPincode).text = address.pincode

            // Handle UI States based on 'isPrimary'
            val layoutBadge = cardView.findViewById<LinearLayout>(R.id.layoutBadge)
            val layoutIsPrimaryIndicator = cardView.findViewById<LinearLayout>(R.id.layoutIsPrimaryIndicator)
            val btnSetPrimaryOrDefault = cardView.findViewById<LinearLayout>(R.id.btnSetPrimaryOrDefault)
            val tvSetActionText = cardView.findViewById<TextView>(R.id.tvSetActionText)

            if (address.isPrimary) {
                layoutBadge.setBackgroundResource(R.drawable.bg_dialog_rounded)
                layoutBadge.backgroundTintList = requireContext().getColorStateList(R.color.bg_light_green)

                layoutIsPrimaryIndicator.visibility = View.VISIBLE
                btnSetPrimaryOrDefault.visibility = View.GONE

            } else {
                layoutBadge.setBackgroundResource(R.drawable.bg_searched_outlined)
                layoutBadge.backgroundTintList = null
                cardView.findViewById<TextView>(R.id.tvBadgeText).setTextColor(Color.parseColor("#424242"))
                cardView.findViewById<ImageView>(R.id.ivBadgeIcon).setColorFilter(Color.parseColor("#424242"))

                layoutIsPrimaryIndicator.visibility = View.GONE
                btnSetPrimaryOrDefault.visibility = View.VISIBLE
                tvSetActionText.setText(R.string.action_set_default)
            }

            // Click Listeners for inside the card
            cardView.findViewById<View>(R.id.btnEditAddress).setOnClickListener {
                val bundle = Bundle().apply {
                    putString("address_id", address.id)
                }
                findNavController().navigate(R.id.action_addressManagementFragment_to_addAddressFragment, bundle)
            }

            cardView.findViewById<View>(R.id.btnMoreOptions).setOnClickListener { viewAnchor ->
                val popup = PopupMenu(requireContext(), viewAnchor)
                popup.menu.add("Edit Address")
                if (!address.isPrimary) {
                    popup.menu.add("Set as Primary")
                }
                popup.menu.add("Delete Address")
                popup.setOnMenuItemClickListener { menuItem ->
                    when (menuItem.title) {
                        "Edit Address" -> {
                            val bundle = Bundle().apply {
                                putString("address_id", address.id)
                            }
                            findNavController().navigate(R.id.action_addressManagementFragment_to_addAddressFragment, bundle)
                            true
                        }
                        "Set as Primary" -> {
                            profileViewModel.setAddressAsDefault(address.id, userId)
                            appViewModel.setPrimaryAddress(address.id)
                            Toast.makeText(requireContext(), "${address.title} set as primary address", Toast.LENGTH_SHORT).show()
                            true
                        }
                        "Delete Address" -> {
                            profileViewModel.deleteSavedAddress(address.id, userId)
                            appViewModel.deleteAddress(address.id)
                            Toast.makeText(requireContext(), "Address deleted", Toast.LENGTH_SHORT).show()
                            true
                        }
                        else -> false
                    }
                }
                popup.show()
            }

            btnSetPrimaryOrDefault.setOnClickListener {
                if (!address.isPrimary) {
                    profileViewModel.setAddressAsDefault(address.id, userId)
                    appViewModel.setPrimaryAddress(address.id)
                    Toast.makeText(requireContext(), "${address.title} set as primary address", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), "Default address", Toast.LENGTH_SHORT).show()
                }
            }

            layoutAddressListContainer.addView(cardView)
        }
    }
}
