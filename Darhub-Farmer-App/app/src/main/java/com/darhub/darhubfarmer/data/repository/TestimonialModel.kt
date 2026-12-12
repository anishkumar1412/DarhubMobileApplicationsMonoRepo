package com.darhub.darhubfarmer.data.repository

import java.io.Serializable

data class FarmerReview(
    val id: String,
    val name: String,
    val location: String,
    val cropType: String,
    val areaSize: String,
    val rating: Float,
    val reviewText: String,
    val date: String,
    val beforeImgRes: Int?,
    val afterImgRes: Int?,
    val avatarRes: Int,
    val serviceTag: String = "Spraying Service"
) : Serializable

data class VideoTestimonial(
    val id: String,
    val title: String,
    val author: String,
    val thumbRes: Int,
    val videoUrl: String
) : Serializable

data class FarmerStory(
    val id: String,
    val title: String,
    val author: String,
    val crop: String,
    val thumbRes: Int
) : Serializable
