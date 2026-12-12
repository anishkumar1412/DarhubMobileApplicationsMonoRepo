package com.darhub.darhubfarmer.ui.home

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.VideoGuideModel
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup

class VideoGuideListFragment : Fragment(R.layout.fragment_video_guide_list) {

    private lateinit var appViewModel: AppViewModel
    private lateinit var adapter: VideoAdapter
    private var allVideos: List<VideoGuideModel> = emptyList()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        setupSearch(view)
        setupCategories(view)

        val rvVideos = view.findViewById<RecyclerView>(R.id.rvVideos)
        
        appViewModel.videoGuides.observe(viewLifecycleOwner) { videos ->
            allVideos = videos
            adapter = VideoAdapter(videos) { video ->
                openVideoDetail(video)
            }
            rvVideos.adapter = adapter
        }

        appViewModel.loadVideoGuides()
    }

    private fun setupSearch(view: View) {
        val layoutSearchBar = view.findViewById<View>(R.id.layoutSearchBar)
        val btnSearch = view.findViewById<View>(R.id.btnSearchVideos)
        val etSearch = view.findViewById<EditText>(R.id.etVideoSearch)
        val btnClear = view.findViewById<View>(R.id.btnClearSearch)

        btnSearch.setOnClickListener {
            if (layoutSearchBar.visibility == View.VISIBLE) {
                layoutSearchBar.visibility = View.GONE
                etSearch.setText("")
                applyFilters()
            } else {
                layoutSearchBar.visibility = View.VISIBLE
                etSearch.requestFocus()
                val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showSoftInput(etSearch, InputMethodManager.SHOW_IMPLICIT)
            }
        }

        etSearch.addTextChangedListener {
            applyFilters()
        }

        btnClear.setOnClickListener {
            etSearch.setText("")
        }
    }

    private fun setupCategories(view: View) {
        val chipGroup = view.findViewById<ChipGroup>(R.id.chipGroupCategories)
        chipGroup.setOnCheckedStateChangeListener { _, _ ->
            applyFilters()
        }
    }

    private fun applyFilters() {
        if (!::adapter.isInitialized) return

        val chipGroup = view?.findViewById<ChipGroup>(R.id.chipGroupCategories)
        val checkedId = chipGroup?.checkedChipId ?: View.NO_ID
        val category = if (checkedId != View.NO_ID) {
            chipGroup?.findViewById<Chip>(checkedId)?.text.toString()
        } else {
            getString(R.string.cat_all_videos)
        }

        val query = view?.findViewById<EditText>(R.id.etVideoSearch)?.text.toString().trim()

        val filteredList = allVideos.filter { video ->
            val matchesCategory = if (category == getString(R.string.cat_all_videos)) true else video.category.equals(category, ignoreCase = true)
            val matchesQuery = if (query.isNullOrEmpty()) true else (video.title.contains(query, ignoreCase = true) || video.description.contains(query, ignoreCase = true))
            
            matchesCategory && matchesQuery
        }
        
        adapter.updateList(filteredList)
    }

    private fun openVideoDetail(video: VideoGuideModel) {
        val detailFragment = VideoGuideDetailFragment.newInstance(video)
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, detailFragment)
            .addToBackStack("video_detail")
            .commit()
    }

    inner class VideoAdapter(
        private var list: List<VideoGuideModel>,
        private val onClick: (VideoGuideModel) -> Unit
    ) : RecyclerView.Adapter<VideoAdapter.VideoViewHolder>() {

        fun updateList(newList: List<VideoGuideModel>) {
            this.list = newList
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VideoViewHolder {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_video_guide_list, parent, false)
            return VideoViewHolder(v)
        }

        override fun onBindViewHolder(holder: VideoViewHolder, position: Int) {
            val item = list[position]
            holder.tvTitle.text = item.title
            holder.tvCategory.text = item.category
            holder.tvDesc.text = item.description
            holder.tvDuration.text = item.duration
            holder.tvViews.text = getString(R.string.format_views, item.views)
            holder.ivThumb.setImageResource(item.thumbResId)
            
            holder.tvFeaturedBadge.visibility = if (item.isFeatured) View.VISIBLE else View.GONE
            holder.dotDivider.visibility = if (item.isFeatured) View.VISIBLE else View.GONE

            holder.btnBookmark.setOnClickListener {
                Toast.makeText(requireContext(), "Video bookmarked!", Toast.LENGTH_SHORT).show()
            }

            holder.itemView.setOnClickListener { onClick(item) }
        }

        override fun getItemCount() = list.size

        inner class VideoViewHolder(v: View) : RecyclerView.ViewHolder(v) {
            val tvTitle: TextView = v.findViewById(R.id.tvTitle)
            val tvCategory: TextView = v.findViewById(R.id.tvCategory)
            val tvDesc: TextView = v.findViewById(R.id.tvDesc)
            val tvDuration: TextView = v.findViewById(R.id.tvDuration)
            val tvViews: TextView = v.findViewById(R.id.tvViews)
            val ivThumb: ImageView = v.findViewById(R.id.ivVideoThumb)
            val tvFeaturedBadge: TextView = v.findViewById(R.id.tvFeaturedBadge)
            val dotDivider: View = v.findViewById(R.id.dotDivider)
            val btnBookmark: ImageView = v.findViewById(R.id.btnBookmark)
        }
    }
}
