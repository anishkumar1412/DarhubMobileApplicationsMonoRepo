package com.darhub.krishikart.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.darhub.krishikart.R
import com.darhub.krishikart.ui.util.SessionManager

class AppViewModel(application: Application) : AndroidViewModel(application) {
    
    private val sessionManager = SessionManager(application)
    private val _farmerName = MutableLiveData<String>()
    val farmerName: LiveData<String> = _farmerName

    private val _farmerPhone = MutableLiveData<String>()
    val farmerPhone: LiveData<String> = _farmerPhone

    private val _farmerEmail = MutableLiveData<String>()
    val farmerEmail: LiveData<String> = _farmerEmail

    private val _farmerLocation = MutableLiveData<String>()
    val farmerLocation: LiveData<String> = _farmerLocation

    private val _farmerProfileImage = MutableLiveData<String?>()
    val farmerProfileImage: LiveData<String?> = _farmerProfileImage

    private val _selectedLanguageCode = MutableLiveData<String>("en")
    val selectedLanguageCode: LiveData<String> = _selectedLanguageCode

    private val _userAddresses = MutableLiveData<List<UserAddress>>(emptyList())
    val userAddresses: LiveData<List<UserAddress>> = _userAddresses

    private val _selectedDeliveryAddress = MutableLiveData<UserAddress?>()
    val selectedDeliveryAddress: LiveData<UserAddress?> = _selectedDeliveryAddress

    private val _bankAccounts = MutableLiveData<List<BankAccount>>(emptyList())
    val bankAccounts: LiveData<List<BankAccount>> = _bankAccounts

    private val _farmProfiles = MutableLiveData<List<FarmProfile>>(emptyList())
    val farmProfiles: LiveData<List<FarmProfile>> = _farmProfiles

    private val _upcomingCount = MutableLiveData<String>("2")
    val upcomingCount: LiveData<String> = _upcomingCount

    private val _notificationSettings = MutableLiveData<NotificationSettings>(NotificationSettings())
    val notificationSettings: LiveData<NotificationSettings> = _notificationSettings

    private val _privacySettings = MutableLiveData<PrivacySettings>(PrivacySettings())
    val privacySettings: LiveData<PrivacySettings> = _privacySettings

    init {
        val savedAddresses = sessionManager.getUserAddresses()
        _userAddresses.value = savedAddresses
        _selectedDeliveryAddress.value = savedAddresses.find { it.isPrimary } ?: savedAddresses.firstOrNull()
    }

    fun syncProfile(name: String, location: String, phone: String, email: String, profileImage: String?) {
        _farmerName.value = name
        _farmerLocation.value = location
        _farmerPhone.value = phone
        _farmerEmail.value = email
        _farmerProfileImage.value = profileImage
    }

    fun selectDeliveryAddress(address: UserAddress) {
        _selectedDeliveryAddress.value = address
        val current = _userAddresses.value ?: return
        val updated = current.map { it.copy(isSelected = it.id == address.id) }
        _userAddresses.value = updated
        sessionManager.saveUserAddresses(updated)
    }

    fun setPrimaryAddress(id: String) {
        val current = _userAddresses.value ?: return
        val updated = current.map { it.copy(isPrimary = it.id == id, isSelected = it.id == id) }
        _userAddresses.value = updated
        _selectedDeliveryAddress.value = updated.find { it.id == id }
        sessionManager.saveUserAddresses(updated)
    }

    fun addAddress(address: UserAddress) {
        val current = _userAddresses.value?.toMutableList() ?: mutableListOf()
        val isFirst = current.isEmpty()
        val newAddr = if (isFirst) address.copy(isPrimary = true, isSelected = true) else address
        current.add(newAddr)
        _userAddresses.value = current
        if (isFirst || newAddr.isPrimary) {
            _selectedDeliveryAddress.value = newAddr
        }
        sessionManager.saveUserAddresses(current)
    }

    fun updateAddress(id: String, address: UserAddress) {
        val current = _userAddresses.value?.toMutableList() ?: mutableListOf()
        val index = current.indexOfFirst { it.id == id }
        if (index != -1) {
            current[index] = address
            _userAddresses.value = current
            if (_selectedDeliveryAddress.value?.id == id || address.isPrimary) {
                _selectedDeliveryAddress.value = address
            }
            sessionManager.saveUserAddresses(current)
        }
    }

    fun deleteAddress(id: String) {
        val current = _userAddresses.value?.toMutableList() ?: mutableListOf()
        current.removeAll { it.id == id }
        _userAddresses.value = current
        if (_selectedDeliveryAddress.value?.id == id) {
            _selectedDeliveryAddress.value = current.find { it.isPrimary } ?: current.firstOrNull()
        }
        sessionManager.saveUserAddresses(current)
    }

    fun setPrimaryBankAccount(id: String) {
        val current = _bankAccounts.value ?: return
        _bankAccounts.value = current.map { it.copy(isPrimary = it.id == id) }
    }

    fun addBankAccount(account: BankAccount) {
        val current = _bankAccounts.value?.toMutableList() ?: mutableListOf()
        current.add(account)
        _bankAccounts.value = current
    }

    fun updateBankAccount(id: String, account: BankAccount) {
        val current = _bankAccounts.value?.toMutableList() ?: mutableListOf()
        val index = current.indexOfFirst { it.id == id }
        if (index != -1) {
            current[index] = account
            _bankAccounts.value = current
        }
    }

    fun setPrimaryFarm(index: Int) {
        val current = _farmProfiles.value ?: return
        _farmProfiles.value = current.mapIndexed { i, farm -> farm.copy(isPrimary = i == index) }
    }

    fun updateFarmProfile(index: Int, profile: FarmProfile) {
        val current = _farmProfiles.value?.toMutableList() ?: mutableListOf()
        if (index < current.size) {
            current[index] = profile
        } else {
            current.add(profile)
        }
        _farmProfiles.value = current
    }

    fun updateNotificationSettings(settings: NotificationSettings) {
        _notificationSettings.value = settings
    }

    fun updatePrivacySettings(settings: PrivacySettings) {
        _privacySettings.value = settings
    }

    fun updateLanguage(code: String) {
        _selectedLanguageCode.value = code
    }

    data class NotificationSettings(
        val pushEnabled: Boolean = true,
        val emailEnabled: Boolean = true,
        val smsEnabled: Boolean = false,
        val bookingUpdates: Boolean = true,
        val sprayingReminders: Boolean = true,
        val orderUpdates: Boolean = true,
        val paymentNotifications: Boolean = true,
        val weatherAlerts: Boolean = true,
        val cropAdvisory: Boolean = true,
        val offersPromotions: Boolean = false,
        val systemUpdates: Boolean = true,
        val quietHoursEnabled: Boolean = false,
        val startTime: String = "10:00 PM",
        val endTime: String = "07:00 AM"
    )

    data class PrivacySettings(
        var personalizedRecs: Boolean = true,
        var twoFactorEnabled: Boolean = false,
        var profileVisibility: String = "Public",
        var dataSharing: String = "Limited"
    )

    data class LanguageModel(
        val code: String,
        val nameRes: Int,
        val subNameRes: Int,
        val nativeChar: String
    )

    data class UserAddress(
        val id: String,
        val title: String = "",
        val fullAddress: String = "",
        val village: String = "",
        val taluka: String = "",
        val district: String = "",
        val state: String = "",
        val pincode: String = "",
        val isPrimary: Boolean = false,
        val typeBadgeRes: Int = 0,
        val typeBadgeTextRes: Int = 0,
        val name: String = "",
        val phone: String = "",
        val isSelected: Boolean = false
    )

    data class BankAccount(
        val id: String,
        val bankName: String,
        val accountNumber: String,
        val accountHolder: String,
        val ifscCode: String,
        val accountType: String,
        val branchName: String,
        val branchAddress: String,
        val city: String,
        val state: String,
        val upiId: String,
        val isPrimary: Boolean = false,
        val passbookImageUri: String? = null
    )

    data class FarmProfile(
        val name: String,
        val type: String,
        val landSize: String,
        val irrigation: String,
        val soil: String,
        val water: String,
        val description: String,
        val address: String,
        val state: String,
        val district: String,
        val pincode: String,
        val village: String,
        val taluka: String,
        val isPrimary: Boolean = false
    )
}
