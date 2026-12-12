package com.darhub.krishikart.data.network.models

import com.google.gson.annotations.SerializedName

// ==========================================
// Standard Envelopes & Existing Mock Models
// ==========================================

data class ProfileResponse<T>(
    @SerializedName("success") val success: Boolean,
    @SerializedName("data") val data: T
)

data class ApiResponse<T>(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String?,
    @SerializedName("data") val data: T?
)

data class MainProfileData(
    @SerializedName("user_info") val userInfo: UserInfo,
    @SerializedName("farm_summary") val farmSummary: FarmSummary
)

data class UserInfo(
    @SerializedName("name") val name: String,
    @SerializedName("verified") val verified: Boolean,
    @SerializedName("mobile_number") val mobileNumber: String,
    @SerializedName("email") val email: String,
    @SerializedName("member_since") val memberSince: String,
    @SerializedName("account_type") val accountType: String,
    @SerializedName("profile_image") val profileImage: String,
    @SerializedName("location") val location: String
)

data class FarmSummary(
    @SerializedName("total_acres") val totalAcres: String,
    @SerializedName("active_crops") val activeCrops: Int,
    @SerializedName("total_fields") val totalFields: Int,
    @SerializedName("upcoming_bookings") val upcomingBookings: Int
)

data class PersonalProfileData(
    @SerializedName("personal_info") val personalInfo: PersonalInfo,
    @SerializedName("address_details") val addressDetails: AddressDetails
)

data class PersonalInfo(
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String,
    @SerializedName("mobile_number") val mobileNumber: String,
    @SerializedName("email") val email: String,
    @SerializedName("dob") val dob: String,
    @SerializedName("profile_image") val profileImage: String,
    @SerializedName("gender") val gender: String,
    @SerializedName("marital_status") val maritalStatus: String,
    @SerializedName("education") val education: String,
    @SerializedName("occupation") val occupation: String
)

data class AddressDetails(
    @SerializedName("lane_1") val lane1: String,
    @SerializedName("lane_2") val lane2: String,
    @SerializedName("state") val state: Int,
    @SerializedName("district") val district: Int,
    @SerializedName("block") val block: Int,
    @SerializedName("village") val village: String,
    @SerializedName("pincode") val pincode: String
)

data class FarmProfileData(
    @SerializedName("farms") val farms: List<Farm>
)

data class Farm(
    @SerializedName("id") val id: Int,
    @SerializedName("farm_name") val farmName: String,
    @SerializedName("farm_type") val farmType: String,
    @SerializedName("total_land_owned") val totalLandOwned: Double,
    @SerializedName("irrigation_type") val irrigationType: String,
    @SerializedName("primary_soil_type") val primarySoilType: String,
    @SerializedName("water_source") val waterSource: String,
    @SerializedName("description") val description: String,
    @SerializedName("address") val address: AddressDetails,
    @SerializedName("fields") val fields: List<Field>
)

data class Field(
    @SerializedName("name") val name: String,
    @SerializedName("acres") val acres: Double,
    @SerializedName("soil_type") val soilType: String,
    @SerializedName("irrigation") val irrigation: String
)

data class AddressListData(
    @SerializedName("addresses") val addresses: List<AddressItem>
)

data class AddressItem(
    @SerializedName("id") val id: Int,
    @SerializedName("is_primary") val isPrimary: Boolean,
    @SerializedName("type") val type: String,
    @SerializedName("lane_1") val lane1: String,
    @SerializedName("lane_2") val lane2: String,
    @SerializedName("state") val state: Int,
    @SerializedName("district") val district: Int,
    @SerializedName("block") val block: Int,
    @SerializedName("village") val village: String,
    @SerializedName("pincode") val pincode: String
)

data class BankProfileData(
    @SerializedName("bank_accounts") val bankAccounts: List<BankAccount>,
    @SerializedName("upi_details") val upiDetails: List<UpiDetail>
)

data class BankAccount(
    @SerializedName("id") val id: Int,
    @SerializedName("bank_name") val bankName: String,
    @SerializedName("acc_holder_name") val accHolderName: String,
    @SerializedName("acc_number") val accNumber: String,
    @SerializedName("ifsc_code") val ifscCode: String,
    @SerializedName("is_primary") val isPrimary: Boolean
)

data class UpiDetail(
    @SerializedName("id") val id: Int,
    @SerializedName("upi_id") val upiId: String
)

data class UpdatePersonalProfileRequest(
    @SerializedName("personal_info") val personalInfo: PersonalInfo?,
    @SerializedName("address_details") val addressDetails: AddressDetails?
)

// ==========================================
// Alkab's User Profile Backend API Models
// ==========================================

data class ApiBaseResponse<T>(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null,
    @SerializedName("count") val count: Int? = null,
    @SerializedName("data") val data: T? = null
)

data class CombinedProfileData(
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName("personal_detail") val personalDetail: ApiPersonalDetail? = null,
    @SerializedName("address_detail") val addressDetail: ApiAddressDetail? = null,
    @SerializedName("saved_addresses") val savedAddresses: List<ApiSavedAddress>? = null
)

data class ApiPersonalDetail(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName("full_name") val fullName: String? = null,
    @SerializedName(value = "mobile_number", alternate = ["phone_number"]) val mobileNumber: String? = null,
    @SerializedName(value = "email_address", alternate = ["email"]) val emailAddress: String? = null,
    @SerializedName(value = "date_of_birth", alternate = ["dob", "dateOfBirth"]) val dateOfBirth: String? = null,
    @SerializedName("gender") val gender: String? = null,
    @SerializedName("marital_status") val maritalStatus: String? = null,
    @SerializedName("education") val education: String? = null,
    @SerializedName("occupation") val occupation: String? = null,
    @SerializedName("is_active") val isActive: Boolean? = null,
    @SerializedName("created_on") val createdOn: String? = null,
    @SerializedName("modified_on") val modifiedOn: String? = null
)

data class CreatePersonalDetailRequest(
    @SerializedName("user_id") val userId: String,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("mobile_number") val mobileNumber: String? = null,
    @SerializedName("email_address") val emailAddress: String? = null,
    @SerializedName("date_of_birth") val dateOfBirth: String? = null,
    @SerializedName("gender") val gender: String? = null,
    @SerializedName("marital_status") val maritalStatus: String? = null,
    @SerializedName("education") val education: String? = null,
    @SerializedName("occupation") val occupation: String? = null
)

data class UpdatePersonalDetailRequestPayload(
    @SerializedName("full_name") val fullName: String? = null,
    @SerializedName("mobile_number") val mobileNumber: String? = null,
    @SerializedName("email_address") val emailAddress: String? = null,
    @SerializedName("date_of_birth") val dateOfBirth: String? = null,
    @SerializedName("gender") val gender: String? = null,
    @SerializedName("marital_status") val maritalStatus: String? = null,
    @SerializedName("education") val education: String? = null,
    @SerializedName("occupation") val occupation: String? = null
)

data class ApiAddressDetail(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName("address") val address: String? = null,
    @SerializedName("state") val state: String? = null,
    @SerializedName("district") val district: String? = null,
    @SerializedName("pincode") val pincode: String? = null,
    @SerializedName(value = "village_city", alternate = ["village", "city", "villageCity"]) val villageCity: String? = null,
    @SerializedName("taluka") val taluka: String? = null,
    @SerializedName("is_active") val isActive: Boolean? = null,
    @SerializedName("created_on") val createdOn: String? = null
)

data class CreateAddressDetailRequest(
    @SerializedName("user_id") val userId: String,
    @SerializedName("address") val address: String? = null,
    @SerializedName("state") val state: String? = null,
    @SerializedName("district") val district: String? = null,
    @SerializedName("pincode") val pincode: String? = null,
    @SerializedName("village_city") val villageCity: String? = null,
    @SerializedName("taluka") val taluka: String? = null
)

data class UpdateAddressDetailRequestPayload(
    @SerializedName("address") val address: String? = null,
    @SerializedName("state") val state: String? = null,
    @SerializedName("district") val district: String? = null,
    @SerializedName("pincode") val pincode: String? = null,
    @SerializedName("village_city") val villageCity: String? = null,
    @SerializedName("taluka") val taluka: String? = null
)

data class ApiSavedAddress(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName("full_name") val fullName: String? = null,
    @SerializedName("phone_number") val phoneNumber: String? = null,
    @SerializedName("address_type") val addressType: String? = null,
    @SerializedName("flat_house_no_plot_no") val flatHouseNoPlotNo: String? = null,
    @SerializedName("area_street_locality") val areaStreetLocality: String? = null,
    @SerializedName("state") val state: String? = null,
    @SerializedName("city_district") val cityDistrict: String? = null,
    @SerializedName("pincode") val pincode: String? = null,
    @SerializedName("latitude") val latitude: Double? = null,
    @SerializedName("longitude") val longitude: Double? = null,
    @SerializedName("is_default") val isDefault: Boolean? = null,
    @SerializedName("is_active") val isActive: Boolean? = null,
    @SerializedName("created_on") val createdOn: String? = null
)

data class CreateSavedAddressRequest(
    @SerializedName("user_id") val userId: String,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("phone_number") val phoneNumber: String,
    @SerializedName("address_type") val addressType: String,
    @SerializedName("flat_house_no_plot_no") val flatHouseNoPlotNo: String,
    @SerializedName("area_street_locality") val areaStreetLocality: String,
    @SerializedName("state") val state: String,
    @SerializedName("city_district") val cityDistrict: String,
    @SerializedName("pincode") val pincode: String,
    @SerializedName("latitude") val latitude: Double? = null,
    @SerializedName("longitude") val longitude: Double? = null,
    @SerializedName("is_default") val isDefault: Boolean? = null
)

data class UpdateSavedAddressRequestPayload(
    @SerializedName("full_name") val fullName: String? = null,
    @SerializedName("phone_number") val phoneNumber: String? = null,
    @SerializedName("address_type") val addressType: String? = null,
    @SerializedName("flat_house_no_plot_no") val flatHouseNoPlotNo: String? = null,
    @SerializedName("area_street_locality") val areaStreetLocality: String? = null,
    @SerializedName("state") val state: String? = null,
    @SerializedName("city_district") val cityDistrict: String? = null,
    @SerializedName("pincode") val pincode: String? = null,
    @SerializedName("latitude") val latitude: Double? = null,
    @SerializedName("longitude") val longitude: Double? = null,
    @SerializedName("is_default") val isDefault: Boolean? = null
)
