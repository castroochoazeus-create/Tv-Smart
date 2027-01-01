package com.example.tvsmart

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import com.example.tvsmart.adapter.CatalogPosterAdapter
import com.example.tvsmart.adapter.CategoryMenuAdapter
import com.example.tvsmart.adapter.ChannelAdapter
import com.example.tvsmart.adapter.FeaturedBannerAdapter
import com.example.tvsmart.adapter.LiveCategoryAdapter
import com.example.tvsmart.db.AppDatabase
import com.example.tvsmart.db.FavoriteEntity
import com.example.tvsmart.dialogs.DialogOption
import com.example.tvsmart.dialogs.IptvDialogHelper
import com.example.tvsmart.epg.EpgManager
import com.example.tvsmart.model.CategoryItem
import com.example.tvsmart.model.ChannelItem
import com.example.tvsmart.model.MediaItemModel
import com.example.tvsmart.parental.ParentalManager
import com.example.tvsmart.player.PlaybackSettings
import com.example.tvsmart.player.PlayerFactory
import com.example.tvsmart.player.PlayerRecovery
import com.example.tvsmart.player.TrackUtils
import com.example.tvsmart.update.GitHubUpdateManager
import com.example.tvsmart.util.CategoryManager
import com.example.tvsmart.util.ConnectionDiagnostics
import com.example.tvsmart.util.IptvChannelsProvider
import com.example.tvsmart.util.NotificationCenter
import com.example.tvsmart.util.ThemeManager
import com.example.tvsmart.view.ChristmasSnowView
import com.example.tvsmart.xtream.XtreamManager
import com.example.tvsmart.xtream.model.XtreamCategory
import com.example.tvsmart.xtream.model.XtreamCredentials
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class MainActivity : AppCompatActivity() {


    private lateinit var prefs: SharedPreferences
    private var exoPlayer: ExoPlayer? = null
    private var recovery: PlayerRecovery? = null
    private var appliedTheme = 0

    // Views
    private lateinit var tvClock: TextView
    private lateinit var rvMenu: RecyclerView
    private lateinit var rvChannels: RecyclerView
    private lateinit var playerCardContainer: View
    private lateinit var playerView: PlayerView
    private lateinit var playerLoading: ProgressBar
    private lateinit var topBar: View
    private lateinit var dashboardContent: ConstraintLayout
    private lateinit var playerInfoOverlay: View
    private lateinit var tvPlayerChannelName: TextView
    private lateinit var btnFullscreen: ImageButton
    private lateinit var btnArrowUp: ImageButton
    private lateinit var btnArrowDown: ImageButton
    private var pendingChannelFocusPosition = RecyclerView.NO_POSITION

    // EPG Views in Player Overlay
    private lateinit var tvEpgCurrentTitle: TextView
    private lateinit var tvEpgTimeRange: TextView
    private lateinit var pbEpgProgress: ProgressBar
    private lateinit var tvEpgNextTitle: TextView

    // Notification badge
    private lateinit var tvNotificationBadge: TextView
    private lateinit var christmasSnowView: ChristmasSnowView

    // Fullscreen views
    private lateinit var fullscreenContainer: View
    private var playerCardNormalLayoutParams: ConstraintLayout.LayoutParams? = null
    private var dashboardNormalLayoutParams: ConstraintLayout.LayoutParams? = null
    private val playerCardNormalPadding = IntArray(4)
    private val dashboardNormalPadding = IntArray(4)
    private var playerCardNormalBackground: Drawable? = null
    private var playerInfoNormalVisibility = View.VISIBLE
    private var topBarNormalVisibility = View.VISIBLE
    private val hiddenDashboardChildren = mutableListOf<Pair<View, Int>>()
    private lateinit var liveChannelsPanel: View
    private lateinit var rvLivePanelChannels: RecyclerView
    private lateinit var tvLivePanelTitle: TextView
    private var livePanelAdapter: ChannelAdapter? = null
    private var isLiveChannelPanelOpen = false
    private var pendingLivePanelFocusPosition = RecyclerView.NO_POSITION
    private var livePanelTitle = "Televisión en Vivo"
    private lateinit var liveCategoriesPanel: View
    private lateinit var rvLivePanelCategories: RecyclerView
    private lateinit var tvLiveCategoriesStatus: TextView
    private var liveCategoriesAdapter: LiveCategoryAdapter? = null
    private var isLiveCategoryPanelOpen = false
    private var liveCategoriesLoaded = false
    private var liveCategories: List<XtreamCategory> = emptyList()
    private var liveCategoriesLoadJob: Job? = null
    private var selectedLiveCategoryId = ""
    private var lastFocusedLiveCategoryId: String? = null
    private var lastFocusedLiveChannelId: String? = null

    // OSD Views
    private lateinit var osdRoot: View
    private lateinit var tvOsdChannelName: TextView
    private lateinit var tvOsdLiveBadge: TextView
    private lateinit var tvOsdQualityBadge: TextView
    private lateinit var tvOsdAudioBadge: TextView
    private lateinit var tvOsdClock: TextView
    private lateinit var btnOsdExitFullscreen: ImageButton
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

    // Catálogo de películas y series (tarjetas verticales a pantalla completa)
    private lateinit var ivExploreBackdrop: ImageView
    private lateinit var exploreBackdropScrim: View
    private var currentExploreBackdropUrl: String? = null
    private var pendingExploreBackdropRunnable: Runnable? = null
    private lateinit var rvCatalog: RecyclerView
    private lateinit var tvCatalogTitle: TextView
    private lateinit var tvCatalogSubtitle: TextView
    private lateinit var pbCatalogLoading: ProgressBar
    private lateinit var tvCatalogEmpty: TextView
    private var catalogAdapter: CatalogPosterAdapter? = null
    private var catalogMode = false
    private var catalogHadPlayback = false
    private var catalogHadRecovery = false
    private var catalogSectionTitle = "🎬 Películas"

    // Adapters & Data
    private lateinit var categoryAdapter: CategoryMenuAdapter
    private lateinit var channelAdapter: ChannelAdapter

    /** Canales en vivo de la categoría de TV cargada (no se pisa al ver favoritos o películas). */
    private val liveChannels = mutableListOf<ChannelItem>()
    /** Lista que se está mostrando a la derecha (canales, películas, series o favoritos). */
    private var displayedItems: List<ChannelItem> = emptyList()
    /** Canales usados para "canal anterior / siguiente". */
    private var playbackQueue: List<ChannelItem> = emptyList()

    private var currentChannel: ChannelItem? = null
    private var isFullscreen = false
    private var currentAspectIndex = 0

    private var favoritesJob: Job? = null
    private var destacadosJob: Job? = null
    private var epgJob: Job? = null
    private var loadJob: Job? = null
    private var updatePollJob: Job? = null
    private var serverAlertsJob: Job? = null
    private var isUpdateDialogShowing = false
    private var promptedUpdateVersion: String? = null
    private var lastActiveScopeId: String? = null
    private var lastMenuSignature: String = ""
    private var exitConfirmed = false
    private var initialPlaybackDone = false
    private var expiryShown = false

    /** Reintentos seguidos del reproductor sin llegar a reproducir (indica servidor caído). */
    private var consecutiveRetries = 0

    private val osdHandler = Handler(Looper.getMainLooper())
    private val osdHideRunnable = Runnable { hideOsd() }
    private val liveChannelPanelHideRunnable = Runnable { hideLiveChannelPanel() }

    private val clockHandler = Handler(Looper.getMainLooper())
    private val clockRunnable = object : Runnable {
        override fun run() {
            try {
                val formatted = SimpleDateFormat(ThemeManager.clockPattern(this@MainActivity), Locale.getDefault())
                    .format(Date())
                    .uppercase(Locale.getDefault())
                if (::tvClock.isInitialized) tvClock.text = formatted
                if (::tvOsdClock.isInitialized) tvOsdClock.text = formatted
            } catch (_: Exception) {
            }
            clockHandler.postDelayed(this, 10_000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        appliedTheme = ThemeManager.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        currentAspectIndex = PlaybackSettings.aspectIndex(this)

        initViews()
        initOsdViews()
        setupTopBarActions()
        setupCategoryMenu()
        setupChannelsList()
        setupLiveChannelPanel()
        setupLiveCategoryPanel()
        setupCatalogViews()
        setupExoPlayer()
        setupBackHandler()
        updateNetworkIcon()
        // Diagnóstico global: la ventana se muestre en todas las pantallas y se
        // oculte al restablecerse. Aquí se aporta el estado del canal y la
        // acción de reanudar al recuperar la conexión.
        ConnectionDiagnostics.setAppStatusProvider { describeAppStatus() }
        ConnectionDiagnostics.setPlaybackHealthyProvider {
            val player = exoPlayer
            player != null && player.playerError == null &&
                (player.isPlaying || (player.playWhenReady && isLivePlaybackActive()))
        }
        ConnectionDiagnostics.setOnRestored {
            consecutiveRetries = 0
            recovery?.retryNow()
            if (lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED) &&
                liveChannels.isEmpty() && !ParentalManager.isKidsModeOn(this)
            ) {
                XtreamManager.getSavedCredentials(this)?.let { loadXtreamChannels(it) }
            }
        }

        checkInitialXtreamSession()
        clockHandler.post(clockRunnable)
        playerCardContainer.post { playerCardContainer.requestFocus() }
    }

    /** true cuando la TV en vivo está ocupando el reproductor principal. */
    private fun isLivePlaybackActive(): Boolean =
        currentChannel != null && !catalogMode && !destacadosMode

    /** Pausa la nieve animada solo en las pantallas que la cubren; sigue activa junto al reproductor central. */
    private fun updateBackgroundAnimation() {
        if (!::christmasSnowView.isInitialized || isFinishing || isDestroyed) return
        val stop = isFullscreen || catalogMode || destacadosMode
        if (stop) christmasSnowView.stopAnimation() else christmasSnowView.startAnimation()
    }

    // ---------------------------------------------------------------------------------------
    // Views
    // ---------------------------------------------------------------------------------------

    private fun updateNetworkIcon() {
        // Optimizar navegación entre pantallas

        val btnNetwork = findViewById<ImageButton>(R.id.btn_network) ?: return
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val network = cm?.activeNetwork
        val caps = cm?.getNetworkCapabilities(network)
        val isEthernet = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true

        when {
            isEthernet -> {
                btnNetwork.setImageResource(R.drawable.ic_server)
                btnNetwork.contentDescription = "Conectado por Cable (Ethernet)"
            }
            isWifi -> {
                btnNetwork.setImageResource(R.drawable.ic_wifi)
                btnNetwork.contentDescription = "Conectado por Wi-Fi"
            }
            else -> {
                btnNetwork.setImageResource(R.drawable.ic_wifi)
                btnNetwork.contentDescription = "Red"
            }
        }
    }

    private fun initViews() {
        tvClock = findViewById(R.id.tv_clock)
        ivExploreBackdrop = findViewById(R.id.iv_explore_backdrop)
        exploreBackdropScrim = findViewById(R.id.explore_backdrop_scrim)
        rvMenu = findViewById(R.id.rv_menu)
        rvChannels = findViewById(R.id.rv_channels)
        playerCardContainer = findViewById(R.id.player_card_container)
        playerView = findViewById(R.id.player_view)
        playerLoading = findViewById(R.id.player_loading)
        topBar = findViewById(R.id.top_bar)
        dashboardContent = findViewById(R.id.dashboard_content)
        playerInfoOverlay = findViewById(R.id.player_info_overlay)
        tvPlayerChannelName = findViewById(R.id.tv_player_channel_name)
        btnFullscreen = findViewById(R.id.btn_fullscreen)
        btnArrowUp = findViewById(R.id.btn_arrow_up)
        btnArrowDown = findViewById(R.id.btn_arrow_down)

        tvEpgCurrentTitle = findViewById(R.id.tv_epg_current_title)
        tvEpgTimeRange = findViewById(R.id.tv_epg_time_range)
        pbEpgProgress = findViewById(R.id.pb_epg_progress)
        tvEpgNextTitle = findViewById(R.id.tv_epg_next_title)
        tvNotificationBadge = findViewById(R.id.tv_notification_badge)
        christmasSnowView = findViewById(R.id.christmas_snow_view)

        fullscreenContainer = findViewById(R.id.fullscreen_container)

        // Mantiene la última imagen durante una reconexión (evita pantallazos negros)
        // y garantiza un shutter negro opaco para evitar tonos blanquecinos.
        playerView.setShutterBackgroundColor(Color.BLACK)
        playerView.setKeepContentOnPlayerReset(true)

        playerCardContainer.setOnClickListener { onPlayerCardClicked() }
        btnFullscreen.setOnClickListener { onPlayerCardClicked() }

        // Con el foco en el reproductor central el menú lateral queda solo con iconos.
        playerCardContainer.setOnFocusChangeListener { _, hasFocus ->
            if (::categoryAdapter.isInitialized) categoryAdapter.setIconOnly(hasFocus)
        }

        // El botón de pantalla completa vive dentro de la tarjeta; el foco va a la tarjeta.
        btnFullscreen.isFocusable = false

        btnArrowUp.setOnClickListener { moveChannelFocus(-1) }
        btnArrowDown.setOnClickListener { moveChannelFocus(1) }
    }

    private fun moveChannelFocus(delta: Int) {
        val lm = rvChannels.layoutManager as? LinearLayoutManager ?: return
        if (channelAdapter.itemCount == 0) return
        val base = if (delta < 0) lm.findFirstVisibleItemPosition() else lm.findLastVisibleItemPosition()
        val target = (base + delta).coerceIn(0, channelAdapter.itemCount - 1)
        rvChannels.smoothScrollToPosition(target)
    }

    private fun initOsdViews() {
        osdRoot = findViewById(R.id.fullscreen_osd)
        tvOsdChannelName = osdRoot.findViewById(R.id.tv_osd_channel_name)
        tvOsdLiveBadge = osdRoot.findViewById(R.id.tv_osd_live_badge)
        tvOsdQualityBadge = osdRoot.findViewById(R.id.tv_osd_quality_badge)
        tvOsdAudioBadge = osdRoot.findViewById(R.id.tv_osd_audio_badge)
        tvOsdClock = osdRoot.findViewById(R.id.tv_osd_clock)
        btnOsdExitFullscreen = osdRoot.findViewById(R.id.btn_osd_exit_fullscreen)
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

        // Este reproductor es solo para TV en vivo: no hay adelantar/retroceder ni línea de tiempo.
        btnOsdRewind10.visibility = View.GONE
        btnOsdForward10.visibility = View.GONE
        sbOsdTimeline.isEnabled = false
        sbOsdTimeline.isFocusable = false
        sbOsdTimeline.progress = 1000
        tvOsdPosition.text = getString(R.string.live_indicator)
        tvOsdDuration.text = "VIVO"
        btnOsdAspect.text = PlaybackSettings.ASPECT_SHORT[currentAspectIndex]
        applyAspect()
        osdRoot.visibility = View.GONE

        // Pantalla completa limpia: el toque no abre controles ni opciones.
        btnOsdExitFullscreen.setOnClickListener { toggleFullscreen(false) }
        btnOsdPlayPause.setOnClickListener { togglePlayPause() }
        btnOsdPrev.setOnClickListener { playAdjacentChannel(-1) }
        btnOsdNext.setOnClickListener { playAdjacentChannel(1) }
        btnOsdAspect.setOnClickListener { cycleAspectRatio() }
        btnOsdAudio.setOnClickListener { showTrackDialog() }
        btnOsdEpg.setOnClickListener {
            scheduleOsdHide()
            IptvDialogHelper.showEpgGuide(this, currentChannel, playbackQueue)
        }
    }

    private fun hideOsd() {
        osdRoot.visibility = View.GONE
        osdHandler.removeCallbacks(osdHideRunnable)
        if (isFullscreen && !isLiveChannelPanelOpen) fullscreenContainer.requestFocus()
    }

    private fun scheduleOsdHide() {
        osdHandler.removeCallbacks(osdHideRunnable)
        osdHandler.postDelayed(osdHideRunnable, 6_000L)
    }

    private fun showLiveChannelPanel() {
        if (!isFullscreen || isLiveChannelPanelOpen) return
        val channels = playbackQueue.ifEmpty { liveChannels }
        val adapter = livePanelAdapter ?: return
        if (channels.isEmpty()) return

        adapter.setChannels(channels)
        adapter.updateSelectedChannel(currentChannel?.id.orEmpty())
        tvLivePanelTitle.text = livePanelTitle.ifBlank { "Televisión en Vivo" }
        lastFocusedLiveChannelId = currentChannel?.id
        isLiveChannelPanelOpen = true
        positionLivePanels(categoriesVisible = false)
        liveChannelsPanel.visibility = View.VISIBLE
        focusLiveChannelPanelRow(currentChannel?.id)
        scheduleLiveChannelPanelHide()
        loadLiveCategoriesIfNeeded()
    }

    private fun focusLiveChannelPanelRow(channelId: String?) {
        val adapter = livePanelAdapter ?: return
        if (adapter.itemCount == 0) {
            pendingLivePanelFocusPosition = RecyclerView.NO_POSITION
            rvLivePanelChannels.requestFocus()
            return
        }
        val index = adapter.indexOf(channelId)
        focusLiveChannelPanelIndex(if (index >= 0) index else 0)
    }

    private fun focusLiveChannelPanelIndex(target: Int) {
        val adapter = livePanelAdapter ?: return
        if (adapter.itemCount == 0) {
            pendingLivePanelFocusPosition = RecyclerView.NO_POSITION
            rvLivePanelChannels.requestFocus()
            return
        }
        val safeTarget = target.coerceIn(0, adapter.itemCount - 1)
        adapter.getItem(safeTarget)?.let { lastFocusedLiveChannelId = it.id }
        val holder = rvLivePanelChannels.findViewHolderForAdapterPosition(safeTarget)
        if (holder != null) {
            pendingLivePanelFocusPosition = RecyclerView.NO_POSITION
            holder.itemView.requestFocus()
            return
        }
        pendingLivePanelFocusPosition = safeTarget
        rvLivePanelChannels.scrollToPosition(safeTarget)
        if (rvLivePanelChannels.findFocus() == null) {
            rvLivePanelChannels.requestFocus()
        }
        rvLivePanelChannels.postOnAnimationDelayed({
            if (pendingLivePanelFocusPosition == safeTarget) applyPendingLivePanelFocus()
        }, 50L)
    }

    private fun applyPendingLivePanelFocus() {
        val target = pendingLivePanelFocusPosition
        if (target == RecyclerView.NO_POSITION) return
        if (!isLiveChannelPanelOpen || isLiveCategoryPanelOpen) return
        val holder = rvLivePanelChannels.findViewHolderForAdapterPosition(target)
        if (holder != null) {
            pendingLivePanelFocusPosition = RecyclerView.NO_POSITION
            holder.itemView.requestFocus()
        } else if (rvLivePanelChannels.findFocus() == null) {
            rvLivePanelChannels.requestFocus()
        }
    }

    private fun ensureLiveChannelPanelFocus() {
        if (!isLiveChannelPanelOpen || isLiveCategoryPanelOpen) return
        if (pendingLivePanelFocusPosition != RecyclerView.NO_POSITION) return
        val focus = rvLivePanelChannels.findFocus()
        if (focus != null && focus !== rvLivePanelChannels) return
        val adapter = livePanelAdapter ?: return
        if (adapter.itemCount == 0) {
            rvLivePanelChannels.requestFocus()
            return
        }
        val index = adapter.indexOf(lastFocusedLiveChannelId ?: currentChannel?.id)
        focusLiveChannelPanelIndex(if (index >= 0) index else 0)
    }

    private fun currentLivePanelFocusedPosition(): Int {
        val focus = rvLivePanelChannels.findFocus() ?: return RecyclerView.NO_POSITION
        if (focus === rvLivePanelChannels) return RecyclerView.NO_POSITION
        var view: View? = focus
        while (view != null && view.parent !== rvLivePanelChannels) {
            view = view.parent as? View
        }
        val child = view ?: return RecyclerView.NO_POSITION
        return rvLivePanelChannels.getChildAdapterPosition(child)
    }

    private fun moveLiveChannelPanelFocus(delta: Int) {
        val adapter = livePanelAdapter ?: return
        if (adapter.itemCount == 0) {
            rvLivePanelChannels.requestFocus()
            return
        }
        val focused = currentLivePanelFocusedPosition()
        val base = when {
            pendingLivePanelFocusPosition != RecyclerView.NO_POSITION -> pendingLivePanelFocusPosition
            focused != RecyclerView.NO_POSITION -> focused
            else -> {
                val index = adapter.indexOf(lastFocusedLiveChannelId ?: currentChannel?.id)
                if (index >= 0) index else 0
            }
        }
        val target = (base + delta).coerceIn(0, adapter.itemCount - 1)
        if (target == base && (focused == base || pendingLivePanelFocusPosition == base)) return
        focusLiveChannelPanelIndex(target)
    }

    private fun activateLiveChannelPanelFocus() {
        val adapter = livePanelAdapter ?: return
        val focused = currentLivePanelFocusedPosition()
        val pos = when {
            focused != RecyclerView.NO_POSITION -> focused
            pendingLivePanelFocusPosition != RecyclerView.NO_POSITION -> pendingLivePanelFocusPosition
            else -> adapter.indexOf(lastFocusedLiveChannelId ?: currentChannel?.id)
        }
        val channel = adapter.getItem(if (pos >= 0) pos else 0) ?: return
        if (channel.id != currentChannel?.id) {
            playbackQueue = playbackQueue.ifEmpty { liveChannels }
            playChannel(channel)
        }
        hideLiveChannelPanel()
    }

    private fun hideLiveChannelPanel(restoreFocus: Boolean = true) {
        osdHandler.removeCallbacks(liveChannelPanelHideRunnable)
        pendingLivePanelFocusPosition = RecyclerView.NO_POSITION
        if (isLiveCategoryPanelOpen) {
            isLiveCategoryPanelOpen = false
            liveCategoriesPanel.visibility = View.GONE
        }
        positionLivePanels(categoriesVisible = false)
        if (!isLiveChannelPanelOpen) return
        isLiveChannelPanelOpen = false
        liveChannelsPanel.visibility = View.GONE
        if (restoreFocus && isFullscreen) fullscreenContainer.requestFocus()
    }

    private fun scheduleLiveChannelPanelHide() {
        if (!isLiveChannelPanelOpen) return
        osdHandler.removeCallbacks(liveChannelPanelHideRunnable)
        osdHandler.postDelayed(liveChannelPanelHideRunnable, CHANNEL_PANEL_AUTO_HIDE_MS)
    }

    private fun positionLivePanels(categoriesVisible: Boolean) {
        val density = resources.displayMetrics.density
        val offsetDp = if (categoriesVisible) {
            LIVE_PANEL_MARGIN_DP + LIVE_CATEGORIES_PANEL_WIDTH_DP + LIVE_PANEL_GAP_DP
        } else {
            LIVE_PANEL_MARGIN_DP
        }
        val margin = (offsetDp * density).toInt()
        val params = liveChannelsPanel.layoutParams as? ConstraintLayout.LayoutParams ?: return
        if (params.marginStart == margin) return
        params.setMarginStart(margin)
        liveChannelsPanel.layoutParams = params
    }

    private fun showLiveCategoryPanel() {
        if (!isLiveChannelPanelOpen || isLiveCategoryPanelOpen) return
        selectedLiveCategoryId = prefs.getString(KEY_LAST_LIVE_CATEGORY, "").orEmpty()
        isLiveCategoryPanelOpen = true
        liveCategoriesPanel.visibility = View.VISIBLE
        positionLivePanels(categoriesVisible = true)
        scheduleLiveChannelPanelHide()
        if (liveCategoriesLoaded) {
            bindLiveCategoryPanel()
        } else {
            tvLiveCategoriesStatus.text = "Cargando categorías…"
            tvLiveCategoriesStatus.visibility = View.VISIBLE
            rvLivePanelCategories.visibility = View.GONE
            loadLiveCategoriesIfNeeded()
        }
    }

    private fun bindLiveCategoryPanel() {
        if (liveCategories.isEmpty()) {
            tvLiveCategoriesStatus.text = "No hay categorías disponibles"
            tvLiveCategoriesStatus.visibility = View.VISIBLE
            rvLivePanelCategories.visibility = View.GONE
            return
        }
        tvLiveCategoriesStatus.visibility = View.GONE
        rvLivePanelCategories.visibility = View.VISIBLE
        val adapter = liveCategoriesAdapter ?: return
        adapter.setCategories(liveCategories, selectedLiveCategoryId)
        val focusId = lastFocusedLiveCategoryId?.takeIf { id ->
            liveCategories.any { it.id == id }
        } ?: selectedLiveCategoryId
        val index = liveCategories.indexOfFirst { it.id == focusId }
        val target = if (index >= 0) index else 0
        rvLivePanelCategories.scrollToPosition(target)
        rvLivePanelCategories.post {
            if (!isLiveCategoryPanelOpen) return@post
            val holder = rvLivePanelCategories.findViewHolderForAdapterPosition(target)
            if (holder != null) holder.itemView.requestFocus() else rvLivePanelCategories.requestFocus()
        }
        scheduleLiveChannelPanelHide()
    }

    private fun hideLiveCategoryPanel() {
        if (!isLiveCategoryPanelOpen) return
        isLiveCategoryPanelOpen = false
        liveCategoriesPanel.visibility = View.GONE
        positionLivePanels(categoriesVisible = false)
        scheduleLiveChannelPanelHide()
        focusLiveChannelPanelRow(lastFocusedLiveChannelId ?: currentChannel?.id)
    }

    private fun loadLiveCategoriesIfNeeded() {
        if (liveCategoriesLoaded || liveCategoriesLoadJob?.isActive == true) return
        liveCategoriesLoadJob = lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) { XtreamManager.getLiveCategories() }
            result.onSuccess { categories ->
                val kidsMode = ParentalManager.isKidsModeOn(this@MainActivity)
                val visible = categories.filter {
                    it.id.isNotBlank() &&
                        !CategoryManager.isHidden(this@MainActivity, CategoryManager.TYPE_LIVE, it.id) &&
                        !(kidsMode && ParentalManager.isAdultName(it.name))
                }
                liveCategories = listOf(XtreamCategory("", "Todas")) + visible
                liveCategoriesLoaded = true
                liveCategoriesAdapter?.setCategories(liveCategories, selectedLiveCategoryId)
                if (isLiveCategoryPanelOpen) bindLiveCategoryPanel()
            }.onFailure { error ->
                if (isLiveCategoryPanelOpen) {
                    tvLiveCategoriesStatus.text = "No se pudieron cargar las categorías"
                    tvLiveCategoriesStatus.visibility = View.VISIBLE
                    rvLivePanelCategories.visibility = View.GONE
                    toast("No se pudieron cargar las categorías: ${error.message}")
                }
            }
        }
    }

    private fun selectLiveCategory(category: XtreamCategory) {
        if (ParentalManager.requiresPin(this, category.name)) {
            SettingsActivity.showPinVerify(
                this,
                onSuccess = {
                    ParentalManager.sessionUnlocked = true
                    applyLiveCategory(category)
                }
            )
        } else {
            applyLiveCategory(category)
        }
    }

    private fun applyLiveCategory(category: XtreamCategory) {
        val creds = requireServer() ?: return
        lastFocusedLiveCategoryId = category.id
        hideLiveCategoryPanel()
        loadCategory(CategoryManager.TYPE_LIVE, category, creds) {
            val channels = liveChannels.toList()
            playbackQueue = channels
            selectedLiveCategoryId = category.id
            livePanelAdapter?.setChannels(channels)
            livePanelAdapter?.updateSelectedChannel(currentChannel?.id.orEmpty())
            liveCategoriesAdapter?.updateSelectedCategory(selectedLiveCategoryId)
            if (!isLiveChannelPanelOpen) return@loadCategory
            tvLivePanelTitle.text = livePanelTitle.ifBlank { "Televisión en Vivo" }
            focusLiveChannelPanelRow(lastFocusedLiveChannelId ?: currentChannel?.id)
            scheduleLiveChannelPanelHide()
        }
    }

    private fun togglePlayPause() {
        exoPlayer?.let { player ->
            if (player.isPlaying) {
                player.pause()
                showCenterFeedback("Pausa ❚❚")
            } else {
                if (player.playbackState == Player.STATE_IDLE) recovery?.retryNow()
                player.play()
                showCenterFeedback("Reproducir ▶")
            }
            updatePlayPauseIcon()
        }
        scheduleOsdHide()
    }

    private fun updatePlayPauseIcon() {
        val playing = exoPlayer?.playWhenReady == true
        btnOsdPlayPause.setImageResource(if (playing) R.drawable.ic_pause else R.drawable.ic_play_arrow)
    }

    private fun playAdjacentChannel(offset: Int) {
        val queue = playbackQueue.ifEmpty { liveChannels }
        if (queue.isEmpty()) return
        val currentIndex = queue.indexOfFirst { it.id == currentChannel?.id }
        val nextIndex = if (currentIndex == -1) 0 else (currentIndex + offset + queue.size) % queue.size
        val next = queue[nextIndex]
        playChannel(next)
        showCenterFeedback(next.name)
        if (osdRoot.visibility == View.VISIBLE) scheduleOsdHide()
        // Si el panel de canales está abierto, mover el foco al nuevo canal
        if (isLiveChannelPanelOpen) {
            focusLiveChannelPanelRow(next.id)
        }
    }

    private fun cycleAspectRatio() {
        currentAspectIndex = (currentAspectIndex + 1) % PlaybackSettings.ASPECT_LABELS.size
        PlaybackSettings.setAspectIndex(this, currentAspectIndex)
        applyAspect()
        showCenterFeedback(PlaybackSettings.ASPECT_SHORT[currentAspectIndex])
        scheduleOsdHide()
    }

    private fun applyAspect() {
        val mode = when (currentAspectIndex) {
            1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            2 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
            else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        }
        if (::btnOsdAspect.isInitialized) btnOsdAspect.text = PlaybackSettings.ASPECT_SHORT[currentAspectIndex]
        playerView.resizeMode = mode
    }

    /** Pistas reales del canal: audio, subtítulos y calidad. */
    private fun showTrackDialog() {
        val player = exoPlayer ?: return
        osdHandler.removeCallbacks(osdHideRunnable)
        val sections = listOf(
            "Pista de audio" to TrackUtils.audioOptions(player).map { o -> DialogOption(o.label, o.selected) { o.onSelect(player) } },
            "Subtítulos" to TrackUtils.textOptions(player).map { o -> DialogOption(o.label, o.selected) { o.onSelect(player) } },
            "Calidad de video" to TrackUtils.videoOptions(player).map { o -> DialogOption(o.label, o.selected) { o.onSelect(player) } }
        ).filter { it.first != "Calidad de video" || it.second.isNotEmpty() }
        IptvDialogHelper.showSectionedOptions(
            this, R.drawable.ic_subtitles, "Pistas de Audio y Subtítulos",
            "Pistas disponibles en «${currentChannel?.name ?: "este canal"}»:", sections
        )
        scheduleOsdHide()
    }

    private fun showCenterFeedback(text: String) {
        // Sin letreros encima del video (pausa, canal, relación de aspecto).
        tvOsdCenterFeedback.animate().cancel()
        tvOsdCenterFeedback.visibility = View.GONE
        tvOsdCenterFeedback.text = text
    }

    private fun updateOsdData() {
        val channel = currentChannel ?: return
        tvOsdChannelName.text = channel.name
        tvOsdLiveBadge.visibility = View.VISIBLE
        val epg = EpgManager.getEpgSummary(channel)
        tvOsdProgramTitle.text = if (epg != null) "• ${epg.currentTitle} (${epg.currentTimeRange})" else "• Transmisión en vivo"
        updateTrackBadges()
        updatePlayPauseIcon()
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

    // ---------------------------------------------------------------------------------------
    // Barra superior
    // ---------------------------------------------------------------------------------------

    private fun setupTopBarActions() {
        findViewById<View>(R.id.btn_app_logo).setOnClickListener { IptvDialogHelper.showAppInfo(this) }

        findViewById<View>(R.id.btn_search).setOnClickListener { openSearch() }

        findViewById<View>(R.id.btn_filter).setOnClickListener {
            IptvDialogHelper.showFilterDialog(this) { filterKey -> applyQuickFilter(filterKey) }
        }

        findViewById<View>(R.id.btn_history).setOnClickListener {
            IptvDialogHelper.showFavorites(this, "Historial y Favoritos") { channel -> playFromOutside(channel) }
        }

        findViewById<View>(R.id.btn_account)?.setOnClickListener {
            IptvDialogHelper.showSettingsDialog(this) { onActiveServerChanged() }
        }

        findViewById<View>(R.id.btn_notifications_container).setOnClickListener {
            openNotifications()
        }

        findViewById<View>(R.id.btn_network).setOnClickListener { IptvDialogHelper.showNetwork(this) }

        findViewById<View>(R.id.btn_cast).setOnClickListener {
            val size = exoPlayer?.videoSize
            val videoInfo = if (size != null && size.height > 0) "${size.width}x${size.height}" else "Sin video"
            IptvDialogHelper.showCast(
                this,
                PlaybackSettings.ASPECT_LABELS[currentAspectIndex],
                videoInfo,
                PlaybackSettings.ASPECT_LABELS,
                currentAspectIndex
            ) { index ->
                currentAspectIndex = index
                PlaybackSettings.setAspectIndex(this, index)
                applyAspect()
            }
        }
    }

    private fun openSearch() {
        IptvDialogHelper.showRealtimeSearch(
            this,
            liveChannels,
            onDismiss = { restoreMainPlayerFocus() }
        ) { channel -> playFromOutside(channel) }
    }

    /** Reproduce un canal elegido desde búsqueda/favoritos/historial. */
    private fun playFromOutside(channel: ChannelItem) {
        stopDestacadosBanner()
        if (liveChannels.none { it.id == channel.id }) {
            playbackQueue = listOf(channel)
        } else {
            playbackQueue = liveChannels.toList()
        }
        playChannel(channel)
    }

    private fun applyQuickFilter(filterKey: String) {
        favoritesJob?.cancel()
        stopDestacadosBanner()
        if (filterKey != "vod") closeCatalog()
        when (filterKey) {
            "all" -> showItems(liveChannels)
            "sports" -> showItems(filterLiveByKeywords("sport", "deporte", "espn", "fox sports", "nba", "futbol", "fútbol", "dazn", "tnt"))
            "news" -> showItems(filterLiveByKeywords("news", "noticia", "cnn", "caracol", "rcn", "telemundo", "univision", "24h"))
            "hd" -> showItems(filterLiveByKeywords("hd", "fhd", "4k", "uhd"))
            "fav" -> loadFavoriteChannels()
            "vod" -> loadRecentVod()
            else -> showItems(liveChannels)
        }
    }

    private fun filterLiveByKeywords(vararg keywords: String): List<ChannelItem> {
        val result = liveChannels.filter { ch -> keywords.any { ch.name.contains(it, ignoreCase = true) } }
        if (result.isEmpty()) toast("No se encontraron canales para ese filtro")
        return result.ifEmpty { liveChannels }
    }

    private fun showItems(items: List<ChannelItem>) {
        displayedItems = items
        pendingChannelFocusPosition = RecyclerView.NO_POSITION
        channelAdapter.setChannels(items)
        channelAdapter.updateSelectedChannel(currentChannel?.id.orEmpty())
        rvChannels.scrollToPosition(0)
    }

    // ---------------------------------------------------------------------------------------
    // Menú lateral
    // ---------------------------------------------------------------------------------------

    private fun visibleMenuItems(): List<CategoryItem> {
        val all = IptvChannelsProvider.getCategories()
        if (ParentalManager.isKidsModeOn(this)) {
            // Modo Kids: solo la sección infantil y los favoritos.
            return all.filter { it.id == "kids" || it.id == "favoritos" }
        }
        return all.filter { !CategoryManager.isHidden(this, CategoryManager.TYPE_MENU, it.id) }
            .ifEmpty { all.take(1) }
    }

    private fun menuSignature(): String =
        visibleMenuItems().joinToString(",") { it.id } + "|" + ParentalManager.isKidsModeOn(this)

    private fun setupCategoryMenu() {
        // Refactorizado para mejorar la legibilidad y mantenibilidad

        val categories = visibleMenuItems()
        lastMenuSignature = menuSignature()
        categoryAdapter = CategoryMenuAdapter(categories) { category -> onMenuSelected(category) }
        rvMenu.layoutManager = LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false)
        rvMenu.adapter = categoryAdapter
    }

    private fun onMenuSelected(category: CategoryItem) {
        favoritesJob?.cancel()
        // Cualquier sección del menú vuelve a la vista normal antes de cargar su contenido.
        closeCatalog()
        when (category.id) {
            "tv" -> {
                stopDestacadosBanner()
                closeCatalog()
                showCatalogViews(false)
                rvChannels.post {
                    if (displayedItems.isNotEmpty()) {
                        rvChannels.requestFocus()
                    }
                }
            }
            "favoritos" -> loadFavoriteChannels()
            "destacados" -> startDestacadosBanner()
            "pelicula" -> {
                stopDestacadosBanner()
                val creds = requireServer()
                if (creds != null) {
                    loadCategory(CategoryManager.TYPE_VOD, XtreamCategory("", "Todas"), creds)
                    openCategoryPicker(CategoryManager.TYPE_VOD, "Películas VOD")
                }
            }
            "series" -> {
                stopDestacadosBanner()
                val creds = requireServer()
                if (creds != null) {
                    loadCategory(CategoryManager.TYPE_SERIES, XtreamCategory("", "Todas"), creds)
                    openCategoryPicker(CategoryManager.TYPE_SERIES, "Series TV")
                }
            }
            "kids" -> {
                stopDestacadosBanner()
                openKeywordSection("Kids") { ParentalManager.isKidsName(it) }
            }
            "anime" -> {
                stopDestacadosBanner()
                openKeywordSection("Anime") { ParentalManager.isAnimeName(it) }
            }
            "explorar" -> {
                stopDestacadosBanner()
                openSearch()
            }
        }
    }

    private fun requireServer(): XtreamCredentials? {
        val creds = XtreamManager.getSavedCredentials(this)
        if (creds == null) promptForServer()
        return creds
    }

    private fun openCategoryPicker(type: String, title: String) {
        val creds = requireServer() ?: return
        playerLoading.visibility = View.VISIBLE
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                when (type) {
                    CategoryManager.TYPE_VOD -> XtreamManager.getVodCategories()
                    CategoryManager.TYPE_SERIES -> XtreamManager.getSeriesCategories()
                    else -> XtreamManager.getLiveCategories()
                }
            }
            playerLoading.visibility = View.GONE
            result.onSuccess { cats ->
                IptvDialogHelper.showCategoryPicker(this@MainActivity, title, cats, type) { selected ->
                    loadCategory(type, selected, creds)
                }
            }.onFailure { toast("No se pudieron cargar las categorías: ${it.message}") }
        }
    }

    /** Kids / Anime: reúne las categorías de TV, películas y series cuyo nombre coincide. */
    private fun openKeywordSection(title: String, matcher: (String) -> Boolean) {
        val creds = requireServer() ?: return
        playerLoading.visibility = View.VISIBLE
        lifecycleScope.launch {
            val live = withContext(Dispatchers.IO) { XtreamManager.getLiveCategories().getOrNull().orEmpty() }
            val vod = withContext(Dispatchers.IO) { XtreamManager.getVodCategories().getOrNull().orEmpty() }
            val series = withContext(Dispatchers.IO) { XtreamManager.getSeriesCategories().getOrNull().orEmpty() }
            playerLoading.visibility = View.GONE

            val options = mutableListOf<DialogOption>()
            fun add(type: String, label: String, cats: List<XtreamCategory>) {
                cats.filter { matcher(it.name) && !CategoryManager.isHidden(this@MainActivity, type, it.id) }
                    .forEach { cat -> options += DialogOption("[$label] ${cat.name}") { loadCategory(type, cat, creds) } }
            }
            add(CategoryManager.TYPE_LIVE, "TV", live)
            add(CategoryManager.TYPE_VOD, "Película", vod)
            add(CategoryManager.TYPE_SERIES, "Serie", series)

            when {
                options.isEmpty() -> toast("Este servidor no tiene categorías de $title")
                options.size == 1 -> options.first().action()
                else -> IptvDialogHelper.showSectionedOptions(
                    this@MainActivity, R.drawable.ic_filter, "Categorías - $title",
                    "Selecciona una categoría:", listOf("" to options)
                )
            }
        }
    }

    private fun loadCategory(
        type: String,
        category: XtreamCategory,
        creds: XtreamCredentials,
        onLiveLoaded: (() -> Unit)? = null
    ) {
        val catId = category.id.takeIf { it.isNotBlank() }
        val isCatalog = type == CategoryManager.TYPE_VOD || type == CategoryManager.TYPE_SERIES
        loadJob?.cancel()
        if (isCatalog) {
            prepareCatalog(
                if (type == CategoryManager.TYPE_SERIES) "📺 Series" else "🎬 Películas",
                category.name
            )
        } else {
            closeCatalog()
            playerLoading.visibility = View.VISIBLE
        }
        loadJob = lifecycleScope.launch {
            val blocked = IptvDialogHelper.blockedCategoryIds(this@MainActivity)
            when (type) {
                CategoryManager.TYPE_VOD -> {
                    val result = withContext(Dispatchers.IO) { XtreamManager.getVodStreams(catId) }
                    result.onSuccess { vods ->
                        val items = withContext(Dispatchers.Default) {
                            XtreamManager.mapVodToMediaItems(vods, creds)
                                .filter { catId != null || "vod:${it.categoryId}" !in blocked }
                                .map { IptvDialogHelper.mediaToChannelItem(it) }
                        }
                        renderCatalog(items, category.name)
                    }.onFailure {
                        catalogLoadFailed("No se pudieron cargar las películas: ${it.message}")
                    }
                }
                CategoryManager.TYPE_SERIES -> {
                    val result = withContext(Dispatchers.IO) { XtreamManager.getSeriesStreams(catId) }
                    result.onSuccess { list ->
                        val items = withContext(Dispatchers.Default) {
                            XtreamManager.mapSeriesToMediaItems(list, creds)
                                .filter { catId != null || "series:${it.categoryId}" !in blocked }
                                .map { IptvDialogHelper.mediaToChannelItem(it) }
                        }
                        renderCatalog(items, category.name)
                    }.onFailure {
                        catalogLoadFailed("No se pudieron cargar las series: ${it.message}")
                    }
                }
                else -> {
                    val result = withContext(Dispatchers.IO) { XtreamManager.getLiveStreams(catId) }
                    playerLoading.visibility = View.GONE
                    result.onSuccess { streams ->
                        val mapped = withContext(Dispatchers.Default) {
                            XtreamManager.mapToChannelItems(streams, creds)
                                .filter { catId != null || "live:${it.categoryId}" !in blocked }
                        }
                        if (mapped.isEmpty()) {
                            toast("No hay canales en esta categoría")
                        } else {
                            liveChannels.clear()
                            liveChannels.addAll(mapped)
                            livePanelTitle = category.name.ifBlank { "Televisión en Vivo" }
                            showItems(liveChannels)
                            prefs.edit().putString(KEY_LAST_LIVE_CATEGORY, catId.orEmpty()).apply()
                            onLiveLoaded?.invoke()
                        }
                    }.onFailure { toast("Error: ${it.message}") }
                }
            }
        }
    }

    private fun loadRecentVod() {
        val creds = requireServer() ?: return
        loadJob?.cancel()
        prepareCatalog("🎬 Películas y Series", null)
        loadJob = lifecycleScope.launch {
            val blocked = IptvDialogHelper.blockedCategoryIds(this@MainActivity)
            val vods = withContext(Dispatchers.IO) { XtreamManager.getVodStreams().getOrNull().orEmpty() }
            val series = withContext(Dispatchers.IO) { XtreamManager.getSeriesStreams().getOrNull().orEmpty() }
            val items = withContext(Dispatchers.Default) {
                val movies = XtreamManager.mapVodToMediaItems(
                    vods.sortedByDescending { it.added?.toLongOrNull() ?: 0L }.take(150), creds
                ).filter { "vod:${it.categoryId}" !in blocked }
                val shows = XtreamManager.mapSeriesToMediaItems(
                    series.sortedByDescending { it.lastModified?.toLongOrNull() ?: 0L }.take(80), creds
                ).filter { "series:${it.categoryId}" !in blocked }
                (movies + shows).map { IptvDialogHelper.mediaToChannelItem(it) }
            }
            if (items.isEmpty()) {
                catalogLoadFailed("No hay películas ni series en este servidor")
            } else {
                renderCatalog(items, null)
            }
        }
    }

    // ---------------------------------------------------------------------------------------
    // Destacados (contenido real del servidor)
    // ---------------------------------------------------------------------------------------

    private var destacadosItem: MediaItemModel? = null

    /** true mientras la vista de tarjetas de Destacados ocupa la pantalla principal. */
    private var destacadosMode = false
    private var featuredMoviesAdapter: FeaturedBannerAdapter? = null
    private var featuredSeriesAdapter: FeaturedBannerAdapter? = null

    private fun setupDestacadosViews() {
        if (featuredMoviesAdapter != null) return
        val openDetails: (MediaItemModel) -> Unit = { media ->
            startActivity(DetailsActivity.createIntent(this, media))
        }
        val onFeaturedFocused: (MediaItemModel) -> Unit = { media ->
            showExploreBackdrop(media.backdropUrl ?: media.posterUrl)
        }
        featuredMoviesAdapter = FeaturedBannerAdapter(openDetails, onFeaturedFocused)
        featuredSeriesAdapter = FeaturedBannerAdapter(openDetails, onFeaturedFocused)
        findViewById<RecyclerView>(R.id.rv_destacados_movies).apply {
            layoutManager = LinearLayoutManager(this@MainActivity, LinearLayoutManager.HORIZONTAL, false)
            adapter = featuredMoviesAdapter
            itemAnimator = null
            clipChildren = false
        }
        findViewById<RecyclerView>(R.id.rv_destacados_series).apply {
            layoutManager = LinearLayoutManager(this@MainActivity, LinearLayoutManager.HORIZONTAL, false)
            adapter = featuredSeriesAdapter
            itemAnimator = null
            clipChildren = false
        }
    }

    /** Muestra u oculta las tarjetas de Destacados; el reproductor y la lista de canales hacen lo contrario. */
    private fun showDestacadosViews(show: Boolean) {
        findViewById<View>(R.id.destacados_container)?.visibility = if (show) View.VISIBLE else View.GONE
        playerCardContainer.visibility = if (show) View.GONE else View.VISIBLE
        findViewById<View>(R.id.channel_list_container)?.visibility = if (show) View.GONE else View.VISIBLE
        // Evita que la barra superior intente mover el foco a la tarjeta del reproductor oculta.
        playerCardContainer.isFocusable = !show
        updateBackgroundAnimation()
    }

    private fun ratingValue(item: MediaItemModel): Double = item.rating.toDoubleOrNull() ?: 0.0

    private fun startDestacadosBanner() {
        val creds = requireServer() ?: return
        closeCatalog()
        stopDestacadosBanner()
        setupDestacadosViews()

        // Se libera el canal mientras se muestran los destacados (un solo stream activo).
        recovery?.stop()
        destacadosMode = true
        showDestacadosViews(true)

        val loading = findViewById<ProgressBar>(R.id.pb_destacados_loading)
        val empty = findViewById<TextView>(R.id.tv_destacados_empty)
        val subtitle = findViewById<TextView>(R.id.tv_destacados_subtitle)
        val moviesSection = findViewById<View>(R.id.section_destacados_movies)
        val seriesSection = findViewById<View>(R.id.section_destacados_series)
        val rvMovies = findViewById<RecyclerView>(R.id.rv_destacados_movies)
        val rvSeries = findViewById<RecyclerView>(R.id.rv_destacados_series)

        featuredMoviesAdapter?.setItems(emptyList())
        featuredSeriesAdapter?.setItems(emptyList())
        loading.visibility = View.VISIBLE
        empty.visibility = View.VISIBLE
        empty.text = "Cargando destacados…"
        moviesSection.visibility = View.GONE
        seriesSection.visibility = View.GONE
        subtitle.text = "Lo mejor y más reciente de tu servidor"

        destacadosJob = lifecycleScope.launch {
            val blocked = IptvDialogHelper.blockedCategoryIds(this@MainActivity)
            val vods = withContext(Dispatchers.IO) { XtreamManager.getVodStreams().getOrNull().orEmpty() }
            val series = withContext(Dispatchers.IO) { XtreamManager.getSeriesStreams().getOrNull().orEmpty() }
            // Destacados = contenido mejor calificado y reciente del servidor.
            val movies = withContext(Dispatchers.Default) {
                val mapped = XtreamManager.mapVodToMediaItems(vods, creds)
                    .filter { "vod:${it.categoryId}" !in blocked }
                val withPoster = mapped.filter { !it.posterUrl.isNullOrBlank() }
                val candidates = if (withPoster.isNotEmpty()) withPoster else mapped
                candidates.sortedByDescending { ratingValue(it) }
                    .take(MAX_FEATURED)
            }
            val shows = withContext(Dispatchers.Default) {
                val mapped = XtreamManager.mapSeriesToMediaItems(series, creds)
                    .filter { "series:${it.categoryId}" !in blocked }
                val withPoster = mapped.filter { !it.posterUrl.isNullOrBlank() }
                val candidates = if (withPoster.isNotEmpty()) withPoster else mapped
                candidates.sortedByDescending { ratingValue(it) }
                    .take(MAX_FEATURED)
            }
            loading.visibility = View.GONE

            if (movies.isEmpty() && shows.isEmpty()) {
                empty.text = "No hay contenido destacado en este servidor"
                return@launch
            }
            empty.visibility = View.GONE
            subtitle.text = "${movies.size} películas · ${shows.size} series"
            featuredMoviesAdapter?.setItems(movies)
            featuredSeriesAdapter?.setItems(shows)
            moviesSection.visibility = if (movies.isEmpty()) View.GONE else View.VISIBLE
            seriesSection.visibility = if (shows.isEmpty()) View.GONE else View.VISIBLE

            // Foco en la primera tarjeta para navegar con el control remoto.
            val firstMedia = movies.firstOrNull() ?: shows.firstOrNull()
            if (firstMedia != null) showExploreBackdrop(firstMedia.backdropUrl ?: firstMedia.posterUrl)
            val firstRow = if (movies.isNotEmpty()) rvMovies else rvSeries
            firstRow.postDelayed({ if (destacadosMode) firstRow.getChildAt(0)?.requestFocus() }, 150L)

            // Completa sinopsis, año, géneros y fondo de las películas (la lista del servidor no los trae).
            for (movie in movies.take(ENRICH_FEATURED)) {
                val full = withContext(Dispatchers.IO) {
                    try { XtreamManager.loadMovieDetails(movie) } catch (_: Exception) { null }
                } ?: continue
                if (!destacadosMode) break
                featuredMoviesAdapter?.updateItem(full)
            }
        }
    }

    private fun isDestacadosActive(): Boolean = destacadosMode || destacadosJob?.isActive == true

    private fun stopDestacadosBanner() {
        val wasActive = destacadosMode || destacadosJob != null
        destacadosJob?.cancel()
        destacadosJob = null
        destacadosItem = null
        destacadosMode = false
        showDestacadosViews(false)
        if (!catalogMode) clearExploreBackdrop()
        findViewById<ImageView>(R.id.iv_destacados_banner)?.visibility = View.GONE
        findViewById<TextView>(R.id.tv_destacados_title)?.visibility = View.GONE
        playerView.visibility = View.VISIBLE
        findViewById<View>(R.id.player_info_overlay)?.visibility = View.VISIBLE
        if (wasActive) {
            currentChannel?.let { playChannel(it) }
        }
    }

    private fun onPlayerCardClicked() {
        val featured = destacadosItem
        if (isDestacadosActive() && featured != null) {
            startActivity(DetailsActivity.createIntent(this, featured))
        } else if (currentChannel != null) {
            toggleFullscreen(true)
        }
    }

    // ---------------------------------------------------------------------------------------
    // Lista de canales
    // ---------------------------------------------------------------------------------------

    private fun setupChannelsList() {
        channelAdapter = ChannelAdapter(emptyList(), onChannelSelected = { channel ->
            val media = channel.media
            if (!channel.isLive) {
                val item = media ?: MediaItemModel(
                    id = channel.id,
                    title = channel.name,
                    posterUrl = channel.logoUrl,
                    streamUrl = channel.streamUrl,
                    isSeries = channel.categoryId == ChannelItem.TYPE_SERIES
                )
                startActivity(DetailsActivity.createIntent(this, item))
            } else {
                stopDestacadosBanner()
                playbackQueue = displayedItems.filter { it.isLive }
                if (currentChannel?.id == channel.id && exoPlayer?.isPlaying == true) {
                    // Segundo OK sobre el canal que ya suena: pantalla completa.
                    toggleFullscreen(true)
                } else {
                    playChannel(channel)
                }
            }
        }, onChannelLongClick = { channel ->
            // Mantener OK presionado agrega o quita de favoritos (guardado por servidor).
            toggleFavorite(channel)
        })

        // ◄ desde cualquier canal vuelve al reproductor central.
        channelAdapter.nextFocusLeftId = R.id.player_card_container
        rvChannels.layoutManager = LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false)
        rvChannels.adapter = channelAdapter
        rvChannels.setHasFixedSize(true)
        rvChannels.itemAnimator = null
        rvChannels.descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
        rvChannels.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            applyPendingMainChannelFocus()
        }
        rvChannels.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    applyPendingMainChannelFocus()
                    if (currentFocus == null || !isFocusInChannelList()) {
                        val index = channelAdapter.indexOf(currentChannel?.id).coerceAtLeast(0)
                        recyclerView.findViewHolderForAdapterPosition(index)?.itemView?.requestFocus()
                    }
                }
            }
        })
    }

    private fun setupLiveChannelPanel() {
        liveChannelsPanel = findViewById(R.id.live_channels_panel)
        rvLivePanelChannels = liveChannelsPanel.findViewById(R.id.rv_live_panel_channels)
        tvLivePanelTitle = liveChannelsPanel.findViewById(R.id.tv_live_panel_title)

        livePanelAdapter = ChannelAdapter(
            channels = emptyList(),
            onChannelSelected = { channel ->
                if (channel.id != currentChannel?.id) {
                    playbackQueue = playbackQueue.ifEmpty { liveChannels }
                    playChannel(channel)
                }
                hideLiveChannelPanel()
            },
            onChannelFocused = { channel ->
                lastFocusedLiveChannelId = channel.id
                scheduleLiveChannelPanelHide()
            },
            rowHeightDp = 64
        )
        rvLivePanelChannels.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false)
        rvLivePanelChannels.adapter = livePanelAdapter
        rvLivePanelChannels.setHasFixedSize(true)
        rvLivePanelChannels.itemAnimator = null
        rvLivePanelChannels.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            if (isLiveChannelPanelOpen && !isLiveCategoryPanelOpen) {
                applyPendingLivePanelFocus()
            }
        }
        rvLivePanelChannels.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState != RecyclerView.SCROLL_STATE_IDLE) return
                if (!isLiveChannelPanelOpen || isLiveCategoryPanelOpen) return
                applyPendingLivePanelFocus()
                ensureLiveChannelPanelFocus()
            }
        })
    }

    private fun setupLiveCategoryPanel() {
        liveCategoriesPanel = findViewById(R.id.live_categories_panel)
        rvLivePanelCategories = liveCategoriesPanel.findViewById(R.id.rv_live_panel_categories)
        tvLiveCategoriesStatus = liveCategoriesPanel.findViewById(R.id.tv_live_categories_status)
        selectedLiveCategoryId = prefs.getString(KEY_LAST_LIVE_CATEGORY, "").orEmpty()

        liveCategoriesAdapter = LiveCategoryAdapter(
            categories = emptyList(),
            selectedCategoryId = selectedLiveCategoryId,
            onCategorySelected = { category -> selectLiveCategory(category) },
            onCategoryFocused = { category ->
                lastFocusedLiveCategoryId = category.id
                scheduleLiveChannelPanelHide()
            }
        )
        rvLivePanelCategories.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false)
        rvLivePanelCategories.adapter = liveCategoriesAdapter
        rvLivePanelCategories.setHasFixedSize(true)
        rvLivePanelCategories.itemAnimator = null
    }

    // ---------------------------------------------------------------------------------------
    // Catálogo de Películas y Series (tarjetas verticales)
    // ---------------------------------------------------------------------------------------

    private fun setupCatalogViews() {
        rvCatalog = findViewById(R.id.rv_catalog)
        tvCatalogTitle = findViewById(R.id.tv_catalog_title)
        tvCatalogSubtitle = findViewById(R.id.tv_catalog_subtitle)
        pbCatalogLoading = findViewById(R.id.pb_catalog_loading)
        tvCatalogEmpty = findViewById(R.id.tv_catalog_empty)

        val grid = GridLayoutManager(this, 5)
        rvCatalog.layoutManager = grid
        rvCatalog.setHasFixedSize(true)
        rvCatalog.itemAnimator = null

        // Ajusta el número de columnas al ancho real disponible (TV box / pantallas grandes).
        rvCatalog.addOnLayoutChangeListener { view, _, _, _, _, _, _, _, _ ->
            val width = view.width
            if (width <= 0) return@addOnLayoutChangeListener
            val target = (140 * resources.displayMetrics.density).toInt().coerceAtLeast(1)
            val span = (width / target).coerceIn(2, 8)
            if (grid.spanCount != span) grid.spanCount = span
        }

        catalogAdapter = CatalogPosterAdapter(
            emptyList(),
            onItemClick = { channel -> openCatalogDetails(channel) },
            onItemLongClick = { channel -> toggleFavorite(channel) },
            onItemFocused = { channel ->
                showExploreBackdrop(channel.media?.backdropUrl ?: channel.media?.posterUrl ?: channel.logoUrl)
            }
        )
        rvCatalog.adapter = catalogAdapter
    }

    private fun openCatalogDetails(channel: ChannelItem) {
        val media = channel.media ?: MediaItemModel(
            id = channel.id,
            title = channel.name,
            posterUrl = channel.logoUrl,
            streamUrl = channel.streamUrl,
            isSeries = channel.categoryId == ChannelItem.TYPE_SERIES
        )
        startActivity(DetailsActivity.createIntent(this, media))
    }

    /** Prepara la pantalla del catálogo antes de pedir los datos al servidor. */
    private fun prepareCatalog(sectionTitle: String, categoryName: String?) {
        stopDestacadosBanner()
        if (!catalogMode) {
            catalogHadPlayback = exoPlayer?.playWhenReady == true && currentChannel != null
            catalogHadRecovery = currentChannel != null && recovery?.currentUrl != null
            if (catalogHadRecovery) recovery?.pause()
            exoPlayer?.pause()
        }
        catalogMode = true
        catalogSectionTitle = sectionTitle
        tvCatalogTitle.text = sectionTitle
        tvCatalogSubtitle.text = categoryName?.takeIf { it.isNotBlank() }
            ?.let { "$it · Cargando…" } ?: "Cargando…"
        playerLoading.visibility = View.GONE
        pbCatalogLoading.visibility = View.VISIBLE
        tvCatalogEmpty.visibility = View.GONE
        tvCatalogEmpty.text = ""
        rvCatalog.visibility = View.VISIBLE
        catalogAdapter?.setItems(emptyList())
        showCatalogViews(true)
    }

    private fun renderCatalog(items: List<ChannelItem>, categoryName: String?) {
        if (!catalogMode) return
        pbCatalogLoading.visibility = View.GONE
        catalogAdapter?.setItems(items)

        val isEmpty = items.isEmpty()
        tvCatalogEmpty.visibility = if (isEmpty) View.VISIBLE else View.GONE
        tvCatalogEmpty.text = if (isEmpty) "No hay contenido en esta categoría" else ""
        rvCatalog.visibility = if (isEmpty) View.GONE else View.VISIBLE

        val count = if (items.size == 1) "1 título" else "${items.size} títulos"
        tvCatalogSubtitle.text = listOfNotNull(
            categoryName?.takeIf { it.isNotBlank() }, count
        ).joinToString("  ·  ")
        tvCatalogTitle.text = catalogSectionTitle

        if (!isEmpty) {
            val first = items.first()
            showExploreBackdrop(first.media?.backdropUrl ?: first.media?.posterUrl ?: first.logoUrl)
            rvCatalog.postDelayed({
                if (catalogMode) {
                    rvCatalog.findViewHolderForAdapterPosition(0)?.itemView?.requestFocus()
                }
            }, 150L)
        } else {
            clearExploreBackdrop()
        }
    }

    private fun catalogLoadFailed(message: String) {
        if (!catalogMode) return
        pbCatalogLoading.visibility = View.GONE
        catalogAdapter?.setItems(emptyList())
        rvCatalog.visibility = View.GONE
        tvCatalogEmpty.visibility = View.VISIBLE
        tvCatalogEmpty.text = message
        tvCatalogSubtitle.text = ""
    }

    /** Muestra u oculta el catálogo; el reproductor y la lista de canales hacen lo contrario. */
    private fun showCatalogViews(show: Boolean) {
        findViewById<View>(R.id.catalog_container)?.visibility =
            if (show) View.VISIBLE else View.GONE
        playerCardContainer.visibility = if (show) View.GONE else View.VISIBLE
        findViewById<View>(R.id.channel_list_container)?.visibility =
            if (show) View.GONE else View.VISIBLE
        playerCardContainer.isFocusable = !show
        updateBackgroundAnimation()
    }

    /** Cierra el catálogo y devuelve la pantalla al reproductor y la lista de canales. */
    private fun closeCatalog() {
        if (!catalogMode) return
        catalogMode = false
        showCatalogViews(false)
        if (!destacadosMode) clearExploreBackdrop()
        catalogHadRecovery = false
        catalogHadPlayback = false
        if (currentChannel != null) {
            recovery?.play(currentChannel!!.streamUrl)
        }
    }

    private fun showExploreBackdrop(url: String?) {
        if (!::ivExploreBackdrop.isInitialized || isFinishing || isDestroyed) return
        val normalized = url?.takeIf { it.isNotBlank() }
        pendingExploreBackdropRunnable?.let { ivExploreBackdrop.removeCallbacks(it) }
        if (normalized == null) {
            clearExploreBackdrop()
            return
        }
        if (normalized == currentExploreBackdropUrl && ivExploreBackdrop.visibility == View.VISIBLE) return
        val task = Runnable {
            if (isFinishing || isDestroyed || (!catalogMode && !destacadosMode)) return@Runnable
            currentExploreBackdropUrl = normalized
            ivExploreBackdrop.visibility = View.VISIBLE
            exploreBackdropScrim.visibility = View.VISIBLE
            Glide.with(this)
                .load(normalized)
                .centerCrop()
                .transition(DrawableTransitionOptions.withCrossFade(220))
                .into(ivExploreBackdrop)
        }
        pendingExploreBackdropRunnable = task
        ivExploreBackdrop.postDelayed(task, 110L)
    }

    private fun clearExploreBackdrop() {
        if (!::ivExploreBackdrop.isInitialized) return
        pendingExploreBackdropRunnable?.let { ivExploreBackdrop.removeCallbacks(it) }
        pendingExploreBackdropRunnable = null
        currentExploreBackdropUrl = null
        if (!isDestroyed) Glide.with(this).clear(ivExploreBackdrop)
        ivExploreBackdrop.setImageDrawable(null)
        ivExploreBackdrop.visibility = View.GONE
        exploreBackdropScrim.visibility = View.GONE
    }

    private fun loadFavoriteChannels() {
        stopDestacadosBanner()
        playerLoading.visibility = View.VISIBLE
        val scopeId = XtreamManager.getContentScopeId(this)
        favoritesJob?.cancel()
        favoritesJob = lifecycleScope.launch {
            var first = true
            AppDatabase.getInstance(this@MainActivity).appDao().getAllFavorites(scopeId).collectLatest { list ->
                playerLoading.visibility = View.GONE
                val favChannels = list.map { fav -> favoriteToChannel(fav) }
                livePanelTitle = "Favoritos"
                displayedItems = favChannels
                channelAdapter.setChannels(favChannels)
                channelAdapter.updateSelectedChannel(currentChannel?.id.orEmpty())
                if (first && favChannels.isEmpty()) {
                    toast("Aún no tienes favoritos en este servidor.\nMantén presionado OK sobre un canal para agregarlo.")
                }
                first = false
            }
        }
    }

    private fun favoriteToChannel(fav: FavoriteEntity): ChannelItem {
        val rawId = fav.id.substringAfter(':', fav.id)
        val category = when (fav.mediaType) {
            "movie" -> ChannelItem.TYPE_MOVIE
            "series" -> ChannelItem.TYPE_SERIES
            else -> "tv"
        }
        val media = if (category != "tv") {
            MediaItemModel(
                id = rawId,
                title = fav.title,
                rating = fav.rating.takeIf { it != "—" }.orEmpty(),
                posterUrl = fav.posterUrl,
                streamUrl = fav.streamUrl,
                isSeries = category == ChannelItem.TYPE_SERIES
            )
        } else null
        val live = liveChannels.firstOrNull { it.id == rawId }
        return ChannelItem(
            id = rawId,
            name = fav.title,
            badgeText = when (category) {
                ChannelItem.TYPE_MOVIE -> "PELI"
                ChannelItem.TYPE_SERIES -> "SERIE"
                else -> "FAV"
            },
            badgeColorHex = when (category) {
                ChannelItem.TYPE_MOVIE -> "#E53935"
                ChannelItem.TYPE_SERIES -> "#8E24AA"
                else -> "#FFB800"
            },
            streamUrl = live?.streamUrl ?: fav.streamUrl,
            logoUrl = fav.posterUrl,
            categoryId = live?.categoryId ?: category,
            epgChannelId = live?.epgChannelId,
            rating = media?.rating?.ifBlank { null },
            media = media
        )
    }

    private fun mediaTypeOf(channel: ChannelItem): String = when (channel.categoryId) {
        ChannelItem.TYPE_MOVIE -> "movie"
        ChannelItem.TYPE_SERIES -> "series"
        else -> "channel"
    }

    private fun toggleFavorite(channel: ChannelItem) {
        val mediaType = mediaTypeOf(channel)
        val favoriteId = "$mediaType:${channel.id}"
        val scopeId = XtreamManager.getContentScopeId(this)

        lifecycleScope.launch {
            val dao = AppDatabase.getInstance(this@MainActivity).appDao()
            val exists = withContext(Dispatchers.IO) { dao.isFavorite(scopeId, favoriteId) } > 0
            if (exists) {
                withContext(Dispatchers.IO) { dao.removeFavorite(scopeId, favoriteId) }
                Toast.makeText(this@MainActivity, "«${channel.name}» eliminado de favoritos", Toast.LENGTH_SHORT).show()
            } else {
                val entity = FavoriteEntity(
                    id = favoriteId,
                    title = channel.name,
                    posterUrl = channel.logoUrl,
                    streamUrl = channel.streamUrl,
                    rating = channel.rating ?: "—",
                    mediaType = mediaType,
                    serverId = scopeId
                )
                withContext(Dispatchers.IO) { dao.addFavorite(entity) }
                Toast.makeText(this@MainActivity, "«${channel.name}» añadido a favoritos", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ---------------------------------------------------------------------------------------
    // Reproductor
    // ---------------------------------------------------------------------------------------

    private val loadingHandler = Handler(Looper.getMainLooper())
    private val showLoadingRunnable = Runnable {
        if (::playerLoading.isInitialized) playerLoading.visibility = View.VISIBLE
    }

    private fun updateLoadingSpinner(playbackState: Int) {
        loadingHandler.removeCallbacks(showLoadingRunnable)
        if (playbackState == Player.STATE_BUFFERING) {
            loadingHandler.postDelayed(showLoadingRunnable, 800L)
        } else {
            if (::playerLoading.isInitialized) playerLoading.visibility = View.GONE
        }
    }

    private fun setupExoPlayer() {
        val player = PlayerFactory.create(this, isLive = true)
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                updateLoadingSpinner(playbackState)
                if (playbackState == Player.STATE_READY) consecutiveRetries = 0
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                updatePlayPauseIcon()
                updateBackgroundAnimation()
            }

            override fun onTracksChanged(tracks: Tracks) {
                updateTrackBadges()
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                updateTrackBadges()
            }
        })
        exoPlayer = player
        recovery = PlayerRecovery(
            player = player,
            isLive = { true },
            onStatus = { status ->
                if (isFullscreen) showCenterFeedback(status)
                tvEpgNextTitle.text = status
                // Varios reintentos seguidos: se pide al monitor global una comprobación
                // de red + servidor (con cooldown interno) y el diagnóstico se muestra
                // en la pantalla actual, sea cual sea.
                consecutiveRetries++
                if (consecutiveRetries >= RETRIES_BEFORE_DIAGNOSTICS) {
                    ConnectionDiagnostics.onPlayerFailure(status)
                }
            }
        )
        playerView.player = player
    }

    private fun describeAppStatus(): String {
        val channel = currentChannel?.name
        val player = exoPlayer
        return when {
            channel == null -> "Funcionando · sin canal en reproducción"
            player?.isPlaying == true -> "Funcionando · reproduciendo «$channel»"
            else -> "Funcionando · reconectando «$channel»…"
        }
    }

    /**
     * Pide al monitor global una comprobación de red + servidor. El monitor decide
     * si hay fallo real y muestra la ventana de diagnóstico en la pantalla actual.
     * Se mantiene para la carga inicial de canales sin conexión.
     */
    private fun checkServerConnection() {
        if (exitConfirmed) return
        ConnectionDiagnostics.onPlayerFailure("Sin conexión al cargar los canales.")
    }

    // ---------------------------------------------------------------------------------------
    // Sesión Xtream y carga de canales
    // ---------------------------------------------------------------------------------------

    private fun checkInitialXtreamSession() {
        lastActiveScopeId = XtreamManager.getActiveConnectionKey(this)
        val savedCreds = XtreamManager.getSavedCredentials(this)
        if (savedCreds != null) {
            loadXtreamChannels(savedCreds)
            showStartupNotices()
        } else {
            showNoServerState()
        }
    }

    private fun showNoServerState() {
        liveChannels.clear()
        showItems(emptyList())
        playerLoading.visibility = View.GONE
        tvPlayerChannelName.text = "Sin servidor conectado"
        tvEpgCurrentTitle.text = ""
        tvEpgTimeRange.text = ""
        tvEpgNextTitle.text = "Conecta o selecciona un servidor desde el botón Cuenta"
        promptForServer()
    }

    /** Sin sesión activa: abre el gestor de servidores o el login para agregar el primero. */
    private fun promptForServer() {
        if (XtreamManager.getServers(this).isEmpty()) {
            IptvDialogHelper.showXtreamLogin(this, onConnected = { onActiveServerChanged() }, prefillExisting = false)
        } else {
            IptvDialogHelper.showServerManager(this) { onActiveServerChanged() }
        }
    }

    private fun showStartupNotices() {
        if (!expiryShown) {
            expiryShown = true
            NotificationCenter.expiryWarning(this)?.let { warning ->
                IptvDialogHelper.showDialog(this, R.drawable.ic_notifications, "Aviso de cuenta", warning)
            }
        }
    }

    /** Descarta una actualización guardada que ya no es más reciente que la versión instalada. */
    private fun sanitizeStoredUpdate() {
        if (!NotificationCenter.isUpdateAvailable(this)) return
        val savedVersion = NotificationCenter.getUpdateVersion(this)
        val currentVersion = GitHubUpdateManager.currentVersionName(this)
        if (savedVersion.isNullOrBlank() || !GitHubUpdateManager.isNewerVersion(savedVersion, currentVersion)) {
            NotificationCenter.clearUpdateAvailable(this)
        }
    }

    /**
     * Comprueba actualizaciones y avisos del servidor mientras la pantalla principal está en
     * primer plano. La comprobación de GitHub respeta el intervalo automático configurado.
     */
    private fun startUpdatePolling() {
        updatePollJob?.cancel()
        updatePollJob = lifecycleScope.launch {
            refreshUpdateState()
            // Deja terminar la carga inicial y el arranque del canal antes de consultar la red.
            delay(UPDATE_POLL_INITIAL_DELAY_MS)
            while (isActive) {
                checkForAppUpdates()
                updateNotificationBadge()
                delay(UPDATE_POLL_TICK_MS)
            }
        }
        serverAlertsJob?.cancel()
        serverAlertsJob = lifecycleScope.launch {
            delay(SERVER_ALERTS_INITIAL_DELAY_MS)
            while (isActive) {
                // Consultar la API del servidor durante la reproducción en vivo puede agotar
                // las conexiones del proveedor y cortar el canal; solo se actualiza en reposo.
                if (!isLivePlaybackActive()) {
                    try {
                        XtreamManager.refreshActiveServerInfo(this@MainActivity)
                    } catch (_: Throwable) {
                    }
                    NotificationCenter.refreshEpisodeAlerts(this@MainActivity)
                    updateNotificationBadge()
                }
                delay(SERVER_ALERTS_REFRESH_MS)
            }
        }
    }

    private suspend fun checkForAppUpdates() {
        if (!GitHubUpdateManager.isAutoCheckEnabled(this)) return
        val result = GitHubUpdateManager.checkForUpdates(this, force = false)
        handleUpdateResult(result)
    }

    /** Maneja el resultado de la verificación: guarda la actualización, actualiza badge y diálogo. */
    private fun handleUpdateResult(result: GitHubUpdateManager.UpdateCheckResult) {
        when (result) {
            is GitHubUpdateManager.UpdateCheckResult.UpdateAvailable -> {
                val release = result.release
                NotificationCenter.setUpdateAvailable(
                    this,
                    versionName = release.versionName,
                    notes = release.notes,
                    apkUrl = release.apkUrl,
                    apkName = release.apkName,
                    apkSizeBytes = release.apkSizeBytes
                )
                refreshUpdateState()
            }
            is GitHubUpdateManager.UpdateCheckResult.UpToDate -> {
                NotificationCenter.clearUpdateAvailable(this)
                updateNotificationBadge()
            }
            else -> refreshUpdateState()
        }
    }

    private fun refreshUpdateState() {
        updateNotificationBadge()
        maybeShowStoredUpdateDialog()
    }

    /** Muestra la ventana flotante de actualización una vez por versión y sesión. */
    private fun maybeShowStoredUpdateDialog() {
        if (isUpdateDialogShowing || isFinishing || isDestroyed) return
        if (!lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) return
        if (!NotificationCenter.isUpdateAvailable(this)) return
        val release = NotificationCenter.getUpdateRelease(this) ?: return
        if (promptedUpdateVersion == release.versionName) return
        promptedUpdateVersion = release.versionName
        showUpdateAvailableDialog(release)
    }

    /** Abre la notificación pendiente o el centro de avisos del servidor. */
    private fun openNotifications() {
        if (isFinishing || isDestroyed) return
        val release = if (NotificationCenter.isUpdateAvailable(this)) {
            NotificationCenter.getUpdateRelease(this)
        } else null
        val expiry = NotificationCenter.expiryWarning(this)
        val hasEpisodeAlerts = NotificationCenter.getEpisodeAlerts(this).isNotEmpty()
        when {
            release != null && expiry == null && !hasEpisodeAlerts -> {
                showUpdateAvailableDialog(release)
            }
            release == null && expiry != null && !hasEpisodeAlerts -> {
                IptvDialogHelper.showDialog(
                    this,
                    R.drawable.ic_notifications,
                    "Aviso de cuenta",
                    expiry
                )
            }
            else -> {
                IptvDialogHelper.showNotifications(
                    this,
                    onDismiss = { updateNotificationBadge() }
                ) { media ->
                    startActivity(DetailsActivity.createIntent(this, media))
                }
            }
        }
    }

    /** Actualiza el indicador del icono de notificaciones (actualización o avisos del servidor). */
    private fun updateNotificationBadge() {
        if (::tvNotificationBadge.isInitialized) {
            tvNotificationBadge.visibility =
                if (NotificationCenter.hasNotifications(this)) View.VISIBLE else View.GONE
        }
    }

    /** Muestra la ventana flotante de actualización en la pantalla principal. */
    private fun showUpdateAvailableDialog(release: GitHubUpdateManager.ReleaseInfo) {
        if (isUpdateDialogShowing || isFinishing || isDestroyed) return
        isUpdateDialogShowing = true
        IptvDialogHelper.showAppUpdateDialog(
            context = this,
            release = release,
            allowSkip = true,
            onDismiss = {
                isUpdateDialogShowing = false
                updateNotificationBadge()
            }
        )
    }

    /** Called after the user switches or removes a server from the account panel. */
    private fun onActiveServerChanged() {
        favoritesJob?.cancel()
        loadJob?.cancel()
        closeCatalog()
        stopDestacadosBanner()
        currentChannel = null
        initialPlaybackDone = false
        playbackQueue = emptyList()
        liveCategoriesLoadJob?.cancel()
        liveCategoriesLoadJob = null
        liveCategories = emptyList()
        liveCategoriesLoaded = false
        selectedLiveCategoryId = ""
        lastFocusedLiveCategoryId = null
        lastFocusedLiveChannelId = null
        liveCategoriesAdapter?.setCategories(emptyList(), "")
        livePanelTitle = "Televisión en Vivo"
        liveChannels.clear()
        showItems(emptyList())
        recovery?.stop()
        EpgManager.clear()
        checkInitialXtreamSession()
    }

    /**
     * If the active account changed while this screen was in the background (for example after
     * logging out in Settings), reload its independent channel list.
     */
    private fun reloadIfActiveServerChanged(): Boolean {
        val currentScope = XtreamManager.getActiveConnectionKey(this)
        if (currentScope == lastActiveScopeId) return false
        onActiveServerChanged()
        return true
    }

    private fun loadXtreamChannels(creds: XtreamCredentials) {
        val scopeId = XtreamManager.getContentScopeId(this)
        val lastCategory = prefs.getString(KEY_LAST_LIVE_CATEGORY, "")?.takeIf { it.isNotBlank() }

        if (ParentalManager.isKidsModeOn(this)) {
            // Modo Kids: no se carga la lista general de canales, solo las categorías infantiles.
            tvPlayerChannelName.text = "Modo Kids"
            tvEpgNextTitle.text = "Elige una categoría infantil en el menú KIDS"
            openKeywordSection("Kids") { ParentalManager.isKidsName(it) }
            return
        }
        playerLoading.visibility = View.VISIBLE

        loadJob?.cancel()
        loadJob = lifecycleScope.launch {
            // 1) Caché en archivo: muestra la lista al instante sin esperar la red.
            val cached = XtreamManager.getCachedChannels(this@MainActivity, scopeId)
            if (cached.isNotEmpty() && liveChannels.isEmpty()) {
                liveChannels.addAll(cached)
                showItems(liveChannels)
                startInitialPlayback()
            }

            // 2) Lista actualizada del servidor (de la última categoría de TV usada).
            var result = withContext(Dispatchers.IO) { XtreamManager.getLiveStreams(lastCategory) }
            if (lastCategory != null && result.getOrNull().isNullOrEmpty()) {
                result = withContext(Dispatchers.IO) { XtreamManager.getLiveStreams(null) }
            }
            playerLoading.visibility = View.GONE

            result.onSuccess { streams ->
                val blocked = IptvDialogHelper.blockedCategoryIds(this@MainActivity)
                val mapped = withContext(Dispatchers.Default) {
                    XtreamManager.mapToChannelItems(streams, creds)
                        .filter { "live:${it.categoryId}" !in blocked }
                }
                if (mapped.isNotEmpty()) {
                    val changed = mapped.size != liveChannels.size ||
                        mapped.firstOrNull()?.streamUrl != liveChannels.firstOrNull()?.streamUrl
                    if (changed) {
                        liveChannels.clear()
                        liveChannels.addAll(mapped)
                        if (displayedItems.isEmpty() || displayedItems.all { it.isLive }) showItems(liveChannels)
                    }
                    XtreamManager.cacheChannels(this@MainActivity, scopeId, mapped)
                    if (NotificationCenter.toastsEnabled(this@MainActivity)) {
                        toast("${mapped.size} canales cargados con éxito")
                    }
                    startInitialPlayback()
                } else if (liveChannels.isEmpty()) {
                    toast("No se encontraron canales en la cuenta")
                }
            }.onFailure { error ->
                if (liveChannels.isEmpty()) toast("Sin conexión: ${error.message}")
                checkServerConnection()
            }
        }
    }

    /** Reproduce el último canal visto una sola vez (respeta "Reproducción Automática"). */
    private fun startInitialPlayback() {
        if (initialPlaybackDone || liveChannels.isEmpty()) return
        initialPlaybackDone = true
        if (!PlaybackSettings.isAutoplay(this) || ParentalManager.isKidsModeOn(this)) {
            tvPlayerChannelName.text = "Selecciona un canal"
            return
        }
        val lastChannelId = prefs.getString(KEY_LAST_CHANNEL_ID, null)
        val initial = liveChannels.firstOrNull { it.id == lastChannelId } ?: liveChannels.first()
        playbackQueue = liveChannels.toList()
        playChannel(initial)
    }

    private fun playChannel(channel: ChannelItem) {
        if (channel.streamUrl.isBlank()) return
        closeCatalog()
        if (isDestacadosActive()) {
            destacadosJob?.cancel()
            destacadosJob = null
            destacadosItem = null
            destacadosMode = false
            showDestacadosViews(false)
            findViewById<ImageView>(R.id.iv_destacados_banner)?.visibility = View.GONE
            findViewById<TextView>(R.id.tv_destacados_title)?.visibility = View.GONE
            playerView.visibility = View.VISIBLE
            findViewById<View>(R.id.player_info_overlay)?.visibility = View.VISIBLE
        }
        currentChannel = channel
        prefs.edit().putString(KEY_LAST_CHANNEL_ID, channel.id).apply()
        tvPlayerChannelName.text = channel.name
        channelAdapter.updateSelectedChannel(channel.id)
        livePanelAdapter?.updateSelectedChannel(channel.id)
        lastFocusedLiveChannelId = channel.id

        renderEpg(channel)
        epgJob?.cancel()
        epgJob = lifecycleScope.launch {
            EpgManager.loadForChannel(channel)
            if (currentChannel?.id == channel.id) renderEpg(channel)
        }

        playerLoading.visibility = View.VISIBLE
        recovery?.play(channel.streamUrl)

        if (isFullscreen) updateOsdData()
    }

    private fun renderEpg(channel: ChannelItem) {
        val epg = EpgManager.getEpgSummary(channel)
        if (epg != null) {
            tvEpgCurrentTitle.text = "• ${epg.currentTitle}"
            tvEpgTimeRange.text = epg.currentTimeRange
            pbEpgProgress.progress = epg.progressPercent
            tvEpgNextTitle.text = "Siguiente: ${epg.nextTitle} (${epg.nextTimeRange})"
        } else {
            tvEpgCurrentTitle.text = "• En vivo"
            tvEpgTimeRange.text = ""
            pbEpgProgress.progress = 0
            tvEpgNextTitle.text = "Sin información de guía para este canal"
        }
        if (isFullscreen) updateOsdData()
    }

    /**
     * Pantalla completa sin cambiar de superficie: el mismo PlayerView se expande. Cambiar el
     * target con PlayerView.switchTargetView recreaba el decodificador y dejaba el video en
     * buffering varios segundos en algunos equipos.
     */
    private fun toggleFullscreen(enable: Boolean) {
        if (exoPlayer == null || enable == isFullscreen) return
        isFullscreen = enable
        if (enable) {
            enterFullscreenLayout()
            applyAspect()
            fullscreenContainer.visibility = View.VISIBLE
            fullscreenContainer.isFocusable = true
            fullscreenContainer.isFocusableInTouchMode = true
            hideOsd()
        } else {
            hideLiveChannelPanel()
            hideOsd()
            exitFullscreenLayout()
            applyAspect()
            fullscreenContainer.visibility = View.GONE
            fullscreenContainer.isFocusable = false
            focusCurrentChannel()
        }
        updateBackgroundAnimation()
    }

    private fun enterFullscreenLayout() {
        playerCardNormalLayoutParams =
            playerCardContainer.layoutParams as? ConstraintLayout.LayoutParams
        dashboardNormalLayoutParams =
            dashboardContent.layoutParams as? ConstraintLayout.LayoutParams
        playerCardNormalBackground = playerCardContainer.background
        playerInfoNormalVisibility = playerInfoOverlay.visibility
        topBarNormalVisibility = topBar.visibility
        saveViewPadding(playerCardContainer, playerCardNormalPadding)
        saveViewPadding(dashboardContent, dashboardNormalPadding)

        topBar.visibility = View.GONE
        playerInfoOverlay.visibility = View.GONE
        dashboardContent.setPadding(0, 0, 0, 0)
        playerCardContainer.setBackgroundColor(Color.BLACK)
        playerCardContainer.setPadding(0, 0, 0, 0)
        hiddenDashboardChildren.clear()
        for (index in 0 until dashboardContent.childCount) {
            val child = dashboardContent.getChildAt(index)
            if (child === playerCardContainer) continue
            hiddenDashboardChildren += child to child.visibility
            child.visibility = View.GONE
        }

        val fullscreenParams = ConstraintLayout.LayoutParams(0, 0).apply {
            startToStart = ConstraintLayout.LayoutParams.PARENT_ID
            endToEnd = ConstraintLayout.LayoutParams.PARENT_ID
            topToTop = ConstraintLayout.LayoutParams.PARENT_ID
            bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID
        }
        dashboardContent.layoutParams = fullscreenParams
        playerCardContainer.layoutParams = ConstraintLayout.LayoutParams(0, 0).apply {
            startToStart = ConstraintLayout.LayoutParams.PARENT_ID
            endToEnd = ConstraintLayout.LayoutParams.PARENT_ID
            topToTop = ConstraintLayout.LayoutParams.PARENT_ID
            bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID
        }
    }

    private fun exitFullscreenLayout() {
        dashboardContent.setPadding(
            dashboardNormalPadding[0],
            dashboardNormalPadding[1],
            dashboardNormalPadding[2],
            dashboardNormalPadding[3]
        )
        playerCardContainer.setPadding(
            playerCardNormalPadding[0],
            playerCardNormalPadding[1],
            playerCardNormalPadding[2],
            playerCardNormalPadding[3]
        )
        playerCardNormalLayoutParams?.let { playerCardContainer.layoutParams = it }
        dashboardNormalLayoutParams?.let { dashboardContent.layoutParams = it }
        playerCardNormalBackground?.let { playerCardContainer.background = it }
        playerInfoOverlay.visibility = playerInfoNormalVisibility
        topBar.visibility = topBarNormalVisibility
        hiddenDashboardChildren.forEach { (child, visibility) -> child.visibility = visibility }
        hiddenDashboardChildren.clear()
    }

    private fun saveViewPadding(view: View, target: IntArray) {
        target[0] = view.paddingLeft
        target[1] = view.paddingTop
        target[2] = view.paddingRight
        target[3] = view.paddingBottom
    }

    fun exitFullscreenForDiagnostics() {
        if (isFullscreen) {
            toggleFullscreen(false)
        }
    }

    private fun focusCurrentChannel() {
        val index = channelAdapter.indexOf(currentChannel?.id)
        if (index >= 0) {
            rvChannels.scrollToPosition(index)
            rvChannels.post {
                rvChannels.findViewHolderForAdapterPosition(index)?.itemView?.requestFocus()
                    ?: playerCardContainer.requestFocus()
            }
        } else {
            playerCardContainer.requestFocus()
        }
    }

    private fun setupBackHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    isFullscreen && isLiveCategoryPanelOpen -> hideLiveCategoryPanel()
                    isFullscreen && isLiveChannelPanelOpen -> hideLiveChannelPanel()
                    isFullscreen && osdRoot.visibility == View.VISIBLE -> hideOsd()
                    isFullscreen -> toggleFullscreen(false)
                    // Atrás en el catálogo vuelve al reproductor y la lista de canales.
                    catalogMode -> {
                        closeCatalog()
                        focusCurrentChannel()
                    }
                    // Atrás en Destacados vuelve al reproductor y la lista de canales.
                    isDestacadosActive() -> {
                        stopDestacadosBanner()
                        focusCurrentChannel()
                    }
                    else -> confirmExit()
                }
            }
        })
    }

    /**
     * Salida inmediata: antes la pantalla esperaba a que ExoPlayer liberara el decodificador y la
     * red dentro de onDestroy (en TV box lentos tarda varios segundos). Ahora se corta el stream,
     * se envía la app al fondo al instante y se termina sin animación; la liberación sigue en onDestroy.
     */
    private fun exitApp() {
        exitConfirmed = true
        ConnectionDiagnostics.hide()
        osdHandler.removeCallbacksAndMessages(null)
        clockHandler.removeCallbacks(clockRunnable)
        loadJob?.cancel()
        epgJob?.cancel()
        favoritesJob?.cancel()
        destacadosJob?.cancel()
        recovery?.pause()
        exoPlayer?.let { player ->
            player.playWhenReady = false
            player.stop()
        }
        moveTaskToBack(true)
        finishAffinity()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    private fun confirmExit() {
        if (exitConfirmed) {
            exitApp()
            return
        }
        IptvDialogHelper.showConfirmDialog(
            context = this,
            iconResId = R.drawable.ic_app_logo,
            title = "Cerrar Smart IPTV",
            message = "¿Seguro que deseas cerrar la aplicación?\n\nTu sesión, favoritos e historial se conservarán.",
            confirmText = "Sí, salir",
            cancelText = "Cancelar",
            onConfirm = { exitApp() }
        )
    }

    /**
     * Control remoto en pantalla completa: ▲/▼ y los botones de canal cambian de canal.
     * OK abre la lista flotante de canales; dentro de ella el D-pad navega. ◄ abre la barra de
     * categorías, ► vuelve a los canales y ambas se ocultan tras seis segundos sin actividad. Atrás sale de
     * pantalla completa.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (isFullscreen && event.action == KeyEvent.ACTION_DOWN) {
            val panelOpen = isLiveChannelPanelOpen
            val categoriesOpen = isLiveCategoryPanelOpen
            if (panelOpen && event.keyCode != KeyEvent.KEYCODE_BACK) {
                scheduleLiveChannelPanelHide()
            }
            when (event.keyCode) {
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> { togglePlayPause(); return true }
                KeyEvent.KEYCODE_MEDIA_PLAY -> {
                    exoPlayer?.play(); updatePlayPauseIcon(); return true
                }
                KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                    exoPlayer?.pause(); updatePlayPauseIcon(); return true
                }
                KeyEvent.KEYCODE_CHANNEL_UP, KeyEvent.KEYCODE_MEDIA_NEXT -> { playAdjacentChannel(1); return true }
                KeyEvent.KEYCODE_CHANNEL_DOWN, KeyEvent.KEYCODE_MEDIA_PREVIOUS -> { playAdjacentChannel(-1); return true }
            }
            if (categoriesOpen) {
                when (event.keyCode) {
                    KeyEvent.KEYCODE_DPAD_RIGHT -> { hideLiveCategoryPanel(); return true }
                    KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_INFO,
                    KeyEvent.KEYCODE_GUIDE -> return true
                    KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
                    KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                        if (rvLivePanelCategories.visibility == View.VISIBLE &&
                            rvLivePanelCategories.findFocus() != null
                        ) {
                            return super.dispatchKeyEvent(event)
                        }
                        return true
                    }
                    else -> return super.dispatchKeyEvent(event)
                }
            }
            if (panelOpen) {
                when (event.keyCode) {
                    KeyEvent.KEYCODE_DPAD_UP -> { moveLiveChannelPanelFocus(-1); return true }
                    KeyEvent.KEYCODE_DPAD_DOWN -> { moveLiveChannelPanelFocus(1); return true }
                    KeyEvent.KEYCODE_DPAD_LEFT -> { showLiveCategoryPanel(); return true }
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
                    KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                        val focus = rvLivePanelChannels.findFocus()
                        if (focus != null && focus !== rvLivePanelChannels) {
                            return super.dispatchKeyEvent(event)
                        }
                        activateLiveChannelPanelFocus()
                        return true
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_INFO,
                    KeyEvent.KEYCODE_GUIDE -> return true
                    else -> return super.dispatchKeyEvent(event)
                }
            }
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_UP -> { playAdjacentChannel(-1); return true }
                KeyEvent.KEYCODE_DPAD_DOWN -> { playAdjacentChannel(1); return true }
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_NUMPAD_ENTER -> { showLiveChannelPanel(); return true }
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_MENU,
                KeyEvent.KEYCODE_INFO, KeyEvent.KEYCODE_GUIDE -> return true
            }
        } else if (!isFullscreen && event.action == KeyEvent.ACTION_DOWN) {
            // ◄ desde la lista de canales (o sus flechas) siempre devuelve el foco al reproductor.
            if (isFocusInMainChannelList() &&
                (event.keyCode == KeyEvent.KEYCODE_DPAD_UP || event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN)
            ) {
                moveMainChannelFocus(if (event.keyCode == KeyEvent.KEYCODE_DPAD_UP) -1 else 1)
                return true
            }
            if (event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT && isFocusInPlayerCard()) {
                pendingChannelFocusPosition = RecyclerView.NO_POSITION
                focusMainMenuTv()
                return true
            }
            if (event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT && isFocusInChannelList() &&
                playerCardContainer.visibility == View.VISIBLE && playerCardContainer.isFocusable
            ) {
                pendingChannelFocusPosition = RecyclerView.NO_POSITION
                playerCardContainer.requestFocus()
                return true
            }
            when (event.keyCode) {
                KeyEvent.KEYCODE_CHANNEL_UP -> { playAdjacentChannel(1); return true }
                KeyEvent.KEYCODE_CHANNEL_DOWN -> { playAdjacentChannel(-1); return true }
                KeyEvent.KEYCODE_SEARCH -> { openSearch(); return true }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun isFocusInChannelList(): Boolean {
        val container = findViewById<View>(R.id.channel_list_container) ?: return false
        var view: View? = currentFocus
        while (view != null) {
            if (view === container) return true
            view = view.parent as? View
        }
        return false
    }

    private fun isFocusInMainChannelList(): Boolean {
        if (!::rvChannels.isInitialized) return false
        var view: View? = currentFocus
        while (view != null) {
            if (view === rvChannels) return true
            view = view.parent as? View
        }
        return false
    }

    private fun isFocusInPlayerCard(): Boolean {
        if (!::playerCardContainer.isInitialized) return false
        var view: View? = currentFocus
        while (view != null) {
            if (view === playerCardContainer) return true
            view = view.parent as? View
        }
        return false
    }

    private fun focusMainMenuTv() {
        if (!::rvMenu.isInitialized) return
        val tvIndex = visibleMenuItems().indexOfFirst { it.id == "tv" }
        val index = if (tvIndex >= 0) tvIndex else 0
        val holder = rvMenu.findViewHolderForAdapterPosition(index)
        if (holder != null) {
            holder.itemView.requestFocus()
            return
        }
        rvMenu.scrollToPosition(index)
        rvMenu.post {
            val target = rvMenu.findViewHolderForAdapterPosition(index)?.itemView ?: rvMenu
            target.requestFocus()
        }
    }

    private fun currentMainChannelFocusedPosition(): Int {
        val focus = rvChannels.findFocus() ?: return RecyclerView.NO_POSITION
        if (focus === rvChannels) return RecyclerView.NO_POSITION
        var view: View? = focus
        while (view != null && view.parent !== rvChannels) {
            view = view.parent as? View
        }
        val child = view ?: return RecyclerView.NO_POSITION
        return rvChannels.getChildAdapterPosition(child)
    }

    private fun moveMainChannelFocus(delta: Int) {
        if (channelAdapter.itemCount == 0) return
        val focused = currentMainChannelFocusedPosition()
        val base = when {
            pendingChannelFocusPosition != RecyclerView.NO_POSITION -> pendingChannelFocusPosition
            focused != RecyclerView.NO_POSITION -> focused
            else -> {
                val index = channelAdapter.indexOf(currentChannel?.id)
                if (index >= 0) index else 0
            }
        }
        val target = (base + delta).coerceIn(0, channelAdapter.itemCount - 1)
        if (target == base) {
            if (delta < 0 && base == 0) {
                pendingChannelFocusPosition = RecyclerView.NO_POSITION
                findViewById<View>(R.id.btn_cast)?.requestFocus()
            }
            return
        }
        focusMainChannelIndex(target, delta)
    }

    private fun focusMainChannelIndex(target: Int, delta: Int) {
        val holder = rvChannels.findViewHolderForAdapterPosition(target)
        if (holder != null) {
            pendingChannelFocusPosition = RecyclerView.NO_POSITION
            holder.itemView.requestFocus()
            return
        }
        val lm = rvChannels.layoutManager as? LinearLayoutManager ?: return
        pendingChannelFocusPosition = target
        val rowHeight = rvChannels.getChildAt(0)?.height?.takeIf { it > 0 }
            ?: (44 * resources.displayMetrics.density).toInt()
        val offset = if (delta > 0) (rvChannels.height - rowHeight).coerceAtLeast(0) else 0
        lm.scrollToPositionWithOffset(target, offset)
        rvChannels.post { applyPendingMainChannelFocus() }
    }

    private fun applyPendingMainChannelFocus() {
        val target = pendingChannelFocusPosition
        if (target == RecyclerView.NO_POSITION) return
        if (catalogMode || isDestacadosActive()) {
            pendingChannelFocusPosition = RecyclerView.NO_POSITION
            return
        }
        val holder = rvChannels.findViewHolderForAdapterPosition(target) ?: return
        pendingChannelFocusPosition = RecyclerView.NO_POSITION
        holder.itemView.requestFocus()
    }

    private fun focusMainPlayerIfDashboard() {
        if (isFinishing || isDestroyed) return
        if (isFullscreen || catalogMode || isDestacadosActive() || isLiveChannelPanelOpen) return
        pendingChannelFocusPosition = RecyclerView.NO_POSITION
        if (playerCardContainer.visibility == View.VISIBLE && playerCardContainer.isFocusable) {
            playerCardContainer.requestFocus()
        }
    }

    private fun restoreMainPlayerFocus() {
        if (!::playerCardContainer.isInitialized) return
        playerCardContainer.post { focusMainPlayerIfDashboard() }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    // ---------------------------------------------------------------------------------------
    // Ciclo de vida
    // ---------------------------------------------------------------------------------------

    override fun onResume() {
        super.onResume()
        updateNetworkIcon()
        if (ThemeManager.needsRecreate(this, appliedTheme)) {
            recreate()
            return
        }
        sanitizeStoredUpdate()
        updateNotificationBadge()
        startUpdatePolling()
        if (menuSignature() != lastMenuSignature) setupCategoryMenu()
        channelAdapter.setChannels(displayedItems)
        channelAdapter.updateSelectedChannel(currentChannel?.id.orEmpty())

        // Al volver de Detalles con el catálogo abierto, recupera el foco si se perdió.
        if (catalogMode) {
            rvCatalog.post {
                if (catalogMode && currentFocus == null) {
                    rvCatalog.findViewHolderForAdapterPosition(0)?.itemView?.requestFocus()
                }
            }
        }

        if (reloadIfActiveServerChanged()) return
        if (exoPlayer == null) setupExoPlayer() else PlayerFactory.applyTrackPreferences(this, exoPlayer!!)
        if (!catalogMode) recovery?.resume()
        // Al volver de Detalles/Reproductor se reanuda el canal que estaba sonando.
        if (!catalogMode && !isDestacadosActive() && currentChannel != null) {
            val ch = currentChannel
            if (ch != null) {
                if (recovery?.currentUrl == null || exoPlayer?.playbackState == Player.STATE_IDLE || exoPlayer?.playWhenReady != true) {
                    recovery?.play(ch.streamUrl)
                } else {
                    recovery?.resume()
                    exoPlayer?.play()
                }
            }
        }
        updateBackgroundAnimation()
        restoreMainPlayerFocus()
    }

    override fun onPause() {
        super.onPause()
        updatePollJob?.cancel()
        updatePollJob = null
        serverAlertsJob?.cancel()
        serverAlertsJob = null
        osdHandler.removeCallbacks(osdHideRunnable)
        hideLiveChannelPanel(restoreFocus = false)
        if (::christmasSnowView.isInitialized) christmasSnowView.stopAnimation()
        recovery?.pause()
        // Stop (not just pause) so the hardware video decoder is released. Otherwise, when
        // DetailsActivity/PlaybackActivity opens a second ExoPlayer, low-end TV boxes freeze.
        exoPlayer?.stop()
    }

    override fun onDestroy() {
        super.onDestroy()
        ConnectionDiagnostics.setAppStatusProvider(null)
        ConnectionDiagnostics.setPlaybackHealthyProvider(null)
        ConnectionDiagnostics.setOnRestored {}
        favoritesJob?.cancel()
        destacadosJob?.cancel()
        updatePollJob?.cancel()
        serverAlertsJob?.cancel()
        loadingHandler.removeCallbacks(showLoadingRunnable)
        clockHandler.removeCallbacks(clockRunnable)
        osdHandler.removeCallbacksAndMessages(null)
        pendingExploreBackdropRunnable?.let {
            if (::ivExploreBackdrop.isInitialized) ivExploreBackdrop.removeCallbacks(it)
        }
        pendingExploreBackdropRunnable = null
        recovery?.release()
        recovery = null
        playerView.player = null
        exoPlayer?.release()
        exoPlayer = null
    }

    companion object {
        private const val PREFS_NAME = "iptv_prefs"
        private const val KEY_LAST_CHANNEL_ID = "last_played_channel_id"
        private const val KEY_LAST_LIVE_CATEGORY = "last_live_category_id"
        private const val MAX_FEATURED = 30
        private const val ENRICH_FEATURED = 12
        private const val RETRIES_BEFORE_DIAGNOSTICS = 3
        private const val UPDATE_POLL_INITIAL_DELAY_MS = 10_000L
        private const val UPDATE_POLL_TICK_MS = 30_000L
        private const val SERVER_ALERTS_INITIAL_DELAY_MS = 25_000L
        private const val SERVER_ALERTS_REFRESH_MS = 30 * 60 * 1000L
        private const val CHANNEL_PANEL_AUTO_HIDE_MS = 6_000L
        private const val LIVE_PANEL_MARGIN_DP = 24
        private const val LIVE_CATEGORIES_PANEL_WIDTH_DP = 240
        private const val LIVE_PANEL_GAP_DP = 12
    }
}
