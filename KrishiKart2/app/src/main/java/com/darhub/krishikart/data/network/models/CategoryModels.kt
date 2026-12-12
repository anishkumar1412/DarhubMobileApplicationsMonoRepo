package com.darhub.krishikart.data.network.models

import com.google.gson.annotations.SerializedName

data class CategoryResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("count") val count: Int,
    @SerializedName("data") val data: List<CategoryData>
)

data class CategoryData(
    @SerializedName("id") val id: Int,
    @SerializedName("category_id") val categoryId: String?,
    @SerializedName("name") val name: String,
    @SerializedName("description") val description: String?,
    @SerializedName("icon") val icon: String?,
    @SerializedName("image") val image: String?,
    @SerializedName("image_public_id") val imagePublicId: String?,
    @SerializedName("subcategories") val subcategories: List<String>?,
    @SerializedName("status") val status: String?,
    @SerializedName("sort_order") val sortOrder: Int?,
    @SerializedName("is_active") val isActive: Boolean?,
    @SerializedName("created_on") val createdOn: String?,
    @SerializedName("created_by") val createdBy: String?,
    @SerializedName("modified_on") val modifiedOn: String?,
    @SerializedName("modified_by") val modifiedBy: String?,
    @SerializedName("createdAt") val createdAt: String?,
    @SerializedName("updatedAt") val updatedAt: String?,
    @SerializedName("products_count") val productsCount: Int?,
    @SerializedName("products") val products: Int?
)
