package com.darhub.darhubfarmer.ui.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.darhub.darhubfarmer.data.network.models.*
import com.darhub.darhubfarmer.data.repository.ProfileRepository
import com.google.gson.Gson
import kotlinx.coroutines.launch
import retrofit2.Response

class ProfileViewModel : ViewModel() {

    private val profileRepository = ProfileRepository()

    private val _mainProfileData = MutableLiveData<MainProfileData>()
    val mainProfileData: LiveData<MainProfileData> = _mainProfileData

    private val _personalProfileData = MutableLiveData<PersonalProfileData>()
    val personalProfileData: LiveData<PersonalProfileData> = _personalProfileData

    private val _farmProfileData = MutableLiveData<FarmProfileData>()
    val farmProfileData: LiveData<FarmProfileData> = _farmProfileData

    private val _addressListData = MutableLiveData<AddressListData>()
    val addressListData: LiveData<AddressListData> = _addressListData

    private val _bankProfileData = MutableLiveData<BankProfileData>()
    val bankProfileData: LiveData<BankProfileData> = _bankProfileData

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _updateSuccess = MutableLiveData<Boolean>()
    val updateSuccess: LiveData<Boolean> = _updateSuccess

    /** Set to a success message after any add/edit/delete; screens show it, refresh, then call consumeActionSuccess(). */
    private val _actionSuccess = MutableLiveData<String?>()
    val actionSuccess: LiveData<String?> = _actionSuccess

    fun consumeActionSuccess() {
        _actionSuccess.value = null
    }

    fun loadProfileData(tab: String) {
        loadFromApi(tab)
    }

    // The token is attached by the network layer; kept so existing screens keep compiling.
    fun loadProfileData(token: String, tab: String) {
        loadProfileData(tab)
    }

    // --- Addresses ---
    fun addAddress(request: AddressRequest) = runAction("Address added") { profileRepository.addAddress(request) }
    fun updateAddress(id: Int, request: AddressRequest) = runAction("Address updated") { profileRepository.updateAddress(id, request) }
    fun setPrimaryAddress(id: Int) = runAction("Primary address updated") {
        profileRepository.updateAddress(id, AddressRequest(isPrimary = true))
    }
    fun deleteAddress(id: Int) = runAction("Address deleted") { profileRepository.deleteAddress(id) }

    // --- Bank accounts ---
    fun addBankAccount(request: BankAccountRequest, upiId: String? = null) = runAction("Bank account added") {
        val response = profileRepository.addBankAccount(request)
        // The optional UPI ID is a separate record; only add it once the account itself was saved.
        if (response.isSuccessful && !upiId.isNullOrBlank()) profileRepository.addUpi(upiId.trim())
        response
    }
    fun updateBankAccount(id: Int, request: BankAccountRequest) = runAction("Bank account updated") {
        profileRepository.updateBankAccount(id, request)
    }
    fun setPrimaryBankAccount(id: Int) = runAction("Primary bank account updated") {
        profileRepository.updateBankAccount(id, BankAccountRequest(isPrimary = true))
    }
    fun deleteBankAccount(id: Int) = runAction("Bank account deleted") { profileRepository.deleteBankAccount(id) }

    // --- UPI ---
    fun addUpi(upiId: String) = runAction("UPI ID added") { profileRepository.addUpi(upiId) }
    fun updateUpi(id: Int, upiId: String) = runAction("UPI ID updated") { profileRepository.updateUpi(id, upiId) }
    fun deleteUpi(id: Int) = runAction("UPI ID deleted") { profileRepository.deleteUpi(id) }

    private fun runAction(successMessage: String, call: suspend () -> Response<MutationResponse>) {
        viewModelScope.launch {
            _isLoading.postValue(true)
            _error.postValue(null)
            try {
                val response = call()
                if (response.isSuccessful) {
                    _actionSuccess.postValue(response.body()?.message ?: successMessage)
                } else {
                    _error.postValue(serverMessage(response) ?: errorMessage(response.code(), "Request failed"))
                }
            } catch (e: Exception) {
                _error.postValue(e.message ?: "Network error")
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    /** The backend explains validation errors in `message`; show that instead of a generic text. */
    private fun serverMessage(response: Response<*>): String? = try {
        Gson().fromJson(response.errorBody()?.string(), MutationResponse::class.java)?.message
    } catch (_: Exception) {
        null
    }

    private fun loadFromApi(tab: String) {
        viewModelScope.launch {
            _isLoading.postValue(true)
            _error.postValue(null)
            try {
                when (tab) {
                    "main" -> {
                        val response = profileRepository.getMainProfile()
                        if (response.isSuccessful && response.body()?.success == true && response.body()?.data != null) {
                            _mainProfileData.postValue(response.body()!!.data)
                        } else {
                            _error.postValue(errorMessage(response.code(), "Failed to load profile"))
                        }
                    }
                    "personal" -> {
                        val response = profileRepository.getPersonalProfile()
                        if (response.isSuccessful && response.body()?.success == true && response.body()?.data != null) {
                            _personalProfileData.postValue(response.body()!!.data)
                        } else {
                            _error.postValue(errorMessage(response.code(), "Failed to load personal info"))
                        }
                    }
                    "farm" -> {
                        val response = profileRepository.getFarmProfile()
                        if (response.isSuccessful && response.body()?.success == true && response.body()?.data != null) {
                            _farmProfileData.postValue(response.body()!!.data)
                        } else {
                            _error.postValue(errorMessage(response.code(), "Failed to load farm info"))
                        }
                    }
                    "address" -> {
                        val response = profileRepository.getAddressProfile()
                        if (response.isSuccessful && response.body()?.success == true && response.body()?.data != null) {
                            _addressListData.postValue(response.body()!!.data)
                        } else {
                            _error.postValue(errorMessage(response.code(), "Failed to load addresses"))
                        }
                    }
                    "bank" -> {
                        val response = profileRepository.getBankProfile()
                        if (response.isSuccessful && response.body()?.success == true && response.body()?.data != null) {
                            _bankProfileData.postValue(response.body()!!.data)
                        } else {
                            _error.postValue(errorMessage(response.code(), "Failed to load bank details"))
                        }
                    }
                    else -> _error.postValue("Invalid tab: $tab")
                }
            } catch (e: Exception) {
                _error.postValue(e.message ?: "Network error")
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    fun updatePersonalProfile(request: UpdatePersonalProfileRequest) {
        viewModelScope.launch {
            _isLoading.postValue(true)
            _error.postValue(null)
            _updateSuccess.postValue(false)
            try {
                val response = profileRepository.updatePersonalProfile(request)
                if (response.isSuccessful && response.body()?.success == true) {
                    _updateSuccess.postValue(true)
                } else {
                    _error.postValue(errorMessage(response.code(), response.body()?.message ?: "Failed to update profile"))
                }
            } catch (e: Exception) {
                _error.postValue(e.message ?: "Network error")
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    private fun errorMessage(statusCode: Int, fallback: String): String = when (statusCode) {
        400, 422 -> "Please review the details and try again"
        401 -> "Your session has expired. Please sign in again"
        403 -> "You do not have permission to access this profile"
        404 -> "Profile not found"
        409 -> "Profile could not be updated because of a conflict"
        429 -> "Too many requests. Please try again shortly"
        in 500..599 -> "The server is unavailable. Please try again later"
        else -> fallback
    }
}
