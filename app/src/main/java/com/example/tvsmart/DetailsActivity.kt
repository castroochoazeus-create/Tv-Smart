package com.example.tvsmart

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import com.example.tvsmart.adapter.EpisodeAdapter
import com.example.tvsmart.adapter.RecommendationAdapter
import com.example.tvsmart.adapter.SeasonAdapter
import com.example.tvsmart.db.AppDatabase
import com.example.tvsmart.db.FavoriteEntity
import com.example.tvsmart.db.WatchHistoryEntity
import com.example.tvsmart.dialogs.DialogOption
import com.example.tvsmart.dialogs.IptvDialogHelper
import com.example.tvsmart.model.EpisodeModel
import com.example.tvsmart.model.HistoryKeys
import com.example.tvsmart.model.MediaItemModel
import com.example.tvsmart.player.PlaybackSettings
import com.example.tvsmart.player.PlayerFactory
import com.example.tvsmart.player.PlayerRecovery
import com.example.tvsmart.player.TrackUtils
import com.example.tvsmart.util.NotificationCenter
import com.example.tvsmart.util.ThemeManager
import com.example.tvsmart.xtream.XtreamManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Ficha de película o serie con datos reales del servidor (get_vod_info / get_series_info).
 * Cada botón hace lo que indica: pantalla completa, idioma y resolución (se aplican al
 * reproductor), favorito y notificaciones de episodios nuevos.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class DetailsActivity : AppCompatActivity() {

    private var exoPlayer: ExoPlayer? = null
    private var previewRecovery: PlayerRecovery? = null
    private var mediaItem: MediaItemModel? = null
    private var isPlaying = false
    private var isFavorite = false
    private lateinit var db: AppDatabase
    private var appliedTheme = 0

    /** Temporada mostrada actualmente (se conserva al volver del reproductor). */
    private var currentSeason: String? = null
    /** Historial de la serie: id de historial -> entrada. */
    private var seriesHistory: Map<String, WatchHistoryEntity> = emptyMap()

    // Views
    private lateinit var tvTitle: TextView
    private lateinit var tvRating: TextView
    private lateinit var tvSubtitle: TextView
    private lateinit var tvSeasonEpisodeTag: TextView
    private lateinit var layoutGenres: View
    private lateinit var containerGenreChips: LinearLayout
    private lateinit var tvDirector: TextView
    private lateinit var tvActors: TextView
    private lateinit var tvSynopsis: TextView

    private lateinit var videoPreviewContainer: FrameLayout
    private lateinit var ivDetailsScreenBg: ImageView
    private lateinit var ivBackdrop: ImageView
    private lateinit var detailsPlayerView: PlayerView
    private lateinit var btnCenterPlay: ImageView
    private var currentScreenBgUrl: String? = null
    private val backdropHandler = Handler(Looper.getMainLooper())
    private var pendingBackdropRunnable: Runnable? = null

    private lateinit var btnFullscreen: View
    private lateinit var btnIdioma: View
    private lateinit var btnResolucion: View
    private lateinit var btnFavorito: View
    private lateinit var ivFavStar: ImageView
    private lateinit var btnNotificaciones: View
    private var ivNotifIcon: ImageView? = null

    private lateinit var layoutEpisodesSection: LinearLayout
    private lateinit var rvSeasons: RecyclerView
    private lateinit var rvEpisodes: RecyclerView
    private lateinit var tvEpisodeRange: TextView
    private lateinit var rvRecommendations: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        appliedTheme = ThemeManager.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_details)

        mediaItem = readMediaItem(savedInstanceState)
        if (mediaItem == null) {
            Toast.makeText(this, "No se encontró el contenido", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        db = AppDatabase.getInstance(this)
        initViews()
        bindMediaData()
        setupActionButtons()
        setupBackHandler()
        refreshFavoriteState()
        loadFullDetails()
        videoPreviewContainer.post { btnFullscreen.requestFocus() }
    }

    @Suppress("DEPRECATION")
    private fun readMediaItem(savedInstanceState: Bundle?): MediaItemModel? {
        val fromState = savedInstanceState?.getSerializable(EXTRA_MEDIA_ITEM) as? MediaItemModel
        return fromState ?: (intent.getSerializableExtra(EXTRA_MEDIA_ITEM) as? MediaItemModel)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        mediaItem?.let { outState.putSerializable(EXTRA_MEDIA_ITEM, it) }
    }

    private fun setupBackHandler() {
        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (isPlaying) {
                    stopPlayback()
                } else {
                    finish()
                }
            }
        })
    }

    private fun initViews() {
        tvTitle = findViewById(R.id.tv_media_title)
        tvRating = findViewById(R.id.tv_media_rating)
        tvSubtitle = findViewById(R.id.tv_media_subtitle)
        tvSeasonEpisodeTag = findViewById(R.id.tv_season_episode_tag)
        layoutGenres = findViewById(R.id.layout_genres)
        containerGenreChips = findViewById(R.id.container_genre_chips)
        tvDirector = findViewById(R.id.tv_director)
        tvActors = findViewById(R.id.tv_actors)
        tvSynopsis = findViewById(R.id.tv_synopsis)

        videoPreviewContainer = findViewById(R.id.video_preview_container)
        ivDetailsScreenBg = findViewById(R.id.iv_details_screen_bg)
        ivBackdrop = findViewById(R.id.iv_backdrop)
        detailsPlayerView = findViewById(R.id.details_player_view)
        btnCenterPlay = findViewById(R.id.btn_center_play)

        btnFullscreen = findViewById(R.id.btn_action_fullscreen)
        btnIdioma = findViewById(R.id.btn_action_idioma)
        btnResolucion = findViewById(R.id.btn_action_resolucion)
        btnFavorito = findViewById(R.id.btn_action_favorito)
        ivFavStar = findViewById(R.id.iv_fav_star)
        btnNotificaciones = findViewById(R.id.btn_action_notificaciones)
        ivNotifIcon = (btnNotificaciones as? LinearLayout)?.getChildAt(0) as? ImageView

        layoutEpisodesSection = findViewById(R.id.layout_episodes_section)
        rvSeasons = findViewById(R.id.rv_seasons)
        rvEpisodes = findViewById(R.id.rv_episodes)
        tvEpisodeRange = findViewById(R.id.tv_episode_range)
        rvRecommendations = findViewById(R.id.rv_recommendations)

        rvSeasons.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvEpisodes.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvRecommendations.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)

        // OK sobre la vista previa: 1.ª vez reproduce aquí, 2.ª vez abre pantalla completa.
        videoPreviewContainer.setOnClickListener {
            val item = mediaItem ?: return@setOnClickListener
            if (isPlaying) {
                playFullscreen()
            } else {
                startPreview(previewUrl(item))
            }
        }
        btnCenterPlay.setOnClickListener { playFullscreen() }
    }

    // ---------------------------------------------------------------------------------------
    // Datos
    // ---------------------------------------------------------------------------------------

    private fun bindMediaData() {
        val item = mediaItem ?: return

        tvTitle.text = item.title
        tvRating.text = if (item.rating.isNotBlank()) "${item.rating} ★" else ""
        tvRating.visibility = if (item.rating.isNotBlank()) View.VISIBLE else View.GONE

        val subtitleParts = listOf(
            item.country,
            item.releaseDate,
            item.durationText,
            item.originalTitle.orEmpty()
        ).filter { it.isNotBlank() }
        tvSubtitle.text = subtitleParts.joinToString(" | ").ifBlank {
            if (item.isSeries) "Serie TV" else "Película"
        }

        if (item.isSeries) {
            tvSeasonEpisodeTag.visibility = View.VISIBLE
            tvSeasonEpisodeTag.text = item.seasonEpisodeTag ?: "Cargando episodios…"
        } else {
            tvSeasonEpisodeTag.visibility = View.GONE
        }

        containerGenreChips.removeAllViews()
        item.genres.forEach { genre ->
            val chip = TextView(this).apply {
                text = genre
                setTextColor(ContextCompat.getColor(context, R.color.white))
                textSize = 10.5f
                setBackgroundResource(R.drawable.bg_genre_chip)
                setPadding(dpToPx(8), dpToPx(2), dpToPx(8), dpToPx(2))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dpToPx(6) }
            }
            containerGenreChips.addView(chip)
        }
        layoutGenres.visibility = if (item.genres.isEmpty()) View.GONE else View.VISIBLE

        bindLine(tvDirector, "Director", item.director)
        bindLine(tvActors, "Reparto", item.actors)
        bindLine(tvSynopsis, "Sinopsis", item.synopsis)

        val image = item.backdropUrl ?: item.posterUrl
        if (!image.isNullOrBlank()) {
            Glide.with(this).load(image).centerCrop().into(ivBackdrop)
        }
        updateScreenBackground(image)

        // "Notificaciones" solo tiene sentido en series (avisa de episodios nuevos).
        btnNotificaciones.visibility = if (item.isSeries) View.VISIBLE else View.GONE
        updateNotificationUi()
    }

    private fun bindLine(view: TextView, label: String, value: String) {
        if (value.isBlank()) {
            view.visibility = View.GONE
        } else {
            view.visibility = View.VISIBLE
            view.text = "$label : $value"
        }
    }

    /** Descarga la ficha completa del servidor y, si es serie, sus temporadas y episodios. */
    private fun loadFullDetails() {
        val item = mediaItem ?: return
        lifecycleScope.launch {
            if (XtreamManager.getSavedCredentials(this@DetailsActivity) == null) {
                if (item.isSeries) showNoEpisodes()
                return@launch
            }
            val full = withContext(Dispatchers.IO) {
                try {
                    if (item.isSeries) XtreamManager.loadSeriesDetails(item) else XtreamManager.loadMovieDetails(item)
                } catch (_: Exception) {
                    item
                }
            }
            mediaItem = full
            bindMediaData()
            if (full.isSeries) {
                NotificationCenter.markSeen(this@DetailsActivity, full)
                setupEpisodes()
            }
            setupRecommendations()
        }
    }

    // ---------------------------------------------------------------------------------------
    // Temporadas y episodios
    // ---------------------------------------------------------------------------------------

    private fun showNoEpisodes() {
        layoutEpisodesSection.visibility = View.GONE
        tvSeasonEpisodeTag.text = "Sin episodios disponibles"
    }

    private fun setupEpisodes() {
        val item = mediaItem ?: return
        if (!item.isSeries) {
            layoutEpisodesSection.visibility = View.GONE
            return
        }
        if (item.seasons.isEmpty()) {
            showNoEpisodes()
            return
        }
        lifecycleScope.launch {
            seriesHistory = loadSeriesHistory(item.id)
            val seasons = sortedSeasons(item)
            val last = lastWatchedEpisode(item)
            val season = currentSeason?.takeIf { it in item.seasons }
                ?: last?.season?.toString()?.takeIf { it in item.seasons }
                ?: seasons.first()
            currentSeason = season
            tvSeasonEpisodeTag.text = if (last != null) {
                "T${last.season} - E${last.episodeNumber} (Viendo)"
            } else {
                "T$season - E1"
            }
            renderSeasons(seasons, season)
        }
    }

    private fun sortedSeasons(item: MediaItemModel): List<String> =
        item.seasons.keys.sortedBy { it.toIntOrNull() ?: Int.MAX_VALUE }

    private suspend fun loadSeriesHistory(seriesId: String): Map<String, WatchHistoryEntity> {
        val scope = XtreamManager.getContentScopeId(this)
        return withContext(Dispatchers.IO) {
            try {
                db.appDao().getHistoryByPrefix(scope, HistoryKeys.seriesPrefix(seriesId)).associateBy { it.id }
            } catch (_: Exception) {
                emptyMap()
            }
        }
    }

    private fun historyFor(seriesId: String, ep: EpisodeModel): WatchHistoryEntity? =
        seriesHistory[HistoryKeys.episode(seriesId, ep.season, ep.episodeNumber)]
            ?: if (ep.season <= 1) seriesHistory[HistoryKeys.legacyEpisode(seriesId, ep.episodeNumber)] else null

    /** Último episodio visto (por fecha), para continuar la serie. */
    private fun lastWatchedEpisode(item: MediaItemModel): EpisodeModel? {
        var best: EpisodeModel? = null
        var bestTime = 0L
        item.seasons.values.flatten().forEach { ep ->
            val h = historyFor(item.id, ep)
            if (h != null && h.progressMs > 0 && h.lastWatchedAt > bestTime) {
                best = ep
                bestTime = h.lastWatchedAt
            }
        }
        return best
    }

    private fun renderSeasons(seasons: List<String>, selected: String) {
        layoutEpisodesSection.visibility = View.VISIBLE
        val adapter = SeasonAdapter(seasons) { season ->
            currentSeason = season
            renderEpisodes(season)
        }
        adapter.selectedIndex = seasons.indexOf(selected).coerceAtLeast(0)
        rvSeasons.adapter = adapter
        rvSeasons.scrollToPosition(adapter.selectedIndex)
        renderEpisodes(selected)
    }

    private fun renderEpisodes(seasonKey: String) {
        val item = mediaItem ?: return
        val episodes = item.seasons[seasonKey].orEmpty()
        val watched = episodes.filter { (historyFor(item.id, it)?.progressMs ?: 0L) > 0 }
            .map { it.episodeNumber }
            .toSet()
        tvEpisodeRange.text = if (episodes.isNotEmpty()) {
            "Episodios ${episodes.first().episodeNumber} - ${episodes.last().episodeNumber}"
        } else {
            "Episodios"
        }
        val adapter = EpisodeAdapter(episodes, { episode ->
            tvSeasonEpisodeTag.text = "T${episode.season} - E${episode.episodeNumber}"
            playEpisode(episodes, episodes.indexOf(episode).coerceAtLeast(0))
        }, watched)
        // Marca el último episodio visto de la temporada (o el primero).
        val lastIndex = episodes.indexOfLast { it.episodeNumber in watched }
        adapter.selectedIndex = lastIndex.coerceAtLeast(0)
        rvEpisodes.adapter = adapter
        rvEpisodes.scrollToPosition(adapter.selectedIndex)
    }

    private fun playEpisode(episodes: List<EpisodeModel>, index: Int) {
        val item = mediaItem ?: return
        val episode = episodes.getOrNull(index) ?: return
        openFullscreen(
            url = episode.streamUrl,
            title = item.title,
            subtitle = "T${episode.season} · E${episode.episodeNumber} - ${episode.title}",
            mediaId = HistoryKeys.episode(item.id, episode.season, episode.episodeNumber),
            isSeries = true,
            episodes = episodes,
            currentIndex = index,
            seriesId = item.id
        )
    }

    // ---------------------------------------------------------------------------------------
    // Botones de acción
    // ---------------------------------------------------------------------------------------

    private fun setupActionButtons() {
        btnFullscreen.setOnClickListener { playFullscreen() }

        btnIdioma.setOnClickListener {
            val player = exoPlayer
            val audioOpts = if (player != null) TrackUtils.audioOptions(player) else emptyList()
            val textOpts = if (player != null) TrackUtils.textOptions(player) else emptyList()

            if (audioOpts.isNotEmpty() || textOpts.isNotEmpty()) {
                val sections = listOfNotNull(
                    if (audioOpts.isNotEmpty()) "Pista de audio" to audioOpts.map { o -> DialogOption(o.label, o.selected) { player?.let { p -> o.onSelect(p) } } } else null,
                    if (textOpts.isNotEmpty()) "Subtítulos" to textOpts.map { o -> DialogOption(o.label, o.selected) { player?.let { p -> o.onSelect(p) } } } else null
                )
                IptvDialogHelper.showSectionedOptions(
                    this, R.drawable.ic_subtitles, "Pistas de Audio y Subtítulos",
                    "Pistas entregadas por el servidor para este contenido:", sections
                )
            } else {
                IptvDialogHelper.showOptionsDialog(
                    this, R.drawable.ic_subtitles, "Idioma de Audio Preferido",
                    "Idioma preferido del audio. Si el contenido no lo tiene, se usa la pista original.",
                    PlaybackSettings.AUDIO_LABELS, PlaybackSettings.audioIndex(this)
                ) { audioIdx ->
                    PlaybackSettings.setAudioIndex(this, audioIdx)
                    IptvDialogHelper.showOptionsDialog(
                        this, R.drawable.ic_subtitles, "Subtítulos Preferidos",
                        "Idioma de subtítulos preferido (si el contenido los incluye).",
                        PlaybackSettings.SUB_LABELS, PlaybackSettings.subtitleIndex(this)
                    ) { subIdx ->
                        PlaybackSettings.setSubtitleIndex(this, subIdx)
                        exoPlayer?.let { PlayerFactory.applyTrackPreferences(this, it) }
                        Toast.makeText(
                            this,
                            "Audio: ${PlaybackSettings.AUDIO_LABELS[audioIdx]} · Subtítulos: ${PlaybackSettings.SUB_LABELS[subIdx]}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    exoPlayer?.let { PlayerFactory.applyTrackPreferences(this, it) }
                }
            }
        }

        btnResolucion.setOnClickListener {
            val player = exoPlayer
            val videoOpts = if (player != null) TrackUtils.videoOptions(player) else emptyList()
            if (videoOpts.isNotEmpty()) {
                val labels = videoOpts.map { it.label }.toTypedArray()
                val selectedIdx = videoOpts.indexOfFirst { it.selected }.coerceAtLeast(0)
                IptvDialogHelper.showOptionsDialog(
                    this, R.drawable.ic_resolution, "Resolución de Video Disponible",
                    "Selecciona la resolución entregada por el servidor para este contenido:",
                    labels, selectedIdx
                ) { idx ->
                    val opt = videoOpts.getOrNull(idx)
                    if (opt != null && player != null) {
                        opt.onSelect(player)
                        Toast.makeText(this, "Resolución: ${opt.label}", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                IptvDialogHelper.showOptionsDialog(
                    this, R.drawable.ic_resolution, "Resolución Máxima Preferida",
                    "Limita la calidad del video (útil con conexiones lentas). «Auto» usa la mejor disponible.",
                    PlaybackSettings.QUALITY_LABELS, PlaybackSettings.qualityIndex(this)
                ) { which ->
                    PlaybackSettings.setQualityIndex(this, which)
                    exoPlayer?.let { PlayerFactory.applyTrackPreferences(this, it) }
                    Toast.makeText(this, "Resolución: ${PlaybackSettings.QUALITY_LABELS[which]}", Toast.LENGTH_SHORT).show()
                }
            }
        }

        btnFavorito.setOnClickListener { toggleFavorite() }

        btnNotificaciones.setOnClickListener {
            val item = mediaItem ?: return@setOnClickListener
            if (!item.isSeries) return@setOnClickListener
            if (NotificationCenter.isFollowing(this, item.id)) {
                NotificationCenter.unfollow(this, item.id)
                Toast.makeText(this, "Ya no recibirás avisos de «${item.title}»", Toast.LENGTH_SHORT).show()
            } else {
                NotificationCenter.follow(this, item)
                val extra = if (!NotificationCenter.newEpisodesEnabled(this)) {
                    "\n(Activa los avisos en Ajustes > Notificaciones)"
                } else ""
                Toast.makeText(this, "Te avisaremos cuando haya episodios nuevos de «${item.title}»$extra", Toast.LENGTH_LONG).show()
            }
            updateNotificationUi()
        }
    }

    private fun updateNotificationUi() {
        val item = mediaItem ?: return
        val following = item.isSeries && NotificationCenter.isFollowing(this, item.id)
        ivNotifIcon?.imageTintList = android.content.res.ColorStateList.valueOf(
            if (following) ThemeManager.accentColor(this) else ContextCompat.getColor(this, R.color.white)
        )
    }

    /** Pantalla completa: película con reanudación, o la serie desde el último episodio visto. */
    private fun playFullscreen() {
        val item = mediaItem ?: return
        if (item.isSeries) {
            if (item.seasons.isEmpty()) {
                Toast.makeText(this, "Cargando episodios…", Toast.LENGTH_SHORT).show()
                return
            }
            val last = lastWatchedEpisode(item)
            val seasonKey = last?.season?.toString()?.takeIf { it in item.seasons }
                ?: currentSeason?.takeIf { it in item.seasons }
                ?: sortedSeasons(item).first()
            val eps = item.seasons[seasonKey].orEmpty()
            val index = if (last != null) eps.indexOfFirst { it.episodeId == last.episodeId }.coerceAtLeast(0) else 0
            playEpisode(eps, index)
        } else {
            openFullscreen(
                url = item.streamUrl,
                title = item.title,
                subtitle = item.synopsis.take(120).ifBlank { null },
                mediaId = HistoryKeys.movie(item.id),
                isSeries = false
            )
        }
    }

    private fun previewUrl(item: MediaItemModel): String {
        if (item.isSeries) {
            val season = currentSeason ?: item.seasons.keys.firstOrNull() ?: return ""
            return item.seasons[season]?.firstOrNull()?.streamUrl.orEmpty()
        }
        return item.streamUrl
    }

    // ---------------------------------------------------------------------------------------
    // Vista previa (un solo reproductor activo)
    // ---------------------------------------------------------------------------------------

    private fun startPreview(url: String) {
        if (url.isBlank()) {
            Toast.makeText(this, "Contenido sin enlace de reproducción", Toast.LENGTH_SHORT).show()
            return
        }
        isPlaying = true
        ivBackdrop.visibility = View.GONE
        btnCenterPlay.visibility = View.GONE
        detailsPlayerView.visibility = View.VISIBLE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        if (exoPlayer == null) {
            val player = PlayerFactory.create(this, isLive = false)
            exoPlayer = player
            detailsPlayerView.player = player
            previewRecovery = PlayerRecovery(
                player,
                isLive = { false },
                onStatus = { status ->
                    com.example.tvsmart.util.ConnectionDiagnostics.onPlayerFailure(status)
                },
                onGiveUp = {
                    com.example.tvsmart.util.ConnectionDiagnostics.onPlayerFailure("No se pudo reproducir la vista previa.")
                }
            )
        }
        previewRecovery?.play(url)
        videoPreviewContainer.requestFocus()
    }

    private fun openFullscreen(
        url: String,
        title: String,
        subtitle: String?,
        mediaId: String = "",
        isSeries: Boolean = false,
        episodes: List<EpisodeModel> = emptyList(),
        currentIndex: Int = 0,
        seriesId: String = ""
    ) {
        if (url.isBlank()) {
            Toast.makeText(this, "Este contenido no tiene un enlace de reproducción", Toast.LENGTH_SHORT).show()
            return
        }
        // Se libera la vista previa para que haya un solo decodificador/stream activo.
        stopPlayback(releasePlayer = true)
        startActivity(
            PlaybackActivity.createIntent(
                context = this,
                title = title,
                subtitle = subtitle,
                streamUrl = url,
                isLive = false,
                mediaId = mediaId,
                isSeries = isSeries,
                episodes = episodes,
                currentIndex = currentIndex,
                seriesId = seriesId,
                posterUrl = mediaItem?.posterUrl
            )
        )
    }

    private fun stopPlayback(releasePlayer: Boolean = false) {
        isPlaying = false
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (releasePlayer) {
            previewRecovery?.release()
            previewRecovery = null
            detailsPlayerView.player = null
            exoPlayer?.release()
            exoPlayer = null
        } else {
            previewRecovery?.stop()
        }
        detailsPlayerView.visibility = View.GONE
        ivBackdrop.visibility = View.VISIBLE
        btnCenterPlay.visibility = View.VISIBLE
        videoPreviewContainer.requestFocus()
    }

    // ---------------------------------------------------------------------------------------
    // Recomendaciones (misma categoría del servidor)
    // ---------------------------------------------------------------------------------------

    private fun setupRecommendations() {
        val item = mediaItem ?: return
        lifecycleScope.launch {
            val creds = XtreamManager.getSavedCredentials(this@DetailsActivity) ?: return@launch
            val catId = item.categoryId?.takeIf { it.isNotBlank() }
            val recommended = withContext(Dispatchers.IO) {
                if (item.isSeries) {
                    val list = XtreamManager.getSeriesStreams(catId).getOrNull().orEmpty()
                    XtreamManager.mapSeriesToMediaItems(list, creds)
                } else {
                    val list = XtreamManager.getVodStreams(catId).getOrNull().orEmpty()
                    XtreamManager.mapVodToMediaItems(list, creds)
                }
            }.filter { it.id != item.id && !it.posterUrl.isNullOrBlank() }.shuffled().take(15)

            rvRecommendations.adapter = RecommendationAdapter(
                items = recommended,
                onItemClick = { selected ->
                    startActivity(createIntent(this@DetailsActivity, selected))
                },
                onItemFocused = { selected, hasFocus ->
                    if (hasFocus) {
                        updateScreenBackground(selected.backdropUrl ?: selected.posterUrl, debounced = true)
                    } else {
                        rvRecommendations.post {
                            if (!isFinishing && !isDestroyed && !rvRecommendations.hasFocus()) {
                                val current = mediaItem
                                updateScreenBackground(current?.backdropUrl ?: current?.posterUrl, debounced = true)
                            }
                        }
                    }
                }
            )
        }
    }

    // ---------------------------------------------------------------------------------------
    // Favoritos
    // ---------------------------------------------------------------------------------------

    private fun favoriteKey(item: MediaItemModel): String =
        "${if (item.isSeries) "series" else "movie"}:${item.id}"

    private fun refreshFavoriteState() {
        val item = mediaItem ?: return
        val scope = XtreamManager.getContentScopeId(this)
        lifecycleScope.launch {
            isFavorite = withContext(Dispatchers.IO) { db.appDao().isFavorite(scope, favoriteKey(item)) } > 0
            updateFavoriteUi()
        }
    }

    private fun toggleFavorite() {
        val item = mediaItem ?: return
        val key = favoriteKey(item)
        val scope = XtreamManager.getContentScopeId(this)
        val mediaType = if (item.isSeries) "series" else "movie"

        lifecycleScope.launch {
            val dao = db.appDao()
            val exists = withContext(Dispatchers.IO) { dao.isFavorite(scope, key) } > 0
            if (exists) {
                withContext(Dispatchers.IO) { dao.removeFavorite(scope, key) }
                isFavorite = false
                Toast.makeText(this@DetailsActivity, "Eliminado de Favoritos", Toast.LENGTH_SHORT).show()
            } else {
                val entity = FavoriteEntity(
                    id = key,
                    title = item.title,
                    posterUrl = item.posterUrl,
                    streamUrl = item.streamUrl,
                    rating = item.rating.ifBlank { "—" },
                    mediaType = mediaType,
                    serverId = scope
                )
                withContext(Dispatchers.IO) { dao.addFavorite(entity) }
                isFavorite = true
                Toast.makeText(this@DetailsActivity, "Añadido a Favoritos", Toast.LENGTH_SHORT).show()
            }
            updateFavoriteUi()
        }
    }

    private fun updateFavoriteUi() {
        ivFavStar.imageTintList = ContextCompat.getColorStateList(
            this,
            if (isFavorite) R.color.accent_primary else R.color.white
        )
    }

    private fun dpToPx(dp: Int): Int = (dp * resources.displayMetrics.density).toInt()

    // ---------------------------------------------------------------------------------------
    // Ciclo de vida
    // ---------------------------------------------------------------------------------------

    override fun onPause() {
        super.onPause()
        exoPlayer?.pause()
        previewRecovery?.pause()
    }

    override fun onResume() {
        super.onResume()
        if (ThemeManager.needsRecreate(this, appliedTheme)) {
            recreate()
            return
        }
        if (isPlaying) {
            previewRecovery?.resume()
            exoPlayer?.play()
        }
        // Al volver del reproductor se actualizan los episodios vistos SIN cambiar de temporada.
        val item = mediaItem
        if (item != null && item.isSeries && item.seasons.isNotEmpty()) {
            setupEpisodes()
        }
    }

    private fun updateScreenBackground(url: String?, debounced: Boolean = false) {
        if (!::ivDetailsScreenBg.isInitialized || isFinishing || isDestroyed) return
        val normalized = url?.takeIf { it.isNotBlank() }
        if (normalized == currentScreenBgUrl) return
        pendingBackdropRunnable?.let { backdropHandler.removeCallbacks(it) }
        val task = Runnable {
            if (isFinishing || isDestroyed || normalized == currentScreenBgUrl) return@Runnable
            currentScreenBgUrl = normalized
            if (normalized != null) {
                Glide.with(this)
                    .load(normalized)
                    .centerCrop()
                    .transition(DrawableTransitionOptions.withCrossFade(220))
                    .into(ivDetailsScreenBg)
            } else {
                Glide.with(this).clear(ivDetailsScreenBg)
                ivDetailsScreenBg.setImageDrawable(null)
            }
        }
        pendingBackdropRunnable = task
        if (debounced) {
            backdropHandler.postDelayed(task, 110L)
        } else {
            task.run()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        backdropHandler.removeCallbacksAndMessages(null)
        pendingBackdropRunnable = null
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        previewRecovery?.release()
        previewRecovery = null
        if (::detailsPlayerView.isInitialized) detailsPlayerView.player = null
        exoPlayer?.release()
        exoPlayer = null
    }

    companion object {
        const val EXTRA_MEDIA_ITEM = "extra_media_item"
        const val SHARED_ELEMENT_NAME = "hero"
        const val MOVIE = "Movie"

        fun createIntent(context: Context, mediaItem: MediaItemModel): Intent {
            return Intent(context, DetailsActivity::class.java).apply {
                putExtra(EXTRA_MEDIA_ITEM, mediaItem)
            }
        }
    }
}
