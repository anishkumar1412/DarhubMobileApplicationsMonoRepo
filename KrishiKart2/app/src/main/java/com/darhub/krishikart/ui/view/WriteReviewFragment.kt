package com.darhub.krishikart.ui.view

import android.app.Dialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.ui.util.ProductImageMapper

class WriteReviewFragment : Fragment() {

    private var currentRating: Int = 5
    private val selectedTags = mutableSetOf("Effective", "Good Quality", "Easy to Use", "Value for Money")

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_write_review, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupProductInfo(view)
        setupStarRating(view)
        setupTextCounter(view)
        setupPhotoPickers(view)
        setupQuickTags(view)
        setupClickListeners(view)
    }

    private fun setupProductInfo(view: View) {
        val nameArg = arguments?.getString("productName")
        val imageArg = arguments?.getInt("productImage", 0) ?: 0

        val productName: String = if (!nameArg.isNullOrEmpty()) nameArg else "Organic Neem Oil 500ml"
        val mappedImage = if (imageArg != 0) imageArg else ProductImageMapper.getImageResForProduct(productName)

        view.findViewById<TextView>(R.id.tvReviewProductName)?.text = productName
        view.findViewById<ImageView>(R.id.ivReviewProductImage)?.setImageResource(mappedImage)
    }

    private fun setupStarRating(view: View) {
        val stars = listOf(
            view.findViewById<ImageView>(R.id.ivStar1),
            view.findViewById<ImageView>(R.id.ivStar2),
            view.findViewById<ImageView>(R.id.ivStar3),
            view.findViewById<ImageView>(R.id.ivStar4),
            view.findViewById<ImageView>(R.id.ivStar5)
        )

        val ratingBadge = view.findViewById<TextView>(R.id.tvRatingBadge)

        fun updateRatingUI(rating: Int) {
            currentRating = rating
            stars.forEachIndexed { index, starImageView ->
                if (index < rating) {
                    starImageView?.setImageResource(R.drawable.ic_star_filled)
                } else {
                    starImageView?.setImageResource(R.drawable.ic_star_outline)
                }
            }

            ratingBadge?.text = when (rating) {
                5 -> "5.0 Excellent"
                4 -> "4.0 Good"
                3 -> "3.0 Average"
                2 -> "2.0 Poor"
                else -> "1.0 Very Bad"
            }
        }

        stars.forEachIndexed { index, starImageView ->
            starImageView?.setOnClickListener {
                updateRatingUI(index + 1)
            }
        }

        updateRatingUI(5)
    }

    private fun setupTextCounter(view: View) {
        val etReviewText = view.findViewById<EditText>(R.id.etReviewText)
        val tvCharCount = view.findViewById<TextView>(R.id.tvCharCount)

        etReviewText?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val len = s?.length ?: 0
                tvCharCount?.text = "$len/500"
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setupPhotoPickers(view: View) {
        view.findViewById<View>(R.id.btnTakePhoto)?.setOnClickListener {
            Toast.makeText(requireContext(), "Opening Camera to take photo...", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.btnChooseGallery)?.setOnClickListener {
            Toast.makeText(requireContext(), "Opening Gallery to choose photos...", Toast.LENGTH_SHORT).show()
        }

        listOf(R.id.btnPhotoSlot3, R.id.btnPhotoSlot4, R.id.btnPhotoSlot5).forEach { id ->
            view.findViewById<View>(id)?.setOnClickListener {
                Toast.makeText(requireContext(), "Add additional photo slot clicked", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupQuickTags(view: View) {
        data class TagItem(
            val containerId: Int,
            val iconId: Int,
            val textId: Int,
            val name: String
        )

        val tags = listOf(
            TagItem(R.id.chipEffective, R.id.ivIconEffective, R.id.tvTextEffective, "Effective"),
            TagItem(R.id.chipGoodQuality, R.id.ivIconGoodQuality, R.id.tvTextGoodQuality, "Good Quality"),
            TagItem(R.id.chipEasyToUse, R.id.ivIconEasyToUse, R.id.tvTextEasyToUse, "Easy to Use"),
            TagItem(R.id.chipValueForMoney, R.id.tvIconValueForMoney, R.id.tvTextValueForMoney, "Value for Money")
        )

        fun updateTagUI(tag: TagItem) {
            val container = view.findViewById<View>(tag.containerId)
            val icon = view.findViewById<View>(tag.iconId)
            val text = view.findViewById<TextView>(tag.textId)

            val isSelected = selectedTags.contains(tag.name)

            if (isSelected) {
                container?.setBackgroundResource(R.drawable.bg_tag_chip_selected)
                if (icon is ImageView) {
                    icon.imageTintList = ColorStateList.valueOf(Color.parseColor("#00823B"))
                } else if (icon is TextView) {
                    icon.setTextColor(Color.parseColor("#00823B"))
                }
                text?.setTextColor(Color.parseColor("#00823B"))
            } else {
                container?.setBackgroundResource(R.drawable.bg_tag_chip_unselected)
                if (icon is ImageView) {
                    icon.imageTintList = ColorStateList.valueOf(Color.parseColor("#757575"))
                } else if (icon is TextView) {
                    icon.setTextColor(Color.parseColor("#757575"))
                }
                text?.setTextColor(Color.parseColor("#757575"))
            }
        }

        tags.forEach { tag ->
            updateTagUI(tag)
            view.findViewById<View>(tag.containerId)?.setOnClickListener {
                if (selectedTags.contains(tag.name)) {
                    selectedTags.remove(tag.name)
                } else {
                    selectedTags.add(tag.name)
                }
                updateTagUI(tag)
            }
        }
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            findNavController().popBackStack()
        }

        view.findViewById<View>(R.id.btnSubmitReview)?.setOnClickListener {
            showReviewSubmittedDialog()
        }
    }

    private fun showReviewSubmittedDialog() {
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.layout_dialog_review_submitted_success)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.setCancelable(true)

        val btnContinue = dialog.findViewById<View>(R.id.btnContinueShopping)
        btnContinue?.setOnClickListener {
            dialog.dismiss()
            findNavController().popBackStack()
        }

        dialog.show()
    }
}
