package com.darhub.darhubpilot.data.model

data class WorkingArea(
    val id: String = java.util.UUID.randomUUID().toString(),
    val state: String,
    val district: String,
    val taluka: String,
    val village: String,
    val pincode: String
)
