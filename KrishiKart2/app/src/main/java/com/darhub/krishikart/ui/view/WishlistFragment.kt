package com.darhub.krishikart.ui.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.WishlistItem
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.FragmentWishlistBinding
import com.darhub.krishikart.ui.adapter.WishlistAdapter
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory

class WishlistFragment : Fragment() {

    private var _binding: FragmentWishlistBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: MainViewModel
    private lateinit var wishlistAdapter: WishlistAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWishlistBinding.inflate(inflater, container, false)
        
        val factory = ViewModelFactory(MainRepository())
        viewModel = ViewModelProvider(requireActivity(), factory).get(MainViewModel::class.java)
        
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        HeaderHandler.setupHeader(this, binding.header, viewModel)
        setupRecyclerView()
        setupClickListeners()
        observeWishlist()
        observeAddedToCart()
        observeRemovedFromWishlist()
    }

    private fun setupRecyclerView() {
        wishlistAdapter = WishlistAdapter(
            onAddToCartClick = { item ->
                viewModel.wishlistToCart(item)
            },
            onRemoveClick = { item ->
                showRemoveConfirmationDialog(item)
            },
            onSelectionToggle = { item ->
                viewModel.toggleWishlistItemSelection(item)
            }
        )
        binding.rvWishlist.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = wishlistAdapter
        }
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        binding.btnManage.setOnClickListener {
            viewModel.toggleWishlistManageMode()
        }

        binding.btnSelectAll.setOnClickListener {
            val allSelected = viewModel.wishlistItems.value?.all { it.isSelected } ?: false
            viewModel.selectAllWishlist(!allSelected)
        }

        binding.cbSelectAll.setOnClickListener {
            val allSelected = viewModel.wishlistItems.value?.all { it.isSelected } ?: false
            viewModel.selectAllWishlist(!allSelected)
        }

        binding.btnMoveToCart.setOnClickListener {
            viewModel.moveSelectedWishlistToCart()
        }

        binding.btnRemoveSelected.setOnClickListener {
            viewModel.removeSelectedWishlist()
            Toast.makeText(requireContext(), "Selected items removed", Toast.LENGTH_SHORT).show()
        }

        binding.btnRemoveAll.setOnClickListener {
            viewModel.removeAllWishlist()
            Toast.makeText(requireContext(), "Wishlist cleared", Toast.LENGTH_SHORT).show()
        }

        binding.btnEnableAlerts.setOnClickListener {
            Toast.makeText(requireContext(), "Price drop alerts enabled", Toast.LENGTH_SHORT).show()
        }

        binding.btnViewCartNotify.setOnClickListener {
            findNavController().navigate(R.id.cartFragment)
        }

        binding.btnHideRemoveNotify.setOnClickListener {
            binding.cvRemoveNotification.isVisible = false
        }
    }

    private fun observeRemovedFromWishlist() {
        viewModel.lastRemovedWishlistItem.observe(viewLifecycleOwner) { item ->
            if (item != null) {
                showRemovedNotification(item)
                viewModel.clearLastRemovedWishlistItem()
            }
        }
    }

    private fun showRemovedNotification(item: WishlistItem) {
        binding.cvRemoveNotification.isVisible = true
        binding.tvRemoveNotifyMsg.text = getString(R.string.item_removed_msg, item.name)
        
        binding.cvRemoveNotification.postDelayed({
            if (_binding != null) {
                binding.cvRemoveNotification.isVisible = false
            }
        }, 5000)
    }

    private fun observeAddedToCart() {
        viewModel.lastAddedWishlistItem.observe(viewLifecycleOwner) { item ->
            if (item != null) {
                showAddedToCartDialog(item)
                showBottomNotification(item)
                viewModel.clearLastAddedWishlistItem()
            }
        }
    }

    private fun showAddedToCartDialog(item: WishlistItem) {
        val dialog = com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext(), R.style.CustomAlertDialog)
            .create()
        val dialogView = layoutInflater.inflate(R.layout.layout_dialog_added_to_cart, null)
        val dBinding = com.darhub.krishikart.databinding.LayoutDialogAddedToCartBinding.bind(dialogView)
        
        dBinding.tvMessage.text = getString(R.string.item_added_to_cart_msg, item.name)
        dBinding.ivProduct.setImageResource(item.imageResId)
        dBinding.tvProductName.text = item.name
        dBinding.tvQty.text = getString(R.string.qty_label, 1)
        dBinding.tvPrice.text = "₹${item.price}"
        
        viewModel.cartCount.observe(viewLifecycleOwner) { count ->
            dBinding.btnGoToCart.text = getString(R.string.go_to_cart_btn, count)
        }

        dBinding.btnClose.setOnClickListener { dialog.dismiss() }
        dBinding.btnContinue.setOnClickListener { dialog.dismiss() }
        dBinding.btnGoToCart.setOnClickListener {
            dialog.dismiss()
            findNavController().navigate(R.id.cartFragment)
        }

        dialog.setView(dialogView)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()
    }

    private fun showRemoveConfirmationDialog(item: WishlistItem) {
        val dialog = com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext(), R.style.CustomAlertDialog)
            .create()
        val dialogView = layoutInflater.inflate(R.layout.layout_dialog_remove_wishlist, null)
        val dBinding = com.darhub.krishikart.databinding.LayoutDialogRemoveWishlistBinding.bind(dialogView)

        dBinding.tvMessage.text = getString(R.string.remove_wishlist_msg, item.name)

        dBinding.btnClose.setOnClickListener { dialog.dismiss() }
        dBinding.btnCancel.setOnClickListener { dialog.dismiss() }
        dBinding.btnConfirmRemove.setOnClickListener {
            viewModel.removeFromWishlist(item)
            Toast.makeText(requireContext(), "${item.name} removed from wishlist", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialog.setView(dialogView)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()
    }

    private fun showBottomNotification(item: WishlistItem) {
        binding.cvCartNotification.isVisible = true
        binding.tvCartNotifyMsg.text = getString(R.string.item_added_to_cart_msg, item.name)
        
        binding.cvCartNotification.postDelayed({
            if (_binding != null) {
                binding.cvCartNotification.isVisible = false
            }
        }, 3000)
    }

    private fun observeWishlist() {
        viewModel.wishlistItems.observe(viewLifecycleOwner) { items ->
            wishlistAdapter.submitList(items)
            binding.tvItemsCount.text = getString(R.string.items_count, items.size)
            
            val selectedCount = items.count { it.isSelected }
            binding.tvSelectionCount.text = getString(R.string.items_selected, selectedCount)
            binding.cbSelectAll.isChecked = items.isNotEmpty() && selectedCount == items.size
            binding.cbSelectAll.setBackgroundResource(
                if (binding.cbSelectAll.isChecked) R.drawable.ic_check_circle else R.drawable.ic_check_circle_outline
            )
            
            binding.btnSelectAll.text = if (items.isNotEmpty() && selectedCount == items.size) {
                getString(R.string.deselect_all)
            } else {
                getString(R.string.select_all)
            }
        }

        viewModel.isWishlistManageMode.observe(viewLifecycleOwner) { isManageMode ->
            wishlistAdapter.isManageMode = isManageMode
            
            if (isManageMode) {
                binding.tvWishlistTitle.text = getString(R.string.manage_wishlist)
                binding.tvWishlistSubtitle.text = getString(R.string.wishlist_manage_subtitle, viewModel.wishlistItems.value?.size ?: 0)
                binding.btnManage.text = getString(R.string.btn_done)
                binding.btnManage.setIconResource(R.drawable.ic_check_circle)
                binding.cvSelectionBar.visibility = View.VISIBLE
                binding.btnSelectAll.visibility = View.VISIBLE
            } else {
                binding.tvWishlistTitle.text = getString(R.string.my_wishlist)
                binding.tvWishlistSubtitle.text = getString(R.string.wishlist_subtitle)
                binding.btnManage.text = getString(R.string.btn_manage)
                binding.btnManage.setIconResource(R.drawable.ic_delete)
                binding.cvSelectionBar.visibility = View.GONE
                binding.btnSelectAll.visibility = View.GONE
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
