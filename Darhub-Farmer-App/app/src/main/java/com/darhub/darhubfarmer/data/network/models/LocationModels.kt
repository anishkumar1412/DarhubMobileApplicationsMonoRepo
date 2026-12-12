package com.darhub.darhubfarmer.data.network.models

import com.google.gson.annotations.SerializedName

data class StateModel(
    @SerializedName("id") val id: Int,
    @SerializedName("state_name") val name: String
)

data class DistrictModel(
    @SerializedName("id") val id: Int,
    @SerializedName("district_name") val name: String
)

data class BlockModel(
    @SerializedName("id") val id: Int,
    @SerializedName("block_name") val name: String
)

data class PanchayatModel(
    @SerializedName("id") val id: Int,
    @SerializedName("gram_panchayat_name") val name: String
)

/** One of our rows, as matched by GET /api/locations/match. */
data class MatchedPlace(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String
)

/** What the server could match of a GPS address; a level that could not be matched with confidence is null. */
data class MatchedLocation(
    @SerializedName("state") val state: MatchedPlace? = null,
    @SerializedName("district") val district: MatchedPlace? = null,
    @SerializedName("block") val block: MatchedPlace? = null,
    @SerializedName("panchayat") val panchayat: MatchedPlace? = null,
    @SerializedName("complete") val complete: Boolean = false
)
