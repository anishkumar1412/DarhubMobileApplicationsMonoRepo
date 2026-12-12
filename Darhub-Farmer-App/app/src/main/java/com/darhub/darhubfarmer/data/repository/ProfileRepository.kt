package com.darhub.darhubfarmer.data.repository

import com.darhub.darhubfarmer.data.network.RetrofitClient
import com.darhub.darhubfarmer.data.network.models.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import retrofit2.Response

class ProfileRepository {

    private val apiService = RetrofitClient.apiService
    private val gson = Gson()

    /**
     * Fetches real profile data from the server.
     */
    suspend fun fetchProfileData(tab: String): Response<Any> {
        return apiService.getProfileData(tab)
    }

    suspend fun fetchProfileData(token: String, tab: String): Response<Any> {
        return apiService.getProfileData(tab)
    }

    suspend fun getMainProfile(): Response<ProfileResponse<MainProfileData>> {
        return apiService.getMainProfile()
    }

    suspend fun getPersonalProfile(): Response<ProfileResponse<PersonalProfileData>> {
        return apiService.getPersonalProfile()
    }

    suspend fun getFarmProfile(): Response<ProfileResponse<FarmProfileData>> {
        return apiService.getFarmProfile()
    }

    suspend fun getAddressProfile(): Response<ProfileResponse<AddressListData>> {
        return apiService.getAddressProfile()
    }

    suspend fun getBankProfile(): Response<ProfileResponse<BankProfileData>> {
        return apiService.getBankProfile()
    }

    /**
     * Updates personal profile data on the server.
     */
    suspend fun updatePersonalProfile(
        request: UpdatePersonalProfileRequest
    ): Response<ApiResponse<Unit>> {
        return apiService.updatePersonalProfile(request)
    }

    suspend fun updatePersonalProfile(
        token: String,
        request: UpdatePersonalProfileRequest
    ): Response<ApiResponse<Unit>> {
        return apiService.updatePersonalProfile(request)
    }

    suspend fun addAddress(request: AddressRequest) = apiService.addFarmerAddress(request)
    suspend fun updateAddress(id: Int, request: AddressRequest) = apiService.updateFarmerAddress(id, request)
    suspend fun deleteAddress(id: Int) = apiService.deleteFarmerAddress(id)

    suspend fun addBankAccount(request: BankAccountRequest) = apiService.addBankAccount(request)
    suspend fun updateBankAccount(id: Int, request: BankAccountRequest) = apiService.updateBankAccount(id, request)
    suspend fun deleteBankAccount(id: Int) = apiService.deleteBankAccount(id)

    suspend fun addUpi(upiId: String) = apiService.addUpi(UpiRequest(upiId))
    suspend fun updateUpi(id: Int, upiId: String) = apiService.updateUpi(id, UpiRequest(upiId))
    suspend fun deleteUpi(id: Int) = apiService.deleteUpi(id)

    /**
     * MOCK DATA: Returns sample data exactly matching the developer's images.
     * This allows the UI to be built before the backend is fully deployed.
     */
    fun getSampleProfileData(tab: String): Any? {
        return when (tab) {
            "main" -> {
                val json = """
                {
                  "success": true,
                  "data": {
                    "user_info": {
                      "name": "Ramesh Yadav",
                      "verified": true,
                      "mobile_number": "9876543210",
                      "email": "ramesh@example.com",
                      "member_since": "2024-03-12T10:00:00.000Z",
                      "account_type": "Farmer",
                      "profile_image": "https://url-to-image.com/profile.jpg",
                      "location": "Gondal, Rajkot"
                    },
                    "farm_summary": {
                      "total_acres": "35.6",
                      "active_crops": 4,
                      "total_fields": 4,
                      "upcoming_bookings": 2
                    }
                  }
                }
                """.trimIndent()
                gson.fromJson(json, object : TypeToken<ProfileResponse<MainProfileData>>() {}.type)
            }
            "personal" -> {
                val json = """
                {
                  "success": true,
                  "data": {
                    "personal_info": {
                      "first_name": "Ramesh",
                      "last_name": "Yadav",
                      "mobile_number": "9876543210",
                      "email": "ramesh@example.com",
                      "dob": "1990-05-12T00:00:00.000Z",
                      "profile_image": "https://url-to-image.com/profile.jpg",
                      "gender": "Male",
                      "marital_status": "Married",
                      "education": "Graduate",
                      "occupation": "Farmer"
                    },
                    "address_details": {
                      "lane_1": "Main Road",
                      "lane_2": "",
                      "state": 1,
                      "district": 5,
                      "block": 12,
                      "village": "Gondal",
                      "pincode": "360311"
                    }
                  }
                }
                """.trimIndent()
                gson.fromJson(json, object : TypeToken<ProfileResponse<PersonalProfileData>>() {}.type)
            }
            "farm" -> {
                val json = """
                {
                  "success": true,
                  "data": {
                    "farms": [
                      {
                        "id": 102,
                        "farm_name": "Yadav Farm",
                        "farm_type": "Owner",
                        "total_land_owned": 35.6,
                        "irrigation_type": "Borewell",
                        "primary_soil_type": "Clay Loam",
                        "water_source": "Borewell",
                        "description": "Agricultural farm focused on essential crops.",
                        "address": {
                          "lane_1": "Gondal Road",
                          "lane_2": "",
                          "state": 1,
                          "district": 5,
                          "block": 12,
                          "village": "Gondal",
                          "pincode": "360311"
                        },
                        "fields": [
                          {
                            "name": "Field A",
                            "acres": 12.5,
                            "soil_type": "Clay Loam",
                            "irrigation": "Borewell"
                          },
                          {
                            "name": "Field B",
                            "acres": 10.0,
                            "soil_type": "Sandy Loam",
                            "irrigation": "Drip"
                          }
                        ]
                      }
                    ]
                  }
                }
                """.trimIndent()
                gson.fromJson(json, object : TypeToken<ProfileResponse<FarmProfileData>>() {}.type)
            }
            "address" -> {
                val json = """
                {
                  "success": true,
                  "data": {
                    "addresses": [
                      {
                        "id": 101,
                        "is_primary": true,
                        "type": "Home",
                        "lane_1": "House No 5, Gondal",
                        "lane_2": "",
                        "state": 1,
                        "district": 5,
                        "block": 12,
                        "village": "Gondal",
                        "pincode": "360001"
                      },
                      {
                        "id": 102,
                        "is_primary": false,
                        "type": "Farm/Warehouse",
                        "lane_1": "Aji GIDC",
                        "lane_2": "",
                        "state": 1,
                        "district": 5,
                        "block": 12,
                        "village": "Gondal",
                        "pincode": "360003"
                      }
                    ]
                  }
                }
                """.trimIndent()
                gson.fromJson(json, object : TypeToken<ProfileResponse<AddressListData>>() {}.type)
            }
            "bank" -> {
                val json = """
                {
                  "success": true,
                  "data": {
                    "bank_accounts": [
                      {
                        "id": 15,
                        "bank_name": "State Bank of India",
                        "acc_holder_name": "Ramesh Yadav",
                        "acc_number": "XXXX XXXX 1234",
                        "ifsc_code": "SBIN0001234",
                        "is_primary": true
                      }
                    ],
                    "upi_details": [
                      {
                        "id": 8,
                        "upi_id": "rameshyadav@sbi"
                      }
                    ]
                  }
                }
                """.trimIndent()
                gson.fromJson(json, object : TypeToken<ProfileResponse<BankProfileData>>() {}.type)
            }
            else -> null
        }
    }
}
