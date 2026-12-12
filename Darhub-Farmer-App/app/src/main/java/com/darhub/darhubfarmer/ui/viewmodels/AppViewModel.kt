package com.darhub.darhubfarmer.ui.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.darhub.darhubfarmer.data.repository.*
import com.darhub.darhubfarmer.data.network.*
import com.darhub.darhubfarmer.data.network.models.HomeSummary
import androidx.lifecycle.viewModelScope
import com.darhub.darhubfarmer.data.network.RetrofitClient
import kotlinx.coroutines.launch

/**
 * The Central Brain (Smart Bridge).
 * This ViewModel is scoped to the Activity so all fragments share the same data.
 */
class AppViewModel : ViewModel() {
    
    // --- Weather State ---
    private val _currentWeather = MutableLiveData<CurrentWeatherResponse?>()
    val currentWeather: LiveData<CurrentWeatherResponse?> = _currentWeather

    private val _weatherForecast = MutableLiveData<ForecastResponse?>()
    val weatherForecast: LiveData<ForecastResponse?> = _weatherForecast

    private val _lastLocation = MutableLiveData<android.util.Pair<Double, Double>?>()
    val lastLocation: LiveData<android.util.Pair<Double, Double>?> = _lastLocation

    private val weatherApiKey = com.darhub.darhubfarmer.BuildConfig.WEATHER_API_KEY

    fun fetchWeather(lat: Double, lon: Double) {
        _lastLocation.value = android.util.Pair(lat, lon)
        viewModelScope.launch {
            try {
                val currentResponse = RetrofitClient.weatherService.getCurrentWeather(lat, lon, weatherApiKey)
                if (currentResponse.isSuccessful) {
                    _currentWeather.value = currentResponse.body()
                }

                val forecastResponse = RetrofitClient.weatherService.getForecast(lat, lon, weatherApiKey)
                if (forecastResponse.isSuccessful) {
                    _weatherForecast.value = forecastResponse.body()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // --- Farm overview numbers: counted by the server from the farmer's real bookings ---
    private val _homeSummary = MutableLiveData<HomeSummary?>()
    val homeSummary: LiveData<HomeSummary?> = _homeSummary

    fun loadHomeSummary() {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.apiService.getHomeSummary()
                if (response.isSuccessful) {
                    val s = response.body()?.data
                    _homeSummary.value = s
                    if (s != null) {
                        _upcomingCount.value = s.upcomingBookings.toString()
                        _completedCount.value = s.completedBookings.toString()
                    }
                }
            } catch (e: Exception) {
                // keep the last known numbers; the cards show a dash until the first load succeeds
            }
        }
    }

    // --- Testimonials & Insights ---
    private val _farmerReviews = MutableLiveData<List<FarmerReview>>()
    val farmerReviews: LiveData<List<FarmerReview>> = _farmerReviews

    private val _videoTestimonials = MutableLiveData<List<VideoTestimonial>>()
    val videoTestimonials: LiveData<List<VideoTestimonial>> = _videoTestimonials

    private val _farmerStories = MutableLiveData<List<FarmerStory>>()
    val farmerStories: LiveData<List<FarmerStory>> = _farmerStories

    fun loadTestimonials() {
        _farmerReviews.value = listOf(
            FarmerReview("1", "Ramesh Yadav", "Gondal, Rajkot, Gujarat", "Rice Crop", "12.5 Acres", 5.0f, "Drone spraying reduced my fertilizer cost and increased rice yield by 18%. Excellent service and very professional team.", "20 May 2026", com.darhub.darhubfarmer.R.drawable.img_slider_1, com.darhub.darhubfarmer.R.drawable.img_drone_field_banner, com.darhub.darhubfarmer.R.drawable.person_1),
            FarmerReview("2", "Mahesh Patel", "Botad, Gujarat", "Cotton Crop", "15 Acres", 4.8f, "The coverage was excellent and saved me a lot of time. Highly recommended for large farms.", "18 May 2026", com.darhub.darhubfarmer.R.drawable.img_slider_6, com.darhub.darhubfarmer.R.drawable.img_drone_field_banner, com.darhub.darhubfarmer.R.drawable.person_2),
            FarmerReview("3", "Jitendra Singh", "Jamnagar, Gujarat", "Wheat Crop", "20 Acres", 4.9f, "Great pilot support and on-time service. Very easy booking process through the app.", "15 May 2026", com.darhub.darhubfarmer.R.drawable.img_slider_1, com.darhub.darhubfarmer.R.drawable.img_drone_field_banner, com.darhub.darhubfarmer.R.drawable.person_1)
        )

        _videoTestimonials.value = listOf(
            VideoTestimonial("v1", "Farmer Experience", "Ramesh Yadav", com.darhub.darhubfarmer.R.drawable.person_1, ""),
            VideoTestimonial("v2", "Pilot Feedback", "Suresh Kumar", com.darhub.darhubfarmer.R.drawable.person_2, ""),
            VideoTestimonial("v3", "Crop Success Story", "Mahesh Patel", com.darhub.darhubfarmer.R.drawable.person_1, "")
        )

        _farmerStories.value = listOf(
            FarmerStory("s1", "From 8 Quintal to 10 Quintal", "Ramesh Yadav", "Rice Crop", com.darhub.darhubfarmer.R.drawable.img_slider_1),
            FarmerStory("s2", "40% Cost Saved with Drone", "Mahesh Patel", "Cotton Crop", com.darhub.darhubfarmer.R.drawable.img_slider_6),
            FarmerStory("s3", "Timely Service, Better Result", "Jitendra Singh", "Wheat Crop", com.darhub.darhubfarmer.R.drawable.img_drone_field_banner)
        )
    }

    // --- Observable Data Streams ---
    
    private val _walletBalance = MutableLiveData<String>()
    val walletBalance: LiveData<String> = _walletBalance

    private val _transactions = MutableLiveData<List<TransactionModel>>()
    val transactions: LiveData<List<TransactionModel>> = _transactions

    // Dashboard Stats
    private val _upcomingCount = MutableLiveData<String>()
    val upcomingCount: LiveData<String> = _upcomingCount

    private val _completedCount = MutableLiveData<String>()
    val completedCount: LiveData<String> = _completedCount

    // User Profile
    private val _farmerName = MutableLiveData<String>()
    val farmerName: LiveData<String> = _farmerName

    private val _farmerLocation = MutableLiveData<String>()
    val farmerLocation: LiveData<String> = _farmerLocation

    private val _farmerPhone = MutableLiveData<String>()
    val farmerPhone: LiveData<String> = _farmerPhone

    private val _farmerEmail = MutableLiveData<String>()
    val farmerEmail: LiveData<String> = _farmerEmail

    private val _farmerProfileImage = MutableLiveData<String?>()
    val farmerProfileImage: LiveData<String?> = _farmerProfileImage

    // Saved Farms
    private val _savedFarms = MutableLiveData<List<SavedFarm>>()
    val savedFarms: LiveData<List<SavedFarm>> = _savedFarms

    // Order Counts for Badges
    private val _orderBadgeCounts = MutableLiveData<List<Int>>()
    val orderBadgeCounts: LiveData<List<Int>> = _orderBadgeCounts

    // --- Active Booking State (Shared across BookSteps) ---
    val bookingFarmName = MutableLiveData<String>()
    val bookingState = MutableLiveData<String>()
    val bookingStateId = MutableLiveData<Int>()
    val bookingDistrict = MutableLiveData<String>()
    val bookingDistrictId = MutableLiveData<Int>()
    val bookingBlock = MutableLiveData<String>()
    val bookingBlockId = MutableLiveData<Int>()
    val bookingPanchayat = MutableLiveData<String>()
    val bookingPanchayatId = MutableLiveData<Int>()
    val bookingVillage = MutableLiveData<String>()
    val bookingFarmArea = MutableLiveData<String>()
    val bookingAreaUnit = MutableLiveData<String>()

    val bookingCrop = MutableLiveData<String>()
    val bookingCropId = MutableLiveData<Int>()
    val bookingDate = MutableLiveData<String>()
    val bookingDateBackend = MutableLiveData<String>()
    val bookingTimeSlot = MutableLiveData<String>()
    val bookingRate = MutableLiveData<String>()
    val bookingTotalCost = MutableLiveData<String>()      // grand total (service + GST), from the server quote / created order
    val bookingServiceCost = MutableLiveData<String>()    // service cost before GST, from the server quote
    val bookingTax = MutableLiveData<Double>(0.0)
    val bookingDiscount = MutableLiveData<Double>(0.0)
    
    val bookingIdFromServer = MutableLiveData<String>()
    val bookingOtpFromServer = MutableLiveData<String>()

    // --- Detailed Farm Information (Persistence) ---
    data class FarmProfile(
        var id: String = java.util.UUID.randomUUID().toString(),
        var name: String = "",
        var type: String = "Owner",
        var landSize: String = "",
        var irrigation: String = "Borewell",
        var soil: String = "Clay Loam",
        var water: String = "Borewell",
        var description: String = "",
        var address: String = "",
        var state: String = "Gujarat",
        var district: String = "Rajkot",
        var pincode: String = "360311",
        var village: String = "Gondal",
        var taluka: String = "Gondal",
        var isPrimary: Boolean = false
    )

    private val _farmProfiles = MutableLiveData<MutableList<FarmProfile>>(mutableListOf())
    val farmProfiles: LiveData<MutableList<FarmProfile>> = _farmProfiles

    fun updateFarmProfile(index: Int, profile: FarmProfile) {
        val list = _farmProfiles.value ?: mutableListOf()
        if (index >= 0 && index < list.size) {
            list[index] = profile
        } else if (list.size < 5) {
            list.add(profile)
        }
        
        // Ensure only one is primary
        if (profile.isPrimary) {
            list.forEachIndexed { i, p -> if (i != index) p.isPrimary = false }
        }
        
        _farmProfiles.value = list
    }

    fun setPrimaryFarm(index: Int) {
        val list = _farmProfiles.value ?: return
        list.forEachIndexed { i, p -> p.isPrimary = (i == index) }
        _farmProfiles.value = list
    }

    // --- Address Management ---
    data class UserAddress(
        val id: String = java.util.UUID.randomUUID().toString(),
        val typeBadgeRes: Int,
        val typeBadgeTextRes: Int,
        val title: String,
        val fullAddress: String,
        val village: String,
        val taluka: String,
        val district: String,
        val state: String,
        val pincode: String,
        var isPrimary: Boolean
    )

    private val _userAddresses = MutableLiveData<MutableList<UserAddress>>(mutableListOf())
    val userAddresses: LiveData<MutableList<UserAddress>> = _userAddresses

    fun addAddress(address: UserAddress) {
        val list = _userAddresses.value ?: mutableListOf()
        val newList = if (address.isPrimary) {
            list.map { it.copy(isPrimary = false) }.toMutableList()
        } else {
            list
        }
        newList.add(address)
        _userAddresses.value = newList
    }

    fun updateAddress(id: String, updatedAddress: UserAddress) {
        val list = _userAddresses.value ?: return
        val updatedList = list.map { 
            if (it.id == id) {
                updatedAddress
            } else {
                if (updatedAddress.isPrimary) it.copy(isPrimary = false) else it
            }
        }.toMutableList()
        _userAddresses.value = updatedList
    }

    fun setPrimaryAddress(id: String) {
        val list = _userAddresses.value ?: return
        val updatedList = list.map { it.copy(isPrimary = it.id == id) }.toMutableList()
        _userAddresses.value = updatedList
    }

    // --- Bank Account Management ---
    data class BankAccount(
        val id: String = java.util.UUID.randomUUID().toString(),
        val bankName: String,
        val accountNumber: String,
        val accountHolder: String,
        val ifscCode: String,
        val accountType: String,
        val branchName: String = "",
        val branchAddress: String = "",
        val city: String = "",
        val state: String = "",
        val upiId: String = "",
        var isPrimary: Boolean = false,
        var passbookImageUri: String? = null
    )

    private val _bankAccounts = MutableLiveData<MutableList<BankAccount>>(mutableListOf())
    val bankAccounts: LiveData<MutableList<BankAccount>> = _bankAccounts

    fun addBankAccount(account: BankAccount) {
        val list = _bankAccounts.value ?: mutableListOf()
        val newList = if (list.isEmpty()) {
            mutableListOf(account.copy(isPrimary = true))
        } else {
            val processedList = if (account.isPrimary) {
                list.map { it.copy(isPrimary = false) }.toMutableList()
            } else {
                list
            }
            processedList.add(account)
            processedList
        }
        _bankAccounts.value = newList
    }

    fun updateBankAccount(id: String, updatedAccount: BankAccount) {
        val list = _bankAccounts.value ?: return
        val updatedList = list.map { 
            if (it.id == id) {
                updatedAccount
            } else {
                if (updatedAccount.isPrimary) it.copy(isPrimary = false) else it
            }
        }.toMutableList()
        _bankAccounts.value = updatedList
    }

    fun setPrimaryBankAccount(id: String) {
        val list = _bankAccounts.value ?: return
        val updatedList = list.map { it.copy(isPrimary = it.id == id) }.toMutableList()
        _bankAccounts.value = updatedList
    }

    // --- Notification Preferences ---
    data class NotificationSettings(
        var pushEnabled: Boolean = true,
        var emailEnabled: Boolean = true,
        var smsEnabled: Boolean = false,

        var bookingUpdates: Boolean = true,
        var sprayingReminders: Boolean = true,
        var orderUpdates: Boolean = true,
        var paymentNotifications: Boolean = true,
        var weatherAlerts: Boolean = true,
        var cropAdvisory: Boolean = true,
        var offersPromotions: Boolean = false,
        var systemUpdates: Boolean = true,

        var quietHoursEnabled: Boolean = false,
        var startTime: String = "10:00 PM",
        var endTime: String = "07:00 AM"
    )

    private val _notificationSettings = MutableLiveData<NotificationSettings>(NotificationSettings())
    val notificationSettings: LiveData<NotificationSettings> = _notificationSettings

    fun updateNotificationSettings(settings: NotificationSettings) {
        _notificationSettings.value = settings
    }

    // --- Privacy & Security Settings ---
    data class PrivacySettings(
        var twoFactorEnabled: Boolean = false,
        var profileVisibility: String = "Public",
        var dataSharing: String = "Limited",
        var personalizedRecs: Boolean = true
    )

    private val _privacySettings = MutableLiveData<PrivacySettings>(PrivacySettings())
    val privacySettings: LiveData<PrivacySettings> = _privacySettings

    fun updatePrivacySettings(settings: PrivacySettings) {
        _privacySettings.value = settings
    }
    
    // --- Language Selection ---
    data class LanguageModel(
        val code: String,
        val nameRes: Int,
        val subNameRes: Int,
        val nativeChar: String
    )

    private val _selectedLanguageCode = MutableLiveData<String>("en")
    val selectedLanguageCode: LiveData<String> = _selectedLanguageCode

    // --- Blogs ---
    private val _blogs = MutableLiveData<List<BlogModel>>()
    val blogs: LiveData<List<BlogModel>> = _blogs

    fun loadBlogs() {
        // Simulating backend call
        _blogs.value = listOf(
            BlogModel(
                id = "1",
                title = "Darubrahma\'s Drone Mission: Transforming Indian Agriculture",
                description = "Empowering farmers with advanced drone technology for better yield and efficiency.",
                category = "Technology",
                date = "20 May 2026",
                readTime = 5,
                imageUrl = null, 
                fullContent = "At Darubrahma Automation Robotics, we are committed to revolutionizing agriculture through innovative drone solutions.\n\nOur drones are designed to provide precision spraying, real-time field insights, and data-driven recommendations that help farmers increase productivity and reduce costs.\n\nWith advanced sensors, AI algorithms, and user-friendly applications, we bring technology closer to every farmer.",
                highlights = "Our mission is to empower farmers with advanced drone technology for better yield, efficiency and sustainability.",
                benefits = listOf(
                    "Precision spraying reduces wastage of water and chemicals",
                    "Saves time and labor",
                    "Improves crop health and yield",
                    "Real-time monitoring and data analytics"
                )
            )
        )
    }

    // --- Video Guides ---
    private val _videoGuides = MutableLiveData<List<VideoGuideModel>>()
    val videoGuides: LiveData<List<VideoGuideModel>> = _videoGuides

    fun loadVideoGuides() {
        // Simulating backend call
        _videoGuides.value = listOf(
            VideoGuideModel(
                id = "1",
                title = "Kisan Drone Operator E-Learning Video",
                description = "Complete guide for drone operators and farmers.",
                category = "How to Use the App",
                date = "20 May 2026",
                duration = "04:35",
                durationMin = 4,
                durationSec = 35,
                views = "12.5K",
                isFeatured = true,
                thumbResId = com.darhub.darhubfarmer.R.drawable.img_slider_1,
                videoUrl = "https://example.com/video1.mp4",
                about = "This video provides a complete overview of drone operation for agriculture, including setup, flight, spraying techniques, and safety guidelines. Perfect for both beginners and experienced users.",
                learnPoints = listOf(
                    "Drone components and setup",
                    "Pre-flight checklist",
                    "Flight operation and spraying",
                    "Post-flight maintenance",
                    "Safety guidelines and best practices"
                )
            ),
            VideoGuideModel(
                id = "2",
                title = "How to Use the App",
                description = "Step by step guide to book and track your drone service.",
                category = "How to Use the App",
                date = "15 May 2026",
                duration = "03:10",
                durationMin = 3,
                durationSec = 10,
                views = "8.1K",
                isFeatured = false,
                thumbResId = com.darhub.darhubfarmer.R.drawable.img_slider_6,
                videoUrl = "https://example.com/video2.mp4",
                about = "Learn how to navigate through the Darhub Farmer app, manage your profile, book spraying services and track your orders in real-time.",
                learnPoints = listOf(
                    "App navigation overview",
                    "Setting up your farm",
                    "Booking a service",
                    "Real-time tracking"
                )
            )
        )
    }

    fun updateLanguage(code: String) {
        _selectedLanguageCode.value = code
    }

    // --- Multi-Day Order Tracking ---
    data class DailyWorkRecord(
        val dayNumber: Int,
        val date: String,
        val startTime: String,
        val endTime: String,
        val targetArea: String,
        val completedArea: String,
        val remainingArea: String,
        val fertilizerUsed: String,
        val pesticideUsed: String,
        val waterUsed: String,
        val status: String = "Completed"
    )

    data class MultiDayOrder(
        val bookingId: String,
        val totalArea: String,
        val completedArea: String,
        val remainingArea: String,
        val overallProgress: Int,
        val currentDay: Int,
        val records: List<DailyWorkRecord>,
        val totalFertilizer: String,
        val totalPesticide: String,
        val totalWater: String,
        val totalBottles: String
    )

    private val _activeMultiDayOrder = MutableLiveData<MultiDayOrder>()
    val activeMultiDayOrder: LiveData<MultiDayOrder> = _activeMultiDayOrder

    fun loadMockMultiDayOrder() {
        val records = listOf(
            DailyWorkRecord(1, "20 May 2026", "07:00 AM", "10:30 AM", "10 Acres", "3.2 Acres", "6.8 Acres", "8 Kg", "0.8 Ltr", "60 Ltr"),
            DailyWorkRecord(2, "21 May 2026", "06:45 AM", "09:50 AM", "6.8 Acres", "3.4 Acres", "3.4 Acres", "9 Kg", "1.0 Ltr", "70 Ltr"),
            DailyWorkRecord(3, "22 May 2026", "06:45 AM", "10:15 AM", "3.4 Acres", "3.4 Acres", "0 Acres", "10 Kg", "1.2 Ltr", "80 Ltr")
        )
        
        _activeMultiDayOrder.value = MultiDayOrder(
            bookingId = "DRN-217-A",
            totalArea = "10.0 Acres",
            completedArea = "10.0 Acres",
            remainingArea = "0 Acres",
            overallProgress = 100,
            currentDay = 3,
            records = records,
            totalFertilizer = "27 Kg",
            totalPesticide = "3.0 Ltr",
            totalWater = "210 Ltr",
            totalBottles = "3 Bottles"
        )
    }

    init {
        // Initial data load (from Mock Repository)
        refreshAllData()
    }

    /**
     * Updates the observable profile data. 
     * Usually called after loading from SessionManager or an API.
     */
    fun syncProfile(name: String, location: String, phone: String, email: String, profileImage: String?) {
        _farmerName.value = name
        _farmerLocation.value = location
        _farmerPhone.value = phone
        _farmerEmail.value = email
        _farmerProfileImage.value = profileImage
    }

    /**
     * Call this whenever you want the whole app to update.
     */
    fun refreshAllData() {
        // No wallet or transaction feed exists on the server yet, so nothing is invented here: the screens show an
        // empty state. The counts come from the server (loadHomeSummary).
        _walletBalance.value = ""
        _transactions.value = emptyList()
        _orderBadgeCounts.value = listOf(0, 0, 0, 0, 0)
        loadHomeSummary()
        
        // Load saved farms from repository/disk
        // _savedFarms.value = MainRepository.getSavedFarms()
    }
    
    /**
     * Resets the booking flow data when a booking is finished or cancelled.
     */
    fun clearBookingState() {
        bookingFarmName.value = ""
        bookingState.value = ""
        bookingDistrict.value = ""
        bookingBlock.value = ""
        bookingPanchayat.value = ""
        bookingVillage.value = ""
        bookingFarmArea.value = ""
        bookingAreaUnit.value = ""
        bookingCrop.value = ""
        bookingDate.value = ""
        bookingTimeSlot.value = ""
        bookingRate.value = ""
        bookingTotalCost.value = ""
        bookingServiceCost.value = ""
        bookingTax.value = 0.0
        bookingDiscount.value = 0.0
    }
    // ==========================================
    // PENDING TRANSACTION MATH STATE
    // ==========================================
    val pendingBaseAmount = MutableLiveData<Int>(0)
    val pendingDiscountAmount = MutableLiveData<Int>(0)
    val pendingTotalPayable = MutableLiveData<Int>(0)
    val appliedCoupon = MutableLiveData<String>("")

    fun initPendingTransaction(amountStr: String) {
        // Clean "₹2,800" string to an Int (2800) so we can do math
        val cleanAmount = amountStr.replace("[^0-9]".toRegex(), "").toIntOrNull() ?: 0
        pendingBaseAmount.value = cleanAmount
        pendingDiscountAmount.value = 0
        pendingTotalPayable.value = cleanAmount
        appliedCoupon.value = ""
    }

    fun applyCouponToPending(code: String): Boolean {
        val base = pendingBaseAmount.value ?: 0
        // Simulating a successful 10% discount for code "FIRST10"
        return if (code.equals("FIRST10", ignoreCase = true)) {
            val discount = (base * 0.10).toInt()
            pendingDiscountAmount.value = discount
            pendingTotalPayable.value = base - discount
            appliedCoupon.value = code.uppercase()
            true
        } else {
            false
        }
    }

    fun removeCouponFromPending() {
        pendingDiscountAmount.value = 0
        pendingTotalPayable.value = pendingBaseAmount.value ?: 0
        appliedCoupon.value = ""
    }

    // ==========================================
    // PAYMENT SPLIT & CHECKOUT STATE
    // ==========================================
    enum class PaymentMode { FULL_ONLINE, FULL_CASH, SPLIT }

    val paymentMode = MutableLiveData<PaymentMode>(PaymentMode.FULL_ONLINE)
    val customOnlineAmount = MutableLiveData<Int>(0)
    val calculatedCashAmount = MutableLiveData<Int>(0)

    /**
     * Resets the payment mode back to full online when entering the payment screen.
     */
    fun resetPaymentMode() {
        val total = pendingTotalPayable.value ?: 0
        paymentMode.value = PaymentMode.FULL_ONLINE
        updateSplitAmounts(total)
    }

    /**
     * Safely updates the online amount and automatically calculates the remaining cash.
     */
    fun updateSplitAmounts(onlineAmount: Int) {
        val total = pendingTotalPayable.value ?: 0
        customOnlineAmount.value = onlineAmount

        val remaining = total - onlineAmount
        calculatedCashAmount.value = if (remaining >= 0) remaining else 0
    }

    // --- Crop Advisory State ---
    data class AdvisoryRequest(
        val id: String,
        val date: String,
        val concern: String,
        val status: String,
        val imageResId: Int? = null,
        val advice: String? = null
    )

    private val _advisoryRequests = MutableLiveData<List<AdvisoryRequest>>()
    val advisoryRequests: LiveData<List<AdvisoryRequest>> = _advisoryRequests

    fun loadAdvisoryData() {
        _advisoryRequests.value = listOf(
            AdvisoryRequest("ADV-2187", "22 May 2026, 08:45 AM", "Yellow spots on leaves and slow growth.", "Under Review", com.darhub.darhubfarmer.R.drawable.img_slider_1),
            AdvisoryRequest("ADV-2051", "18 May 2026", "Applied NPK as suggested. Health is improving.", "Completed", com.darhub.darhubfarmer.R.drawable.img_slider_6, "Use balanced fertilizer and ensure proper irrigation.")
        )
    }

}
