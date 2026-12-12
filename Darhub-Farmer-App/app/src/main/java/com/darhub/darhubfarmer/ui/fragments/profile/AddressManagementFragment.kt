package com.darhub.darhubfarmer.ui.fragments.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.network.models.ManagedAddress
import com.darhub.darhubfarmer.ui.viewmodels.ProfileViewModel
import com.google.android.material.card.MaterialCardView

class AddressManagementFragment : Fragment(R.layout.fragment_address_management) {

    private val profileViewModel: ProfileViewModel by viewModels()
    private lateinit var layoutAddressListContainer: LinearLayout

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        layoutAddressListContainer = view.findViewById(R.id.layoutAddressListContainer)

        setupClickListeners(view)
        setupObservers()
        profileViewModel.loadProfileData("address")
    }

    private fun setupObservers() {
        profileViewModel.addressListData.observe(viewLifecycleOwner) { data ->
            renderAddressCards(data.addresses)
        }

        profileViewModel.error.observe(viewLifecycleOwner) { message ->
            if (!message.isNullOrEmpty()) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
            }
        }

        // After set-primary / delete: confirm, then reload so the list matches the server
        profileViewModel.actionSuccess.observe(viewLifecycleOwner) { message ->
            if (message != null) {
                profileViewModel.consumeActionSuccess()
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
                profileViewModel.loadProfileData("address")
            }
        }
    }

    private fun renderAddressCards(addressList: List<ManagedAddress>) {
        layoutAddressListContainer.removeAllViews()
        val inflater = LayoutInflater.from(requireContext())

        for (address in addressList) {
            val cardView = inflater.inflate(R.layout.item_address_card, layoutAddressListContainer, false) as MaterialCardView

            cardView.findViewById<TextView>(R.id.tvBadgeText).text = address.type
            cardView.findViewById<TextView>(R.id.tvAddressTitle).text = address.type
            cardView.findViewById<TextView>(R.id.tvFullAddress).text =
                listOf(address.lane1, address.lane2).filter { it.isNotBlank() }.joinToString(", ")

            cardView.findViewById<TextView>(R.id.tvGridVillage).text = address.village
            cardView.findViewById<TextView>(R.id.tvGridTaluka).text = address.blockName ?: "-"
            cardView.findViewById<TextView>(R.id.tvGridDistrict).text = address.districtName ?: "-"
            cardView.findViewById<TextView>(R.id.tvGridState).text = address.stateName ?: "-"
            cardView.findViewById<TextView>(R.id.tvGridPincode).text = address.pincode

            val layoutBadge = cardView.findViewById<LinearLayout>(R.id.layoutBadge)
            val btnSetPrimary = cardView.findViewById<View>(R.id.btnSetPrimaryOrDefault)
            if (address.isPrimary) {
                layoutBadge.setBackgroundResource(R.drawable.bg_dialog_rounded)
                layoutBadge.backgroundTintList = requireContext().getColorStateList(R.color.bg_payment_green)
                cardView.findViewById<LinearLayout>(R.id.layoutIsPrimaryIndicator).visibility = View.VISIBLE
                btnSetPrimary.visibility = View.GONE
            } else {
                layoutBadge.setBackgroundResource(R.drawable.bg_searched_outlined)
                cardView.findViewById<LinearLayout>(R.id.layoutIsPrimaryIndicator).visibility = View.GONE
                cardView.findViewById<TextView>(R.id.tvSetActionText).setText(R.string.action_set_primary)
                btnSetPrimary.visibility = View.VISIBLE
                btnSetPrimary.setOnClickListener { profileViewModel.setPrimaryAddress(address.id) }
            }

            cardView.findViewById<View>(R.id.btnEditAddress).setOnClickListener { openEditor(address) }

            cardView.findViewById<View>(R.id.btnMoreOptions).setOnClickListener { anchor ->
                PopupMenu(requireContext(), anchor).apply {
                    menu.add(0, 1, 0, R.string.action_edit)
                    menu.add(0, 2, 1, R.string.action_delete)
                    setOnMenuItemClickListener { item ->
                        when (item.itemId) {
                            1 -> openEditor(address)
                            2 -> confirmDelete(address)
                        }
                        true
                    }
                    show()
                }
            }

            layoutAddressListContainer.addView(cardView)
        }
    }

    private fun openEditor(address: ManagedAddress?) {
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, AddAddressFragment.newInstance(address))
            .addToBackStack(null)
            .commit()
    }

    private fun confirmDelete(address: ManagedAddress) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.action_delete)
            .setMessage("Delete this address?")
            .setPositiveButton(R.string.action_delete) { _, _ -> profileViewModel.deleteAddress(address.id) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
        view.findViewById<View>(R.id.btnAddNewAddress).setOnClickListener { openEditor(null) }
    }
}
