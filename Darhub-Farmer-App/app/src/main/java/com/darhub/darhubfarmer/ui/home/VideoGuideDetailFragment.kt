package com.darhub.darhubfarmer.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.VideoGuideModel
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel

import com.darhub.darhubfarmer.utils.getSerializableCompat

class VideoGuideDetailFragment : Fragment(R.layout.fragment_video_guide_detail) {

    private lateinit var appViewModel: AppViewModel
    private var isBookmarked = false

    companion object {
        private const val ARG_VIDEO = "arg_video"

        fun newInstance(video: VideoGuideModel): VideoGuideDetailFragment {
            val fragment = VideoGuideDetailFragment()
            val args = Bundle()
            args.putSerializable(ARG_VIDEO, video)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        val video = arguments?.getSerializableCompat<VideoGuideModel>(ARG_VIDEO) ?: return

        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        setupDetails(view, video)
        setupActions(view, video)
        setupRelatedVideos(view)
    }

    private fun setupDetails(view: View, video: VideoGuideModel) {
        view.findViewById<ImageView>(R.id.ivVideoThumb)?.setImageResource(video.thumbResId)
        view.findViewById<TextView>(R.id.tvTitle)?.text = video.title
        view.findViewById<TextView>(R.id.tvCategory)?.text = video.category
        view.findViewById<TextView>(R.id.tvDate)?.text = video.date
        view.findViewById<TextView>(R.id.tvDuration)?.text = video.duration
        view.findViewById<TextView>(R.id.tvViews)?.text = getString(R.string.format_views, video.views)
        view.findViewById<TextView>(R.id.tvFullReadTime)?.text = getString(R.string.format_duration_detail, video.durationMin, video.durationSec)
        view.findViewById<TextView>(R.id.tvShortDesc)?.text = video.description
        view.findViewById<TextView>(R.id.tvAbout)?.text = video.about

        view.findViewById<View>(R.id.tvFeaturedBadge)?.visibility = if (video.isFeatured) View.VISIBLE else View.GONE

        val layoutLearn = view.findViewById<LinearLayout>(R.id.layoutLearnPoints)
        layoutLearn?.let { layout ->
            layout.removeAllViews()
            video.learnPoints.forEach { point ->
                val pointView = LayoutInflater.from(requireContext()).inflate(R.layout.item_bullet_point, layout, false)
                pointView.findViewById<TextView>(R.id.tvBulletText).text = point
                layout.addView(pointView)
            }
        }
    }

    private fun setupActions(view: View, video: VideoGuideModel) {
        val btnBookmark = view.findViewById<ImageView>(R.id.btnBookmark)
        val btnShare = view.findViewById<ImageView>(R.id.btnShare)

        btnBookmark.setOnClickListener {
            isBookmarked = !isBookmarked
            if (isBookmarked) {
                btnBookmark.setImageResource(R.drawable.ic_saved_farm)
                btnBookmark.imageTintList = android.content.res.ColorStateList.valueOf(resources.getColor(R.color.brand_green, null))
                Toast.makeText(requireContext(), "Video bookmarked!", Toast.LENGTH_SHORT).show()
            } else {
                btnBookmark.setImageResource(R.drawable.ic_save)
                btnBookmark.imageTintList = android.content.res.ColorStateList.valueOf(resources.getColor(R.color.white, null))
            }
        }

        btnShare.setOnClickListener {
            val shareIntent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, "Watch this video guide: ${video.title}\n${video.videoUrl}")
                type = "text/plain"
            }
            startActivity(Intent.createChooser(shareIntent, "Share Video"))
        }

        view.findViewById<View>(R.id.btnPlayVideo).setOnClickListener {
            Toast.makeText(requireContext(), "Playing video: ${video.title}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupRelatedVideos(view: View) {
        val rvRelated = view.findViewById<RecyclerView>(R.id.rvRelatedVideos)
        appViewModel.videoGuides.observe(viewLifecycleOwner) { videos ->
            rvRelated.adapter = RelatedVideosAdapter(videos) { item ->
                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragmentContainer, newInstance(item))
                    .addToBackStack(null)
                    .commit()
            }
        }
    }

    inner class RelatedVideosAdapter(
        private val list: List<VideoGuideModel>,
        private val onClick: (VideoGuideModel) -> Unit
    ) : RecyclerView.Adapter<RelatedVideosAdapter.VH>() {
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_video_guide, parent, false)
            return VH(v)
        }
        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = list[position]
            holder.tv.text = item.title
            holder.iv.setImageResource(item.thumbResId)
            holder.itemView.setOnClickListener { onClick(item) }
        }
        override fun getItemCount() = list.size
        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val tv: TextView = v.findViewById(R.id.tvVideoTitle)
            val iv: ImageView = v.findViewById(R.id.ivVideoThumb)
        }
    }
}
