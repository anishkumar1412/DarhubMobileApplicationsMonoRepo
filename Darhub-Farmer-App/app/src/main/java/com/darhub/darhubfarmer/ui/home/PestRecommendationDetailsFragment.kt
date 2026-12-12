package com.darhub.darhubfarmer.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.Toast
import com.darhub.darhubfarmer.R
import androidx.fragment.app.Fragment
import com.darhub.darhubfarmer.ui.fragments.contact.LiveChatFragment
import com.google.android.material.button.MaterialButton

class PestRecommendationDetailsFragment : Fragment() {

    private lateinit var btnBack: ImageButton
    private lateinit var btnNotifications: ImageButton
    private lateinit var btnDownload: MaterialButton
    private lateinit var btnAddCalendar: MaterialButton
    private lateinit var btnContactSupport: MaterialButton

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_pest_recommendation_details, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViews(view)
        setupClickListeners()
    }

    private fun initViews(view: View) {
        btnBack = view.findViewById(R.id.btnBack)
        btnNotifications = view.findViewById(R.id.btnNotifications)
        btnDownload = view.findViewById(R.id.btnDownload)
        btnAddCalendar = view.findViewById(R.id.btnAddCalendar)
        btnContactSupport = view.findViewById(R.id.btnContactSupport)
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        btnNotifications.setOnClickListener {
            Toast.makeText(requireContext(), "Opening Notifications...", Toast.LENGTH_SHORT).show()
        }

        btnDownload.setOnClickListener {
            Toast.makeText(requireContext(), "Downloading Pest Management Guide...", Toast.LENGTH_SHORT).show()
        }

        btnAddCalendar.setOnClickListener {
            Toast.makeText(requireContext(), "Adding Task to Calendar...", Toast.LENGTH_SHORT).show()
        }

        btnContactSupport.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, LiveChatFragment())
                .addToBackStack(null)
                .commit()
        }
    }
}