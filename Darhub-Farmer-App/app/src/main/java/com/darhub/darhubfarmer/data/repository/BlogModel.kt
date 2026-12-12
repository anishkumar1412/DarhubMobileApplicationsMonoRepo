package com.darhub.darhubfarmer.data.repository

import java.io.Serializable

data class BlogModel(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val date: String,
    val readTime: Int,
    val imageUrl: String?,
    val fullContent: String,
    val highlights: String,
    val benefits: List<String>
) : Serializable
