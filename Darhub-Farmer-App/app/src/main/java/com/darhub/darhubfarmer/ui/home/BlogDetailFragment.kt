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
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.BlogModel

import com.darhub.darhubfarmer.utils.getSerializableCompat

class BlogDetailFragment : Fragment(R.layout.fragment_blog_detail) {

    private var isBookmarked = false

    companion object {
        private const val ARG_BLOG = "arg_blog"

        fun newInstance(blog: BlogModel): BlogDetailFragment {
            val fragment = BlogDetailFragment()
            val args = Bundle()
            args.putSerializable(ARG_BLOG, blog)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val blog = arguments?.getSerializableCompat<BlogModel>(ARG_BLOG) ?: return

        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        setupActions(view, blog)

        view.findViewById<TextView>(R.id.tvTitle)?.text = blog.title
        view.findViewById<TextView>(R.id.tvCategory)?.text = blog.category
        view.findViewById<TextView>(R.id.tvDate)?.text = blog.date
        view.findViewById<TextView>(R.id.tvReadTime)?.text = getString(R.string.format_read_time, blog.readTime)
        view.findViewById<TextView>(R.id.tvHighlights)?.text = blog.highlights
        view.findViewById<TextView>(R.id.tvFullContent)?.text = blog.fullContent

        val layoutBenefits = view.findViewById<LinearLayout>(R.id.layoutBenefits)
        layoutBenefits?.let { layout ->
            layout.removeAllViews()
            blog.benefits.forEach { benefit ->
                val benefitView = LayoutInflater.from(requireContext()).inflate(R.layout.item_bullet_point, layout, false)
                benefitView.findViewById<TextView>(R.id.tvBulletText).text = benefit
                layout.addView(benefitView)
            }
        }
    }

    private fun setupActions(view: View, blog: BlogModel) {
        val btnBookmark = view.findViewById<ImageView>(R.id.btnBookmark)
        val btnShare = view.findViewById<ImageView>(R.id.btnShare)

        btnBookmark.setOnClickListener {
            isBookmarked = !isBookmarked
            if (isBookmarked) {
                btnBookmark.setImageResource(R.drawable.ic_saved_farm) // Using ic_saved_farm as a placeholder for filled bookmark
                btnBookmark.imageTintList = android.content.res.ColorStateList.valueOf(resources.getColor(R.color.brand_green, null))
                Toast.makeText(requireContext(), "Blog bookmarked successfully!", Toast.LENGTH_SHORT).show()
            } else {
                btnBookmark.setImageResource(R.drawable.ic_save)
                btnBookmark.imageTintList = android.content.res.ColorStateList.valueOf(resources.getColor(R.color.white, null))
                Toast.makeText(requireContext(), "Bookmark removed", Toast.LENGTH_SHORT).show()
            }
        }

        btnShare.setOnClickListener {
            val shareIntent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_SUBJECT, blog.title)
                putExtra(Intent.EXTRA_TEXT, "${blog.title}\n\nRead more on Darhub Farmer App!")
                type = "text/plain"
            }
            startActivity(Intent.createChooser(shareIntent, "Share Blog"))
        }
    }
}
