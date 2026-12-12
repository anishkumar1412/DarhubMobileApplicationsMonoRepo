package com.darhub.darhubfarmer.ui.home

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.BlogModel
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup

class BlogListFragment : Fragment(R.layout.fragment_blog_list) {

    private lateinit var appViewModel: AppViewModel
    private lateinit var adapter: BlogAdapter
    private var allBlogs: List<BlogModel> = emptyList()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        setupSearch(view)
        setupCategories(view)

        val rvBlogs = view.findViewById<RecyclerView>(R.id.rvBlogs)
        
        appViewModel.blogs.observe(viewLifecycleOwner) { blogs ->
            allBlogs = blogs
            adapter = BlogAdapter(blogs) { blog ->
                openBlogDetail(blog)
            }
            rvBlogs.adapter = adapter
        }

        appViewModel.loadBlogs()
    }

    private fun setupSearch(view: View) {
        val layoutSearchBar = view.findViewById<View>(R.id.layoutSearchBar)
        val btnSearch = view.findViewById<View>(R.id.btnSearchBlogs)
        val etSearch = view.findViewById<EditText>(R.id.etBlogSearch)
        val btnClear = view.findViewById<View>(R.id.btnClearSearch)

        btnSearch.setOnClickListener {
            if (layoutSearchBar.visibility == View.VISIBLE) {
                layoutSearchBar.visibility = View.GONE
                etSearch.setText("")
                applyFilters()
            } else {
                layoutSearchBar.visibility = View.VISIBLE
                etSearch.requestFocus()
                // Show keyboard automatically
                val imm = requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                imm.showSoftInput(etSearch, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
            }
        }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                applyFilters()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnClear.setOnClickListener {
            etSearch.setText("")
        }
    }

    private fun applyFilters() {
        if (!::adapter.isInitialized) return

        val chipGroup = view?.findViewById<ChipGroup>(R.id.chipGroupCategories)
        val checkedId = chipGroup?.checkedChipId ?: View.NO_ID
        val category = if (checkedId != View.NO_ID) {
            chipGroup?.findViewById<Chip>(checkedId)?.text.toString()
        } else {
            getString(R.string.cat_all)
        }

        val query = view?.findViewById<EditText>(R.id.etBlogSearch)?.text.toString().trim()

        val filteredList = allBlogs.filter { blog ->
            val matchesCategory = if (category == getString(R.string.cat_all)) true else blog.category.equals(category, ignoreCase = true)
            val matchesQuery = if (query.isEmpty()) true else (blog.title.contains(query, ignoreCase = true) || blog.description.contains(query, ignoreCase = true))
            
            matchesCategory && matchesQuery
        }
        
        adapter.updateList(filteredList)
    }

    private fun setupCategories(view: View) {
        val chipGroup = view.findViewById<ChipGroup>(R.id.chipGroupCategories)
        chipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            applyFilters()
        }
    }

    private fun openBlogDetail(blog: BlogModel) {
        val detailFragment = BlogDetailFragment.newInstance(blog)
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, detailFragment)
            .addToBackStack("blog_detail")
            .commit()
    }

    inner class BlogAdapter(
        private var list: List<BlogModel>,
        private val onClick: (BlogModel) -> Unit
    ) : RecyclerView.Adapter<BlogAdapter.BlogViewHolder>() {

        fun updateList(newList: List<BlogModel>) {
            this.list = newList
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BlogViewHolder {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_blog_list, parent, false)
            return BlogViewHolder(v)
        }

        override fun onBindViewHolder(holder: BlogViewHolder, position: Int) {
            val item = list[position]
            holder.tvTitle.text = item.title
            holder.tvCategory.text = item.category
            holder.tvDesc.text = item.description
            holder.tvDate.text = item.date
            holder.tvReadTime.text = getString(R.string.format_read_time, item.readTime)
            
            // Image loading logic would go here (e.g., Glide or Coil)
            
            holder.itemView.setOnClickListener { onClick(item) }
        }

        override fun getItemCount() = list.size

        inner class BlogViewHolder(v: View) : RecyclerView.ViewHolder(v) {
            val tvTitle: TextView = v.findViewById(R.id.tvBlogTitle)
            val tvCategory: TextView = v.findViewById(R.id.tvBlogCategory)
            val tvDesc: TextView = v.findViewById(R.id.tvBlogDesc)
            val tvDate: TextView = v.findViewById(R.id.tvBlogDate)
            val tvReadTime: TextView = v.findViewById(R.id.tvBlogReadTime)
            val ivThumb: ImageView = v.findViewById(R.id.ivBlogThumb)
        }
    }
}
