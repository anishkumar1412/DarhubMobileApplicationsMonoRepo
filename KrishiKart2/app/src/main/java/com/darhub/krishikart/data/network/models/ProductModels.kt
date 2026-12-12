package com.darhub.krishikart.data.network.models

import com.darhub.krishikart.data.model.ProductDetail
import com.darhub.krishikart.data.model.Specifications
import com.google.gson.annotations.SerializedName

/**
 * Single size variant item returned in product inventories array by Alkab's API.
 */
data class ProductInventoryItem(
    @SerializedName("id")
    val id: Int? = null,

    @SerializedName("size")
    val size: String? = null,

    @SerializedName(value = "price_per_unit", alternate = ["price", "unit_price"])
    val pricePerUnit: String? = null,

    @SerializedName(value = "mrp", alternate = ["old_price", "original_price", "max_price"])
    val mrp: String? = null,

    @SerializedName("quantity")
    val quantity: Int? = null
)

/**
 * Data model representing a single product item returned by Alkab's Product API.
 */
data class ApiProductItem(
    @SerializedName("id")
    val id: Int? = null,

    @SerializedName("product_id")
    val productId: String? = null,

    @SerializedName("name")
    val name: String? = null,

    @SerializedName("technical_content")
    val technicalContent: String? = null,

    @SerializedName("formulation")
    val formulation: String? = null,

    @SerializedName("chemical_group")
    val chemicalGroup: String? = null,

    @SerializedName("mode_of_action")
    val modeOfAction: String? = null,

    @SerializedName("shelf_life")
    val shelfLife: String? = null,

    @SerializedName("image")
    val image: String? = null,

    @SerializedName("min_price")
    val minPrice: String? = null,

    @SerializedName(value = "price", alternate = ["price_per_unit", "current_price"])
    val price: String? = null,

    @SerializedName(value = "mrp", alternate = ["old_price", "original_price", "max_price"])
    val mrp: String? = null,

    @SerializedName("default_size")
    val defaultSize: String? = null,

    @SerializedName("in_stock")
    val inStock: Boolean? = true,

    @SerializedName("inventories")
    val inventories: List<ProductInventoryItem>? = emptyList(),

    @SerializedName("is_active")
    val isActive: Boolean? = true,

    @SerializedName("discount")
    val discount: Boolean? = false,

    @SerializedName("has_discount")
    val hasDiscount: Boolean? = false,

    @SerializedName("created_on")
    val createdOn: String? = null
) {
    /**
     * Maps [ApiProductItem] from backend network response to UI [ProductDetail] model.
     * Uses strict backend prices without artificial mock multipliers.
     */
    fun toProductDetail(fallbackPrice: Double = 0.0): ProductDetail {
        val firstInv = inventories?.firstOrNull()

        // Parse exact selling price from backend
        val parsedPrice = minPrice?.toDoubleOrNull()
            ?: price?.toDoubleOrNull()
            ?: firstInv?.pricePerUnit?.toDoubleOrNull()
            ?: fallbackPrice

        // Parse MRP / old price strictly from backend
        val parsedMrp = mrp?.toDoubleOrNull()
            ?: firstInv?.mrp?.toDoubleOrNull()

        val validOldPrice = if (parsedMrp != null && parsedMrp > parsedPrice) parsedMrp else null
        val hasDisc = (validOldPrice != null) || (discount == true) || (hasDiscount == true)

        val computedDiscountPercent = if (validOldPrice != null && validOldPrice > 0) {
            (((validOldPrice - parsedPrice) / validOldPrice) * 100).toInt()
        } else 0

        return ProductDetail(
            id = productId ?: id?.toString() ?: "",
            name = name ?: "Unknown Product",
            category = chemicalGroup ?: "Agricultural Product",
            brand = formulation,
            price = parsedPrice,
            oldPrice = validOldPrice,
            discount = hasDisc,
            hasDiscount = hasDisc,
            discountPercentage = computedDiscountPercent,
            description = modeOfAction,
            inStock = inStock ?: isActive ?: true,
            stockQuantity = inventories?.sumOf { it.quantity ?: 0 } ?: 100,
            unit = defaultSize ?: formulation,
            rating = 4.5f,
            reviewCount = 50,
            imageUrls = if (!image.isNullOrEmpty()) listOf(image) else emptyList(),
            minPrice = minPrice,
            defaultSize = defaultSize,
            inventories = inventories ?: emptyList(),
            shelfLife = shelfLife,
            specifications = Specifications(
                activeIngredient = technicalContent,
                targetCrops = null,
                dosage = modeOfAction,
                shelfLife = shelfLife
            )
        )
    }
}

/**
 * Response model for GET /api/products/get-products
 */
data class GetAllProductsResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("count")
    val count: Int? = null,

    @SerializedName("data")
    val data: List<ApiProductItem>? = null,

    @SerializedName("error")
    val error: String? = null
)

/**
 * Response model for GET /api/products/get-product/:id
 */
data class GetSingleProductResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("data")
    val data: ApiProductItem? = null,

    @SerializedName("error")
    val error: String? = null
)

/**
 * Response model for GET /api/inventory/product/:product_id
 */
data class GetProductInventoryResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("data")
    val data: List<ProductInventoryItem>? = null,

    @SerializedName("error")
    val error: String? = null
)

/**
 * Request payload for POST /api/products/filter-products
 */
data class FilterProductsRequest(
    @SerializedName("category")
    val category: String? = null,

    @SerializedName("sub_category")
    val subCategory: String? = null,

    @SerializedName("search")
    val search: String? = null,

    @SerializedName("page")
    val page: Int? = 1,

    @SerializedName("page_size")
    val pageSize: Int? = 10,

    @SerializedName("order_by")
    val orderBy: String? = "id",

    @SerializedName("order_type")
    val orderType: String? = "ASC"
)

/**
 * Response model for POST /api/products/filter-products
 */
data class FilterProductsResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("total")
    val total: Int? = null,

    @SerializedName("page")
    val page: Int? = null,

    @SerializedName("page_size")
    val pageSize: Int? = null,

    @SerializedName("count")
    val count: Int? = null,

    @SerializedName("data")
    val data: List<ApiProductItem>? = null,

    @SerializedName("error")
    val error: String? = null
)
