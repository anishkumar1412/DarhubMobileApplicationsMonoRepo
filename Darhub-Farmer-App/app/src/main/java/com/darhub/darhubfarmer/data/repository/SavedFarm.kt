package com.darhub.darhubfarmer.data.repository

/**
 * A farm the farmer saved for quick booking. The location is stored both as ids (what the
 * backend needs when an order is created) and as names (what the farmer sees).
 *
 * Farms saved by older versions of the app only have names (ids are 0); those are matched to
 * the real location lists by name when they are used, see [hasLocationIds].
 */
data class SavedFarm(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val state: String,
    val district: String,
    val block: String,
    val panchayat: String = "",
    val village: String,
    val area: String,
    val lastUsedDate: String = "Never",
    val stateId: Int = 0,
    val districtId: Int = 0,
    val blockId: Int = 0,
    val panchayatId: Int = 0
) {
    val hasLocationIds: Boolean get() = stateId > 0 && districtId > 0 && blockId > 0
}
