package com.darhub.krishikart.ui.util

import android.view.ViewGroup
import android.widget.ImageView
import com.bumptech.glide.Glide
import com.darhub.krishikart.R
import com.darhub.krishikart.data.repository.MainRepository

object ProductImageMapper {

    fun formatImageUrl(imageUrl: String?): String? {
        if (imageUrl.isNullOrBlank()) return null
        var url = imageUrl.trim()
        if (url.contains("localhost:5000") || url.contains("127.0.0.1:5000") || url.contains("10.0.2.2:5000") || url.contains("139.59.28.202:5000") || url.contains("krishikart-c9zm.onrender.com")) {
            url = url.replace("http://localhost:5000/", "")
                     .replace("https://localhost:5000/", "")
                     .replace("http://127.0.0.1:5000/", "")
                     .replace("https://127.0.0.1:5000/", "")
                     .replace("http://10.0.2.2:5000/", "")
                     .replace("https://10.0.2.2:5000/", "")
                     .replace("http://139.59.28.202:5000/", "")
                     .replace("https://139.59.28.202:5000/", "")
                     .replace("https://krishikart-c9zm.onrender.com/", "")
        }
        return if (url.startsWith("http://") || url.startsWith("https://")) {
            url
        } else {
            "http://139.59.28.202:5000/" + url.removePrefix("/")
        }
    }

    /**
     * Loads the product image into the ImageView using Glide if a backend URL is available.
     * Uses neutral grey background as placeholder so no fake mock product images appear while loading.
     */
    fun loadProductImage(
        imageView: ImageView,
        imageUrl: String?,
        imageResId: Int = 0,
        productName: String = ""
    ) {
        val resolvedImageUrl = imageUrl?.takeIf { !it.isBlank() }
            ?: MainRepository.cachedBackendProducts?.find { it.name.equals(productName, ignoreCase = true) }?.imageUrls?.firstOrNull()

        val specificRes = getSpecificImageResForProduct(productName)
        val fallbackImg = if (imageResId != 0) imageResId else specificRes

        val fullUrl = formatImageUrl(resolvedImageUrl)
        if (!fullUrl.isNullOrBlank()) {
            Glide.with(imageView.context)
                .load(fullUrl)
                .placeholder(if (fallbackImg != 0) fallbackImg else R.color.divider_gray)
                .error(if (fallbackImg != 0) fallbackImg else R.color.divider_gray)
                .into(imageView)
        } else {
            if (fallbackImg != 0) {
                imageView.setImageResource(fallbackImg)
            } else {
                imageView.setImageResource(R.color.divider_gray)
            }
        }
    }

    /**
     * Helper to find the main Product ImageView inside product card's top RelativeLayout
     */
    fun findProductImageView(relativeLayout: ViewGroup?): ImageView? {
        if (relativeLayout == null) return null
        val imageViews = (0 until relativeLayout.childCount)
            .mapNotNull { relativeLayout.getChildAt(it) as? ImageView }
        return imageViews.firstOrNull { it.layoutParams.width == ViewGroup.LayoutParams.MATCH_PARENT }
            ?: imageViews.lastOrNull()
    }

    /**
     * Returns a specific drawable resource ONLY if the product name contains a known keyword.
     * Returns 0 if there is no specific match, preventing random mock images from showing up for backend products!
     */
    fun getSpecificImageResForProduct(productName: String): Int {
        if (productName.isBlank()) return 0
        val name = productName.lowercase()
        return when {
            name.contains("emamectin") -> R.drawable.img_emamectin
            name.contains("chlorpyrifos") -> R.drawable.img_chlorpyrifos
            name.contains("cypermethrin") -> R.drawable.img_cypermethrin
            name.contains("thiamethoxam") -> R.drawable.img_thiamethoxam
            name.contains("acephate") -> R.drawable.img_acephate
            name.contains("fipronil") -> R.drawable.img_fipronil
            name.contains("mancozeb") || name.contains("hexa") -> R.drawable.img_fungicides
            name.contains("pretilachlor") || name.contains("glyphosate") -> R.drawable.img_glyphosate
            name.contains("vermicompost") -> R.drawable.img_vermicompost_organic
            name.contains("organic manure") -> R.drawable.img_organic_manure
            name.contains("neem cake") -> R.drawable.img_neem_cake_powder
            name.contains("cow dung") -> R.drawable.img_cow_dung_manure
            name.contains("bio fertilizer") || name.contains("biofertilizer") -> R.drawable.img_bio_fertilizer
            name.contains("npk") -> R.drawable.img_npk
            name.contains("dap") -> R.drawable.img_dap
            name.contains("urea") -> R.drawable.img_urea
            name.contains("potash") -> R.drawable.img_mop
            name.contains("zinc") -> R.drawable.img_zinc
            name.contains("paddy seed") || name.contains("paddy seeds") -> R.drawable.img_paddy_seed
            name.contains("tomato seed") || name.contains("tomato seeds") -> R.drawable.img_tomato_seeds
            name.contains("chilli seed") || name.contains("chilli seeds") -> R.drawable.img_chilli_seeds
            name.contains("cotton seed") || name.contains("cotton seeds") -> R.drawable.img_cotton_seeds
            name.contains("maize seed") || name.contains("maize seeds") -> R.drawable.img_maize_seeds
            name.contains("brinjal seed") || name.contains("brinjal seeds") -> R.drawable.img_brinjal_seeds
            name.contains("seaweed") -> R.drawable.img_seaweed
            name.contains("humic") -> R.drawable.img_humic_acid
            name.contains("amino") -> R.drawable.img_amino
            name.contains("power sprayer") -> R.drawable.img_power_sprayer
            name.contains("submersible") -> R.drawable.img_submersible_water_pump
            name.contains("tractor") -> R.drawable.img_mini_tractor
            name.contains("tiller") -> R.drawable.img_power_tiller
            name.contains("drip irrigation") -> R.drawable.img_drip_irrigation_kit
            else -> 0
        }
    }

    fun getImageResForProduct(productName: String): Int {
        val specific = getSpecificImageResForProduct(productName)
        return if (specific != 0) specific else R.drawable.img_paddy_seed
    }

    /**
     * Returns crop specific drawable image resource based on crop name.
     */
    fun getCropImageRes(cropName: String): Int {
        if (cropName.isBlank()) return R.drawable.img_rice
        val name = cropName.lowercase().trim()
        return when {
            name.contains("brinjal") || name.contains("baingan") -> R.drawable.img_brinjal
            name.contains("chilli") || name.contains("chili") || name.contains("mirchi") -> R.drawable.img_chili
            name.contains("cabbage") || name.contains("cobbage") || name.contains("gobi") -> R.drawable.img_cabbage
            name.contains("cotton") || name.contains("kapas") -> R.drawable.img_cotton
            name.contains("cucumber") || name.contains("kheera") -> R.drawable.img_cucumber
            name.contains("gehu") || name.contains("wheat") -> R.drawable.img_rice
            name.contains("groundnut") || name.contains("peanut") || name.contains("mungfali") -> R.drawable.img_groundnut
            name.contains("maize") || name.contains("corn") || name.contains("makka") -> R.drawable.img_maize
            name.contains("mustard") || name.contains("sarson") -> R.drawable.img_mustard
            name.contains("onion") || name.contains("pyaz") -> R.drawable.img_onion
            name.contains("paddy") || name.contains("rice") || name.contains("dhan") -> R.drawable.img_rice
            name.contains("potato") || name.contains("aalu") || name.contains("aloo") -> R.drawable.img_potato
            name.contains("sugarcane") || name.contains("ganna") -> R.drawable.img_sugarcane
            name.contains("tomato") || name.contains("tamatar") -> R.drawable.img_tomato
            else -> R.drawable.img_rice
        }
    }

    /**
     * Returns specific disease image drawable resource based on disease name.
     */
    fun getDiseaseImageRes(diseaseName: String): Int {
        if (diseaseName.isBlank()) return 0
        val name = diseaseName.lowercase().trim()
        return when {
            name.contains("armyworm") || name.contains("army worm") -> R.drawable.img_rice_armyworm
            name.contains("weed") || name.contains("broad leaves") || name.contains("board leaves") -> R.drawable.img_board_leaves_weed
            name.contains("thrip") -> R.drawable.img_thrips
            name.contains("brown plant hopper") || name.contains("plant hopper") || name.contains("brwon") || name.contains("hopper") -> R.drawable.img_brown_plant_hopper
            name.contains("hispa") -> R.drawable.img_rice_hispa
            name.contains("stem borer") || name.contains("borer") -> R.drawable.img_stem_borer
            name.contains("bacterial") -> R.drawable.img_bacterial_leaf_blight
            name.contains("neck blast") -> R.drawable.img_neck_blast
            name.contains("leaf blast") || name.contains("blast") -> R.drawable.img_leaf_blast
            name.contains("sheath rot") -> R.drawable.img_sheath_rot
            name.contains("sheath blight") || name.contains("sheath") -> R.drawable.img_sheath_blight
            name.contains("rust") -> R.drawable.img_brown_rust
            name.contains("snail") -> R.drawable.img_golden_apple_snail
            name.contains("mite") -> R.drawable.img_rice_mite
            name.contains("nitrogen") -> R.drawable.img_nitrogen_deficinecy
            name.contains("potassium") -> R.drawable.img_potassium_deficiency
            else -> 0
        }
    }
}
