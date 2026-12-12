package com.darhub.darhubfarmer.data.network.models

import com.google.gson.annotations.SerializedName

/**
 * Data models matching the backend "Farmer Profile API" documentation.
 */

data class ProfileResponse<T>(
    @SerializedName("success") val success: Boolean,
    @SerializedName("data") val data: T
)

// --- 1. Main Tab Data ---
data class MainProfileData(
    @SerializedName("user_info") val userInfo: ProfileUserInfo,
    @SerializedName("farm_summary") val farmSummary: FarmSummary
)

data class ProfileUserInfo(
    @SerializedName("name") val name: String? = null,
    @SerializedName("verified") val verified: Boolean = false,
    @SerializedName("mobile_number") val mobileNumber: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("member_since") val memberSince: String? = null,
    @SerializedName("account_type") val accountType: String? = null,
    @SerializedName("profile_image") val profileImage: String? = null,
    @SerializedName("location") val location: String? = null
)

data class FarmSummary(
    @SerializedName("total_acres") val totalAcres: String,
    @SerializedName("active_crops") val activeCrops: Int,
    @SerializedName("total_fields") val totalFields: Int,
    @SerializedName("upcoming_bookings") val upcomingBookings: Int
)

// --- 2. Personal Tab Data ---
data class PersonalProfileData(
    @SerializedName("personal_info") val personalInfo: PersonalInfo = PersonalInfo(),
    @SerializedName("address_details") val addressDetails: ProfileAddress? = ProfileAddress()
)

data class PersonalInfo(
    @SerializedName("first_name") val firstName: String? = null,
    @SerializedName("last_name") val lastName: String? = null,
    @SerializedName("mobile_number") val mobileNumber: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("dob") val dob: String? = null,
    @SerializedName("profile_image") val profileImage: String? = null,
    @SerializedName("gender") val gender: String = "Male",
    @SerializedName("marital_status") val maritalStatus: String = "Single",
    @SerializedName("education") val education: String = "",
    @SerializedName("occupation") val occupation: String = "Farmer"
)

data class ProfileAddress(
    @SerializedName("lane_1") val lane1: String = "",
    @SerializedName("lane_2") val lane2: String = "",
    @SerializedName("state") val state: Int = 1,
    @SerializedName("district") val district: Int = 1,
    @SerializedName("block") val block: Int = 1,
    @SerializedName("state_name") val stateName: String? = null,
    @SerializedName("district_name") val districtName: String? = null,
    @SerializedName("block_name") val blockName: String? = null,
    @SerializedName("village") val village: String = "",
    @SerializedName("pincode") val pincode: String = ""
)

// --- 3. Farm Tab Data ---
data class FarmProfileData(
    @SerializedName("farms") val farms: List<FarmDetail> = emptyList()
)

data class FarmDetail(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("farm_name") val farmName: String = "",
    @SerializedName("farm_type") val farmType: String = "",
    @SerializedName("total_land_owned") val totalLandOwned: Double = 0.0,
    @SerializedName("irrigation_type") val irrigationType: String = "",
    @SerializedName("primary_soil_type") val primarySoilType: String = "",
    @SerializedName("water_source") val waterSource: String = "",
    @SerializedName("description") val description: String = "",
    @SerializedName("address") val address: ProfileAddress = ProfileAddress(),
    @SerializedName("fields") val fields: List<FieldDetail> = emptyList()
)

data class FieldDetail(
    @SerializedName("name") val name: String = "",
    @SerializedName("acres") val acres: Double = 0.0,
    @SerializedName("soil_type") val soilType: String = "",
    @SerializedName("irrigation") val irrigation: String = ""
)

// --- 4. Address Tab Data ---
data class AddressListData(
    @SerializedName("addresses") val addresses: List<ManagedAddress> = emptyList()
)

data class ManagedAddress(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("is_primary") val isPrimary: Boolean = false,
    @SerializedName("type") val type: String = "",
    @SerializedName("lane_1") val lane1: String = "",
    @SerializedName("lane_2") val lane2: String = "",
    @SerializedName("state") val state: Int = 1,
    @SerializedName("district") val district: Int = 1,
    @SerializedName("block") val block: Int = 1,
    @SerializedName("state_name") val stateName: String? = null,
    @SerializedName("district_name") val districtName: String? = null,
    @SerializedName("block_name") val blockName: String? = null,
    @SerializedName("village") val village: String = "",
    @SerializedName("pincode") val pincode: String = ""
)

// --- 5. Bank Tab Data ---
data class BankProfileData(
    @SerializedName("bank_accounts") val bankAccounts: List<BankAccountDetail> = emptyList(),
    @SerializedName("upi_details") val upiDetails: List<UpiDetail> = emptyList()
)

data class BankAccountDetail(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("bank_name") val bankName: String = "",
    @SerializedName("acc_holder_name") val accHolderName: String = "",
    @SerializedName("acc_number") val accNumber: String = "",
    @SerializedName("ifsc_code") val ifscCode: String = "",
    @SerializedName("is_primary") val isPrimary: Boolean = false,
    @SerializedName("passbook_image_url") val passbookImageUrl: String = ""
)

data class UpiDetail(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("upi_id") val upiId: String = ""
)

// --- 6. PATCH Profile Request ---
data class UpdatePersonalProfileRequest(
    @SerializedName("personal_info") val personalInfo: PersonalInfoUpdate? = null,
    @SerializedName("address_details") val addressDetails: ProfileAddressUpdate? = null
)

data class PersonalInfoUpdate(
    @SerializedName("first_name") val firstName: String? = null,
    @SerializedName("last_name") val lastName: String? = null,
    @SerializedName("mobile_number") val mobileNumber: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("dob") val dob: String? = null,
    @SerializedName("profile_image") val profileImage: String? = null,
    @SerializedName("whatsapp_number") val whatsappNumber: String? = null
)

data class ProfileAddressUpdate(
    @SerializedName("lane_1") val lane1: String? = null,
    @SerializedName("lane_2") val lane2: String? = null,
    @SerializedName("state") val state: Int? = null,
    @SerializedName("district") val district: Int? = null,
    @SerializedName("block") val block: Int? = null,
    @SerializedName("village") val village: String? = null,
    @SerializedName("pincode") val pincode: String? = null
)

// --- 7. Profile management: addresses, bank accounts, UPI (all use the logged-in farmer's token) ---
data class MutationResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null
)

// Null fields are omitted from the JSON, so the same class serves POST (all fields) and PATCH (changed fields).
data class AddressRequest(
    @SerializedName("lane_1") val lane1: String? = null,
    @SerializedName("lane_2") val lane2: String? = null,
    @SerializedName("state") val state: Int? = null,
    @SerializedName("district") val district: Int? = null,
    @SerializedName("block") val block: Int? = null,
    @SerializedName("village") val village: String? = null,
    @SerializedName("pincode") val pincode: String? = null,
    @SerializedName("is_primary") val isPrimary: Boolean? = null
)

data class BankAccountRequest(
    @SerializedName("bank_name") val bankName: String? = null,
    @SerializedName("acc_holder_name") val accHolderName: String? = null,
    @SerializedName("acc_number") val accNumber: String? = null,
    @SerializedName("ifsc_code") val ifscCode: String? = null,
    @SerializedName("is_primary") val isPrimary: Boolean? = null
)

data class UpiRequest(
    @SerializedName("upi_id") val upiId: String
)
