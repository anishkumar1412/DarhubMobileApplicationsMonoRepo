package com.darhub.darhubfarmer.data.repository

import java.io.Serializable

data class VideoGuideModel(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val date: String,
    val duration: String, // e.g. "04:35"
    val durationMin: Int,
    val durationSec: Int,
    val views: String, // e.g. "12.5K"
    val isFeatured: Boolean,
    val thumbResId: Int, // Placeholder for now, in real backend it will be imageUrl
    val videoUrl: String,
    val about: String,
    val learnPoints: List<String>
) : Serializable
