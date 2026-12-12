package com.darhub.krishikart.data.repository

import com.darhub.krishikart.data.model.ProductDetail
import com.darhub.krishikart.data.network.RetrofitClient
import com.darhub.krishikart.data.network.models.CancelOrderRequest
import com.darhub.krishikart.data.network.models.CreateOrderRequest
import com.darhub.krishikart.data.network.models.FilterProductsRequest

class MainRepository {
    private val apiService = RetrofitClient.instance

    companion object {
        var currentFarmerFirstName: String = ""
        var currentFarmerLastName: String = ""
        var currentFarmerPhone: String = ""
        var cachedBackendProducts: List<ProductDetail>? = null
    }

    suspend fun getProducts() = apiService.getProducts()

    // --- Alkab Product API Methods ---
    suspend fun getAllProducts() = apiService.getAllProducts()

    suspend fun getProductById(id: String) = apiService.getProductById(id)

    suspend fun filterProducts(request: FilterProductsRequest) = apiService.filterProducts(request)

    suspend fun getProductInventory(productId: String) = apiService.getProductInventory(productId)

    // --- Alkab Order API Methods ---
    suspend fun createOrder(token: String, request: CreateOrderRequest) =
        apiService.createOrder(token, request)

    suspend fun getMyOrders(token: String) =
        apiService.getMyOrders(token)

    suspend fun cancelOrder(token: String, orderId: String, reason: String) =
        apiService.cancelOrder(token, orderId, CancelOrderRequest(reason))

    // --- Tracking API Methods ---
    suspend fun trackFullOrder(token: String, orderId: String) =
        apiService.trackFullOrder(token, orderId)

    suspend fun trackSpecificOrderItem(token: String, orderId: String, orderItemId: Int) =
        apiService.trackSpecificOrderItem(token, orderId, orderItemId)

    suspend fun trackAlternativeOrder(token: String, orderId: String) =
        apiService.trackAlternativeOrder(token, orderId)

    // --- Category API Methods ---
    suspend fun getCategories() = apiService.getCategories()

    // --- Crop & Disease API Methods ---
    suspend fun getCrops(search: String? = null) = apiService.getCrops(search)
    suspend fun getCropDiseases(cropId: Int) = apiService.getCropDiseases(cropId)
    suspend fun getDiseaseDetails(cropId: Int, diseaseId: Int) = apiService.getDiseaseDetails(cropId, diseaseId)
    suspend fun getDiseaseDetailsByCropDiseaseId(cropDiseaseId: Int) = apiService.getDiseaseDetailsByCropDiseaseId(cropDiseaseId)
}
