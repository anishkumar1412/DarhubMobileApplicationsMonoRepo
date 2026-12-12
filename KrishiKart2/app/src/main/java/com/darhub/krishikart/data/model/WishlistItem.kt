package com.darhub.krishikart.data.model

data class WishlistItem(
    val id: String,
    val name: String,
    val size: String,
    val rating: Float,
    val reviewCount: Int,
    val price: Int,
    val oldPrice: Int,
    val discount: Boolean = false,
    val discountText: String = "",
    val imageResId: Int,
    var isSelected: Boolean = false
) {
    constructor(
        id: String,
        name: String,
        size: String,
        rating: Float,
        reviewCount: Int,
        price: Int,
        oldPrice: Int,
        discountText: String,
        imageResId: Int,
        isSelected: Boolean = false
    ) : this(
        id = id,
        name = name,
        size = size,
        rating = rating,
        reviewCount = reviewCount,
        price = price,
        oldPrice = oldPrice,
        discount = false,
        discountText = discountText,
        imageResId = imageResId,
        isSelected = isSelected
    )
}
