package com.example.tvsmart.model

import java.io.Serializable

/**
 * Película o serie. Los valores por defecto están vacíos a propósito: la pantalla de detalles
 * oculta los campos sin información en lugar de mostrar datos de ejemplo.
 */
data class MediaItemModel(
    val id: String,
    val title: String,
    val rating: String = "",
    val country: String = "",
    val releaseDate: String = "",
    val originalTitle: String? = null,
    val seasonEpisodeTag: String? = null, // e.g. "T1 - E5"
    val genres: List<String> = emptyList(),
    val director: String = "",
    val actors: String = "",
    val synopsis: String = "",
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val streamUrl: String = "",
    val isSeries: Boolean = false,
    val episodes: List<EpisodeModel> = emptyList(),
    val seasons: Map<String, List<EpisodeModel>> = emptyMap(),
    val hasCc: Boolean = false,
    val categoryId: String? = null,
    val durationText: String = "",
    val containerExtension: String? = null
) : Serializable

data class EpisodeModel(
    val episodeNumber: Int,
    val title: String,
    val streamUrl: String,
    val season: Int = 1,
    val episodeId: String = "",
    val plot: String = "",
    val durationText: String = "",
    val imageUrl: String? = null
) : Serializable

data class EpgProgram(
    val currentTitle: String,
    val currentTimeRange: String,
    val progressPercent: Int, // 0 - 100
    val nextTitle: String,
    val nextTimeRange: String
) : Serializable

/**
 * Claves únicas del historial de reproducción. Los episodios incluyen la temporada para que
 * el E1 de la T2 no comparta progreso con el E1 de la T1.
 */
object HistoryKeys {
    fun movie(movieId: String) = "movie:$movieId"
    fun episode(seriesId: String, season: Int, episode: Int) = "series:$seriesId:s$season:e$episode"
    /** Formato usado por versiones anteriores (sin temporada). Solo se lee, nunca se escribe. */
    fun legacyEpisode(seriesId: String, episode: Int) = "series:$seriesId:ep:$episode"
    fun seriesPrefix(seriesId: String) = "series:$seriesId:"
}
