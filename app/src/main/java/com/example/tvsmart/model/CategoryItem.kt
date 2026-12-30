package com.example.tvsmart.model

import androidx.annotation.DrawableRes

data class CategoryItem(
    val id: String,
    val title: String,
    @DrawableRes val iconResId: Int
)
