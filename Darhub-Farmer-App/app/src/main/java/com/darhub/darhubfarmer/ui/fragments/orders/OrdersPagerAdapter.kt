package com.darhub.darhubfarmer.ui.fragments.orders

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter

/**
 * Adapter to manage the 5 order status tabs.
 */
class OrdersPagerAdapter(fragment: Fragment) : FragmentStateAdapter(fragment) {

    // 6 Tabs: Upcoming, Ongoing, Completed, Pending, Cancelled, All
    override fun getItemCount(): Int = 6

    override fun createFragment(position: Int): Fragment {
        // We pass the position (0 to 4) to the fragment so it knows which list to load
        return OrdersListFragment.newInstance(position)
    }
}