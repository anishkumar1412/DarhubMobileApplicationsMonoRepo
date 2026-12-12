package com.darhub.krishikart.data.model

import com.darhub.krishikart.data.network.models.ProductInventoryItem
import com.google.gson.annotations.SerializedName

data class ProductDetail(
    @SerializedName("id")
    val id: String,

    @SerializedName("name")
    val name: String,

    @SerializedName("category")
    val category: String,

    @SerializedName("brand")
    val brand: String? = null,

    @SerializedName("price")
    val price: Double,

    @SerializedName("old_price")
    val oldPrice: Double? = null,

    @SerializedName("min_price")
    val minPrice: String? = null,

    @SerializedName("default_size")
    val defaultSize: String? = null,

    @SerializedName("inventories")
    val inventories: List<ProductInventoryItem> = emptyList(),

    @SerializedName("discount")
    val discount: Boolean = false,

    @SerializedName("has_discount")
    val hasDiscount: Boolean = false,

    @SerializedName("discount_percentage")
    val discountPercentage: Int? = 0,

    @SerializedName("description")
    val description: String? = null,

    @SerializedName("in_stock")
    val inStock: Boolean = true,

    @SerializedName("stock_quantity")
    val stockQuantity: Int = 0,

    @SerializedName("unit")
    val unit: String? = null,

    @SerializedName("rating")
    val rating: Float? = 0.0f,

    @SerializedName("review_count")
    val reviewCount: Int? = 0,

    @SerializedName("image_urls")
    val imageUrls: List<String> = emptyList(),

    @SerializedName("shelf_life")
    val shelfLife: String? = null,

    @SerializedName("specifications")
    val specifications: Specifications? = null,
)

data class Specifications(
    @SerializedName("active_ingredient")
    val activeIngredient: String? = null,

    @SerializedName("target_crops")
    val targetCrops: List<String>? = null,

    @SerializedName("dosage")
    val dosage: String? = null,

    @SerializedName("shelf_life")
    val shelfLife: String? = null,
)
