package com.darhub.krishikart.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.darhub.krishikart.data.network.models.*
import com.darhub.krishikart.data.repository.UserRepository
import kotlinx.coroutines.launch
import retrofit2.Response

class AuthViewModel : ViewModel() {

    private val userRepository = UserRepository()

    // --- LiveData for Auth Operations ---
    private val _signupResponse = MutableLiveData<Response<LoginResponse>>()
    val signupResponse: LiveData<Response<LoginResponse>> = _signupResponse

    private val _loginResponse = MutableLiveData<Response<LoginResponse>>()
    val loginResponse: LiveData<Response<LoginResponse>> = _loginResponse

    private val _otpSendResponse = MutableLiveData<Response<OtpSendResponse>>()
    val otpSendResponse: LiveData<Response<OtpSendResponse>> = _otpSendResponse

    private val _otpVerifyResponse = MutableLiveData<Response<OtpVerifyResponse>>()
    val otpVerifyResponse: LiveData<Response<OtpVerifyResponse>> = _otpVerifyResponse

    private val _refreshTokenResponse = MutableLiveData<Response<RefreshTokenResponse>>()
    val refreshTokenResponse: LiveData<Response<RefreshTokenResponse>> = _refreshTokenResponse

    private val _myProfileResponse = MutableLiveData<Response<GetUserProfileResponse>>()
    val myProfileResponse: LiveData<Response<GetUserProfileResponse>> = _myProfileResponse

    private val _updateProfileResponse = MutableLiveData<Response<UpdateProfileResponse>>()
    val updateProfileResponse: LiveData<Response<UpdateProfileResponse>> = _updateProfileResponse

    private val _updateAddressResponse = MutableLiveData<Response<UpdateAuthAddressResponse>>()
    val updateAddressResponse: LiveData<Response<UpdateAuthAddressResponse>> = _updateAddressResponse

    private val _registrationResponse = MutableLiveData<Response<RegistrationResponse>>()
    val registrationResponse: LiveData<Response<RegistrationResponse>> = _registrationResponse

    // --- Location Master LiveData ---
    private val _statesResponse = MutableLiveData<Response<List<StateItem>>>()
    val statesResponse: LiveData<Response<List<StateItem>>> = _statesResponse

    private val _districtsResponse = MutableLiveData<Response<List<DistrictItem>>>()
    val districtsResponse: LiveData<Response<List<DistrictItem>>> = _districtsResponse

    private val _blocksResponse = MutableLiveData<Response<List<BlockItem>>>()
    val blocksResponse: LiveData<Response<List<BlockItem>>> = _blocksResponse

    private val _panchayatsResponse = MutableLiveData<Response<List<PanchayatItem>>>()
    val panchayatsResponse: LiveData<Response<List<PanchayatItem>>> = _panchayatsResponse

    private val _errorState = MutableLiveData<String>()
    val errorState: LiveData<String> = _errorState

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    // --- API Operations ---

    fun signup(request: SignupRequest) {
        viewModelScope.launch {
            _isLoading.postValue(true)
            try {
                val response = userRepository.signup(request)
                _signupResponse.postValue(response)
            } catch (e: Exception) {
                _errorState.postValue("Network error: ${e.message}")
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    fun login(identifier: String, password: String) {
        viewModelScope.launch {
            _isLoading.postValue(true)
            try {
                val response = userRepository.login(identifier, password)
                _loginResponse.postValue(response)
            } catch (e: Exception) {
                _errorState.postValue("Network error: ${e.message}")
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    fun sendOtp(email: String?, mobileNumber: String?) {
        viewModelScope.launch {
            try {
                val response = userRepository.sendOtp(mobileNumber = mobileNumber, email = email)
                _otpSendResponse.postValue(response)
            } catch (e: Exception) {
                _errorState.postValue("Network error: ${e.message}")
            }
        }
    }

    fun verifyOtp(email: String?, mobileNumber: String?, emailOtp: String?, mobileOtp: String?) {
        viewModelScope.launch {
            try {
                val response = userRepository.verifyOtp(
                    mobileOtp = mobileOtp,
                    emailOtp = emailOtp,
                    mobileNumber = mobileNumber,
                    email = email
                )
                _otpVerifyResponse.postValue(response)
            } catch (e: Exception) {
                _errorState.postValue("Network error: ${e.message}")
            }
        }
    }

    fun refreshToken(token: String) {
        viewModelScope.launch {
            try {
                val response = userRepository.refreshToken(token)
                _refreshTokenResponse.postValue(response)
            } catch (e: Exception) {
                _errorState.postValue("Failed to refresh token: ${e.message}")
            }
        }
    }

    fun fetchMyProfile(token: String) {
        viewModelScope.launch {
            try {
                val response = userRepository.getMyProfile(token)
                _myProfileResponse.postValue(response)
            } catch (e: Exception) {
                _errorState.postValue("Failed to fetch profile: ${e.message}")
            }
        }
    }

    fun updateProfile(token: String, request: UpdateProfileRequest) {
        viewModelScope.launch {
            _isLoading.postValue(true)
            try {
                val response = userRepository.updateProfile(token, request)
                _updateProfileResponse.postValue(response)
            } catch (e: Exception) {
                _errorState.postValue("Failed to update profile: ${e.message}")
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    fun updateAddress(token: String, request: UpdateAuthAddressRequest) {
        viewModelScope.launch {
            _isLoading.postValue(true)
            try {
                val response = userRepository.updateAddress(token, request)
                _updateAddressResponse.postValue(response)
            } catch (e: Exception) {
                _errorState.postValue("Failed to update address: ${e.message}")
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    // --- Location Dropdown Calls ---

    fun fetchStates() {
        viewModelScope.launch {
            try {
                val response = userRepository.getStates()
                _statesResponse.postValue(response)
            } catch (e: Exception) {
                _errorState.postValue("Failed to load states: ${e.message}")
            }
        }
    }

    fun fetchDistricts(stateId: Int) {
        viewModelScope.launch {
            try {
                val response = userRepository.getDistricts(stateId)
                _districtsResponse.postValue(response)
            } catch (e: Exception) {
                _errorState.postValue("Failed to load districts: ${e.message}")
            }
        }
    }

    fun fetchBlocks(districtId: Int) {
        viewModelScope.launch {
            try {
                val response = userRepository.getBlocks(districtId)
                _blocksResponse.postValue(response)
            } catch (e: Exception) {
                _errorState.postValue("Failed to load blocks: ${e.message}")
            }
        }
    }

    fun fetchPanchayats(blockId: Int) {
        viewModelScope.launch {
            try {
                val response = userRepository.getPanchayats(blockId)
                _panchayatsResponse.postValue(response)
            } catch (e: Exception) {
                _errorState.postValue("Failed to load panchayats: ${e.message}")
            }
        }
    }
}
