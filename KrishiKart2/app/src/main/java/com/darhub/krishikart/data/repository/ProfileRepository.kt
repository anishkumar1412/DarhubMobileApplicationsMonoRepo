package com.darhub.krishikart.data.repository

import com.darhub.krishikart.data.network.RetrofitClient
import com.darhub.krishikart.data.network.models.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import retrofit2.Response

class ProfileRepository {

    private val apiService = RetrofitClient.instance
    private val gson = Gson()

    // =========================================================================
    // Alkab's User Profile API Repository Functions (15 Endpoints)
    // =========================================================================

    // 1. Combined Profile API (GET full profile)
    suspend fun getCombinedProfile(userId: String): Response<ApiBaseResponse<CombinedProfileData>> {
        return apiService.getCombinedProfile(userId)
    }

    // 2. Create Personal Detail (POST)
    suspend fun createPersonalDetail(request: CreatePersonalDetailRequest): Response<ApiBaseResponse<ApiPersonalDetail>> {
        return apiService.createPersonalDetail(request)
    }

    // 3. Get Personal Detail (GET)
    suspend fun getPersonalDetail(userId: String): Response<ApiBaseResponse<ApiPersonalDetail>> {
        return apiService.getPersonalDetail(userId)
    }

    // 4. Update Personal Detail (PUT)
    suspend fun updatePersonalDetail(userId: String, request: UpdatePersonalDetailRequestPayload): Response<ApiBaseResponse<ApiPersonalDetail>> {
        return apiService.updatePersonalDetail(userId, request)
    }

    // 5. Delete Personal Detail (DELETE)
    suspend fun deletePersonalDetail(userId: String): Response<ApiBaseResponse<Unit>> {
        return apiService.deletePersonalDetail(userId)
    }

    // 6. Create Address Detail (POST)
    suspend fun createAddressDetail(request: CreateAddressDetailRequest): Response<ApiBaseResponse<ApiAddressDetail>> {
        return apiService.createAddressDetail(request)
    }

    // 7. Get Address Detail (GET)
    suspend fun getAddressDetail(userId: String): Response<ApiBaseResponse<ApiAddressDetail>> {
        return apiService.getAddressDetail(userId)
    }

    // 8. Update Address Detail (PUT)
    suspend fun updateAddressDetail(userId: String, request: UpdateAddressDetailRequestPayload): Response<ApiBaseResponse<ApiAddressDetail>> {
        return apiService.updateAddressDetail(userId, request)
    }

    // 9. Delete Address Detail (DELETE)
    suspend fun deleteAddressDetail(userId: String): Response<ApiBaseResponse<Unit>> {
        return apiService.deleteAddressDetail(userId)
    }

    // 10. Add New Saved Address (POST)
    suspend fun addSavedAddress(request: CreateSavedAddressRequest): Response<ApiBaseResponse<ApiSavedAddress>> {
        return apiService.addSavedAddress(request)
    }

    // 11. Get All Saved Addresses (GET)
    suspend fun getSavedAddresses(userId: String): Response<ApiBaseResponse<List<ApiSavedAddress>>> {
        return apiService.getSavedAddresses(userId)
    }

    // 12. Get Single Address By ID (GET)
    suspend fun getSavedAddressById(id: String): Response<ApiBaseResponse<ApiSavedAddress>> {
        return apiService.getSavedAddressById(id)
    }

    // 13. Update Saved Address (PUT)
    suspend fun updateSavedAddress(id: String, request: UpdateSavedAddressRequestPayload): Response<ApiBaseResponse<ApiSavedAddress>> {
        return apiService.updateSavedAddress(id, request)
    }

    // 14. Delete Saved Address (DELETE)
    suspend fun deleteSavedAddress(id: String): Response<ApiBaseResponse<Unit>> {
        return apiService.deleteSavedAddress(id)
    }

    // 15. Set Address As Default (PATCH)
    suspend fun setAddressAsDefault(id: String): Response<ApiBaseResponse<ApiSavedAddress>> {
        return apiService.setAddressAsDefault(id)
    }

    // =========================================================================
    // Legacy / Mock Support Methods
    // =========================================================================

    suspend fun fetchProfileData(token: String, tab: String): Response<Any> {
        return apiService.getProfileData("Bearer $token", tab)
    }

    suspend fun updatePersonalProfile(
        token: String,
        request: UpdatePersonalProfileRequest
    ): Response<ApiResponse<Unit>> {
        return apiService.updatePersonalProfile("Bearer $token", "personal", request)
    }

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
