package com.darhub.darhubpilot.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.darhub.darhubpilot.data.model.WorkingArea

class AppViewModel : ViewModel() {

    private val _pilotName = MutableLiveData<String>()
    val pilotName: LiveData<String> = _pilotName

    private val _pilotPhone = MutableLiveData<String>()
    val pilotPhone: LiveData<String> = _pilotPhone

    private val _pilotEmail = MutableLiveData<String>()
    val pilotEmail: LiveData<String> = _pilotEmail

    private val _pilotLocation = MutableLiveData<String>()
    val pilotLocation: LiveData<String> = _pilotLocation

    private val _pilotProfileImage = MutableLiveData<String?>()
    val pilotProfileImage: LiveData<String?> = _pilotProfileImage

    private val _selectedLanguageCode = MutableLiveData<String>("en")
    val selectedLanguageCode: LiveData<String> = _selectedLanguageCode

    private val _workingAreas = MutableLiveData<List<WorkingArea>>(emptyList())
    val workingAreas: LiveData<List<WorkingArea>> = _workingAreas

    private val _bankAccounts = MutableLiveData<List<BankAccount>>(emptyList())
    val bankAccounts: LiveData<List<BankAccount>> = _bankAccounts

    private val _notificationSettings = MutableLiveData<NotificationSettings>(NotificationSettings())
    val notificationSettings: LiveData<NotificationSettings> = _notificationSettings

    private val _privacySettings = MutableLiveData<PrivacySettings>(PrivacySettings())
    val privacySettings: LiveData<PrivacySettings> = _privacySettings

    data class BankAccount(
        val id: String = java.util.UUID.randomUUID().toString(),
        val bankName: String,
        val accountHolder: String,
        val accountNumber: String,
        val ifscCode: String,
        val accountType: String,
        val branchName: String = "",
        val branchAddress: String = "",
        val city: String = "",
        val state: String = "",
        val upiId: String = "",
        val passbookImageUri: String? = null,
        val isPrimary: Boolean = false
    )

    data class NotificationSettings(
        val pushEnabled: Boolean = true,
        val emailEnabled: Boolean = true,
        val smsEnabled: Boolean = true,
        val missionRequests: Boolean = true,
        val maintenanceAlerts: Boolean = true,
        val inventoryAlerts: Boolean = true,
        val paymentSettlements: Boolean = true,
        val systemUpdates: Boolean = true,
        val quietHoursEnabled: Boolean = false,
        val startTime: String = "10:00 PM",
        val endTime: String = "07:00 AM"
    )

    data class LanguageModel(
        val code: String,
        val nameRes: Int,
        val subNameRes: Int,
        val nativeChar: String
    )

    data class PrivacySettings(
        val twoFactorEnabled: Boolean = false,
        val profileVisibility: String = "Public",
        val dataSharing: String = "Limited",
        var personalizedRecs: Boolean = true
    )

    fun syncProfile(name: String, location: String, phone: String, email: String, profileImage: String?) {
        _pilotName.value = name
        _pilotLocation.value = location
        _pilotPhone.value = phone
        _pilotEmail.value = email
        _pilotProfileImage.value = profileImage
    }

    fun updateLanguage(code: String) {
        _selectedLanguageCode.value = code
    }

    fun addWorkingArea(area: WorkingArea) {
        val currentList = _workingAreas.value?.toMutableList() ?: mutableListOf()
        currentList.add(area)
        _workingAreas.value = currentList
    }

    fun removeWorkingArea(areaId: String) {
        val currentList = _workingAreas.value?.toMutableList() ?: mutableListOf()
        currentList.removeAll { it.id == areaId }
        _workingAreas.value = currentList
    }

    fun addBankAccount(account: BankAccount) {
        val currentList = _bankAccounts.value?.toMutableList() ?: mutableListOf()
        // If this is the first account, make it primary
        val newAccount = if (currentList.isEmpty()) account.copy(isPrimary = true) else account
        currentList.add(newAccount)
        _bankAccounts.value = currentList
    }

    fun setPrimaryBankAccount(accountId: String) {
        val currentList = _bankAccounts.value?.map {
            it.copy(isPrimary = it.id == accountId)
        } ?: emptyList()
        _bankAccounts.value = currentList
    }

    fun updateBankAccount(accountId: String, updatedAccount: BankAccount) {
        val currentList = _bankAccounts.value?.toMutableList() ?: mutableListOf()
        val index = currentList.indexOfFirst { it.id == accountId }
        if (index != -1) {
            currentList[index] = updatedAccount
            _bankAccounts.value = currentList
        }
    }

    fun updateNotificationSettings(settings: NotificationSettings) {
        _notificationSettings.value = settings
    }

    fun updatePrivacySettings(settings: PrivacySettings) {
        _privacySettings.value = settings
    }
}
