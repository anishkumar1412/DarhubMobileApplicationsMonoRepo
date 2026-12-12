package com.darhub.krishikart.ui.util

import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.ui.viewmodel.MainViewModel

object HeaderHandler {

    fun setupHeader(
        fragment: Fragment,
        headerView: View,
        viewModel: MainViewModel
    ) {
        val tvCartBadge = headerView.findViewById<TextView>(R.id.tvCartBadge)
        val tvWishlistBadge = headerView.findViewById<TextView>(R.id.tvWishlistBadge)
        val tvNotificationBadge = headerView.findViewById<TextView>(R.id.tvNotificationBadge)
        val btnCart = headerView.findViewById<View>(R.id.btnCart)
        val btnWishlist = headerView.findViewById<View>(R.id.btnWishlist)
        val btnSearch = headerView.findViewById<View>(R.id.btnSearch)
        val btnNotification = headerView.findViewById<View>(R.id.btnNotification)

        // Observe Cart Count
        viewModel.cartCount.observe(fragment.viewLifecycleOwner) { count ->
            tvCartBadge?.text = count.toString()
            tvCartBadge?.visibility = if (count > 0) View.VISIBLE else View.GONE
        }

        // Observe Wishlist Count
        viewModel.wishlistCount.observe(fragment.viewLifecycleOwner) { count ->
            tvWishlistBadge?.text = count.toString()
            tvWishlistBadge?.visibility = if (count > 0) View.VISIBLE else View.GONE
        }

        // Observe Notification Count
        viewModel.notificationCount.observe(fragment.viewLifecycleOwner) { count ->
            tvNotificationBadge?.text = count.toString()
            tvNotificationBadge?.visibility = if (count > 0) View.VISIBLE else View.GONE
        }

        // Click Listeners
        btnCart?.setOnClickListener {
            try {
                fragment.findNavController().navigate(R.id.cartFragment)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        btnWishlist?.setOnClickListener {
            try {
                fragment.findNavController().navigate(R.id.wishlistFragment)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        btnSearch?.setOnClickListener {
            try {
                fragment.findNavController().navigate(R.id.categoriesFragment)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        btnNotification?.setOnClickListener {
            try {
                fragment.findNavController().navigate(R.id.notificationsFragment)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
