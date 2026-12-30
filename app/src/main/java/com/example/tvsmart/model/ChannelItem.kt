package com.example.tvsmart.model

/**
 * Item mostrado en la lista lateral de la pantalla principal. Puede ser un canal en vivo
 * o una película/serie (en ese caso [media] contiene los datos reales del servidor).
 */
data class ChannelItem(
    val id: String,
    val name: String,
    val badgeText: String,
    val badgeColorHex: String,
    val streamUrl: String,
    val logoUrl: String? = null,
    val categoryId: String = "tv",
    /** epg_channel_id de Xtream: se usa para encontrar la guía XMLTV del canal. */
    val epgChannelId: String? = null,
    /** Calificación (solo películas/series). Se muestra aparte, nunca dentro del nombre. */
    val rating: String? = null,
    /** Datos completos de la película/serie cuando el item no es un canal en vivo. */
    val media: MediaItemModel? = null
) {
    val isLive: Boolean
        get() = categoryId != TYPE_MOVIE && categoryId != TYPE_SERIES

    companion object {
        const val TYPE_MOVIE = "pelicula"
        const val TYPE_SERIES = "series"
    }
}
