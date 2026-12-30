package com.example.tvsmart

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tvsmart.db.AppDatabase
import com.example.tvsmart.dialogs.IptvDialogHelper
import com.example.tvsmart.parental.ParentalManager
import com.example.tvsmart.player.PlaybackSettings
import com.example.tvsmart.player.PlayerFactory
import com.example.tvsmart.update.GitHubUpdateManager
import com.example.tvsmart.util.NetworkDiagnostics
import com.example.tvsmart.util.NotificationCenter
import com.example.tvsmart.util.ThemeManager
import com.example.tvsmart.util.UserAgentManager
import com.example.tvsmart.xtream.XtreamManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Panel de Ajustes Avanzados. Todas las filas son navegables con el control remoto y cada
 * opción se guarda y se aplica realmente (reproductores, menú, apariencia, control parental).
 */
@Suppress("DEPRECATION")
class SettingsActivity : AppCompatActivity() {

    private lateinit var db: AppDatabase
    private var appliedTheme = 0

    // Nav
    private lateinit var navProfile: TextView
    private lateinit var navPlayback: TextView
    private lateinit var navParental: TextView
    private lateinit var navNetwork: TextView
    private lateinit var navNotifications: TextView
    private lateinit var navAppearance: TextView
    private lateinit var navAbout: TextView
    private lateinit var navLogout: TextView

    // Panels
    private lateinit var panels: Map<String, View>
    private lateinit var navByPanel: Map<String, TextView>
    private var currentPanel = "profile"

    // Profile views
    private lateinit var tvProfileUsername: TextView
    private lateinit var tvProfileServer: TextView
    private lateinit var tvProfileExpiry: TextView
    private lateinit var tvProfileStatus: TextView
    private lateinit var btnChangeAccount: Button
    private lateinit var tvStatFavCount: TextView
    private lateinit var tvStatHistoryCount: TextView
    private lateinit var tvStatConnections: TextView
    private lateinit var rvAccountDetails: RecyclerView

    // Parental views
    private lateinit var swParentalEnabled: Switch
    private lateinit var swKidsMode: Switch
    private lateinit var tvAgeRating: TextView

    private var statsFavoritesJob: Job? = null
    private var statsHistoryJob: Job? = null

    // Playback views
    private lateinit var swAutoplay: Switch
    private lateinit var swHwDecode: Switch
    private lateinit var swPreferHevc: Switch
    private lateinit var tvQualityValue: TextView
    private lateinit var tvBufferValue: TextView
    private lateinit var tvUserAgentValue: TextView

    // Network
    private lateinit var tvNetworkInfo: TextView
    private lateinit var tvSpeedValue: TextView
    private lateinit var tvTimeoutValue: TextView
    private lateinit var tvNetworkUaValue: TextView

    // Notifications
    private lateinit var swNotifyEpisodes: Switch
    private lateinit var swNotifyExpiry: Switch
    private lateinit var swNotifyToasts: Switch
    private lateinit var tvNotifyFollowed: TextView

    // Appearance
    private lateinit var tvThemeValue: TextView
    private lateinit var swClock24h: Switch
    private lateinit var swChannelLogos: Switch

    // Updates
    private lateinit var tvUpdateStatus: TextView
    private lateinit var swAutoUpdate: Switch
    private var updateCheckJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        appliedTheme = ThemeManager.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        db = AppDatabase.getInstance(this)
        currentPanel = savedInstanceState?.getString(STATE_PANEL) ?: "profile"

        bindNavViews()
        bindPanelViews()
        setupNavListeners()
        setupRows()
        loadAllValues()
        showPanel(currentPanel)
        navByPanel[currentPanel]?.post { navByPanel[currentPanel]?.requestFocus() }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_PANEL, currentPanel)
    }

    override fun onResume() {
        super.onResume()
        if (ThemeManager.needsRecreate(this, appliedTheme)) {
            recreate()
            return
        }
        loadProfileData()
        observeStats()
        refreshNetworkInfo()
        loadUpdateSettings()
    }

    override fun onDestroy() {
        super.onDestroy()
        statsFavoritesJob?.cancel()
        statsHistoryJob?.cancel()
        updateCheckJob?.cancel()
    }

    private fun bindNavViews() {
        navProfile = findViewById(R.id.nav_profile)
        navPlayback = findViewById(R.id.nav_playback)
        navParental = findViewById(R.id.nav_parental)
        navNetwork = findViewById(R.id.nav_network)
        navNotifications = findViewById(R.id.nav_notifications)
        navAppearance = findViewById(R.id.nav_appearance)
        navAbout = findViewById(R.id.nav_about)
        navLogout = findViewById(R.id.nav_logout)
    }

    private fun bindPanelViews() {
        panels = mapOf(
            "profile" to findViewById<ScrollView>(R.id.panel_profile),
            "playback" to findViewById<ScrollView>(R.id.panel_playback),
            "parental" to findViewById<ScrollView>(R.id.panel_parental),
            "network" to findViewById<ScrollView>(R.id.panel_network),
            "notifications" to findViewById<ScrollView>(R.id.panel_notifications),
            "appearance" to findViewById<ScrollView>(R.id.panel_appearance),
            "about" to findViewById<View>(R.id.panel_about)
        )
        navByPanel = mapOf(
            "profile" to navProfile,
            "playback" to navPlayback,
            "parental" to navParental,
            "network" to navNetwork,
            "notifications" to navNotifications,
            "appearance" to navAppearance,
            "about" to navAbout
        )

        tvProfileUsername = findViewById(R.id.tv_profile_username)
        tvProfileServer = findViewById(R.id.tv_profile_server)
        tvProfileExpiry = findViewById(R.id.tv_profile_expiry)
        tvProfileStatus = findViewById(R.id.tv_profile_status)
        btnChangeAccount = findViewById(R.id.btn_change_account)
        tvStatFavCount = findViewById(R.id.tv_stat_fav_count)
        tvStatHistoryCount = findViewById(R.id.tv_stat_history_count)
        tvStatConnections = findViewById(R.id.tv_stat_connections)
        rvAccountDetails = findViewById(R.id.rv_account_details)
        rvAccountDetails.layoutManager = LinearLayoutManager(this)
        rvAccountDetails.isFocusable = false

        swParentalEnabled = findViewById(R.id.sw_parental_enabled)
        swKidsMode = findViewById(R.id.sw_kids_mode)
        tvAgeRating = findViewById(R.id.tv_age_rating)

        swAutoplay = findViewById(R.id.sw_autoplay)
        swHwDecode = findViewById(R.id.sw_hw_decode)
        swPreferHevc = findViewById(R.id.sw_prefer_hevc)
        tvQualityValue = findViewById(R.id.tv_quality_value)
        tvBufferValue = findViewById(R.id.tv_buffer_value)
        tvUserAgentValue = findViewById(R.id.tv_user_agent_value)

        tvNetworkInfo = findViewById(R.id.tv_network_info)
        tvSpeedValue = findViewById(R.id.tv_speed_value)
        tvTimeoutValue = findViewById(R.id.tv_timeout_value)
        tvNetworkUaValue = findViewById(R.id.tv_network_ua_value)

        swNotifyEpisodes = findViewById(R.id.sw_notify_episodes)
        swNotifyExpiry = findViewById(R.id.sw_notify_expiry)
        swNotifyToasts = findViewById(R.id.sw_notify_toasts)
        tvNotifyFollowed = findViewById(R.id.tv_notify_followed)

        tvThemeValue = findViewById(R.id.tv_theme_value)
        swClock24h = findViewById(R.id.sw_clock_24h)
        swChannelLogos = findViewById(R.id.sw_channel_logos)

        tvUpdateStatus = findViewById(R.id.tv_update_status)
        swAutoUpdate = findViewById(R.id.sw_auto_update)

        findViewById<TextView>(R.id.tv_about_engine)?.text = buildAboutText()
        findViewById<TextView>(R.id.tv_about_version)?.text = "Versión ${appVersion()} • Edición Android TV\nDesarrollado por Wilson C."
        buildLegalSections()
    }

    private fun appVersion(): String = try {
        packageManager.getPackageInfo(packageName, 0).versionName ?: "—"
    } catch (_: Exception) {
        "—"
    }

    /**
     * Información legal en "Acerca de". Cada sección es enfocable para que el control remoto
     * pueda recorrerla con ▲▼ y el panel se desplace.
     */
    private fun buildLegalSections() {
        val container = findViewById<LinearLayout>(R.id.ll_about_legal) ?: return
        container.removeAllViews()
        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        com.example.tvsmart.util.LegalInfo.sections().forEach { section ->
            val block = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_channel_item_selector)
                isFocusable = true
                isClickable = true
                setPadding(dp(14), dp(10), dp(14), dp(10))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, dp(4), 0, dp(4)) }
            }
            block.addView(TextView(this).apply {
                text = section.title
                setTextColor(Color.WHITE)
                textSize = 13f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            })
            block.addView(TextView(this).apply {
                text = section.body
                setTextColor(0xB3FFFFFF.toInt())
                textSize = 12f
                setLineSpacing(dp(3).toFloat(), 1f)
                setPadding(0, dp(4), 0, 0)
            })
            container.addView(block)
        }
    }

    private fun setupNavListeners() {
        // En TV basta con mover el foco por el menú para ver cada panel.
        navByPanel.forEach { (panel, nav) ->
            nav.setOnClickListener { showPanel(panel); focusFirstRow(panel) }
            nav.setOnFocusChangeListener { _, hasFocus -> if (hasFocus) showPanel(panel) }
        }
        navLogout.setOnClickListener { confirmLogout() }

        btnChangeAccount.setOnClickListener {
            IptvDialogHelper.showServerManager(this) {
                loadProfileData()
                observeStats()
            }
        }
        findViewById<View>(R.id.stat_favorites).setOnClickListener {
            IptvDialogHelper.showFavorites(this, "Mis Favoritos")
        }
        findViewById<View>(R.id.stat_history).setOnClickListener {
            IptvDialogHelper.showFavorites(this, "Historial y Favoritos")
        }
        findViewById<View>(R.id.stat_max_connections).setOnClickListener {
            IptvDialogHelper.showAccount(this) {
                IptvDialogHelper.showServerManager(this) { loadProfileData(); observeStats() }
            }
        }
    }

    /** ◄ desde un panel vuelve siempre a la opción del menú que lo abrió (no a otra cercana). */
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        if (event.action == android.view.KeyEvent.ACTION_DOWN &&
            event.keyCode == android.view.KeyEvent.KEYCODE_DPAD_LEFT
        ) {
            val focused = currentFocus
            val panelView = panels[currentPanel]
            if (focused != null && panelView != null && isDescendant(focused, panelView)) {
                val next = focused.focusSearch(View.FOCUS_LEFT)
                if (next == null || !isDescendant(next, panelView)) {
                    navByPanel[currentPanel]?.requestFocus()
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun isDescendant(view: View, ancestor: View): Boolean {
        var current: View? = view
        while (current != null) {
            if (current === ancestor) return true
            current = current.parent as? View
        }
        return false
    }

    private fun focusFirstRow(panel: String) {
        val root = panels[panel] as? ViewGroup ?: return
        root.post { findFirstFocusable(root)?.requestFocus() }
    }

    private fun findFirstFocusable(group: ViewGroup): View? {
        for (i in 0 until group.childCount) {
            val child = group.getChildAt(i)
            if (child.visibility != View.VISIBLE) continue
            if (child.isFocusable && child !is ScrollView) return child
            if (child is ViewGroup) findFirstFocusable(child)?.let { return it }
        }
        return null
    }

    // ---------------------------------------------------------------------------------------
    // Filas de cada panel
    // ---------------------------------------------------------------------------------------

    private fun row(id: Int, action: () -> Unit) {
        findViewById<View>(id)?.setOnClickListener { action() }
    }

    private fun setupRows() {
        // Reproducción
        row(R.id.row_quality) {
            IptvDialogHelper.showOptionsDialog(
                this, R.drawable.ic_resolution, "Calidad de Video",
                "Resolución máxima de reproducción. Se aplica a todos los reproductores.",
                PlaybackSettings.QUALITY_LABELS, PlaybackSettings.qualityIndex(this)
            ) { i ->
                PlaybackSettings.setQualityIndex(this, i)
                loadPlaybackSettings()
            }
        }
        row(R.id.row_buffer) {
            IptvDialogHelper.showOptionsDialog(
                this, R.drawable.ic_tv, "Tamaño de Buffer",
                "Más buffer tolera mejor una conexión inestable; menos buffer usa menos memoria. " +
                    "Se aplica al abrir el siguiente canal o video.",
                PlaybackSettings.BUFFER_LABELS, PlaybackSettings.bufferIndex(this)
            ) { i ->
                PlaybackSettings.setBufferIndex(this, i)
                loadPlaybackSettings()
            }
        }
        row(R.id.row_autoplay) {
            PlaybackSettings.setAutoplay(this, !PlaybackSettings.isAutoplay(this))
            loadPlaybackSettings()
        }
        row(R.id.row_hw_decode) {
            val enabled = !PlaybackSettings.isHwDecode(this)
            PlaybackSettings.setHwDecode(this, enabled)
            loadPlaybackSettings()
            toast(
                if (enabled) "Decodificación por hardware activada (recomendado)"
                else "Se priorizará la decodificación por software. Úsala solo si ves imagen verde o cortes."
            )
        }
        row(R.id.row_prefer_hevc) {
            val enabled = !PlaybackSettings.isPreferHevc(this)
            PlaybackSettings.setPreferHevc(this, enabled)
            loadPlaybackSettings()
            val hwReady = PlayerFactory.hasHardwareHevcDecoder()
            toast(
                when {
                    !enabled -> "Preferencia H.265 desactivada: se priorizará H.264"
                    hwReady -> "H.265 (HEVC) activado por hardware con respaldo H.264"
                    else -> "Este equipo no reporta decodificador H.265 por hardware; se usará H.264 como prioridad"
                }
            )
        }
        row(R.id.row_user_agent) { pickUserAgent() }
        row(R.id.row_manage_categories) {
            IptvDialogHelper.showCategoryManagerDialog(this) {}
        }

        // Control parental
        row(R.id.row_parental_enabled) {
            if (ParentalManager.isEnabled(this)) {
                showPinVerify(this, onSuccess = {
                    ParentalManager.setEnabled(this, false)
                    loadParentalSettings()
                    toast("Control parental desactivado")
                })
            } else {
                showPinSetup { loadParentalSettings() }
            }
        }
        row(R.id.row_pin) {
            if (ParentalManager.hasCustomPin(this)) {
                showPinVerify(this, onSuccess = { showPinSetup { loadParentalSettings() } })
            } else {
                showPinSetup { loadParentalSettings() }
            }
        }
        row(R.id.row_age_rating) {
            val ratings = ParentalManager.AGE_RATINGS.toTypedArray()
            IptvDialogHelper.showOptionsDialog(
                this, R.drawable.ic_kids, "Clasificación Máxima",
                "Con control parental activo, las categorías para adultos piden PIN salvo en «NC-17» o «Sin restricción».",
                ratings, ratings.indexOf(ParentalManager.getAgeRating(this)).coerceAtLeast(0)
            ) { i ->
                ParentalManager.setAgeRating(this, ratings[i])
                loadParentalSettings()
            }
        }
        row(R.id.row_kids_mode) {
            val turnOn = !ParentalManager.isKidsModeOn(this)
            val apply = {
                ParentalManager.setKidsMode(this, turnOn)
                ParentalManager.sessionUnlocked = !turnOn
                loadParentalSettings()
                toast(
                    if (turnOn) "Modo Kids activado: el menú solo mostrará contenido infantil"
                    else "Modo Kids desactivado"
                )
            }
            if (!turnOn) showPinVerify(this, onSuccess = { apply() }) else apply()
        }

        // Red
        row(R.id.row_speed_test) { runSpeedTest() }
        row(R.id.row_timeout) {
            IptvDialogHelper.showOptionsDialog(
                this, R.drawable.ic_wifi, "Tiempo de Espera",
                "Tiempo máximo de espera del reproductor antes de reintentar la conexión.",
                PlaybackSettings.TIMEOUT_LABELS, PlaybackSettings.timeoutIndex(this)
            ) { i ->
                PlaybackSettings.setTimeoutIndex(this, i)
                loadNetworkSettings()
            }
        }
        row(R.id.row_network_user_agent) { pickUserAgent() }

        // Notificaciones
        row(R.id.row_notify_episodes) {
            NotificationCenter.setNewEpisodesEnabled(this, !NotificationCenter.newEpisodesEnabled(this))
            loadNotificationSettings()
        }
        row(R.id.row_notify_expiry) {
            NotificationCenter.setExpiryEnabled(this, !NotificationCenter.expiryEnabled(this))
            loadNotificationSettings()
        }
        row(R.id.row_notify_toasts) {
            NotificationCenter.setToastsEnabled(this, !NotificationCenter.toastsEnabled(this))
            loadNotificationSettings()
        }
        row(R.id.row_notify_check) {
            IptvDialogHelper.showNotifications(this) { media ->
                startActivity(DetailsActivity.createIntent(this, media))
            }
        }

        // Apariencia
        row(R.id.row_theme) {
            IptvDialogHelper.showOptionsDialog(
                this, R.drawable.ic_screen, "Apariencia y Tema",
                "Color de acento para el menú, los botones y la selección en toda la app.",
                ThemeManager.THEME_NAMES, ThemeManager.themeIndex(this)
            ) { i ->
                if (i != ThemeManager.themeIndex(this)) {
                    ThemeManager.setThemeIndex(this, i)
                    toast("Tema aplicado: ${ThemeManager.THEME_NAMES[i]}")
                    currentPanel = "appearance"
                    recreate()
                }
            }
        }
        row(R.id.row_clock_format) {
            ThemeManager.set24h(this, !ThemeManager.is24h(this))
            ThemeManager.apply(this)
            loadAppearanceSettings()
        }
        row(R.id.row_channel_logos) {
            ThemeManager.setShowChannelLogos(this, !ThemeManager.showChannelLogos(this))
            loadAppearanceSettings()
        }

        // Acerca de / Actualizaciones GitHub
        row(R.id.row_check_updates) { checkUpdatesManually() }
        row(R.id.row_auto_update) {
            GitHubUpdateManager.setAutoCheckEnabled(this, !GitHubUpdateManager.isAutoCheckEnabled(this))
            loadUpdateSettings()
        }
    }

    private fun pickUserAgent() {
        IptvDialogHelper.showUserAgentPicker(this) {
            loadPlaybackSettings()
            loadNetworkSettings()
        }
    }

    private fun showPanel(panel: String) {
        currentPanel = panel
        panels.forEach { (key, view) -> view.visibility = if (key == panel) View.VISIBLE else View.GONE }
        val accent = ThemeManager.accentColor(this)
        navByPanel.forEach { (key, nav) ->
            // El panel abierto queda resaltado; el foco usa el selector del tema.
            nav.isSelected = key == panel
            nav.setBackgroundResource(R.drawable.bg_menu_item_selector)
        }
        tvStatHistoryCount.setTextColor(accent)
        if (panel == "network") refreshNetworkInfo()
        if (panel == "notifications") loadNotificationSettings()
    }

    // ---------------------------------------------------------------------------------------
    // Valores
    // ---------------------------------------------------------------------------------------

    private fun loadAllValues() {
        loadProfileData()
        loadParentalSettings()
        loadPlaybackSettings()
        loadNetworkSettings()
        loadNotificationSettings()
        loadAppearanceSettings()
        loadUpdateSettings()
    }

    private fun loadProfileData() {
        val account = XtreamManager.getAccountInfo(this)
        val username = account["username"]
        val server = account["server"]
        val serverCount = account["servers_count"] ?: "0"

        if (!username.isNullOrBlank() && !server.isNullOrBlank()) {
            tvProfileUsername.text = username
            tvProfileServer.text = "Servidor: $server  ·  $serverCount cuenta(s)"
            tvProfileStatus.text = "● ${account["status"]?.uppercase() ?: "ACTIVO"}"
            tvProfileStatus.setTextColor(0xFF4CAF50.toInt())
            tvProfileExpiry.text = "Vence: ${account["exp_date"] ?: "—"}"
            tvStatConnections.text = account["max_connections"] ?: "1"
            btnChangeAccount.text = "Cambiar Cuenta"
        } else {
            tvProfileUsername.text = "No conectado"
            tvProfileServer.text = "Servidor: —  ·  $serverCount cuenta(s)"
            tvProfileStatus.text = "● Sin sesión"
            tvProfileStatus.setTextColor(0xFFFF5252.toInt())
            tvProfileExpiry.text = "Vence: —"
            tvStatConnections.text = "0"
            btnChangeAccount.text = "Conectar"
        }

        val days = XtreamManager.daysUntilExpiration(this)
        val details = listOfNotNull(
            "Usuario" to (username ?: "—"),
            "Servidor" to (server ?: "—"),
            "Estado" to (account["status"] ?: "—"),
            "Vencimiento" to (account["exp_date"] ?: "—"),
            days?.let { "Días restantes" to if (it < 0) "Vencida" else it.toString() },
            "Conexiones máximas" to (account["max_connections"] ?: "—"),
            "Servidores guardados" to serverCount,
            "User-Agent" to UserAgentManager.getUserAgent(this)
        )
        rvAccountDetails.adapter = KeyValueAdapter(details)
    }

    private fun loadParentalSettings() {
        swParentalEnabled.isChecked = ParentalManager.isEnabled(this)
        swKidsMode.isChecked = ParentalManager.isKidsModeOn(this)
        tvAgeRating.text = ParentalManager.getAgeRating(this)
    }

    private fun loadPlaybackSettings() {
        swAutoplay.isChecked = PlaybackSettings.isAutoplay(this)
        swHwDecode.isChecked = PlaybackSettings.isHwDecode(this)
        swPreferHevc.isChecked = PlaybackSettings.isPreferHevc(this)
        tvQualityValue.text = PlaybackSettings.QUALITY_SHORT[PlaybackSettings.qualityIndex(this)]
        tvBufferValue.text = PlaybackSettings.BUFFER_SHORT[PlaybackSettings.bufferIndex(this)]
        tvUserAgentValue.text = UserAgentManager.getUserAgent(this)
    }

    private fun loadNetworkSettings() {
        tvTimeoutValue.text = PlaybackSettings.TIMEOUT_SHORT[PlaybackSettings.timeoutIndex(this)]
        tvNetworkUaValue.text = UserAgentManager.getUserAgent(this)
    }

    private fun refreshNetworkInfo() {
        if (::tvNetworkInfo.isInitialized) tvNetworkInfo.text = NetworkDiagnostics.describe(this)
    }

    private fun runSpeedTest() {
        tvSpeedValue.text = "Midiendo…"
        lifecycleScope.launch {
            val result = NetworkDiagnostics.measureServer(this@SettingsActivity)
            tvSpeedValue.text = result.lines().lastOrNull()?.substringAfter("Respuesta: ", "Listo") ?: "Listo"
            tvNetworkInfo.text = NetworkDiagnostics.describe(this@SettingsActivity) + "\n\n" + result
        }
    }

    private fun loadNotificationSettings() {
        swNotifyEpisodes.isChecked = NotificationCenter.newEpisodesEnabled(this)
        swNotifyExpiry.isChecked = NotificationCenter.expiryEnabled(this)
        swNotifyToasts.isChecked = NotificationCenter.toastsEnabled(this)
        tvNotifyFollowed.text = "${NotificationCenter.getFollowed(this).size} series"
    }

    private fun loadAppearanceSettings() {
        tvThemeValue.text = ThemeManager.THEME_NAMES[ThemeManager.themeIndex(this)].substringBefore(" (")
        tvThemeValue.setTextColor(ThemeManager.accentColor(this))
        swClock24h.isChecked = ThemeManager.is24h(this)
        swChannelLogos.isChecked = ThemeManager.showChannelLogos(this)
    }

    private fun loadUpdateSettings() {
        if (::swAutoUpdate.isInitialized) {
            swAutoUpdate.isChecked = GitHubUpdateManager.isAutoCheckEnabled(this)
        }
        if (::tvUpdateStatus.isInitialized && updateCheckJob?.isActive != true) {
            tvUpdateStatus.text = if (GitHubUpdateManager.isConfigured()) "Comprobar" else "Sin configurar"
        }
    }

    private fun checkUpdatesManually() {
        if (updateCheckJob?.isActive == true) return
        tvUpdateStatus.text = "Comprobando…"
        updateCheckJob = lifecycleScope.launch {
            when (val result = GitHubUpdateManager.checkForUpdates(this@SettingsActivity, force = true)) {
                is GitHubUpdateManager.UpdateCheckResult.NotConfigured -> {
                    tvUpdateStatus.text = "Sin configurar"
                    IptvDialogHelper.showDialog(
                        this@SettingsActivity,
                        R.drawable.ic_notifications,
                        "Repositorio no configurado",
                        "Define tu usuario en gradle.properties (github.owner=tu_usuario) o compila la APK desde GitHub Actions para activar las actualizaciones automáticas."
                    )
                }
                is GitHubUpdateManager.UpdateCheckResult.UpToDate -> {
                    tvUpdateStatus.text = "Al día (v${result.currentVersion})"
                    toast("Ya tienes la última versión (v${result.currentVersion})")
                }
                is GitHubUpdateManager.UpdateCheckResult.UpdateAvailable -> {
                    tvUpdateStatus.text = "Disponible v${result.release.versionName}"
                    IptvDialogHelper.showAppUpdateDialog(
                        this@SettingsActivity,
                        result.currentVersion,
                        result.release,
                        allowSkip = false
                    )
                }
                is GitHubUpdateManager.UpdateCheckResult.Error -> {
                    tvUpdateStatus.text = "Reintentar"
                    IptvDialogHelper.showDialog(
                        this@SettingsActivity,
                        R.drawable.ic_notifications,
                        "Error al buscar actualizaciones",
                        result.message
                    )
                }
            }
        }
    }

    private fun buildAboutText(): String {
        val version = appVersion()
        val repo = GitHubUpdateManager.repositorySlug().ifEmpty { "No configurado" }
        return "Versión de la app: $version\n" +
            "Repositorio GitHub: $repo\n" +
            "Motor de Reproducción: Media3 ExoPlayer (reconexión automática)\n" +
            "User-Agent actual: ${UserAgentManager.getUserAgent(this)}\n" +
            "Protocolos: Xtream Codes API, EPG del servidor y XMLTV\n" +
            "Formatos Soportados: HLS (m3u8), MPEG-TS, MP4, MKV"
    }

    private fun observeStats() {
        val serverId = XtreamManager.getContentScopeId(this)
        statsFavoritesJob?.cancel()
        statsHistoryJob?.cancel()
        statsFavoritesJob = lifecycleScope.launch {
            db.appDao().getAllFavorites(serverId).collectLatest { favs ->
                tvStatFavCount.text = favs.size.toString()
            }
        }
        statsHistoryJob = lifecycleScope.launch {
            db.appDao().getWatchHistory(serverId).collectLatest { history ->
                tvStatHistoryCount.text = history.size.toString()
            }
        }
    }

    private fun showPinSetup(onDone: () -> Unit = {}) {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_pin)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        dialog.findViewById<TextView>(R.id.tv_pin_title).text = "Establecer PIN"
        dialog.findViewById<TextView>(R.id.tv_pin_subtitle).text = "Ingresa un nuevo PIN de 4 dígitos"

        setupPinDialog(dialog, this, isSetup = true) { newPin ->
            ParentalManager.setPin(this, newPin)
            ParentalManager.setEnabled(this, true)
            ParentalManager.sessionUnlocked = true
            dialog.dismiss()
            toast("PIN establecido correctamente ✓")
            onDone()
        }
        dialog.findViewById<Button>(R.id.btn_pin_cancel)?.setOnClickListener {
            dialog.dismiss()
            onDone()
        }
        dialog.show()
        dialog.findViewById<Button>(R.id.pin_1)?.requestFocus()
    }

    private fun confirmLogout() {
        val active = XtreamManager.getActiveServer(this)
        if (active == null) {
            toast("No hay una sesión activa para cerrar")
            return
        }
        IptvDialogHelper.showConfirmDialog(
            context = this,
            iconResId = R.drawable.ic_account,
            title = "Cerrar Sesión",
            message = "¿Cerrar la sesión de ${active.displayName}?\n\n" +
                "El servidor permanecerá guardado y su contenido intacto. Podrás volver a entrar desde «Cambiar Cuenta».",
            confirmText = "Sí, cerrar",
            onConfirm = {
                XtreamManager.logoutActiveServer(this)
                loadProfileData()
                observeStats()
                toast("Sesión cerrada correctamente")
                finish()
            }
        )
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    /** Lista simple "dato : valor" para el detalle de la cuenta. */
    private class KeyValueAdapter(
        private val items: List<Pair<String, String>>
    ) : RecyclerView.Adapter<KeyValueAdapter.VH>() {

        class VH(val row: LinearLayout, val key: TextView, val value: TextView) : RecyclerView.ViewHolder(row)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val ctx = parent.context
            val density = ctx.resources.displayMetrics.density
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding((12 * density).toInt(), (6 * density).toInt(), (12 * density).toInt(), (6 * density).toInt())
                layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
            val key = TextView(ctx).apply {
                setTextColor(0x88FFFFFF.toInt())
                textSize = 13f
                layoutParams = LinearLayout.LayoutParams((180 * density).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
            }
            val value = TextView(ctx).apply {
                setTextColor(Color.WHITE)
                textSize = 13f
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            row.addView(key)
            row.addView(value)
            return VH(row, key, value)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            holder.key.text = items[position].first
            holder.value.text = items[position].second
        }

        override fun getItemCount() = items.size
    }

    companion object {
        private const val STATE_PANEL = "state_panel"

        /**
         * Show a PIN verification dialog. Calls [onSuccess] if the PIN is correct.
         */
        fun showPinVerify(
            context: Context,
            onSuccess: () -> Unit,
            onCancel: (() -> Unit)? = null
        ) {
            val dialog = Dialog(context)
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
            dialog.setContentView(R.layout.dialog_pin)
            dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            dialog.findViewById<TextView>(R.id.tv_pin_title)?.text = "PIN de Seguridad"
            dialog.findViewById<TextView>(R.id.tv_pin_subtitle)?.text =
                if (ParentalManager.hasCustomPin(context)) "Ingresa tu PIN de 4 dígitos"
                else "Ingresa el PIN (predeterminado: 1234)"
            setupPinDialog(dialog, context, isSetup = false) { pin ->
                if (ParentalManager.verifyPin(context, pin)) {
                    ParentalManager.sessionUnlocked = true
                    dialog.dismiss()
                    onSuccess()
                } else {
                    dialog.findViewById<TextView>(R.id.tv_pin_error)?.apply {
                        text = "PIN incorrecto"
                        visibility = View.VISIBLE
                    }
                }
            }
            dialog.findViewById<Button>(R.id.btn_pin_cancel)?.setOnClickListener {
                dialog.dismiss()
                onCancel?.invoke()
            }
            dialog.setOnCancelListener { onCancel?.invoke() }
            dialog.show()
            dialog.findViewById<Button>(R.id.pin_1)?.requestFocus()
        }

        private fun setupPinDialog(
            dialog: Dialog,
            context: Context,
            isSetup: Boolean,
            onComplete: (String) -> Unit
        ) {
            val dots = listOf(
                dialog.findViewById<View>(R.id.pin_dot_1),
                dialog.findViewById<View>(R.id.pin_dot_2),
                dialog.findViewById<View>(R.id.pin_dot_3),
                dialog.findViewById<View>(R.id.pin_dot_4)
            )
            val tvError = dialog.findViewById<TextView>(R.id.tv_pin_error)
            var pinInput = ""

            fun updateDots() {
                dots.forEachIndexed { i, dot ->
                    dot?.setBackgroundColor(if (i < pinInput.length) 0xFFFFB800.toInt() else 0x55FFFFFF)
                }
            }

            fun appendDigit(d: String) {
                if (pinInput.length < 4) {
                    pinInput += d
                    updateDots()
                    tvError?.visibility = View.GONE
                    if (pinInput.length == 4) {
                        val complete = pinInput
                        if (!isSetup) {
                            pinInput = ""
                            updateDots()
                        }
                        onComplete(complete)
                    }
                }
            }

            fun deleteDigit() {
                if (pinInput.isNotEmpty()) {
                    pinInput = pinInput.dropLast(1)
                    updateDots()
                }
            }

            val digitIds = intArrayOf(
                R.id.pin_0, R.id.pin_1, R.id.pin_2, R.id.pin_3, R.id.pin_4,
                R.id.pin_5, R.id.pin_6, R.id.pin_7, R.id.pin_8, R.id.pin_9
            )
            digitIds.forEachIndexed { digit, id ->
                dialog.findViewById<Button>(id)?.setOnClickListener { appendDigit(digit.toString()) }
            }
            dialog.findViewById<Button>(R.id.pin_clear)?.setOnClickListener { deleteDigit() }
            dialog.findViewById<Button>(R.id.pin_ok)?.setOnClickListener {
                if (pinInput.length == 4) {
                    onComplete(pinInput)
                } else {
                    tvError?.apply { text = "Ingresa 4 dígitos"; visibility = View.VISIBLE }
                }
            }
            // Los números del control remoto también escriben el PIN.
            dialog.setOnKeyListener { _, keyCode, event ->
                if (event.action == android.view.KeyEvent.ACTION_DOWN &&
                    keyCode >= android.view.KeyEvent.KEYCODE_0 && keyCode <= android.view.KeyEvent.KEYCODE_9
                ) {
                    appendDigit((keyCode - android.view.KeyEvent.KEYCODE_0).toString())
                    true
                } else if (event.action == android.view.KeyEvent.ACTION_DOWN &&
                    keyCode == android.view.KeyEvent.KEYCODE_DEL
                ) {
                    deleteDigit()
                    true
                } else {
                    false
                }
            }
            if (context is AppCompatActivity && context.isFinishing) dialog.dismiss()
        }
    }
}
