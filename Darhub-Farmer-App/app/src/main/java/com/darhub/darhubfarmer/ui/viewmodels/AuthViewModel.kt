package com.darhub.darhubfarmer.ui.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.darhub.darhubfarmer.data.network.models.OtpSendResponse
import com.darhub.darhubfarmer.data.network.models.OtpVerifyResponse
import com.darhub.darhubfarmer.data.network.models.RegistrationResponse
import com.darhub.darhubfarmer.data.network.models.LoginResponse
import com.darhub.darhubfarmer.data.repository.UserRepository
import kotlinx.coroutines.launch
import okhttp3.MultipartBody
import retrofit2.Response

class AuthViewModel : ViewModel() {

    private val userRepository = UserRepository()

    private val _otpSendResponse = MutableLiveData<Response<OtpSendResponse>>()
    val otpSendResponse: LiveData<Response<OtpSendResponse>> = _otpSendResponse

    private val _otpVerifyResponse = MutableLiveData<Response<OtpVerifyResponse>>()
    val otpVerifyResponse: LiveData<Response<OtpVerifyResponse>> = _otpVerifyResponse

    private val _registrationResponse = MutableLiveData<Response<RegistrationResponse>>()
    val registrationResponse: LiveData<Response<RegistrationResponse>> = _registrationResponse

    private val _loginResponse = MutableLiveData<Response<LoginResponse>>()
    val loginResponse: LiveData<Response<LoginResponse>> = _loginResponse

    private val _errorState = MutableLiveData<String>()
    val errorState: LiveData<String> = _errorState

    fun sendOtp(email: String, mobileNumber: String) {
        viewModelScope.launch {
            try {
                val response = userRepository.sendOtp(email, mobileNumber)
                _otpSendResponse.postValue(response)
            } catch (e: Exception) {
                _errorState.postValue("Network error: ${e.message}")
            }
        }
    }

    fun login(emailOrPhone: String, password: String) {
        viewModelScope.launch {
            try {
                val response = userRepository.login(emailOrPhone, password)
                _loginResponse.postValue(response)
            } catch (e: Exception) {
                _errorState.postValue("Network error: ${e.message}")
            }
        }
    }

    fun verifyOtp(email: String, mobileNumber: String, emailOtp: String, mobileOtp: String) {
        viewModelScope.launch {
            try {
                val response = userRepository.verifyOtp(email, mobileNumber, emailOtp, mobileOtp)
                _otpVerifyResponse.postValue(response)
            } catch (e: Exception) {
                _errorState.postValue("Network error: ${e.message}")
            }
        }
    }

    fun registerFarmer(
        firstName: String,
        lastName: String,
        mobileNumber: String,
        email: String,
        password: String,
        dob: String?,
        addressJson: String,
        profileImage: MultipartBody.Part?
    ) {
        viewModelScope.launch {
            try {
                val response = userRepository.registerFarmer(
                    firstName, lastName, mobileNumber, email, password, dob, addressJson, profileImage
                )
                _registrationResponse.postValue(response)
            } catch (e: Exception) {
                _errorState.postValue("Network error: ${e.message}")
            }
        }
    }
}
