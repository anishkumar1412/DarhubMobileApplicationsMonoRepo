package com.darhub.krishikart.data.network.models

import com.google.gson.annotations.SerializedName

data class CropsResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("count") val count: Int,
    @SerializedName("data") val data: List<CropItem>
)

data class CropItem(
    @SerializedName("id") val id: Int,
    @SerializedName("crop_name") val cropName: String,
    @SerializedName("image") val image: String?,
    @SerializedName("image_public_id") val imagePublicId: String?,
    @SerializedName("is_active") val isActive: Boolean?,
    @SerializedName("created_on") val createdOn: String?,
    @SerializedName("diseases_count") val diseasesCount: Int?
)

data class CropDiseasesResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("crop") val crop: CropItem?,
    @SerializedName("count") val count: Int,
    @SerializedName("diseases") val diseases: List<CropDiseaseItem>
)

data class CropDiseaseItem(
    @SerializedName("crop_disease_id") val cropDiseaseId: Int,
    @SerializedName("disease_id") val diseaseId: Int,
    @SerializedName("disease_name") val diseaseName: String,
    @SerializedName("description") val description: String?,
    @SerializedName("image") val image: String?,
    @SerializedName("disease_category") val diseaseCategory: String?,
    @SerializedName("details") val details: DiseaseDetails?
)

data class DiseaseDetails(
    @SerializedName("id") val id: Int,
    @SerializedName("master_disease_id") val masterDiseaseId: Int?,
    @SerializedName("best_time") val bestTime: String?,
    @SerializedName("damage_stage") val damageStage: String?,
    @SerializedName("season") val season: String?,
    @SerializedName("economic_threshold") val economicThreshold: String?,
    @SerializedName("soil_type") val soilType: String?,
    @SerializedName("ph_range") val phRange: String?
)

data class DiseaseDetailResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("crop_disease_id") val cropDiseaseId: Int?,
    @SerializedName("crop") val crop: CropItem?,
    @SerializedName("disease") val disease: DiseaseInfo?,
    @SerializedName("details") val details: DiseaseDetails?,
    @SerializedName("recommended_products") val recommendedProducts: List<RecommendedProductItem>?
)

data class DiseaseInfo(
    @SerializedName("id") val id: Int,
    @SerializedName("disease_name") val diseaseName: String,
    @SerializedName("description") val description: String?,
    @SerializedName("image") val image: String?,
    @SerializedName("disease_category") val diseaseCategory: String?
)

data class RecommendedProductItem(
    @SerializedName("id") val id: Int,
    @SerializedName("product_id") val productId: String?,
    @SerializedName("name") val name: String,
    @SerializedName("category") val category: String?,
    @SerializedName("sub_category") val subCategory: String?,
    @SerializedName("image") val image: String?,
    @SerializedName("min_price") val minPrice: String?,
    @SerializedName("default_size") val defaultSize: String?,
    @SerializedName("in_stock") val inStock: Boolean?,
    @SerializedName("inventories") val inventories: List<ProductInventoryItem>?
)
