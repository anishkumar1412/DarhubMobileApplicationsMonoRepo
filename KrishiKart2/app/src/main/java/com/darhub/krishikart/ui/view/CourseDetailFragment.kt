package com.darhub.krishikart.ui.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.FragmentCourseDetailBinding
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory

class CourseDetailFragment : Fragment() {

    private var _binding: FragmentCourseDetailBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: MainViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCourseDetailBinding.inflate(inflater, container, false)
        val repository = MainRepository()
        val factory = ViewModelFactory(repository)
        viewModel = ViewModelProvider(requireActivity(), factory).get(MainViewModel::class.java)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupHeader()
        setupClickListeners()
    }

    private fun setupHeader() {
        val headerView = binding.root.findViewById<View>(R.id.headerActions)
        HeaderHandler.setupHeader(this, headerView, viewModel)
        
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }
    }

    enum class CourseTab {
        OVERVIEW, CURRICULUM, INSTRUCTOR, REVIEWS
    }

    private fun setupClickListeners() {
        binding.tabOverview.setOnClickListener {
            selectTab(CourseTab.OVERVIEW)
        }

        binding.tabCurriculum.setOnClickListener {
            selectTab(CourseTab.CURRICULUM)
        }

        binding.tabInstructor.setOnClickListener {
            selectTab(CourseTab.INSTRUCTOR)
        }

        binding.tabReviews.setOnClickListener {
            selectTab(CourseTab.REVIEWS)
        }
    }

    private fun selectTab(tab: CourseTab) {
        binding.overviewContainer.visibility = if (tab == CourseTab.OVERVIEW) View.VISIBLE else View.GONE
        binding.curriculumContainer.visibility = if (tab == CourseTab.CURRICULUM) View.VISIBLE else View.GONE
        binding.instructorContainer.visibility = if (tab == CourseTab.INSTRUCTOR) View.VISIBLE else View.GONE
        binding.reviewsContainer.visibility = if (tab == CourseTab.REVIEWS) View.VISIBLE else View.GONE

        val primaryGreen = resources.getColor(R.color.primary_green, null)
        val textGray = resources.getColor(R.color.text_gray, null)

        binding.tvTabOverview.setTextColor(if (tab == CourseTab.OVERVIEW) primaryGreen else textGray)
        binding.tvTabOverview.typeface = if (tab == CourseTab.OVERVIEW) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
        binding.indicatorOverview.visibility = if (tab == CourseTab.OVERVIEW) View.VISIBLE else View.GONE

        binding.tvTabCurriculum.setTextColor(if (tab == CourseTab.CURRICULUM) primaryGreen else textGray)
        binding.tvTabCurriculum.typeface = if (tab == CourseTab.CURRICULUM) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
        binding.indicatorCurriculum.visibility = if (tab == CourseTab.CURRICULUM) View.VISIBLE else View.GONE

        binding.tvTabInstructor.setTextColor(if (tab == CourseTab.INSTRUCTOR) primaryGreen else textGray)
        binding.tvTabInstructor.typeface = if (tab == CourseTab.INSTRUCTOR) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
        binding.indicatorInstructor.visibility = if (tab == CourseTab.INSTRUCTOR) View.VISIBLE else View.GONE

        binding.tvTabReviews.setTextColor(if (tab == CourseTab.REVIEWS) primaryGreen else textGray)
        binding.tvTabReviews.typeface = if (tab == CourseTab.REVIEWS) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
        binding.indicatorReviews.visibility = if (tab == CourseTab.REVIEWS) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
