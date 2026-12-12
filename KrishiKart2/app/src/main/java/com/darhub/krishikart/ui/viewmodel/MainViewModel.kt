package com.darhub.krishikart.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.map
import androidx.lifecycle.viewModelScope
import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.CartItem
import com.darhub.krishikart.data.model.Order
import com.darhub.krishikart.data.model.OrderStatus
import com.darhub.krishikart.data.model.ProductDetail
import com.darhub.krishikart.data.model.WishlistItem
import com.darhub.krishikart.data.network.models.CreateOrderRequest
import com.darhub.krishikart.data.network.models.FilterProductsRequest
import com.darhub.krishikart.data.network.models.*
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.ui.util.DateUtils
import com.google.gson.JsonParser
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainViewModel(private val repository: MainRepository) : ViewModel() {
    
    private val _cartItems = MutableLiveData<MutableList<CartItem>>(mutableListOf())
    val cartItems: LiveData<MutableList<CartItem>> = _cartItems

    private val _wishlistItems = MutableLiveData<MutableList<WishlistItem>>(mutableListOf())
    val wishlistItems: LiveData<MutableList<WishlistItem>> = _wishlistItems

    val wishlistCount: LiveData<Int> = _wishlistItems.map { it.size }

    private val _lastAddedWishlistItem = MutableLiveData<WishlistItem?>()
    val lastAddedWishlistItem: LiveData<WishlistItem?> = _lastAddedWishlistItem

    private val _lastRemovedWishlistItem = MutableLiveData<WishlistItem?>()
    val lastRemovedWishlistItem: LiveData<WishlistItem?> = _lastRemovedWishlistItem

    val cartCount: LiveData<Int> = _cartItems.map { it.sumOf { item -> item.quantity } }

    private val _isWishlistManageMode = MutableLiveData<Boolean>(false)
    val isWishlistManageMode: LiveData<Boolean> = _isWishlistManageMode

    private val _isCouponApplied = MutableLiveData<Boolean>(false)
    val isCouponApplied: LiveData<Boolean> = _isCouponApplied

    // --- Live Backend Product State ---
    private val _apiProducts = MutableLiveData<List<ProductDetail>>(emptyList())
    val apiProducts: LiveData<List<ProductDetail>> = _apiProducts

    private val _filteredApiProducts = MutableLiveData<List<ProductDetail>>(emptyList())
    val filteredApiProducts: LiveData<List<ProductDetail>> = _filteredApiProducts

    private val _isLoadingProducts = MutableLiveData<Boolean>(false)
    val isLoadingProducts: LiveData<Boolean> = _isLoadingProducts

    private val _productsError = MutableLiveData<String?>(null)
    val productsError: LiveData<String?> = _productsError

    private val _categories = MutableLiveData<List<CategoryData>>(emptyList())
    val categories: LiveData<List<CategoryData>> = _categories

    private val _isLoadingCategories = MutableLiveData<Boolean>(false)
    val isLoadingCategories: LiveData<Boolean> = _isLoadingCategories

    fun setCouponApplied(applied: Boolean) {
        _isCouponApplied.value = applied
    }

    fun toggleCouponApplied() {
        _isCouponApplied.value = !(_isCouponApplied.value ?: false)
    }

    fun toggleWishlistManageMode() {
        _isWishlistManageMode.value = !(_isWishlistManageMode.value ?: false)
        if (_isWishlistManageMode.value == false) {
            selectAllWishlist(false)
        }
    }

    private val _orderHistory = MutableLiveData<List<Order>>(mutableListOf())
    val orderHistory: LiveData<List<Order>> = _orderHistory

    private val _selectedOrderForPayment = MutableLiveData<Order?>()
    val selectedOrderForPayment: LiveData<Order?> = _selectedOrderForPayment

    // --- Crop & Disease Care State ---
    private val _crops = MutableLiveData<List<CropItem>>(emptyList())
    val crops: LiveData<List<CropItem>> = _crops

    private val _isLoadingCrops = MutableLiveData<Boolean>(false)
    val isLoadingCrops: LiveData<Boolean> = _isLoadingCrops

    private val _selectedCropId = MutableLiveData<Int>(1)
    val selectedCropId: LiveData<Int> = _selectedCropId

    private val _selectedCropName = MutableLiveData<String>("Paddy")
    val selectedCropName: LiveData<String> = _selectedCropName

    private val _cropDiseasesResponse = MutableLiveData<CropDiseasesResponse?>()
    val cropDiseasesResponse: LiveData<CropDiseasesResponse?> = _cropDiseasesResponse

    private val _isLoadingCropDiseases = MutableLiveData<Boolean>(false)
    val isLoadingCropDiseases: LiveData<Boolean> = _isLoadingCropDiseases

    private val _selectedDiseaseDetail = MutableLiveData<DiseaseDetailResponse?>()
    val selectedDiseaseDetail: LiveData<DiseaseDetailResponse?> = _selectedDiseaseDetail

    private val _isLoadingDiseaseDetail = MutableLiveData<Boolean>(false)
    val isLoadingDiseaseDetail: LiveData<Boolean> = _isLoadingDiseaseDetail

    init {
        addMockWishlistItems()
        fetchAllProductsFromApi()
        fetchCategoriesFromApi()
        fetchCrops()
    }

    fun fetchCategoriesFromApi() {
        viewModelScope.launch {
            _isLoadingCategories.value = true
            try {
                val response = repository.getCategories()
                if (response.isSuccessful && response.body()?.success == true) {
                    val allCategories = response.body()?.data ?: emptyList()
                    _categories.value = allCategories
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isLoadingCategories.value = false
            }
        }
    }

    fun fetchAllProductsFromApi() {
        viewModelScope.launch {
            _isLoadingProducts.value = true
            _productsError.value = null
            try {
                val response = repository.getAllProducts()
                if (response.isSuccessful && response.body()?.success == true) {
                    val rawItems = response.body()?.data ?: emptyList()
                    val mappedList = rawItems.map { it.toProductDetail() }
                    _apiProducts.value = mappedList
                    MainRepository.cachedBackendProducts = mappedList
                } else {
                    _productsError.value = response.body()?.error ?: "Failed to load products from server"
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _productsError.value = e.localizedMessage ?: "Network error connecting to backend"
            } finally {
                _isLoadingProducts.value = false
            }
        }
    }

    fun fetchProductsByCategoryFromApi(category: String?, subCategory: String? = null) {
        viewModelScope.launch {
            _isLoadingProducts.value = true
            _productsError.value = null
            try {
                val request = FilterProductsRequest(category = category, subCategory = subCategory)
                val response = repository.filterProducts(request)
                if (response.isSuccessful && response.body()?.success == true) {
                    val rawItems = response.body()?.data ?: emptyList()
                    val mappedList = rawItems.map { it.toProductDetail() }
                    _filteredApiProducts.value = mappedList
                } else {
                    val currentAll = _apiProducts.value ?: emptyList()
                    val filtered = currentAll.filter { item ->
                        val catMatch = category.isNullOrEmpty() || item.category.contains(category, ignoreCase = true)
                        val subMatch = subCategory.isNullOrEmpty() || item.category.contains(subCategory, ignoreCase = true) || item.brand?.contains(subCategory, ignoreCase = true) == true
                        catMatch && subMatch
                    }
                    _filteredApiProducts.value = filtered
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _productsError.value = e.localizedMessage
            } finally {
                _isLoadingProducts.value = false
            }
        }
    }

    fun setSelectedCrop(id: Int, name: String) {
        _selectedCropId.value = id
        _selectedCropName.value = name
        fetchCropDiseases(id)
    }

    fun fetchCrops(search: String? = null) {
        viewModelScope.launch {
            _isLoadingCrops.value = true
            try {
                val response = repository.getCrops(search)
                if (response.isSuccessful && response.body()?.success == true) {
                    _crops.value = response.body()?.data ?: emptyList()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isLoadingCrops.value = false
            }
        }
    }

    fun fetchCropDiseases(cropId: Int) {
        viewModelScope.launch {
            _isLoadingCropDiseases.value = true
            try {
                val response = repository.getCropDiseases(cropId)
                if (response.isSuccessful && response.body()?.success == true) {
                    _cropDiseasesResponse.value = response.body()
                } else {
                    _cropDiseasesResponse.value = null
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _cropDiseasesResponse.value = null
            } finally {
                _isLoadingCropDiseases.value = false
            }
        }
    }

    fun fetchDiseaseDetails(cropId: Int, diseaseId: Int) {
        viewModelScope.launch {
            _isLoadingDiseaseDetail.value = true
            try {
                val response = repository.getDiseaseDetails(cropId, diseaseId)
                if (response.isSuccessful && response.body()?.success == true) {
                    _selectedDiseaseDetail.value = response.body()
                } else {
                    _selectedDiseaseDetail.value = null
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _selectedDiseaseDetail.value = null
            } finally {
                _isLoadingDiseaseDetail.value = false
            }
        }
    }

    fun fetchDiseaseDetailsByCropDiseaseId(cropDiseaseId: Int) {
        viewModelScope.launch {
            _isLoadingDiseaseDetail.value = true
            try {
                val response = repository.getDiseaseDetailsByCropDiseaseId(cropDiseaseId)
                if (response.isSuccessful && response.body()?.success == true) {
                    _selectedDiseaseDetail.value = response.body()
                } else {
                    _selectedDiseaseDetail.value = null
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _selectedDiseaseDetail.value = null
            } finally {
                _isLoadingDiseaseDetail.value = false
            }
        }
    }

    fun selectOrderForPayment(order: Order) {
        _selectedOrderForPayment.value = order
    }

    /** Reflects what the SERVER said about a payment. */
    fun markPaidByServer(orderId: String): Boolean {
        val history = _orderHistory.value?.toMutableList() ?: return false
        val index = history.indexOfFirst { it.id == orderId }
        if (index == -1) return false
        history[index] = history[index].copy(status = OrderStatus.PROCESSING, paymentStatus = "PAID")
        _orderHistory.value = ArrayList(history)
        _selectedOrderForPayment.value = history[index]
        _lastOrderItems.value = history[index].items
        _lastOrderTotal.value = history[index].totalAmount
        return true
    }

    private val _lastOrderItems = MutableLiveData<List<CartItem>>()
    val lastOrderItems: LiveData<List<CartItem>> = _lastOrderItems

    private val _lastOrderTotal = MutableLiveData<Int>()
    val lastOrderTotal: LiveData<Int> = _lastOrderTotal

    private val _notificationCount = MutableLiveData<Int>(2)
    val notificationCount: LiveData<Int> = _notificationCount

    fun clearNotifications() {
        _notificationCount.value = 0
    }

    // --- Live Order API Integration (Alkab's Order API Documentation) ---
    private val _isPlacingOrder = MutableLiveData<Boolean>(false)
    val isPlacingOrder: LiveData<Boolean> = _isPlacingOrder

    private val _orderApiError = MutableLiveData<String?>(null)
    val orderApiError: LiveData<String?> = _orderApiError

    private val _isCancellingOrder = MutableLiveData<Boolean>(false)
    val isCancellingOrder: LiveData<Boolean> = _isCancellingOrder

    private val _orderTrackingDetails = MutableLiveData<ApiOrderTrackingResponse?>()
    val orderTrackingDetails: LiveData<ApiOrderTrackingResponse?> = _orderTrackingDetails

    private val _specificItemTracking = MutableLiveData<ApiSpecificItemTrackingResponse?>()
    val specificItemTracking: LiveData<ApiSpecificItemTrackingResponse?> = _specificItemTracking

    private val _isLoadingTracking = MutableLiveData<Boolean>(false)
    val isLoadingTracking: LiveData<Boolean> = _isLoadingTracking

    private val _trackingError = MutableLiveData<String?>()
    val trackingError: LiveData<String?> = _trackingError

    fun fetchOrderTracking(token: String, orderId: String) {
        if (orderId.isBlank()) return
        viewModelScope.launch {
            _isLoadingTracking.value = true
            _trackingError.value = null
            try {
                val formattedToken = if (token.startsWith("Bearer ", ignoreCase = true)) token else "Bearer $token"
                val response = repository.trackFullOrder(formattedToken, orderId)
                if (response.isSuccessful && response.body()?.success == true) {
                    _orderTrackingDetails.value = response.body()
                } else {
                    val altResponse = repository.trackAlternativeOrder(formattedToken, orderId)
                    if (altResponse.isSuccessful && altResponse.body()?.success == true) {
                        _orderTrackingDetails.value = altResponse.body()
                    } else {
                        _trackingError.value = response.body()?.error ?: altResponse.body()?.error ?: "Failed to fetch tracking details"
                    }
                }
            } catch (e: Exception) {
                _trackingError.value = e.localizedMessage ?: "Network error fetching tracking"
            } finally {
                _isLoadingTracking.value = false
            }
        }
    }

    fun fetchSpecificOrderItemTracking(token: String, orderId: String, orderItemId: Int) {
        if (orderId.isBlank()) return
        viewModelScope.launch {
            _isLoadingTracking.value = true
            _trackingError.value = null
            try {
                val formattedToken = if (token.startsWith("Bearer ", ignoreCase = true)) token else "Bearer $token"
                val response = repository.trackSpecificOrderItem(formattedToken, orderId, orderItemId)
                if (response.isSuccessful && response.body()?.success == true) {
                    _specificItemTracking.value = response.body()
                } else {
                    _trackingError.value = response.body()?.error ?: "Failed to fetch item tracking"
                }
            } catch (e: Exception) {
                _trackingError.value = e.localizedMessage ?: "Network error fetching item tracking"
            } finally {
                _isLoadingTracking.value = false
            }
        }
    }

    fun fetchMyOrdersFromApi(token: String) {
        if (token.isBlank()) return
        viewModelScope.launch {
            try {
                val formattedToken = if (token.startsWith("Bearer ", ignoreCase = true)) token else "Bearer $token"
                val response = repository.getMyOrders(formattedToken)
                if (response.isSuccessful && response.body()?.success == true) {
                    val rawOrders = response.body()?.data ?: emptyList()
                    val mappedOrders = rawOrders.map { it.toOrder() }
                    _orderHistory.value = mappedOrders
                }
            } catch (e: Exception) {
                // Fallback
            }
        }
    }

    fun cancelOrderOnApi(
        token: String,
        orderId: String,
        reason: String = "Cancelled by customer",
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isCancellingOrder.value = true
            try {
                val formattedToken = if (token.startsWith("Bearer ", ignoreCase = true)) token else "Bearer $token"
                val response = repository.cancelOrder(formattedToken, orderId, reason)
                if (response.isSuccessful && response.body()?.success == true) {
                    val message = response.body()?.message ?: "Order cancelled successfully"
                    
                    val currentHistory = _orderHistory.value?.toMutableList() ?: mutableListOf()
                    val index = currentHistory.indexOfFirst { it.id == orderId || it.trackingId == orderId }
                    if (index != -1) {
                        val sdf = SimpleDateFormat("dd MMM, yyyy | hh:mm a", Locale.getDefault())
                        val currentTime = sdf.format(Date())
                        currentHistory[index] = currentHistory[index].copy(
                            status = OrderStatus.CANCELLED,
                            cancelledDate = currentTime
                        )
                        _orderHistory.value = ArrayList(currentHistory)
                        
                        if (_selectedOrderForPayment.value?.id == orderId || _selectedOrderForPayment.value?.trackingId == orderId) {
                            _selectedOrderForPayment.value = currentHistory[index]
                        }
                    }
                    
                    onSuccess(message)
                } else {
                    val errorBodyStr = response.errorBody()?.string()
                    val parsedError = parseApiError(errorBodyStr)
                        ?: response.body()?.message
                        ?: "HTTP ${response.code()}: ${response.message()}"
                    onError(parsedError)
                }
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Network error cancelling order")
            } finally {
                _isCancellingOrder.value = false
            }
        }
    }

    fun createOrderOnApi(
        token: String,
        request: CreateOrderRequest,
        onSuccess: (Order) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isPlacingOrder.value = true
            _orderApiError.value = null
            try {
                val formattedToken = if (token.startsWith("Bearer ", ignoreCase = true)) token else "Bearer $token"
                val response = repository.createOrder(formattedToken, request)
                if (response.isSuccessful && response.body()?.success == true && response.body()?.data != null) {
                    val apiOrder = response.body()!!.data!!.toOrder()
                    val currentHistory = _orderHistory.value?.toMutableList() ?: mutableListOf()
                    currentHistory.add(0, apiOrder)
                    _orderHistory.value = ArrayList(currentHistory)

                    val currentCart = _cartItems.value ?: mutableListOf()
                    val selectedItems = currentCart.filter { it.isSelected }
                    val remaining = currentCart.filter { !it.isSelected }.toMutableList()
                    
                    _lastOrderItems.value = selectedItems
                    _lastOrderTotal.value = apiOrder.totalAmount
                    _cartItems.value = remaining
                    // the success screen must show THIS order, not one selected earlier
                    _selectedOrderForPayment.value = null

                    onSuccess(apiOrder)
                } else {
                    val errorBodyStr = response.errorBody()?.string()
                    val parsedError = parseApiError(errorBodyStr)
                        ?: response.body()?.error
                        ?: response.body()?.message
                        ?: "HTTP ${response.code()}: ${response.message()}"
                    _orderApiError.value = parsedError
                    onError(parsedError)
                }
            } catch (e: Exception) {
                val err = e.localizedMessage ?: "Network error placing order"
                _orderApiError.value = err
                onError(err)
            } finally {
                _isPlacingOrder.value = false
            }
        }
    }

    private fun parseApiError(jsonStr: String?): String? {
        if (jsonStr.isNullOrEmpty()) return null
        return try {
            val jsonObject = JsonParser.parseString(jsonStr).asJsonObject
            when {
                jsonObject.has("error") && !jsonObject.get("error").isJsonNull -> jsonObject.get("error").asString
                jsonObject.has("message") && !jsonObject.get("message").isJsonNull -> jsonObject.get("message").asString
                else -> null
            }
        } catch (e: Exception) {
            null
        }
    }

    // Many screens build cart items with made-up sizes/prices. Swap in the real catalogue
    // variant so the cart shows what the server will actually charge.
    private fun withCatalogueVariant(item: CartItem): CartItem {
        if (item.inventoryId != null) return item
        val product = _apiProducts.value?.find { it.name.equals(item.name, ignoreCase = true) } ?: return item
        fun clean(size: String?) = size?.replace(" ", "")?.lowercase(Locale.ROOT)
        val variant = product.inventories.firstOrNull { clean(it.size) == clean(item.size) }
            ?: product.inventories.firstOrNull { clean(it.size) == clean(product.defaultSize) }
            ?: product.inventories.firstOrNull()
            ?: return item
        val price = variant.pricePerUnit?.toDoubleOrNull()?.toInt() ?: item.price
        return item.copy(
            inventoryId = variant.id,
            size = variant.size ?: item.size,
            price = price,
            oldPrice = maxOf(item.oldPrice, price)
        )
    }

    fun addToCart(newItem: CartItem) {
        val item = withCatalogueVariant(newItem)
        val currentList = _cartItems.value?.toMutableList() ?: mutableListOf()
        val existingItem = currentList.find { it.id == item.id }
        if (existingItem != null) {
            val index = currentList.indexOf(existingItem)
            currentList[index] = existingItem.copy(quantity = existingItem.quantity + 1)
        } else {
            currentList.add(item)
        }
        _cartItems.value = currentList
    }

    fun removeFromCart(item: CartItem) {
        val currentList = _cartItems.value?.toMutableList() ?: mutableListOf()
        currentList.removeAll { it.id == item.id }
        _cartItems.value = currentList
    }
    
    fun updateQuantity(item: CartItem, quantity: Int) {
        val currentList = _cartItems.value?.toMutableList() ?: mutableListOf()
        val index = currentList.indexOfFirst { it.id == item.id }
        if (index != -1) {
            if (quantity <= 0) {
                currentList.removeAt(index)
            } else {
                currentList[index] = currentList[index].copy(quantity = quantity)
            }
        }
        _cartItems.value = currentList
    }

    fun toggleSelection(item: CartItem) {
        val currentList = _cartItems.value?.toMutableList() ?: mutableListOf()
        val index = currentList.indexOfFirst { it.id == item.id }
        if (index != -1) {
            currentList[index] = currentList[index].copy(isSelected = !currentList[index].isSelected)
        }
        _cartItems.value = currentList
    }

    fun addToWishlist(item: WishlistItem) {
        val currentList = _wishlistItems.value?.toMutableList() ?: mutableListOf()
        if (currentList.none { it.id == item.id || it.name == item.name }) {
            currentList.add(0, item)
            _wishlistItems.value = currentList
        }
    }

    fun toggleWishlist(item: WishlistItem): Boolean {
        val currentList = _wishlistItems.value?.toMutableList() ?: mutableListOf()
        val existing = currentList.find { it.id == item.id || it.name == item.name }
        return if (existing != null) {
            currentList.remove(existing)
            _wishlistItems.value = currentList
            false
        } else {
            currentList.add(0, item)
            _wishlistItems.value = currentList
            true
        }
    }

    fun isInWishlist(idOrName: String): Boolean {
        val currentList = _wishlistItems.value ?: return false
        return currentList.any { it.id == idOrName || it.name == idOrName }
    }

    fun removeFromWishlist(item: WishlistItem) {
        val currentList = _wishlistItems.value?.toMutableList() ?: mutableListOf()
        currentList.removeAll { it.id == item.id || it.name == item.name }
        _wishlistItems.value = currentList
        _lastRemovedWishlistItem.value = item
    }

    fun clearLastRemovedWishlistItem() {
        _lastRemovedWishlistItem.value = null
    }

    fun toggleWishlistItemSelection(item: WishlistItem) {
        val currentList = _wishlistItems.value?.toMutableList() ?: mutableListOf()
        val index = currentList.indexOfFirst { it.id == item.id }
        if (index != -1) {
            currentList[index] = currentList[index].copy(isSelected = !currentList[index].isSelected)
            _wishlistItems.value = currentList
        }
    }

    fun selectAllWishlist(selected: Boolean) {
        val currentList = _wishlistItems.value ?: mutableListOf()
        val newList = currentList.map { it.copy(isSelected = selected) }.toMutableList()
        _wishlistItems.value = newList
    }

    fun removeSelectedWishlist() {
        val currentList = _wishlistItems.value?.toMutableList() ?: mutableListOf()
        currentList.removeAll { it.isSelected }
        _wishlistItems.value = currentList
    }

    fun removeAllWishlist() {
        _wishlistItems.value = mutableListOf()
    }

    fun moveSelectedWishlistToCart() {
        val currentWishlist = _wishlistItems.value ?: return
        val selectedItems = currentWishlist.filter { it.isSelected }
        selectedItems.forEach { wishlistToCart(it) }
        removeSelectedWishlist()
    }

    fun wishlistToCart(item: WishlistItem) {
        val cartItem = CartItem(
            id = item.id,
            name = item.name,
            category = "Wishlist",
            size = item.size,
            price = item.price,
            oldPrice = item.oldPrice,
            discount = item.discount,
            imageResId = item.imageResId
        )
        addToCart(cartItem)
        _lastAddedWishlistItem.value = item
    }

    fun clearLastAddedWishlistItem() {
        _lastAddedWishlistItem.value = null
    }

    fun selectAll(selected: Boolean) {
        val currentList = _cartItems.value ?: mutableListOf()
        val newList = currentList.map { it.copy(isSelected = selected) }.toMutableList()
        _cartItems.value = newList
    }

    fun clearCart() {
        _cartItems.value = mutableListOf()
    }

    fun addMockWishlistItems() {
        val items = mutableListOf(
            WishlistItem("w1", "Manual Knapsack Sprayer", "Capacity: 16 Litre", 4.6f, 128, 1680, 1950, "14% OFF", R.drawable.img_knapsack_sprayer),
            WishlistItem("w2", "Water Drum 200 Ltr", "Capacity: 200 Litre", 4.5f, 86, 420, 500, "16% OFF", R.drawable.img_water_storage_drum),
            WishlistItem("w3", "Neem Oil", "Size: 1 Litre", 4.7f, 212, 420, 480, "12% OFF", R.drawable.img_neem_oil),
            WishlistItem("w4", "Shade Net (75%)", "Size: 1m x 50m", 4.6f, 95, 650, 780, "17% OFF", R.drawable.img_shade_net),
            WishlistItem("w5", "Yellow Sticky Trap", "Size: Pack of 10", 4.4f, 64, 125, 150, "17% OFF", R.drawable.img_yellow_sticky_trap)
        )
        _wishlistItems.value = items
    }
}
