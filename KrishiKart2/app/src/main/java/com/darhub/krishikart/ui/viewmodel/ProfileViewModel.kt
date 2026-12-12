package com.darhub.krishikart.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.darhub.krishikart.data.network.models.*
import com.darhub.krishikart.data.repository.ProfileRepository
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.launch

class ProfileViewModel : ViewModel() {

    private val profileRepository = ProfileRepository()
    private val gson = Gson()

    // --- Alkab's User Profile LiveData ---
    private val _combinedProfileData = MutableLiveData<CombinedProfileData?>()
    val combinedProfileData: LiveData<CombinedProfileData?> = _combinedProfileData

    private val _apiPersonalDetail = MutableLiveData<ApiPersonalDetail?>()
    val apiPersonalDetail: LiveData<ApiPersonalDetail?> = _apiPersonalDetail

    private val _apiAddressDetail = MutableLiveData<ApiAddressDetail?>()
    val apiAddressDetail: LiveData<ApiAddressDetail?> = _apiAddressDetail

    private val _apiSavedAddresses = MutableLiveData<List<ApiSavedAddress>>(emptyList())
    val apiSavedAddresses: LiveData<List<ApiSavedAddress>> = _apiSavedAddresses

    private val _isLoading = MutableLiveData<Boolean>(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _operationStatus = MutableLiveData<String?>()
    val operationStatus: LiveData<String?> = _operationStatus

    // --- Legacy Profile LiveData ---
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

    // =========================================================================
    // Alkab's User Profile Backend API ViewModel Operations
    // =========================================================================

    /**
     * 1. GET Full Combined Profile (All 3 tables)
     */
    fun fetchCombinedProfile(userId: String) {
        viewModelScope.launch {
            _isLoading.postValue(true)
            try {
                val response = profileRepository.getCombinedProfile(userId)
                if (response.isSuccessful && response.body()?.success == true) {
                    val combined = response.body()?.data
                    _combinedProfileData.postValue(combined)
                    _apiPersonalDetail.postValue(combined?.personalDetail)
                    _apiAddressDetail.postValue(combined?.addressDetail)
                    _apiSavedAddresses.postValue(combined?.savedAddresses ?: emptyList())
                } else {
                    _error.postValue(response.body()?.message ?: "Failed to load profile")
                }
            } catch (e: Exception) {
                _error.postValue("Network error: ${e.localizedMessage}")
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    private fun parseApiErrorMessage(jsonString: String?): String? {
        if (jsonString.isNullOrBlank()) return null
        return try {
            val jsonObj = JsonParser.parseString(jsonString).asJsonObject
            jsonObj.get("message")?.asString
                ?: jsonObj.get("error")?.asString
                ?: jsonObj.get("msg")?.asString
        } catch (e: Exception) {
            null
        }
    }

    private fun formatDobToApiSpec(rawDob: String?): String? {
        if (rawDob.isNullOrBlank()) return null
        val trimmed = rawDob.trim()
        if (trimmed.contains("T")) {
            return trimmed.substringBefore("T")
        }
        if (trimmed.matches(Regex("""\d{4}-\d{2}-\d{2}"""))) {
            return trimmed
        }
        val parts = trimmed.split("/", "-")
        if (parts.size == 3) {
            val p0 = parts[0]
            val p1 = parts[1]
            val p2 = parts[2]
            if (p2.length == 4 && p0.length <= 2 && p1.length <= 2) {
                val day = p0.padStart(2, '0')
                val month = p1.padStart(2, '0')
                val year = p2
                return "$year-$month-$day"
            }
        }
        return trimmed
    }

    /**
     * 2 & 4. Save Personal Detail (POST with Fallback to PUT)
     */
    fun savePersonalDetail(
        userId: String,
        fullName: String,
        mobileNumber: String? = null,
        emailAddress: String? = null,
        dateOfBirth: String? = null,
        gender: String? = null,
        maritalStatus: String? = null,
        education: String? = null,
        occupation: String? = null
    ) {
        viewModelScope.launch {
            _isLoading.postValue(true)
            val sanitizedDob = formatDobToApiSpec(dateOfBirth)
            try {
                val createReq = CreatePersonalDetailRequest(
                    userId = userId,
                    fullName = fullName,
                    mobileNumber = mobileNumber?.takeIf { it.isNotBlank() },
                    emailAddress = emailAddress?.takeIf { it.isNotBlank() },
                    dateOfBirth = sanitizedDob?.takeIf { it.isNotBlank() },
                    gender = gender?.takeIf { it.isNotBlank() },
                    maritalStatus = maritalStatus?.takeIf { it.isNotBlank() },
                    education = education?.takeIf { it.isNotBlank() },
                    occupation = occupation?.takeIf { it.isNotBlank() }
                )

                val postResponse = profileRepository.createPersonalDetail(createReq)

                if (postResponse.isSuccessful && postResponse.body()?.success == true) {
                    val returnedData = postResponse.body()?.data
                    _apiPersonalDetail.postValue(returnedData)
                    val successMsg = postResponse.body()?.message ?: "Profile updated successfully"
                    _operationStatus.postValue(successMsg)
                } else {
                    val postCode = postResponse.code()
                    val postErrorJson = try { postResponse.errorBody()?.string() } catch (e: Exception) { null }
                    val postErrorMsg = parseApiErrorMessage(postErrorJson) ?: postResponse.body()?.message ?: ""

                    val updateReq = UpdatePersonalDetailRequestPayload(
                        fullName = fullName,
                        mobileNumber = mobileNumber?.takeIf { it.isNotBlank() },
                        emailAddress = emailAddress?.takeIf { it.isNotBlank() },
                        dateOfBirth = sanitizedDob?.takeIf { it.isNotBlank() },
                        gender = gender?.takeIf { it.isNotBlank() },
                        maritalStatus = maritalStatus?.takeIf { it.isNotBlank() },
                        education = education?.takeIf { it.isNotBlank() },
                        occupation = occupation?.takeIf { it.isNotBlank() }
                    )

                    val putResponse = profileRepository.updatePersonalDetail(userId, updateReq)
                    if (putResponse.isSuccessful && putResponse.body()?.success == true) {
                        val returnedData = putResponse.body()?.data
                        _apiPersonalDetail.postValue(returnedData)
                        val successMsg = putResponse.body()?.message ?: "Profile updated successfully"
                        _operationStatus.postValue(successMsg)
                    } else {
                        val putErrorJson = try { putResponse.errorBody()?.string() } catch (e: Exception) { null }
                        val putErrorMsg = parseApiErrorMessage(putErrorJson)
                            ?: putResponse.body()?.message
                            ?: if (postErrorMsg.isNotBlank()) postErrorMsg else "Failed to save profile on server (Code: $postCode)"
                        _error.postValue(putErrorMsg)
                    }
                }
            } catch (e: Exception) {
                _error.postValue("Network error: ${e.localizedMessage}")
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    /**
     * 6 & 8. Save Address Detail for Personal Info Screen (POST with PUT fallback)
     */
    fun saveAddressDetail(
        userId: String,
        address: String? = null,
        state: String? = null,
        district: String? = null,
        pincode: String? = null,
        villageCity: String? = null,
        taluka: String? = null
    ) {
        viewModelScope.launch {
            _isLoading.postValue(true)
            try {
                val createReq = CreateAddressDetailRequest(
                    userId = userId,
                    address = address?.takeIf { it.isNotBlank() },
                    state = state?.takeIf { it.isNotBlank() },
                    district = district?.takeIf { it.isNotBlank() },
                    pincode = pincode?.takeIf { it.isNotBlank() },
                    villageCity = villageCity?.takeIf { it.isNotBlank() },
                    taluka = taluka?.takeIf { it.isNotBlank() }
                )

                val postResponse = profileRepository.createAddressDetail(createReq)

                if (postResponse.isSuccessful && postResponse.body()?.success == true) {
                    _apiAddressDetail.postValue(postResponse.body()?.data)
                } else {
                    val updateReq = UpdateAddressDetailRequestPayload(
                        address = address?.takeIf { it.isNotBlank() },
                        state = state?.takeIf { it.isNotBlank() },
                        district = district?.takeIf { it.isNotBlank() },
                        pincode = pincode?.takeIf { it.isNotBlank() },
                        villageCity = villageCity?.takeIf { it.isNotBlank() },
                        taluka = taluka?.takeIf { it.isNotBlank() }
                    )
                    val putResponse = profileRepository.updateAddressDetail(userId, updateReq)
                    if (putResponse.isSuccessful && putResponse.body()?.success == true) {
                        _apiAddressDetail.postValue(putResponse.body()?.data)
                    } else {
                        val putErrorJson = try { putResponse.errorBody()?.string() } catch (e: Exception) { null }
                        val putErrorMsg = parseApiErrorMessage(putErrorJson)
                        putErrorMsg?.let { _error.postValue("Address: $it") }
                    }
                }
            } catch (e: Exception) {
                // Ignore network error in address detail background save
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    /**
     * 10. Add Saved Delivery Address (POST)
     */
    fun addSavedAddress(
        userId: String,
        fullName: String,
        phoneNumber: String,
        addressType: String,
        flatHouseNoPlotNo: String,
        areaStreetLocality: String,
        state: String,
        cityDistrict: String,
        pincode: String,
        latitude: Double? = null,
        longitude: Double? = null,
        isDefault: Boolean? = null,
        onSuccess: ((ApiSavedAddress) -> Unit)? = null
    ) {
        viewModelScope.launch {
            _isLoading.postValue(true)
            try {
                val req = CreateSavedAddressRequest(
                    userId = userId,
                    fullName = fullName,
                    phoneNumber = phoneNumber,
                    addressType = addressType,
                    flatHouseNoPlotNo = flatHouseNoPlotNo,
                    areaStreetLocality = areaStreetLocality,
                    state = state,
                    cityDistrict = cityDistrict,
                    pincode = pincode,
                    latitude = latitude,
                    longitude = longitude,
                    isDefault = isDefault
                )
                val response = profileRepository.addSavedAddress(req)
                if (response.isSuccessful && response.body()?.success == true) {
                    val saved = response.body()?.data
                    saved?.let { onSuccess?.invoke(it) }
                    _operationStatus.postValue("Address added successfully")
                    fetchSavedAddresses(userId)
                } else {
                    _error.postValue(response.body()?.message ?: "Failed to add address")
                }
            } catch (e: Exception) {
                _error.postValue("Network error: ${e.localizedMessage}")
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    /**
     * 11. GET Saved Delivery Addresses
     */
    fun fetchSavedAddresses(userId: String) {
        viewModelScope.launch {
            _isLoading.postValue(true)
            try {
                val response = profileRepository.getSavedAddresses(userId)
                if (response.isSuccessful && response.body()?.success == true) {
                    _apiSavedAddresses.postValue(response.body()?.data ?: emptyList())
                }
            } catch (e: Exception) {
                // Ignore network error in address list
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    /**
     * 13. Update Saved Delivery Address (PUT)
     */
    fun updateSavedAddress(
        id: String,
        userId: String,
        fullName: String? = null,
        phoneNumber: String? = null,
        addressType: String? = null,
        flatHouseNoPlotNo: String? = null,
        areaStreetLocality: String? = null,
        state: String? = null,
        cityDistrict: String? = null,
        pincode: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        isDefault: Boolean? = null,
        onSuccess: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            _isLoading.postValue(true)
            try {
                val req = UpdateSavedAddressRequestPayload(
                    fullName = fullName,
                    phoneNumber = phoneNumber,
                    addressType = addressType,
                    flatHouseNoPlotNo = flatHouseNoPlotNo,
                    areaStreetLocality = areaStreetLocality,
                    state = state,
                    cityDistrict = cityDistrict,
                    pincode = pincode,
                    latitude = latitude,
                    longitude = longitude,
                    isDefault = isDefault
                )
                val response = profileRepository.updateSavedAddress(id, req)
                if (response.isSuccessful && response.body()?.success == true) {
                    onSuccess?.invoke()
                    _operationStatus.postValue("Address updated successfully")
                    fetchSavedAddresses(userId)
                } else {
                    _error.postValue(response.body()?.message ?: "Failed to update address")
                }
            } catch (e: Exception) {
                _error.postValue("Network error: ${e.localizedMessage}")
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    /**
     * 14. Delete Saved Address (DELETE soft delete)
     */
    fun deleteSavedAddress(id: String, userId: String) {
        viewModelScope.launch {
            _isLoading.postValue(true)
            try {
                val response = profileRepository.deleteSavedAddress(id)
                if (response.isSuccessful && response.body()?.success == true) {
                    _operationStatus.postValue("Address deleted successfully")
                    fetchSavedAddresses(userId)
                } else {
                    _error.postValue(response.body()?.message ?: "Failed to delete address")
                }
            } catch (e: Exception) {
                _error.postValue("Network error: ${e.localizedMessage}")
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    /**
     * 15. Set Address As Default (PATCH)
     */
    fun setAddressAsDefault(id: String, userId: String) {
        viewModelScope.launch {
            _isLoading.postValue(true)
            try {
                val response = profileRepository.setAddressAsDefault(id)
                if (response.isSuccessful && response.body()?.success == true) {
                    _operationStatus.postValue("Default address updated")
                    fetchSavedAddresses(userId)
                } else {
                    _error.postValue(response.body()?.message ?: "Failed to set default address")
                }
            } catch (e: Exception) {
                _error.postValue("Network error: ${e.localizedMessage}")
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    // =========================================================================
    // Legacy Support Operations
    // =========================================================================

    fun loadProfileData(token: String, tab: String) {
        if (token.isNotEmpty()) {
            loadFromApi(token, tab)
        }
    }

    private fun loadFromApi(token: String, tab: String) {
        viewModelScope.launch {
            try {
                val response = profileRepository.fetchProfileData(token, tab)
                if (response.isSuccessful && response.body() != null) {
                    val jsonString = gson.toJson(response.body())
                    when (tab) {
                        "main" -> {
                            val parsed = gson.fromJson<ProfileResponse<MainProfileData>>(jsonString, object : TypeToken<ProfileResponse<MainProfileData>>() {}.type)
                            parsed?.data?.let { _mainProfileData.postValue(it) }
                        }
                        "personal" -> {
                            val parsed = gson.fromJson<ProfileResponse<PersonalProfileData>>(jsonString, object : TypeToken<ProfileResponse<PersonalProfileData>>() {}.type)
                            parsed?.data?.let { _personalProfileData.postValue(it) }
                        }
                        "farm" -> {
                            val parsed = gson.fromJson<ProfileResponse<FarmProfileData>>(jsonString, object : TypeToken<ProfileResponse<FarmProfileData>>() {}.type)
                            parsed?.data?.let { _farmProfileData.postValue(it) }
                        }
                        "address" -> {
                            val parsed = gson.fromJson<ProfileResponse<AddressListData>>(jsonString, object : TypeToken<ProfileResponse<AddressListData>>() {}.type)
                            parsed?.data?.let { _addressListData.postValue(it) }
                        }
                        "bank" -> {
                            val parsed = gson.fromJson<ProfileResponse<BankProfileData>>(jsonString, object : TypeToken<ProfileResponse<BankProfileData>>() {}.type)
                            parsed?.data?.let { _bankProfileData.postValue(it) }
                        }
                    }
                }
            } catch (e: Exception) {
                _error.postValue("Network error loading profile tab: $tab")
            }
        }
    }
}
