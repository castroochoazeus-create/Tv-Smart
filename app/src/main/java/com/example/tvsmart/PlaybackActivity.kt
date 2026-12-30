package com.example.tvsmart

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.bumptech.glide.Glide
import com.example.tvsmart.db.AppDatabase
import com.example.tvsmart.db.WatchHistoryEntity
import com.example.tvsmart.dialogs.DialogOption
import com.example.tvsmart.dialogs.IptvDialogHelper
import com.example.tvsmart.model.EpisodeModel
import com.example.tvsmart.model.HistoryKeys
import com.example.tvsmart.player.PlaybackSettings
import com.example.tvsmart.player.PlayerFactory
import com.example.tvsmart.player.PlayerRecovery
import com.example.tvsmart.player.TrackUtils
import com.example.tvsmart.util.ThemeManager
import com.example.tvsmart.xtream.XtreamManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import android.graphics.Color
import android.view.ViewGroup
import androidx.core.content.ContextCompat

import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Reproductor a pantalla completa de películas, series y episodios.
 * Reutiliza el mismo OSD del reproductor en vivo para no alterar el diseño.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class PlaybackActivity : AppCompatActivity() {

    private var exoPlayer: ExoPlayer? = null
    private var recovery: PlayerRecovery? = null
    private var playerView: PlayerView? = null

    private lateinit var osdRoot: View
    private lateinit var ivOsdPoster: android.widget.ImageView
    private lateinit var tvOsdChannelName: TextView
    private lateinit var tvOsdLiveBadge: TextView
    private lateinit var tvOsdQualityBadge: TextView
    private lateinit var tvOsdAudioBadge: TextView
    private lateinit var tvOsdClock: TextView
    private lateinit var btnOsdExitFullscreen: ImageButton
    private lateinit var ivCenterPlayPause: android.widget.ImageView
    private lateinit var tvOsdCenterFeedback: TextView
    private lateinit var tvOsdProgramTitle: TextView
    private lateinit var tvOsdPosition: TextView
    private lateinit var sbOsdTimeline: SeekBar
    private lateinit var tvOsdDuration: TextView

    private lateinit var btnOsdPrev: ImageButton
    private lateinit var btnOsdRewind10: ImageButton
    private lateinit var btnOsdPlayPause: ImageButton
    private lateinit var btnOsdForward10: ImageButton
    private lateinit var btnOsdNext: ImageButton
    private lateinit var btnOsdAspect: Button
    private lateinit var btnOsdAudio: Button
    private lateinit var btnOsdEpg: Button

    private lateinit var layoutOsdEpisodesContainer: View
    private lateinit var rvOsdEpisodes: RecyclerView
    private var osdEpisodeAdapter: OsdEpisodeAdapter? = null

    private var streamUrl: String = ""
    private var mediaTitle: String = ""
    private var mediaSubtitle: String? = null
    private var posterUrl: String? = null
    private var isLive: Boolean = false
    private var isSeries: Boolean = false
    private var contentId: String = ""
    private lateinit var db: AppDatabase
    private var serverId: String = ""
    private var appliedTheme = 0

    private var aspectIndex = 0
    private var progressSaveJob: Job? = null

    private val uiHandler = Handler(Looper.getMainLooper())
    private val osdHideRunnable = Runnable { hideOsd() }

    private val progressRunnable = object : Runnable {
        override fun run() {
            exoPlayer?.let { player ->
                if (!sbOsdTimeline.isPressed) {
                    val duration = player.duration
                    if (!isLive && duration > 0) {
                        sbOsdTimeline.progress = ((player.currentPosition * 1000) / duration).toInt().coerceIn(0, 1000)
                        tvOsdPosition.text = formatTime(player.currentPosition)
                        tvOsdDuration.text = formatTime(duration)
                    } else if (isLive) {
                        tvOsdPosition.text = "EN VIVO"
                        tvOsdDuration.text = "VIVO"
                        sbOsdTimeline.progress = 1000
                    }
                }
            }
            tvOsdClock.text = SimpleDateFormat(ThemeManager.clockPattern(this@PlaybackActivity), Locale.getDefault())
                .format(Date()).uppercase(Locale.getDefault())
            uiHandler.postDelayed(this, 1_000L)
        }
    }

    private var episodes: ArrayList<EpisodeModel> = arrayListOf()
    private var currentIndex: Int = 0
    private var seriesId: String = ""

    private val seasonsMap: Map<String, List<EpisodeModel>> by lazy {
        episodes.groupBy { "Temporada ${it.season}" }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        appliedTheme = ThemeManager.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_playback)

        streamUrl = intent.getStringExtra(EXTRA_STREAM_URL) ?: ""
        mediaTitle = intent.getStringExtra(EXTRA_TITLE) ?: "Reproducción"
        mediaSubtitle = intent.getStringExtra(EXTRA_SUBTITLE)
        posterUrl = intent.getStringExtra(EXTRA_POSTER)
        isLive = intent.getBooleanExtra(EXTRA_IS_LIVE, false)
        isSeries = intent.getBooleanExtra(EXTRA_IS_SERIES, false)
        contentId = intent.getStringExtra(EXTRA_MEDIA_ID)?.takeIf { it.isNotBlank() } ?: streamUrl
        episodes = @Suppress("UNCHECKED_CAST", "DEPRECATION")
        (intent.getSerializableExtra(EXTRA_EPISODES) as? ArrayList<EpisodeModel>) ?: arrayListOf()
        currentIndex = intent.getIntExtra(EXTRA_CURRENT_INDEX, 0)
        seriesId = intent.getStringExtra(EXTRA_SERIES_ID) ?: ""

        if (streamUrl.isBlank()) {
            Toast.makeText(this, "Este contenido no tiene un enlace de reproducción", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        db = AppDatabase.getInstance(this)
        serverId = XtreamManager.getContentScopeId(this)
        aspectIndex = PlaybackSettings.aspectIndex(this)

        initViews()
        bindOsdData()
        setupPlayer()
        setupOsdActions()
        setupBackHandler()
        hideOsd()
    }

    private fun initViews() {
        playerView = findViewById(R.id.fullscreen_player_view)
        playerView?.setShutterBackgroundColor(Color.BLACK)
        playerView?.setKeepContentOnPlayerReset(true)
        osdRoot = findViewById(R.id.playback_osd)

        ivOsdPoster = osdRoot.findViewById(R.id.iv_osd_poster)
        tvOsdChannelName = osdRoot.findViewById(R.id.tv_osd_channel_name)
        tvOsdLiveBadge = osdRoot.findViewById(R.id.tv_osd_live_badge)
        tvOsdQualityBadge = osdRoot.findViewById(R.id.tv_osd_quality_badge)
        tvOsdAudioBadge = osdRoot.findViewById(R.id.tv_osd_audio_badge)
        tvOsdClock = osdRoot.findViewById(R.id.tv_osd_clock)
        btnOsdExitFullscreen = osdRoot.findViewById(R.id.btn_osd_exit_fullscreen)
        ivCenterPlayPause = osdRoot.findViewById(R.id.iv_center_play_pause)
        tvOsdCenterFeedback = osdRoot.findViewById(R.id.tv_osd_center_feedback)
        tvOsdProgramTitle = osdRoot.findViewById(R.id.tv_osd_program_title)
        tvOsdPosition = osdRoot.findViewById(R.id.tv_osd_position)
        sbOsdTimeline = osdRoot.findViewById(R.id.sb_osd_timeline)
        tvOsdDuration = osdRoot.findViewById(R.id.tv_osd_duration)

        btnOsdPrev = osdRoot.findViewById(R.id.btn_osd_prev)
        btnOsdRewind10 = osdRoot.findViewById(R.id.btn_osd_rewind_10)
        btnOsdPlayPause = osdRoot.findViewById(R.id.btn_osd_play_pause)
        btnOsdForward10 = osdRoot.findViewById(R.id.btn_osd_forward_10)
        btnOsdNext = osdRoot.findViewById(R.id.btn_osd_next)
        btnOsdAspect = osdRoot.findViewById(R.id.btn_osd_aspect)
        btnOsdAudio = osdRoot.findViewById(R.id.btn_osd_audio)
        btnOsdEpg = osdRoot.findViewById(R.id.btn_osd_epg)

        layoutOsdEpisodesContainer = osdRoot.findViewById(R.id.layout_osd_episodes_container)
        rvOsdEpisodes = osdRoot.findViewById(R.id.rv_osd_episodes)

        // Pantalla completa limpia: el toque no abre controles ni opciones.
    }

    private fun bindOsdData() {
        if (!posterUrl.isNullOrBlank()) {
            Glide.with(this).load(posterUrl).centerCrop().into(ivOsdPoster)
        } else {
            ivOsdPoster.setImageResource(if (isSeries) R.drawable.ic_series else R.drawable.ic_pelicula)
        }
        tvOsdChannelName.text = mediaTitle
        // Mostrar únicamente el nombre de la película o serie sin detalles adicionales
        tvOsdProgramTitle.text = mediaTitle
        tvOsdLiveBadge.visibility = if (isLive) View.VISIBLE else View.GONE
        tvOsdQualityBadge.visibility = View.GONE
        tvOsdAudioBadge.visibility = View.GONE

        // Ocultar botones de opciones avanzados y barra de episodios de la línea de tiempo
        btnOsdPrev.visibility = View.GONE
        btnOsdEpg.visibility = View.GONE
        btnOsdRewind10.visibility = View.GONE
        btnOsdForward10.visibility = View.GONE
        btnOsdNext.visibility = View.GONE
        btnOsdAspect.visibility = View.GONE
        btnOsdAudio.visibility = View.GONE
        layoutOsdEpisodesContainer.visibility = View.GONE

        sbOsdTimeline.isEnabled = !isLive
        sbOsdTimeline.isFocusable = !isLive
        if (isLive) {
            sbOsdTimeline.progress = 1000
            tvOsdPosition.text = "EN VIVO"
            tvOsdDuration.text = "VIVO"
        } else {
            sbOsdTimeline.progress = 0
            tvOsdPosition.text = "00:00"
            tvOsdDuration.text = "--:--"
        }
    }

    private fun hasNextEpisode() = isSeries && episodes.isNotEmpty() && currentIndex + 1 < episodes.size

    private fun updateNextButton() {
        btnOsdNext.visibility = if (hasNextEpisode()) View.VISIBLE else View.GONE
    }

    private fun setupPlayer() {
        // Verificar soporte para formatos HLS, DASH y streams progresivos

        val player = PlayerFactory.create(this, isLive)
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) onPlaybackEnded()
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                btnOsdPlayPause.setImageResource(if (playing) R.drawable.ic_pause else R.drawable.ic_play_arrow)
                if (!playing && exoPlayer?.playbackState == Player.STATE_READY) {
                    osdRoot.visibility = View.VISIBLE
                    findViewById<View>(R.id.osd_top_bar).visibility = View.GONE
                    findViewById<LinearLayout>(R.id.osd_bottom_panel).visibility = View.GONE
                    ivCenterPlayPause.setImageResource(R.drawable.ic_circle_pause_blue)
                    ivCenterPlayPause.visibility = View.VISIBLE
                } else if (playing) {
                    ivCenterPlayPause.visibility = View.GONE
                }
            }

            override fun onTracksChanged(tracks: Tracks) = updateTrackBadges()

            override fun onVideoSizeChanged(videoSize: VideoSize) = updateTrackBadges()
        })
        exoPlayer = player
        playerView?.player = player
        recovery = PlayerRecovery(
            player = player,
            isLive = { isLive },
            onStatus = {
                showCenterFeedback(it)
                // El monitor global comprueba red + servidor (con cooldown) y, si hay
                // fallo real, muestra el diagnóstico sobre esta pantalla.
                com.example.tvsmart.util.ConnectionDiagnostics.onPlayerFailure(it)
            },
            onGiveUp = {
                com.example.tvsmart.util.ConnectionDiagnostics.onPlayerFailure("No se pudo reproducir el contenido.")
                Toast.makeText(this, "No se pudo reproducir. Verifica tu conexión o intenta más tarde.", Toast.LENGTH_LONG).show()
                uiHandler.postDelayed({ if (!isFinishing) finish() }, 3_500L)
            }
        )
        startCurrentStream()
        if (!isLive) startProgressSaver()
    }

    /** Carga el stream actual reanudando instantáneamente desde la última posición guardada. */
    private fun startCurrentStream() {
        val url = streamUrl
        if (isLive) {
            recovery?.play(url)
            return
        }
        lifecycleScope.launch {
            val start = savedResumePosition()
            if (start > 10_000L) {
                showCenterFeedback("Reanudando en ${formatTime(start)}")
                uiHandler.postDelayed({ hideCenterFeedback() }, 2_000L)
            }
            recovery?.play(url, start)
        }
    }

    private suspend fun savedResumePosition(): Long = withContext(Dispatchers.IO) {
        try {
            val dao = db.appDao()
            var saved = dao.getHistoryItem(serverId, contentId)
            if (saved == null && isSeries) {
                // Progreso guardado por versiones anteriores (sin temporada).
                val ep = episodes.getOrNull(currentIndex)
                if (ep != null && ep.season <= 1 && seriesId.isNotBlank()) {
                    saved = dao.getHistoryItem(serverId, HistoryKeys.legacyEpisode(seriesId, ep.episodeNumber))
                }
            }
            val pos = saved?.progressMs ?: 0L
            val dur = saved?.durationMs ?: 0L
            // Si estaba prácticamente terminado, empieza de nuevo en lugar de terminar al instante.
            if (dur > 0 && (pos >= dur * 95 / 100 || dur - pos < 60_000L)) 0L else pos
        } catch (_: Exception) {
            0L
        }
    }

    private fun startProgressSaver() {
        progressSaveJob?.cancel()
        progressSaveJob = lifecycleScope.launch {
            while (true) {
                delay(10_000L)
                saveProgress()
            }
        }
    }

    private fun saveProgress(markFinished: Boolean = false) {
        if (isLive) return
        val p = exoPlayer ?: return
        val dur = p.duration
        if (dur <= 0) return
        val pos = if (markFinished) dur else p.currentPosition
        if (pos <= 0) return
        val entity = WatchHistoryEntity(
            id = contentId,
            title = mediaTitle,
            posterUrl = posterUrl,
            streamUrl = streamUrl,
            mediaType = if (isSeries) "series" else "movie",
            progressMs = pos,
            durationMs = dur,
            serverId = serverId
        )
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                db.appDao().saveWatchProgress(entity)
            } catch (_: Exception) {
            }
        }
    }

    private fun onPlaybackEnded() {
        saveProgress(markFinished = true)
        if (hasNextEpisode()) {
            playEpisode(currentIndex + 1)
        } else {
            finish()
        }
    }

    private fun playEpisode(index: Int) {
        val ep = episodes.getOrNull(index) ?: return
        saveProgress()
        currentIndex = index
        streamUrl = ep.streamUrl
        mediaSubtitle = "T${ep.season} · E${ep.episodeNumber} - ${ep.title}"
        contentId = HistoryKeys.episode(seriesId, ep.season, ep.episodeNumber)
        tvOsdProgramTitle.text = mediaSubtitle
        tvOsdChannelName.text = mediaTitle
        showCenterFeedback("Siguiente: ${ep.title}")
        updateNextButton()
        osdEpisodeAdapter?.updateCurrentIndex(index)
        startCurrentStream()
    }

    private fun setupOsdActions() {
        btnOsdExitFullscreen.setOnClickListener { finish() }
        btnOsdPlayPause.setOnClickListener { togglePlayPause() }
        btnOsdRewind10.setOnClickListener { seekRelative(-10_000L) }
        btnOsdForward10.setOnClickListener { seekRelative(10_000L) }
        btnOsdNext.setOnClickListener { if (hasNextEpisode()) playEpisode(currentIndex + 1) }
        btnOsdAspect.setOnClickListener { cycleAspectRatio() }
        btnOsdAudio.setOnClickListener { showTrackDialog() }

        // Con el foco en la barra de tiempo, ◄/► mueven 10 s.
        sbOsdTimeline.setOnKeyListener { _, keyCode, event ->
            if (event.action == KeyEvent.ACTION_DOWN && !isLive) {
                when (keyCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> { seekRelative(-10_000L); true }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> { seekRelative(10_000L); true }
                    else -> false
                }
            } else {
                false
            }
        }

        sbOsdTimeline.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser && !isLive) {
                    exoPlayer?.let { player ->
                        val duration = player.duration
                        if (duration > 0) player.seekTo((progress.toLong() * duration) / 1000)
                    }
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {
                uiHandler.removeCallbacks(osdHideRunnable)
            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                scheduleOsdHide()
            }
        })
    }

    private fun showTrackDialog() {
        // Mejorar controles de reproducción con avance/retroceso rápido y subtítulos

        val player = exoPlayer ?: return
        uiHandler.removeCallbacks(osdHideRunnable)
        val sections = listOf(
            "Pista de audio" to TrackUtils.audioOptions(player).map { o -> DialogOption(o.label, o.selected) { o.onSelect(player) } },
            "Subtítulos" to TrackUtils.textOptions(player).map { o -> DialogOption(o.label, o.selected) { o.onSelect(player) } },
            "Calidad de video" to TrackUtils.videoOptions(player).map { o -> DialogOption(o.label, o.selected) { o.onSelect(player) } }
        ).filter { it.first != "Calidad de video" || it.second.isNotEmpty() }
        IptvDialogHelper.showSectionedOptions(
            this, R.drawable.ic_subtitles, "Pistas de Audio y Subtítulos",
            "Pistas disponibles en «$mediaTitle»:", sections
        )
        scheduleOsdHide()
    }

    private fun updateTrackBadges() {
        val player = exoPlayer ?: return
        val quality = TrackUtils.qualityBadge(player)
        tvOsdQualityBadge.visibility = if (quality != null) View.VISIBLE else View.GONE
        tvOsdQualityBadge.text = quality.orEmpty()
        val audio = TrackUtils.audioBadge(player)
        tvOsdAudioBadge.visibility = if (audio != null) View.VISIBLE else View.GONE
        tvOsdAudioBadge.text = audio.orEmpty()
    }

    private fun setupBackHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (osdRoot.visibility == View.VISIBLE) {
                    hideOsd()
                } else {
                    finish()
                }
            }
        })
    }

    private fun showOsdForAction() {
        osdRoot.visibility = View.VISIBLE
        scheduleOsdHide()
    }

    /** Muestra únicamente la barra de reproducción inferior con la miniatura y se oculta tras 6 segundos. */
    private fun showTimelineWithPoster() {
        osdRoot.visibility = View.VISIBLE
        // Mostrar panel inferior con timeline y miniatura
        findViewById<LinearLayout>(R.id.osd_bottom_panel).visibility = View.VISIBLE
        // Ocultar barra superior y controles completos
        findViewById<View>(R.id.osd_top_bar).visibility = View.GONE
        findViewById<LinearLayout>(R.id.layout_osd_controls_row).visibility = View.GONE
        
        // Muestra el icono de pausa central únicamente si está pausado
        if (exoPlayer?.isPlaying != true) {
            ivCenterPlayPause.setImageResource(R.drawable.ic_circle_pause_blue)
            ivCenterPlayPause.visibility = View.VISIBLE
        } else {
            ivCenterPlayPause.visibility = View.GONE
        }
        scheduleOsdHide()
    }

    private fun hideOsd() {
        osdRoot.visibility = View.GONE
        uiHandler.removeCallbacks(osdHideRunnable)
        findViewById<View>(R.id.playback_root).requestFocus()
    }

    private fun scheduleOsdHide() {
        uiHandler.removeCallbacks(osdHideRunnable)
        uiHandler.postDelayed(osdHideRunnable, 6_000L)
    }

    private fun togglePlayPause() {
        exoPlayer?.let { player ->
            if (player.isPlaying) {
                player.pause()
                osdRoot.visibility = View.VISIBLE
                findViewById<View>(R.id.osd_top_bar).visibility = View.GONE
                findViewById<LinearLayout>(R.id.osd_bottom_panel).visibility = View.GONE
                ivCenterPlayPause.setImageResource(R.drawable.ic_circle_pause_blue)
                ivCenterPlayPause.visibility = View.VISIBLE
            } else {
                if (player.playbackState == Player.STATE_IDLE) recovery?.retryNow()
                player.play()
                ivCenterPlayPause.visibility = View.GONE
                hideOsd()
            }
        }
    }

    private fun hideCenterFeedback() {
        tvOsdCenterFeedback.animate().cancel()
        tvOsdCenterFeedback.visibility = View.GONE
        if (exoPlayer?.isPlaying == true) {
            ivCenterPlayPause.visibility = View.GONE
        }
    }

    private fun seekRelative(offsetMs: Long) {
        if (isLive) {
            scheduleOsdHide()
            return
        }
        exoPlayer?.let { player ->
            val duration = player.duration
            val target = (player.currentPosition + offsetMs)
                .coerceIn(0L, if (duration > 0) duration else Long.MAX_VALUE)
            player.seekTo(target)
            showCenterFeedback(if (offsetMs > 0) "+10s ⏩" else "-10s ⏪")
            uiHandler.removeCallbacks(centerFeedbackHideRunnable)
            uiHandler.postDelayed(centerFeedbackHideRunnable, 2000L)
        }
        scheduleOsdHide()
    }

    private val centerFeedbackHideRunnable = Runnable {
        hideCenterFeedback()
    }

    private fun cycleAspectRatio() {
        aspectIndex = (aspectIndex + 1) % PlaybackSettings.ASPECT_LABELS.size
        PlaybackSettings.setAspectIndex(this, aspectIndex)
        applyAspect()
        showCenterFeedback(PlaybackSettings.ASPECT_SHORT[aspectIndex])
        scheduleOsdHide()
    }

    private fun applyAspect() {
        btnOsdAspect.text = PlaybackSettings.ASPECT_SHORT[aspectIndex]
        playerView?.resizeMode = when (aspectIndex) {
            1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            2 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
            else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        }
    }

    private fun showCenterFeedback(text: String) {
        ivCenterPlayPause.visibility = View.GONE
        tvOsdCenterFeedback.animate().cancel()
        tvOsdCenterFeedback.text = if (text.contains("❚❚")) "❚❚" else text
        tvOsdCenterFeedback.alpha = 1f
        tvOsdCenterFeedback.visibility = View.VISIBLE
    }

    private fun formatTime(millis: Long): String {
        val seconds = (millis / 1000) % 60
        val minutes = (millis / (1000 * 60)) % 60
        val hours = millis / (1000 * 60 * 60)
        return if (hours > 0) {
            String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
        }
    }

    /**
     * Pantalla completa limpia: ◄/► adelantan o retroceden y atrás sale.
     * OK, ▲, ▼ y MENU no abren controles, capítulos ni otras opciones.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> { togglePlayPause(); return true }
                KeyEvent.KEYCODE_MEDIA_PLAY -> { exoPlayer?.play(); return true }
                KeyEvent.KEYCODE_MEDIA_PAUSE -> { exoPlayer?.pause(); return true }
                KeyEvent.KEYCODE_MEDIA_REWIND, KeyEvent.KEYCODE_DPAD_LEFT -> {
                    // Para VOD: mostrar timeline con miniatura al presionar flechas
                    if (!isLive) {
                        val barVisible = osdRoot.visibility == View.VISIBLE &&
                            findViewById<LinearLayout>(R.id.osd_bottom_panel).visibility == View.VISIBLE
                        if (!barVisible) {
                            // Primera pulsación: solo se muestra la barra de reproducción
                            showTimelineWithPoster()
                        } else {
                            // Ya está visible la barra o se mantiene presionado: retroceder
                            showTimelineWithPoster()
                            seekRelative(-10_000L)
                        }
                    } else {
                        // Live TV: comportamiento original
                        showOsdForAction()
                        if (event.repeatCount > 0) seekRelative(-10_000L)
                    }
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_FAST_FORWARD, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    // Para VOD: mostrar timeline con miniatura al presionar flechas
                    if (!isLive) {
                        val barVisible = osdRoot.visibility == View.VISIBLE &&
                            findViewById<LinearLayout>(R.id.osd_bottom_panel).visibility == View.VISIBLE
                        if (!barVisible) {
                            // Primera pulsación: solo se muestra la barra de reproducción
                            showTimelineWithPoster()
                        } else {
                            // Ya está visible la barra o se mantiene presionado: avanzar
                            showTimelineWithPoster()
                            seekRelative(10_000L)
                        }
                    } else {
                        // Live TV: comportamiento original
                        showOsdForAction()
                        if (event.repeatCount > 0) seekRelative(10_000L)
                    }
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_NEXT -> {
                    if (hasNextEpisode()) playEpisode(currentIndex + 1)
                    return true
                }
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                    togglePlayPause()
                    return true
                }
                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    showPlaybackConfigMenu()
                    return true
                }
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_MENU -> return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun showPlaybackConfigMenu() {
        val player = exoPlayer ?: return
        uiHandler.removeCallbacks(osdHideRunnable)

        IptvDialogHelper.showPlaybackConfigDialog(
            context = this,
            aspectLabel = PlaybackSettings.ASPECT_SHORT[aspectIndex],
            seasons = if (isSeries) seasonsMap.keys.sorted().toList() else emptyList(),
            onAspectClick = {
                IptvDialogHelper.showOptionsDialog(
                    this, R.drawable.ic_aspect_ratio, "Formato de pantalla",
                    "Elige el modo de ajuste del video en pantalla:",
                    PlaybackSettings.ASPECT_LABELS, aspectIndex
                ) { idx ->
                    aspectIndex = idx
                    PlaybackSettings.setAspectIndex(this, aspectIndex)
                    applyAspect()
                    showCenterFeedback(PlaybackSettings.ASPECT_SHORT[aspectIndex])
                }
            },
            onAudioClick = {
                val audioOpts = TrackUtils.audioOptions(player)
                if (audioOpts.isNotEmpty()) {
                    val labels = audioOpts.map { it.label }.toTypedArray()
                    val selectedIdx = audioOpts.indexOfFirst { it.selected }.coerceAtLeast(0)
                    IptvDialogHelper.showOptionsDialog(
                        this, R.drawable.ic_subtitles, "Idioma de Audio del Servidor",
                        "Selecciona la pista de audio disponible en «$mediaTitle»:",
                        labels, selectedIdx
                    ) { idx ->
                        val opt = audioOpts.getOrNull(idx)
                        if (opt != null) {
                            opt.onSelect(player)
                            updateTrackBadges()
                            Toast.makeText(this, "Audio: ${opt.label}", Toast.LENGTH_SHORT).show()
                        }
                    }
                } else {
                    IptvDialogHelper.showOptionsDialog(
                        this, R.drawable.ic_subtitles, "Idioma de Audio Preferido",
                        "Idioma preferido del audio. Si el contenido no lo tiene, se usa la pista original.",
                        PlaybackSettings.AUDIO_LABELS, PlaybackSettings.audioIndex(this)
                    ) { audioIdx ->
                        PlaybackSettings.setAudioIndex(this, audioIdx)
                        PlayerFactory.applyTrackPreferences(this, player)
                        updateTrackBadges()
                        Toast.makeText(this, "Audio: ${PlaybackSettings.AUDIO_LABELS[audioIdx]}", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onSubtitleClick = {
                val textOpts = TrackUtils.textOptions(player)
                if (textOpts.isNotEmpty()) {
                    val labels = textOpts.map { it.label }.toTypedArray()
                    val selectedIdx = textOpts.indexOfFirst { it.selected }.coerceAtLeast(0)
                    IptvDialogHelper.showOptionsDialog(
                        this, R.drawable.ic_subtitles, "Subtítulos del Servidor",
                        "Selecciona o desactiva los subtítulos disponibles en «$mediaTitle»:",
                        labels, selectedIdx
                    ) { idx ->
                        val opt = textOpts.getOrNull(idx)
                        if (opt != null) {
                            opt.onSelect(player)
                            updateTrackBadges()
                            Toast.makeText(this, "Subtítulos: ${opt.label}", Toast.LENGTH_SHORT).show()
                        }
                    }
                } else {
                    IptvDialogHelper.showOptionsDialog(
                        this, R.drawable.ic_subtitles, "Subtítulos Preferidos",
                        "Idioma de subtítulos preferido (si el contenido los incluye).",
                        PlaybackSettings.SUB_LABELS, PlaybackSettings.subtitleIndex(this)
                    ) { subIdx ->
                        PlaybackSettings.setSubtitleIndex(this, subIdx)
                        PlayerFactory.applyTrackPreferences(this, player)
                        updateTrackBadges()
                        Toast.makeText(this, "Subtítulos: ${PlaybackSettings.SUB_LABELS[subIdx]}", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onResolutionClick = {
                val videoOpts = TrackUtils.videoOptions(player)
                if (videoOpts.isNotEmpty()) {
                    val labels = videoOpts.map { it.label }.toTypedArray()
                    val selectedIdx = videoOpts.indexOfFirst { it.selected }.coerceAtLeast(0)
                    IptvDialogHelper.showOptionsDialog(
                        this, R.drawable.ic_resolution, "Calidad de Video Disponible",
                        "Selecciona la resolución disponible para «$mediaTitle»:",
                        labels, selectedIdx
                    ) { idx ->
                        val opt = videoOpts.getOrNull(idx)
                        if (opt != null) {
                            opt.onSelect(player)
                            updateTrackBadges()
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
                        PlayerFactory.applyTrackPreferences(this, player)
                        updateTrackBadges()
                        Toast.makeText(this, "Resolución: ${PlaybackSettings.QUALITY_LABELS[which]}", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onSeasonClick = { seasonName ->
                showSeasonEpisodesDialog(seasonName)
            }
        )
    }

    private fun showSeasonEpisodesDialog(seasonName: String) {
        val seasonEpisodes = seasonsMap[seasonName].orEmpty()
        if (seasonEpisodes.isEmpty()) return
        uiHandler.removeCallbacks(osdHideRunnable)
        val labels = seasonEpisodes.map { ep -> "E${ep.episodeNumber} - ${ep.title}" }.toTypedArray()
        val currentEp = episodes.getOrNull(currentIndex)
        val selectedIdx = seasonEpisodes.indexOf(currentEp).coerceAtLeast(0)
        IptvDialogHelper.showOptionsDialog(
            this, R.drawable.ic_series, seasonName,
            "Selecciona un episodio:", labels, selectedIdx
        ) { idx ->
            val targetEp = seasonEpisodes[idx]
            val absoluteIndex = episodes.indexOf(targetEp)
            if (absoluteIndex >= 0) playEpisode(absoluteIndex)
        }
    }



    private class OsdEpisodeAdapter(
        private val episodes: List<EpisodeModel>,
        private var currentIndex: Int,
        private val onEpisodeSelected: (Int) -> Unit
    ) : RecyclerView.Adapter<OsdEpisodeAdapter.VH>() {

        fun updateCurrentIndex(index: Int) {
            val old = currentIndex
            currentIndex = index
            notifyItemChanged(old)
            notifyItemChanged(currentIndex)
        }

        class VH(val button: Button) : RecyclerView.ViewHolder(button)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val ctx = parent.context
            val density = ctx.resources.displayMetrics.density
            val btn = Button(ctx).apply {
                background = ContextCompat.getDrawable(ctx, R.drawable.bg_channel_item_selector)
                setTextColor(Color.WHITE)
                textSize = 11f
                isFocusable = true
                isClickable = true
                setPadding((10 * density).toInt(), (4 * density).toInt(), (10 * density).toInt(), (4 * density).toInt())
                layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    (34 * density).toInt()
                ).apply {
                    setMargins(0, 0, (6 * density).toInt(), 0)
                }
            }
            return VH(btn)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val ep = episodes[position]
            val isCurrent = position == currentIndex
            val label = "E${ep.episodeNumber}: ${ep.title}"
            holder.button.text = if (isCurrent) "▶ $label" else label
            holder.button.setTextColor(if (isCurrent) 0xFF4CAF50.toInt() else Color.WHITE)
            holder.button.setOnClickListener { onEpisodeSelected(position) }
        }

        override fun getItemCount() = episodes.size
    }

    override fun onResume() {
        super.onResume()
        if (ThemeManager.needsRecreate(this, appliedTheme)) {
            recreate()
            return
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        recovery?.resume()
        val player = exoPlayer
        if (player != null) {
            PlayerFactory.applyTrackPreferences(this, player)
            if (player.playbackState == Player.STATE_IDLE && recovery?.currentUrl != null) {
                recovery?.retryNow()
            }
        }
        player?.play()
        uiHandler.removeCallbacks(progressRunnable)
        uiHandler.post(progressRunnable)
    }

    override fun onPause() {
        super.onPause()
        saveProgress()
        exoPlayer?.pause()
        recovery?.pause()
        uiHandler.removeCallbacks(progressRunnable)
        uiHandler.removeCallbacks(osdHideRunnable)
    }

    override fun onDestroy() {
        saveProgress()
        exoPlayer?.release()
        exoPlayer = null
        recovery?.release()
        recovery = null

        super.onDestroy()
        progressSaveJob?.cancel()
        uiHandler.removeCallbacksAndMessages(null)
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        recovery?.release()
        recovery = null
        playerView?.player = null
        exoPlayer?.release()
        exoPlayer = null
    }

    companion object {
        const val EXTRA_STREAM_URL = "extra_stream_url"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_SUBTITLE = "extra_subtitle"
        const val EXTRA_IS_LIVE = "extra_is_live"
        const val EXTRA_MEDIA_ID = "extra_media_id"
        const val EXTRA_IS_SERIES = "extra_is_series"
        const val EXTRA_EPISODES = "extra_episodes"
        const val EXTRA_CURRENT_INDEX = "extra_current_index"
        const val EXTRA_SERIES_ID = "extra_series_id"
        const val EXTRA_POSTER = "extra_poster"

        fun createIntent(
            context: Context,
            title: String,
            subtitle: String?,
            streamUrl: String,
            isLive: Boolean = false,
            mediaId: String = "",
            isSeries: Boolean = false,
            episodes: List<EpisodeModel> = emptyList(),
            currentIndex: Int = 0,
            seriesId: String = "",
            posterUrl: String? = null
        ): Intent {
            return Intent(context, PlaybackActivity::class.java).apply {
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_SUBTITLE, subtitle)
                putExtra(EXTRA_STREAM_URL, streamUrl)
                putExtra(EXTRA_IS_LIVE, isLive)
                putExtra(EXTRA_MEDIA_ID, mediaId)
                putExtra(EXTRA_IS_SERIES, isSeries)
                putExtra(EXTRA_EPISODES, ArrayList(episodes))
                putExtra(EXTRA_CURRENT_INDEX, currentIndex)
                putExtra(EXTRA_SERIES_ID, seriesId)
                putExtra(EXTRA_POSTER, posterUrl)
            }
        }
    }
}
