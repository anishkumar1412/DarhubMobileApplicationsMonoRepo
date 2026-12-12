package com.darhub.darhubpilot.ui.adapter

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.darhub.darhubpilot.ui.fragments.OrdersListFragment

class OrdersPagerAdapter(fragment: Fragment) : FragmentStateAdapter(fragment) {

    override fun getItemCount(): Int = 6

    override fun createFragment(position: Int): Fragment {
        return OrdersListFragment.newInstance(position)
    }
}