package com.darhub.krishikart.data.model

data class CartItem(
    val id: String,
    val name: String,
    val category: String,
    val size: String,
    val price: Int,
    val oldPrice: Int,
    val discount: Boolean = false,
    val discountText: String = "",
    val imageResId: Int = 0,
    val imageUrl: String? = null,
    var quantity: Int = 1,
    var isSelected: Boolean = true,
    val itemStatus: String? = null,
    val inventoryId: Int? = null
) {
    constructor(
        id: String,
        name: String,
        category: String,
        size: String,
        price: Int,
        oldPrice: Int,
        discountText: String,
        imageResId: Int,
        quantity: Int = 1,
        isSelected: Boolean = true
    ) : this(
        id = id,
        name = name,
        category = category,
        size = size,
        price = price,
        oldPrice = oldPrice,
        discount = false,
        discountText = discountText,
        imageResId = imageResId,
        imageUrl = null,
        quantity = quantity,
        isSelected = isSelected
    )

    constructor(
        id: String,
        name: String,
        category: String,
        size: String,
        price: Int,
        oldPrice: Int,
        discountText: String,
        imageResId: Int,
        imageUrl: String?,
        quantity: Int = 1,
        isSelected: Boolean = true
    ) : this(
        id = id,
        name = name,
        category = category,
        size = size,
        price = price,
        oldPrice = oldPrice,
        discount = false,
        discountText = discountText,
        imageResId = imageResId,
        imageUrl = imageUrl,
        quantity = quantity,
        isSelected = isSelected
    )
}
