package com.example.tvsmart.util

import com.example.tvsmart.R
import com.example.tvsmart.model.CategoryItem

/**
 * Secciones del menú lateral. El contenido de ejemplo (canales, películas y series de prueba)
 * fue retirado: toda la app muestra únicamente el contenido del servidor Xtream activo.
 */
object IptvChannelsProvider {

    fun getCategories(): List<CategoryItem> = listOf(
        CategoryItem("tv", "TV", R.drawable.ic_tv),
        CategoryItem("favoritos", "FAVORITOS", R.drawable.ic_history),
        CategoryItem("destacados", "DESTACADOS", R.drawable.ic_destacados),
        CategoryItem("pelicula", "PELICULA", R.drawable.ic_pelicula),
        CategoryItem("series", "SERIES", R.drawable.ic_series),
        CategoryItem("kids", "KIDS", R.drawable.ic_kids),
        CategoryItem("anime", "ANIME", R.drawable.ic_anime),
        CategoryItem("explorar", "EXPLORAR", R.drawable.ic_explorar)
    )
}
