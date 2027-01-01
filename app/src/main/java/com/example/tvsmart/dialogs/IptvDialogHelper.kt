package com.example.tvsmart.dialogs

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import com.example.tvsmart.DetailsActivity
import com.example.tvsmart.PlaybackActivity
import com.example.tvsmart.R
import com.example.tvsmart.SettingsActivity
import com.example.tvsmart.adapter.ChannelAdapter
import com.example.tvsmart.adapter.ContinueWatchingAdapter
import com.example.tvsmart.adapter.FavoriteAdapter
import com.example.tvsmart.db.AppDatabase
import com.example.tvsmart.db.FavoriteEntity
import com.example.tvsmart.db.WatchHistoryEntity
import com.example.tvsmart.epg.EpgManager
import com.example.tvsmart.epg.adapter.EpgScheduleAdapter
import com.example.tvsmart.model.ChannelItem
import com.example.tvsmart.model.MediaItemModel
import com.example.tvsmart.parental.ParentalManager
import com.example.tvsmart.update.GitHubUpdateManager
import com.example.tvsmart.util.CategoryManager
import com.example.tvsmart.util.IptvChannelsProvider
import com.example.tvsmart.util.NetworkDiagnostics
import com.example.tvsmart.util.NotificationCenter
import com.example.tvsmart.util.ThemeManager
import com.example.tvsmart.util.UserAgentManager
import com.example.tvsmart.xtream.XtreamManager
import com.example.tvsmart.xtream.model.XtreamCategory
import com.example.tvsmart.xtream.model.XtreamCredentials
import com.example.tvsmart.xtream.model.XtreamServerProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Opción genérica de los diálogos de selección. */
data class DialogOption(
    val label: String,
    val selected: Boolean = false,
    val action: () -> Unit
)

object IptvDialogHelper {

    // ---------------------------------------------------------------------------------------
    // Piezas comunes (mismo diseño dialog_iptv_base en toda la app)
    // ---------------------------------------------------------------------------------------

    private class BaseDialog(
        val dialog: Dialog,
        val view: View,
        val icon: ImageView,
        val title: TextView,
        val message: TextView,
        val container: ViewGroup,
        val btnPositive: Button,
        val btnClose: Button
    )

    private fun createBaseDialog(context: Context, large: Boolean = false): BaseDialog {
        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_iptv_base, null)
        dialog.setContentView(view)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        if (large) {
            dialog.window?.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        val base = BaseDialog(
            dialog = dialog,
            view = view,
            icon = view.findViewById(R.id.dialog_icon),
            title = view.findViewById(R.id.dialog_title),
            message = view.findViewById(R.id.dialog_message),
            container = view.findViewById(R.id.dialog_custom_container),
            btnPositive = view.findViewById(R.id.dialog_btn_positive),
            btnClose = view.findViewById(R.id.dialog_btn_close)
        )
        base.btnPositive.visibility = View.GONE
        base.btnClose.setOnClickListener { dialog.dismiss() }
        return base
    }

    private fun optionButton(
        context: Context,
        text: String,
        heightDp: Int = 42,
        textColorRes: Int = R.color.white,
        onClick: () -> Unit
    ): Button = Button(context).apply {
        this.text = text
        setTextColor(ContextCompat.getColor(context, textColorRes))
        setBackgroundResource(R.drawable.bg_channel_item_selector)
        textSize = 12.5f
        isFocusable = true
        isClickable = true
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dpToPx(context, heightDp)
        ).apply { setMargins(0, dpToPx(context, 3), 0, dpToPx(context, 3)) }
        setOnClickListener { onClick() }
    }

    private fun scrollList(context: Context, maxHeightDp: Int): Pair<ScrollView, LinearLayout> {
        val scrollView = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            isFillViewport = true
        }
        val list = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        scrollView.addView(list)
        // Limita la altura para que el botón "Cerrar" siempre sea visible.
        scrollView.post {
            val max = dpToPx(context, maxHeightDp)
            if (scrollView.height > max) {
                scrollView.layoutParams = scrollView.layoutParams.apply { height = max }
            }
        }
        return scrollView to list
    }

    fun showDialog(
        context: Context,
        iconResId: Int,
        title: String,
        message: String,
        positiveButtonText: String? = null,
        onPositiveClick: (() -> Unit)? = null
    ) {
        val base = createBaseDialog(context)
        base.icon.setImageResource(iconResId)
        base.title.text = title
        base.message.text = message

        if (positiveButtonText != null && onPositiveClick != null) {
            base.btnPositive.visibility = View.VISIBLE
            base.btnPositive.text = positiveButtonText
            base.btnPositive.setOnClickListener {
                base.dialog.dismiss()
                onPositiveClick()
            }
        }

        base.dialog.show()
        (if (base.btnPositive.visibility == View.VISIBLE) base.btnPositive else base.btnClose).requestFocus()
    }

    /**
     * Confirmation dialog with an explicit confirm/cancel action. Used for closing the app and
     * logging out of a server (both destructive actions need confirmation on TV remotes).
     */
    fun showConfirmDialog(
        context: Context,
        iconResId: Int,
        title: String,
        message: String,
        confirmText: String,
        cancelText: String = "Cancelar",
        onConfirm: () -> Unit,
        onCancel: (() -> Unit)? = null
    ) {
        val base = createBaseDialog(context)
        base.icon.setImageResource(iconResId)
        base.title.text = title
        base.message.text = message
        base.btnPositive.visibility = View.VISIBLE
        base.btnPositive.text = confirmText
        base.btnClose.text = cancelText

        base.btnPositive.setOnClickListener {
            base.dialog.dismiss()
            onConfirm()
        }
        base.btnClose.setOnClickListener {
            base.dialog.dismiss()
            onCancel?.invoke()
        }
        base.dialog.setOnCancelListener { onCancel?.invoke() }

        base.dialog.show()
        base.btnPositive.requestFocus()
    }

    /** Lista de opciones con la actual marcada (reemplaza los AlertDialog del sistema). */
    fun showOptionsDialog(
        context: Context,
        iconResId: Int,
        title: String,
        message: String,
        options: Array<String>,
        selectedIndex: Int,
        onSelected: (Int) -> Unit
    ) {
        showSectionedOptions(
            context, iconResId, title, message,
            listOf("" to options.mapIndexed { i, label ->
                DialogOption(label, i == selectedIndex) { onSelected(i) }
            })
        )
    }

    /** Opciones agrupadas por secciones (p. ej. Audio / Subtítulos / Calidad). */
    fun showSectionedOptions(
        context: Context,
        iconResId: Int,
        title: String,
        message: String,
        sections: List<Pair<String, List<DialogOption>>>,
        dismissOnSelect: Boolean = true
    ) {
        val base = createBaseDialog(context)
        base.icon.setImageResource(iconResId)
        base.title.text = title
        base.message.text = message
        base.message.visibility = if (message.isBlank()) View.GONE else View.VISIBLE

        base.container.removeAllViews()
        val (scroll, list) = scrollList(context, 340)
        var focusTarget: View? = null
        sections.forEach { (header, options) ->
            if (header.isNotBlank()) {
                list.addView(TextView(context).apply {
                    text = header
                    setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
                    textSize = 12f
                    setPadding(dpToPx(context, 4), dpToPx(context, 10), 0, dpToPx(context, 2))
                })
            }
            if (options.isEmpty()) {
                list.addView(TextView(context).apply {
                    text = "No disponible en este contenido"
                    setTextColor(ContextCompat.getColor(context, R.color.text_dim))
                    textSize = 12f
                    setPadding(dpToPx(context, 4), dpToPx(context, 4), 0, dpToPx(context, 4))
                })
            }
            options.forEach { option ->
                val btn = optionButton(
                    context,
                    (if (option.selected) "●  " else "○  ") + option.label,
                    textColorRes = if (option.selected) R.color.gold_rating else R.color.white
                ) {
                    if (dismissOnSelect) base.dialog.dismiss()
                    option.action()
                }
                list.addView(btn)
                if (option.selected && focusTarget == null) focusTarget = btn
            }
        }
        base.container.addView(scroll)
        base.dialog.show()
        val target = focusTarget ?: (0 until list.childCount).map { list.getChildAt(it) }.firstOrNull { it is Button }
        base.view.post { (target ?: base.btnClose).requestFocus() }
    }

    /** Diálogo para escribir un texto (User-Agent personalizado, etc.). */
    fun showTextInput(
        context: Context,
        iconResId: Int,
        title: String,
        message: String,
        initial: String,
        hint: String,
        onSave: (String) -> Unit
    ) {
        val base = createBaseDialog(context)
        base.icon.setImageResource(iconResId)
        base.title.text = title
        base.message.text = message
        base.container.removeAllViews()
        val input = EditText(context).apply {
            setText(initial)
            this.hint = hint
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(ContextCompat.getColor(context, R.color.text_dim))
            setBackgroundResource(R.drawable.bg_input_field)
            setPadding(dpToPx(context, 12), 0, dpToPx(context, 12), 0)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dpToPx(context, 42)
            )
        }
        base.container.addView(input)
        base.btnPositive.visibility = View.VISIBLE
        base.btnPositive.text = "Guardar"
        base.btnPositive.setOnClickListener {
            val value = input.text.toString().trim()
            if (value.isNotEmpty()) {
                base.dialog.dismiss()
                onSave(value)
            }
        }
        base.dialog.show()
        input.requestFocus()
    }

    // ---------------------------------------------------------------------------------------
    // Búsqueda en tiempo real (canales + películas + series del servidor)
    // ---------------------------------------------------------------------------------------

    fun showRealtimeSearch(
        context: Context,
        channels: List<ChannelItem>,
        onDismiss: (() -> Unit)? = null,
        onChannelSelected: (ChannelItem) -> Unit
    ) {
        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_search_realtime, null)
        dialog.setContentView(view)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val etQuery: EditText = view.findViewById(R.id.et_search_query)
        val btnClear: ImageButton = view.findViewById(R.id.btn_clear_search)
        val rvResults: RecyclerView = view.findViewById(R.id.rv_search_results)
        val tvEmpty: TextView = view.findViewById(R.id.tv_empty_search)
        val searchRoot: View = view.findViewById(R.id.search_dialog_root)
        val ivSearchBackdrop: ImageView = view.findViewById(R.id.iv_search_backdrop)
        val searchScrim: View = view.findViewById(R.id.search_backdrop_scrim)
        searchRoot.clipToOutline = true

        val chipAll: TextView = view.findViewById(R.id.chip_filter_all)
        val chipTv: TextView = view.findViewById(R.id.chip_filter_tv)
        val chipMovies: TextView = view.findViewById(R.id.chip_filter_movies)
        val chipSeries: TextView = view.findViewById(R.id.chip_filter_series)
        btnClear.setBackgroundResource(R.drawable.bg_top_icon_selector)
        btnClear.isFocusable = true

        val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
        var dismissed = false
        var currentSearchBackdrop: String? = null
        var backdropJob: Job? = null
        dialog.setOnDismissListener {
            dismissed = true
            backdropJob?.cancel()
            scope.cancel()
            onDismiss?.invoke()
        }

        val liveItems = channels.filter { it.isLive }
        var movieItems: List<ChannelItem> = emptyList()
        var seriesItems: List<ChannelItem> = emptyList()
        var selectedFilter = "all"
        var searchJob: Job? = null

        fun updateSearchBackdrop(url: String?) {
            backdropJob?.cancel()
            val normalized = url?.takeIf { it.isNotBlank() }
            if (normalized == currentSearchBackdrop) return
            backdropJob = scope.launch {
                delay(110L)
                if (dismissed || normalized == currentSearchBackdrop) return@launch
                val activity = context as? Activity
                if (activity != null && (activity.isFinishing || activity.isDestroyed)) return@launch
                currentSearchBackdrop = normalized
                if (normalized != null) {
                    ivSearchBackdrop.visibility = View.VISIBLE
                    searchScrim.visibility = View.VISIBLE
                    Glide.with(context)
                        .load(normalized)
                        .centerCrop()
                        .transition(DrawableTransitionOptions.withCrossFade(220))
                        .into(ivSearchBackdrop)
                } else {
                    Glide.with(context).clear(ivSearchBackdrop)
                    ivSearchBackdrop.setImageDrawable(null)
                    ivSearchBackdrop.visibility = View.GONE
                    searchScrim.visibility = View.GONE
                }
            }
        }

        val searchAdapter = ChannelAdapter(
            emptyList(),
            onChannelSelected = { item ->
                dialog.dismiss()
                val media = item.media
                if (!item.isLive && media != null) {
                    context.startActivity(DetailsActivity.createIntent(context, media))
                } else {
                    onChannelSelected(item)
                }
            },
            onChannelFocused = { item ->
                updateSearchBackdrop(item.media?.backdropUrl ?: item.media?.posterUrl ?: item.logoUrl)
            }
        )
        rvResults.layoutManager = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)
        rvResults.adapter = searchAdapter

        fun masterList(): List<ChannelItem> = when (selectedFilter) {
            "tv" -> liveItems
            "movies" -> movieItems
            "series" -> seriesItems
            else -> liveItems + movieItems + seriesItems
        }

        fun performFilter(query: String) {
            searchJob?.cancel()
            searchJob = scope.launch {
                delay(250)
                val q = query.trim()
                val source = masterList()
                val filtered = withContext(Dispatchers.Default) {
                    if (q.isBlank()) source.take(200)
                    else source.asSequence().filter { it.name.contains(q, ignoreCase = true) }.take(300).toList()
                }
                searchAdapter.setChannels(filtered)
                val empty = filtered.isEmpty()
                tvEmpty.visibility = if (empty) View.VISIBLE else View.GONE
                rvResults.visibility = if (empty) View.GONE else View.VISIBLE
            }
        }

        fun updateChips(activeChip: TextView, filterKey: String) {
            listOf(chipAll, chipTv, chipMovies, chipSeries).forEach {
                it.isSelected = false
                it.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
            }
            activeChip.isSelected = true
            activeChip.setTextColor(ContextCompat.getColor(context, R.color.white))
            selectedFilter = filterKey
            performFilter(etQuery.text.toString())
        }

        chipAll.setOnClickListener { updateChips(chipAll, "all") }
        chipTv.setOnClickListener { updateChips(chipTv, "tv") }
        chipMovies.setOnClickListener { updateChips(chipMovies, "movies") }
        chipSeries.setOnClickListener { updateChips(chipSeries, "series") }

        etQuery.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString() ?: ""
                btnClear.visibility = if (q.isNotEmpty()) View.VISIBLE else View.GONE
                performFilter(q)
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        btnClear.setOnClickListener { etQuery.text.clear() }

        dialog.show()
        chipAll.isSelected = true
        performFilter("")
        etQuery.requestFocus()

        // Películas y series reales del servidor activo (se cargan una vez y quedan en caché).
        val creds = XtreamManager.getSavedCredentials(context) ?: return
        scope.launch {
            val blocked = blockedCategoryIds(context)
            val vods = withContext(Dispatchers.IO) { XtreamManager.getVodStreams().getOrNull().orEmpty() }
            val series = withContext(Dispatchers.IO) { XtreamManager.getSeriesStreams().getOrNull().orEmpty() }
            movieItems = withContext(Dispatchers.Default) {
                XtreamManager.mapVodToMediaItems(vods, creds)
                    .filter { it.categoryId == null || "vod:${it.categoryId}" !in blocked }
                    .map { mediaToChannelItem(it) }
            }
            seriesItems = withContext(Dispatchers.Default) {
                XtreamManager.mapSeriesToMediaItems(series, creds)
                    .filter { it.categoryId == null || "series:${it.categoryId}" !in blocked }
                    .map { mediaToChannelItem(it) }
            }
            performFilter(etQuery.text.toString())
        }
    }

    /** Categorías que no deben aparecer (ocultas por el usuario o bloqueadas por control parental). */
    suspend fun blockedCategoryIds(context: Context): Set<String> {
        val adultBlocked = ParentalManager.isAdultBlocked(context) && !ParentalManager.sessionUnlocked
        val result = mutableSetOf<String>()
        val live = withContext(Dispatchers.IO) { XtreamManager.getLiveCategories().getOrNull().orEmpty() }
        val vod = withContext(Dispatchers.IO) { XtreamManager.getVodCategories().getOrNull().orEmpty() }
        val series = withContext(Dispatchers.IO) { XtreamManager.getSeriesCategories().getOrNull().orEmpty() }
        live.forEach {
            if (CategoryManager.isHidden(context, CategoryManager.TYPE_LIVE, it.id) ||
                (adultBlocked && ParentalManager.isAdultName(it.name))
            ) result += "live:${it.id}"
        }
        vod.forEach {
            if (CategoryManager.isHidden(context, CategoryManager.TYPE_VOD, it.id) ||
                (adultBlocked && ParentalManager.isAdultName(it.name))
            ) result += "vod:${it.id}"
        }
        series.forEach {
            if (CategoryManager.isHidden(context, CategoryManager.TYPE_SERIES, it.id) ||
                (adultBlocked && ParentalManager.isAdultName(it.name))
            ) result += "series:${it.id}"
        }
        return result
    }

    fun mediaToChannelItem(item: MediaItemModel): ChannelItem = ChannelItem(
        id = item.id,
        name = item.title,
        badgeText = if (item.isSeries) "SERIE" else "PELI",
        badgeColorHex = if (item.isSeries) "#8E24AA" else "#E53935",
        streamUrl = item.streamUrl,
        logoUrl = item.posterUrl,
        categoryId = if (item.isSeries) ChannelItem.TYPE_SERIES else ChannelItem.TYPE_MOVIE,
        rating = item.rating.ifBlank { null },
        media = item
    )

    fun showFilterDialog(
        context: Context,
        onFilterSelected: (String) -> Unit
    ) {
        val options = arrayOf(
            "Todos los Canales",
            "Canales Deportivos",
            "Noticias y Actualidad",
            "Películas y Series",
            "Favoritos",
            "Solo Calidad Full HD / 4K"
        )
        val keys = arrayOf("all", "sports", "news", "vod", "fav", "hd")
        showSectionedOptions(
            context, R.drawable.ic_filter, "Filtro Rápido",
            "Selecciona una categoría de filtro para la lista de reproducción:",
            listOf("" to options.mapIndexed { i, label -> DialogOption(label) { onFilterSelected(keys[i]) } })
        )
    }

    // ---------------------------------------------------------------------------------------
    // Cuentas y servidores
    // ---------------------------------------------------------------------------------------

    fun showXtreamLogin(
        context: Context,
        onConnected: (XtreamCredentials) -> Unit,
        onDemo: () -> Unit = {},
        prefillExisting: Boolean = true,
        editServer: XtreamServerProfile? = null
    ) {
        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_xtream_login, null)
        dialog.setContentView(view)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val etServerUrl: EditText = view.findViewById(R.id.et_server_url)
        val etUsername: EditText = view.findViewById(R.id.et_username)
        val etPassword: EditText = view.findViewById(R.id.et_password)
        val btnTogglePassword: Button = view.findViewById(R.id.btn_toggle_password)
        val tvStatus: TextView = view.findViewById(R.id.tv_login_status)
        val pbLogin: ProgressBar = view.findViewById(R.id.pb_login)
        val btnConnect: Button = view.findViewById(R.id.btn_login_connect)
        val btnCancel: Button = view.findViewById(R.id.btn_login_cancel)
        val btnDemo: Button = view.findViewById(R.id.btn_login_demo)
        // El modo demo fue retirado: la app solo muestra el contenido del servidor.
        btnDemo.visibility = View.GONE

        val prefill = when {
            editServer != null -> XtreamCredentials(editServer.serverUrl, editServer.username, editServer.password)
            prefillExisting -> XtreamManager.getSavedCredentials(context)
            else -> null
        }
        if (prefill != null) {
            etServerUrl.setText(prefill.serverUrl)
            etUsername.setText(prefill.username)
            etPassword.setText(prefill.password)
        }
        if (editServer != null) {
            btnConnect.text = "Guardar cambios"
        }

        var passwordVisible = false
        btnTogglePassword.setOnClickListener {
            passwordVisible = !passwordVisible
            val selection = etPassword.selectionEnd
            etPassword.inputType = if (passwordVisible) {
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            } else {
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            }
            etPassword.setTypeface(Typeface.DEFAULT)
            val cursor = selection.coerceIn(0, etPassword.text.length)
            etPassword.setSelection(cursor)
            btnTogglePassword.text = context.getString(
                if (passwordVisible) R.string.xtream_btn_hide_password
                else R.string.xtream_btn_show_password
            )
        }

        val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
        dialog.setOnDismissListener { scope.cancel() }

        btnConnect.setOnClickListener {
            val server = etServerUrl.text.toString().trim()
            val user = etUsername.text.toString().trim()
            val pass = etPassword.text.toString().trim()

            if (server.isBlank() || user.isBlank() || pass.isBlank()) {
                tvStatus.visibility = View.VISIBLE
                tvStatus.text = "Por favor completa todos los campos (Servidor, Usuario y Contraseña)."
                return@setOnClickListener
            }

            pbLogin.visibility = View.VISIBLE
            tvStatus.visibility = View.GONE
            btnConnect.isEnabled = false

            scope.launch {
                val cleanServer = XtreamManager.normalizeServerUrl(server)
                val result = withContext(Dispatchers.IO) {
                    XtreamManager.authenticate(cleanServer, user, pass)
                }
                pbLogin.visibility = View.GONE
                btnConnect.isEnabled = true

                result.onSuccess { auth ->
                    val creds = XtreamCredentials(cleanServer, user, pass)
                    if (editServer != null) {
                        XtreamManager.updateServer(context, editServer.id, creds, auth)
                    } else {
                        XtreamManager.saveCredentials(context, creds, auth)
                    }
                    dialog.dismiss()
                    onConnected(creds)
                }.onFailure { error ->
                    tvStatus.visibility = View.VISIBLE
                    tvStatus.text = "Error al conectar: ${error.message ?: "Verifica la URL y tus credenciales"}"
                    btnConnect.requestFocus()
                }
            }
        }

        btnDemo.setOnClickListener {
            dialog.dismiss()
            onDemo()
        }
        btnCancel.setOnClickListener { dialog.dismiss() }

        dialog.show()
        etServerUrl.requestFocus()
    }

    /**
     * Lists every saved server. From here the user can add servers, switch the active one and
     * log out of one (which also deletes that server's favorites/history).
     */
    fun showServerManager(
        context: Context,
        onChanged: () -> Unit = {}
    ) {
        val base = createBaseDialog(context, large = true)
        base.icon.setImageResource(R.drawable.ic_account)
        base.title.text = "Servidores IPTV"

        val servers = XtreamManager.getServers(context)
        val activeId = XtreamManager.getActiveServerId(context)
        base.message.text = when {
            servers.isEmpty() -> "No hay servidores guardados. Agrega tu primera cuenta Xtream Codes."
            activeId == null -> "Sesión cerrada. Selecciona un servidor para volver a conectarte."
            else -> "Servidores guardados: ${servers.size}. Selecciona uno para usarlo. " +
                "«Editar» modifica sus datos sin borrar la cuenta. " +
                "El botón «Salir» elimina la sesión y su contenido (favoritos e historial)."
        }

        base.container.removeAllViews()
        val (scrollView, listLayout) = scrollList(context, 300)
        base.container.addView(scrollView)

        val buttonHeight = dpToPx(context, 44)
        var firstSelectButton: Button? = null

        servers.forEach { profile ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    buttonHeight
                ).apply { setMargins(0, dpToPx(context, 3), 0, dpToPx(context, 3)) }
            }

            val isActive = profile.id == activeId
            val selectBtn = Button(context).apply {
                text = if (isActive) "✅ ${profile.displayName}" else "○ ${profile.displayName}"
                setTextColor(ContextCompat.getColor(context, if (isActive) R.color.gold_rating else R.color.white))
                setBackgroundResource(R.drawable.bg_channel_item_selector)
                textSize = 12.5f
                isFocusable = true
                isClickable = true
                layoutParams = LinearLayout.LayoutParams(0, buttonHeight, 1f)
                setOnClickListener {
                    base.dialog.dismiss()
                    if (!isActive) {
                        if (XtreamManager.setActiveServer(context, profile.id)) {
                            Toast.makeText(context, "Servidor activo: ${profile.displayName}", Toast.LENGTH_SHORT).show()
                            onChanged()
                        }
                    }
                }
            }
            row.addView(selectBtn)
            if (isActive || firstSelectButton == null) firstSelectButton = selectBtn

            val editBtn = Button(context).apply {
                text = "Editar"
                setTextColor(ContextCompat.getColor(context, R.color.white))
                setBackgroundResource(R.drawable.bg_channel_item_selector)
                textSize = 12f
                isFocusable = true
                isClickable = true
                layoutParams = LinearLayout.LayoutParams(dpToPx(context, 78), buttonHeight)
                    .apply { marginStart = dpToPx(context, 6) }
                setOnClickListener {
                    base.dialog.dismiss()
                    showXtreamLogin(
                        context = context,
                        prefillExisting = false,
                        editServer = profile,
                        onConnected = {
                            Toast.makeText(context, "Servidor actualizado", Toast.LENGTH_SHORT).show()
                            onChanged()
                            showServerManager(context, onChanged)
                        }
                    )
                }
            }
            row.addView(editBtn)

            val logoutBtn = Button(context).apply {
                text = "Salir"
                setTextColor(0xFFFF5252.toInt())
                setBackgroundResource(R.drawable.bg_channel_item_selector)
                textSize = 12f
                isFocusable = true
                isClickable = true
                layoutParams = LinearLayout.LayoutParams(dpToPx(context, 88), buttonHeight)
                    .apply { marginStart = dpToPx(context, 6) }
                setOnClickListener {
                    showConfirmDialog(
                        context = context,
                        iconResId = R.drawable.ic_account,
                        title = "Cerrar Sesión",
                        message = "¿Cerrar la sesión de ${profile.displayName}?\n\n" +
                            "Se eliminarán sus favoritos e historial guardados.",
                        confirmText = "Cerrar sesión",
                        onConfirm = {
                            base.dialog.dismiss()
                            val removedId = profile.id
                            XtreamManager.removeServer(context, removedId)
                            CoroutineScope(Dispatchers.Main).launch {
                                withContext(Dispatchers.IO) {
                                    XtreamManager.purgeServerContent(context, removedId)
                                }
                                Toast.makeText(context, "Sesión cerrada y contenido eliminado", Toast.LENGTH_SHORT).show()
                                onChanged()
                                showServerManager(context, onChanged)
                            }
                        }
                    )
                }
            }
            row.addView(logoutBtn)
            listLayout.addView(row)
        }

        val addBtn = optionButton(context, "➕ Agregar Servidor", heightDp = 44) {
            base.dialog.dismiss()
            showXtreamLogin(
                context = context,
                prefillExisting = false,
                onConnected = {
                    Toast.makeText(context, "Servidor agregado", Toast.LENGTH_SHORT).show()
                    onChanged()
                }
            )
        }
        base.container.addView(addBtn)
        if (firstSelectButton == null) firstSelectButton = addBtn

        base.dialog.show()
        base.view.post { (firstSelectButton ?: base.btnClose).requestFocus() }
    }

    fun showAccount(
        context: Context,
        onSwitchAccount: () -> Unit
    ) {
        val account = XtreamManager.getAccountInfo(context)
        val server = account["server"]
        val username = account["username"]

        if (!server.isNullOrBlank() && !username.isNullOrBlank()) {
            val message = "Usuario: $username\n" +
                "Servidor: $server\n" +
                "Servidores guardados: ${account["servers_count"] ?: "1"}\n" +
                "Estado: ${(account["status"] ?: "Activo").uppercase()}\n" +
                "Conexiones activas: ${account["active_connections"] ?: "—"}\n" +
                "Conexiones Máximas: ${account["max_connections"] ?: "1"}\n" +
                "Vencimiento: ${account["exp_date"] ?: "Ilimitada"}"
            showDialog(
                context, R.drawable.ic_account, context.getString(R.string.dialog_account_title), message,
                "Gestionar Servidores"
            ) { onSwitchAccount() }
        } else {
            showDialog(
                context, R.drawable.ic_account, context.getString(R.string.dialog_account_title),
                "No hay una sesión activa.\n\nConecta o selecciona tu servidor IPTV para ver tus canales.",
                "Gestionar Servidores"
            ) { onSwitchAccount() }
        }
    }

    // ---------------------------------------------------------------------------------------
    // Avisos, red y pantalla
    // ---------------------------------------------------------------------------------------

    /**
     * Centro de avisos real: actualización disponible, vencimiento, episodios nuevos de series
     * seguidas y estado de red.
     */
    fun showNotifications(
        context: Context,
        onDismiss: (() -> Unit)? = null,
        onOpenSeries: (MediaItemModel) -> Unit
    ) {
        val storedAlerts = NotificationCenter.getEpisodeAlerts(context)
        NotificationCenter.clearEpisodeAlerts(context)
        val base = createBaseDialog(context, large = true)
        base.icon.setImageResource(R.drawable.ic_notifications)
        base.title.text = context.getString(R.string.dialog_notifications_title)
        base.container.removeAllViews()
        val (scroll, list) = scrollList(context, 300)
        base.container.addView(scroll)

        val updateRelease = if (NotificationCenter.isUpdateAvailable(context)) {
            NotificationCenter.getUpdateRelease(context)
        } else null
        if (updateRelease != null) {
            list.addView(optionButton(context, "⬆️ Actualización disponible: v${updateRelease.versionName} · Actualizar") {
                base.dialog.dismiss()
                showAppUpdateDialog(
                    context,
                    updateRelease,
                    allowSkip = true
                )
            })
        }

        val serverLines = mutableListOf<String>()
        NotificationCenter.expiryWarning(context)?.let { serverLines += "⏳ $it" }
        base.message.text = serverLines.joinToString("\n").ifBlank { "Buscando novedades…" }
        base.message.visibility = View.VISIBLE

        base.dialog.show()
        if (list.childCount > 0) list.getChildAt(0).requestFocus() else base.btnClose.requestFocus()

        val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
        base.dialog.setOnDismissListener {
            scope.cancel()
            onDismiss?.invoke()
        }
        scope.launch {
            val lines = serverLines.toMutableList()
            val online = isNetworkAvailable(context)
            if (!online) lines += "📶 Sin conexión a Internet."

            val liveAlerts = if (online) NotificationCenter.checkNewEpisodes(context) else emptyList()
            val alerts = if (liveAlerts.isEmpty() && storedAlerts.isNotEmpty()) storedAlerts else liveAlerts
            alerts.forEach { alert ->
                val label = "🆕 ${alert.series.title}: ${alert.newCount} episodio(s) nuevo(s)"
                list.addView(optionButton(context, label) {
                    base.dialog.dismiss()
                    onOpenSeries(
                        MediaItemModel(
                            id = alert.series.seriesId,
                            title = alert.series.title,
                            posterUrl = alert.series.posterUrl,
                            isSeries = true
                        )
                    )
                })
            }
            val followed = NotificationCenter.getFollowed(context).size
            if (alerts.isEmpty()) {
                lines += if (followed > 0) "✔ Sin episodios nuevos en tus $followed serie(s) seguidas."
                else "Sigue una serie con el botón «Notificaciones» de su ficha para recibir avisos de episodios nuevos."
            }
            if (!NotificationCenter.newEpisodesEnabled(context)) {
                lines += "Los avisos de episodios están desactivados en Ajustes > Notificaciones."
            }
            base.message.text = lines.joinToString("\n")
            base.message.visibility = if (lines.isEmpty()) View.GONE else View.VISIBLE
            val focused = base.dialog.currentFocus
            if (list.childCount > 0 && (focused == null || focused === base.btnClose)) {
                list.getChildAt(0).requestFocus()
            }
        }
    }

    fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /** Información real de red + prueba de latencia contra el servidor IPTV. */
    fun showNetwork(context: Context) {
        val base = createBaseDialog(context)
        base.icon.setImageResource(R.drawable.ic_wifi)
        base.title.text = context.getString(R.string.dialog_network_title)
        base.message.text = NetworkDiagnostics.describe(context) + "\n\nMidiendo respuesta del servidor…"
        base.btnPositive.visibility = View.VISIBLE
        base.btnPositive.text = "Probar de nuevo"

        val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
        base.dialog.setOnDismissListener { scope.cancel() }
        fun runTest() {
            base.message.text = NetworkDiagnostics.describe(context) + "\n\nMidiendo respuesta del servidor…"
            scope.launch {
                val result = NetworkDiagnostics.measureServer(context)
                base.message.text = NetworkDiagnostics.describe(context) + "\n\n" + result
            }
        }
        base.btnPositive.setOnClickListener { runTest() }
        base.dialog.show()
        base.btnClose.requestFocus()
        runTest()
    }

    /** Ventana de diagnóstico abierta; [refresh] repite las pruebas al instante. */
    class DiagnosticsHandle(val dialog: Dialog, val refresh: () -> Unit) {
        val isShowing: Boolean get() = dialog.isShowing
        fun dismiss() {
            try {
                if (dialog.isShowing) dialog.dismiss()
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Ventana flotante de diagnóstico cuando se pierde la red o el servidor.
     * Muestra el estado de Equipo, Módem/Router, Internet y Servidor con iconos
     * que cambian de color, reintenta automáticamente y se cierra sola al restablecerse.
     */
    fun showConnectionDiagnostics(
        context: Context,
        reason: String,
        appStatus: () -> String,
        onRestored: () -> Unit,
        onDismissed: () -> Unit = {}
    ): DiagnosticsHandle {
        val base = createBaseDialog(context)
        base.icon.setImageResource(R.drawable.ic_wifi)
        base.title.text = "Diagnóstico de Conexión"
        base.message.text = reason
        base.container.removeAllViews()

        // Sin botones manuales: la ventana se cierra sola al restablecerse la conexión.
        base.btnPositive.visibility = View.GONE
        base.btnClose.visibility = View.GONE

        val chainView = LayoutInflater.from(context).inflate(R.layout.view_connection_chain, base.container, false)
        base.container.addView(chainView)

        val footer = TextView(context).apply {
            textSize = 11.5f
            setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
            setPadding(dpToPx(context, 4), dpToPx(context, 6), 0, 0)
            gravity = android.view.Gravity.CENTER_HORIZONTAL
        }
        base.container.addView(footer)

        fun colorFor(level: NetworkDiagnostics.Level): Int = when (level) {
            NetworkDiagnostics.Level.OK -> 0xFF4CAF50.toInt()
            NetworkDiagnostics.Level.WARN -> ContextCompat.getColor(context, R.color.gold_rating)
            NetworkDiagnostics.Level.FAIL -> 0xFFFF5252.toInt()
        }

        fun styleNode(
            circleId: Int,
            iconId: Int,
            statusId: Int,
            level: NetworkDiagnostics.Level
        ) {
            try {
                val color = colorFor(level)
                val circle = chainView.findViewById<android.widget.FrameLayout>(circleId)
                val drawable = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.OVAL
                    setStroke(dpToPx(context, 2), color)
                    setColor(Color.argb(38, Color.red(color), Color.green(color), Color.blue(color)))
                }
                circle?.background = drawable
                chainView.findViewById<ImageView>(iconId)?.imageTintList = ColorStateList.valueOf(color)
                val dot = chainView.findViewById<TextView>(statusId)
                dot?.setTextColor(color)
                dot?.text = when (level) {
                    NetworkDiagnostics.Level.OK -> "✓"
                    NetworkDiagnostics.Level.WARN -> "!"
                    NetworkDiagnostics.Level.FAIL -> "✕"
                }
            } catch (_: Throwable) {}
        }

        fun styleLink(lineId: Int, crossId: Int, level: NetworkDiagnostics.Level) {
            try {
                val color = colorFor(level)
                chainView.findViewById<View>(lineId)?.setBackgroundColor(color)
                val cross = chainView.findViewById<TextView>(crossId)
                when (level) {
                    NetworkDiagnostics.Level.FAIL -> {
                        cross?.visibility = View.VISIBLE
                        cross?.text = "✕"
                        cross?.setTextColor(0xFFFF5252.toInt())
                    }
                    NetworkDiagnostics.Level.WARN -> {
                        cross?.visibility = View.VISIBLE
                        cross?.text = "!"
                        cross?.setTextColor(ContextCompat.getColor(context, R.color.gold_rating))
                    }
                    else -> cross?.visibility = View.GONE
                }
            } catch (_: Throwable) {}
        }

        fun appStatusText(): String = try {
            appStatus().trim().ifEmpty { "Equipo operativo" }
        } catch (_: Throwable) {
            "Equipo operativo"
        }

        fun updateFooter(retrying: Boolean) {
            val status = appStatusText()
            footer.text = if (retrying) {
                "$status\nReintentando conexión automáticamente cada 5 segundos…"
            } else {
                "$status\nComprobando equipo, módem, Internet y servidor…"
            }
        }

        fun paintChain(report: NetworkDiagnostics.Report?) {
            try {
                val verdict = chainView.findViewById<TextView>(R.id.tv_chain_verdict)
                val detail = chainView.findViewById<TextView>(R.id.tv_chain_detail)
                if (report == null) {
                    styleNode(
                        R.id.node_app_circle, R.id.iv_node_app_icon, R.id.node_app_status,
                        NetworkDiagnostics.Level.WARN
                    )
                    styleNode(
                        R.id.node_router_circle, R.id.iv_node_router_icon, R.id.node_router_status,
                        NetworkDiagnostics.Level.WARN
                    )
                    styleNode(
                        R.id.node_internet_circle, R.id.iv_node_internet_icon, R.id.node_internet_status,
                        NetworkDiagnostics.Level.WARN
                    )
                    styleNode(
                        R.id.node_server_circle, R.id.iv_node_server_icon, R.id.node_server_status,
                        NetworkDiagnostics.Level.WARN
                    )
                    base.icon.imageTintList = ColorStateList.valueOf(
                        ContextCompat.getColor(context, R.color.text_secondary)
                    )
                    verdict?.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
                    verdict?.text = "Comprobando enlace…"
                    detail?.text = "Verificando equipo, módem, Internet y servidor…"
                    detail?.visibility = View.VISIBLE
                    return
                }
                styleNode(
                    R.id.node_app_circle, R.id.iv_node_app_icon, R.id.node_app_status,
                    report.equipment.level
                )
                styleNode(
                    R.id.node_router_circle, R.id.iv_node_router_icon, R.id.node_router_status,
                    report.modem.level
                )
                styleNode(
                    R.id.node_internet_circle, R.id.iv_node_internet_icon, R.id.node_internet_status,
                    report.internet.level
                )
                styleNode(
                    R.id.node_server_circle, R.id.iv_node_server_icon, R.id.node_server_status,
                    report.server.level
                )
                styleLink(R.id.link_app_router, R.id.link_app_router_cross, report.modem.level)
                styleLink(R.id.link_router_internet, R.id.link_router_internet_cross, report.internet.level)
                styleLink(R.id.link_internet_server, R.id.link_internet_server_cross, report.server.level)

                val results = listOf(report.equipment, report.modem, report.internet, report.server)
                val failure = results.firstOrNull { it.level == NetworkDiagnostics.Level.FAIL }
                val warning = results.firstOrNull { it.level == NetworkDiagnostics.Level.WARN }
                if (!report.hasFailure) {
                    val stateColor = colorFor(
                        if (report.allVerified) NetworkDiagnostics.Level.OK else NetworkDiagnostics.Level.WARN
                    )
                    verdict?.setTextColor(stateColor)
                    verdict?.text = if (report.allVerified) {
                        "Todos los enlaces verificados"
                    } else {
                        "Conexión activa con advertencias"
                    }
                    base.icon.imageTintList = ColorStateList.valueOf(stateColor)
                    detail?.text = warning?.detail.orEmpty()
                    detail?.visibility = if (warning != null) View.VISIBLE else View.GONE
                } else {
                    val failColor = colorFor(NetworkDiagnostics.Level.FAIL)
                    verdict?.setTextColor(failColor)
                    verdict?.text = when {
                        report.equipment.level == NetworkDiagnostics.Level.FAIL ->
                            "Fallo en: Equipo (red local del TV)"
                        report.modem.level == NetworkDiagnostics.Level.FAIL ->
                            "Fallo en: Módem/Router (Equipo ↔ Router)"
                        report.internet.level == NetworkDiagnostics.Level.FAIL ->
                            "Fallo en: Internet (Router ↔ Internet)"
                        else -> "Fallo en: Servidor IPTV (Internet ↔ Servidor)"
                    }
                    base.icon.imageTintList = ColorStateList.valueOf(failColor)
                    detail?.text = failure?.detail.orEmpty()
                    detail?.visibility = if (failure?.detail.isNullOrBlank()) View.GONE else View.VISIBLE
                }
            } catch (_: Throwable) {}
        }

        paintChain(null)
        updateFooter(retrying = false)

        val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
        var loop: Job? = null

        fun start() {
            loop?.cancel()
            loop = scope.launch {
                while (true) {
                    try {
                        if (!base.dialog.isShowing) break
                        val act = context as? Activity
                        if (act != null && (act.isFinishing || act.isDestroyed)) break

                        updateFooter(retrying = true)
                        val report = NetworkDiagnostics.runFullCheck(context)

                        if (!base.dialog.isShowing) break
                        if (act != null && (act.isFinishing || act.isDestroyed)) break

                        paintChain(report)

                        if (report.allOk) {
                            base.message.text = "✅ Conexión restablecida. Reanudando la reproducción…"
                            footer.text = "${appStatusText()}\nConexión restablecida"
                            try { onRestored() } catch (_: Throwable) {}
                            delay(1_200L)
                            try { if (base.dialog.isShowing) base.dialog.dismiss() } catch (_: Throwable) {}
                            return@launch
                        }
                        updateFooter(retrying = true)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                        // Mantiene el reintento automático si la comprobación falla de forma inesperada.
                    }
                    delay(5_000L)
                }
            }
        }

        base.dialog.setCancelable(false)
        base.dialog.setCanceledOnTouchOutside(false)
        try {
            base.dialog.window?.setLayout(dpToPx(context, 390), ViewGroup.LayoutParams.WRAP_CONTENT)
        } catch (_: Throwable) {}
        base.dialog.setOnDismissListener {
            scope.cancel()
            try { onDismissed() } catch (_: Throwable) {}
        }
        try { base.dialog.show() } catch (_: Throwable) { return DiagnosticsHandle(base.dialog) {} }
        start()
        return DiagnosticsHandle(base.dialog) { if (base.dialog.isShowing) start() }
    }

    /** Ajustes de pantalla: relación de aspecto real del reproductor. */
    fun showCast(
        context: Context,
        currentAspectLabel: String,
        videoInfo: String,
        aspectOptions: Array<String>,
        selectedAspect: Int,
        onAspectSelected: (Int) -> Unit
    ) {
        val metrics = context.resources.displayMetrics
        showOptionsDialog(
            context, R.drawable.ic_screen, "Ajustes de Pantalla",
            "Pantalla: ${metrics.widthPixels}x${metrics.heightPixels}\n" +
                "Video actual: $videoInfo\nRelación de aspecto: $currentAspectLabel",
            aspectOptions, selectedAspect, onAspectSelected
        )
    }

    // ---------------------------------------------------------------------------------------
    // Guía EPG
    // ---------------------------------------------------------------------------------------

    fun showEpgGuide(context: Context, channel: ChannelItem?, allChannels: List<ChannelItem> = emptyList()) {
        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_epg_guide, null)
        dialog.setContentView(view)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val tvTitle: TextView = view.findViewById(R.id.tv_epg_dialog_channel_name)
        val btnSync: Button = view.findViewById(R.id.btn_sync_xmltv)
        val rvSchedule: RecyclerView = view.findViewById(R.id.rv_epg_schedule)
        val btnClose: Button = view.findViewById(R.id.btn_close_epg)

        tvTitle.text = "Guía EPG - ${channel?.name ?: "Canal"}"
        rvSchedule.layoutManager = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)

        val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
        dialog.setOnDismissListener { scope.cancel() }

        fun render() {
            val programs = channel?.let { EpgManager.getDaySchedule(it) }.orEmpty()
            rvSchedule.adapter = EpgScheduleAdapter(programs) { prog ->
                Toast.makeText(context, "${prog.title}: ${prog.formattedTimeRange}", Toast.LENGTH_SHORT).show()
            }
            if (programs.isEmpty()) {
                tvTitle.text = "Guía EPG - ${channel?.name ?: "Canal"} (sin información de guía)"
            } else {
                tvTitle.text = "Guía EPG - ${channel?.name ?: "Canal"}"
                val currentIndex = programs.indexOfFirst { it.isCurrent }
                if (currentIndex != -1) rvSchedule.scrollToPosition(currentIndex)
            }
        }
        render()

        if (channel != null) {
            scope.launch {
                EpgManager.loadForChannel(channel)
                render()
            }
        }

        btnSync.setOnClickListener {
            val creds = XtreamManager.getSavedCredentials(context)
            if (creds == null) {
                Toast.makeText(context, "Conecta una cuenta Xtream Codes para sincronizar XMLTV", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            btnSync.isEnabled = false
            btnSync.text = "Sincronizando…"
            val wanted = (allChannels + listOfNotNull(channel))
                .mapNotNull { it.epgChannelId }
                .toSet()
                .ifEmpty { null }
            scope.launch {
                val res = EpgManager.syncXmltv(context, creds.serverUrl, creds.username, creds.password, wanted)
                btnSync.isEnabled = true
                btnSync.text = "Sincronizar XMLTV"
                res.onSuccess { count ->
                    Toast.makeText(context, "EPG XMLTV sincronizada: $count programas", Toast.LENGTH_SHORT).show()
                    render()
                }.onFailure { error ->
                    Toast.makeText(context, "Error EPG: ${error.message}", Toast.LENGTH_LONG).show()
                }
            }
        }

        btnClose.setOnClickListener { dialog.dismiss() }
        dialog.show()
        btnClose.requestFocus()
    }

    fun showAppInfo(context: Context) {
        val version = try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "2.0.0"
        } catch (_: Exception) {
            "2.0.0"
        }
        showDialog(
            context = context,
            iconResId = R.drawable.ic_app_logo,
            title = "Smart IPTV Player",
            message = "Versión: $version\nDesarrollado por Wilson C.\n\n" +
                "• EPG del servidor y XMLTV\n• Favoritos y Continuar Viendo\n" +
                "• Control Parental y Modo Kids\n• Reproducción con reconexión automática\n\n" +
                "Esta app es solo un reproductor: no incluye ni distribuye contenido. " +
                "El contenido proviene del servidor IPTV configurado por el usuario.",
            positiveButtonText = "Información legal",
            onPositiveClick = { showLegalInfo(context) }
        )
    }

    /** Aviso legal, privacidad, términos y licencias (cada sección es enfocable para desplazarse). */
    fun showLegalInfo(context: Context) {
        val base = createBaseDialog(context, large = true)
        base.icon.setImageResource(R.drawable.ic_app_logo)
        base.title.text = "Información Legal"
        base.message.text = "Usa ▲▼ para recorrer las secciones."
        base.container.removeAllViews()
        val (scroll, list) = scrollList(context, 300)
        com.example.tvsmart.util.LegalInfo.sections().forEach { section ->
            list.addView(TextView(context).apply {
                text = "${section.title}\n${section.body}"
                setTextColor(ContextCompat.getColor(context, R.color.white))
                textSize = 12f
                setLineSpacing(dpToPx(context, 3).toFloat(), 1f)
                setBackgroundResource(R.drawable.bg_channel_item_selector)
                setPadding(dpToPx(context, 12), dpToPx(context, 8), dpToPx(context, 12), dpToPx(context, 8))
                isFocusable = true
                isClickable = true
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, dpToPx(context, 3), 0, dpToPx(context, 3)) }
            })
        }
        base.container.addView(scroll)
        base.dialog.show()
        base.view.post { (list.getChildAt(0) ?: base.btnClose).requestFocus() }
    }

    // ---------------------------------------------------------------------------------------
    // Favoritos y Continuar Viendo (ahora abren el contenido)
    // ---------------------------------------------------------------------------------------

    fun showFavorites(
        context: Context,
        title: String = "Mis Favoritos",
        onChannelSelected: ((ChannelItem) -> Unit)? = null
    ) {
        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_favorites)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(
                android.view.WindowManager.LayoutParams.WRAP_CONTENT,
                android.view.WindowManager.LayoutParams.WRAP_CONTENT
            )
        }

        val db = AppDatabase.getInstance(context)
        val serverId = XtreamManager.getContentScopeId(context)
        dialog.findViewById<TextView>(R.id.tv_favorites_dialog_title)?.text = title
        val rvFavorites: RecyclerView = dialog.findViewById(R.id.rv_favorites)
        val rvContinue: RecyclerView = dialog.findViewById(R.id.rv_continue_watching)
        val tvEmpty: TextView = dialog.findViewById(R.id.tv_empty)
        val btnClose: Button = dialog.findViewById(R.id.btn_close)
        val btnClearHistory: Button = dialog.findViewById(R.id.btn_clear_history)

        val dialogScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
        dialog.setOnDismissListener { dialogScope.cancel() }

        val favAdapter = FavoriteAdapter(
            onItemClick = { fav ->
                dialog.dismiss()
                openFavorite(context, fav, onChannelSelected)
            },
            onItemLongClick = { fav ->
                showConfirmDialog(
                    context, R.drawable.ic_destacados, "Quitar de Favoritos",
                    "¿Quitar «${fav.title}» de tus favoritos?", "Quitar",
                    onConfirm = {
                        dialogScope.launch(Dispatchers.IO) { db.appDao().removeFavorite(fav.serverId, fav.id) }
                    }
                )
            }
        )
        // Fila horizontal (antes una cuadrícula de 300dp que no cabía en pantalla junto con
        // "Continuar Viendo", dejando contenido y botones fuera del alcance del control remoto).
        rvFavorites.layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
        rvFavorites.adapter = favAdapter
        rvFavorites.itemAnimator = null

        val continueAdapter = ContinueWatchingAdapter(
            onItemClick = { entry ->
                dialog.dismiss()
                resumeHistoryEntry(context, entry)
            },
            onItemLongClick = { entry ->
                dialogScope.launch(Dispatchers.IO) { db.appDao().removeHistoryItem(entry.serverId, entry.id) }
            }
        )
        rvContinue.layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
        rvContinue.adapter = continueAdapter
        rvContinue.itemAnimator = null
        val tvContinueEmpty: TextView? = dialog.findViewById(R.id.tv_continue_empty)

        // Al abrir, el foco va al primer contenido disponible (antes quedaba en la pestaña "Todos").
        var initialFocusDone = false
        var favoritesLoaded = false
        var historyLoaded = false
        fun focusFirstContent() {
            if (initialFocusDone || !favoritesLoaded || !historyLoaded) return
            initialFocusDone = true
            val target = when {
                favAdapter.itemCount > 0 -> rvFavorites
                continueAdapter.itemCount > 0 -> rvContinue
                else -> null
            } ?: return
            target.post {
                target.scrollToPosition(0)
                target.post { target.findViewHolderForAdapterPosition(0)?.itemView?.requestFocus() }
            }
        }

        var tabJob: Job? = null
        fun observeFavorites(tab: String) {
            tabJob?.cancel()
            tabJob = dialogScope.launch {
                val flow = when (tab) {
                    "channel", "movie", "series" -> db.appDao().getFavoritesByType(serverId, tab)
                    else -> db.appDao().getAllFavorites(serverId)
                }
                flow.collect { favs ->
                    favAdapter.submitList(favs) {
                        favoritesLoaded = true
                        focusFirstContent()
                    }
                    tvEmpty.visibility = if (favs.isEmpty()) View.VISIBLE else View.GONE
                    rvFavorites.visibility = if (favs.isEmpty()) View.GONE else View.VISIBLE
                }
            }
        }

        observeFavorites("all")
        dialogScope.launch {
            db.appDao().getContinueWatching(serverId).collect { list ->
                // Un solo item por serie (el episodio visto más recientemente).
                val unique = list.distinctBy { entry ->
                    if (entry.mediaType == "series") entry.id.split(":").take(2).joinToString(":") else entry.id
                }
                continueAdapter.submitList(unique) {
                    historyLoaded = true
                    focusFirstContent()
                }
                tvContinueEmpty?.visibility = if (unique.isEmpty()) View.VISIBLE else View.GONE
                rvContinue.visibility = if (unique.isEmpty()) View.GONE else View.VISIBLE
            }
        }

        val tabAll: Button = dialog.findViewById(R.id.btn_tab_all)
        val tabChannels: Button = dialog.findViewById(R.id.btn_tab_channels)
        val tabMovies: Button = dialog.findViewById(R.id.btn_tab_movies)
        val tabSeries: Button = dialog.findViewById(R.id.btn_tab_series)
        val tabs = listOf(tabAll, tabChannels, tabMovies, tabSeries)

        fun setActiveTab(active: Button) {
            tabs.forEach {
                it.isSelected = it == active
                it.alpha = if (it == active) 1f else 0.7f
            }
        }
        setActiveTab(tabAll)

        tabAll.setOnClickListener { setActiveTab(tabAll); observeFavorites("all") }
        tabChannels.setOnClickListener { setActiveTab(tabChannels); observeFavorites("channel") }
        tabMovies.setOnClickListener { setActiveTab(tabMovies); observeFavorites("movie") }
        tabSeries.setOnClickListener { setActiveTab(tabSeries); observeFavorites("series") }

        btnClearHistory.setOnClickListener {
            showConfirmDialog(
                context, R.drawable.ic_history, "Limpiar Historial",
                "¿Borrar todo el historial de «Continuar Viendo» de este servidor?", "Limpiar",
                onConfirm = {
                    dialogScope.launch(Dispatchers.IO) { db.appDao().clearHistoryForServer(serverId) }
                }
            )
        }
        btnClose.setOnClickListener { dialog.dismiss() }
        dialog.show()
        tabAll.requestFocus()
    }

    private fun openFavorite(
        context: Context,
        fav: FavoriteEntity,
        onChannelSelected: ((ChannelItem) -> Unit)?
    ) {
        val rawId = fav.id.substringAfter(':', fav.id)
        when (fav.mediaType) {
            "movie", "series" -> {
                val media = MediaItemModel(
                    id = rawId,
                    title = fav.title,
                    rating = fav.rating.takeIf { it != "—" }.orEmpty(),
                    posterUrl = fav.posterUrl,
                    streamUrl = fav.streamUrl,
                    isSeries = fav.mediaType == "series"
                )
                context.startActivity(DetailsActivity.createIntent(context, media))
            }
            else -> onChannelSelected?.invoke(
                ChannelItem(
                    id = rawId,
                    name = fav.title,
                    badgeText = "FAV",
                    badgeColorHex = "#FFB800",
                    streamUrl = fav.streamUrl,
                    logoUrl = fav.posterUrl
                )
            )
        }
    }

    /** Reanuda una película o abre la ficha completa de la serie con sus temporadas y episodios. */
    fun resumeHistoryEntry(context: Context, entry: WatchHistoryEntity) {
        if (entry.streamUrl.isBlank()) return
        if (entry.mediaType == "series") {
            val seriesId = if (entry.id.contains(":")) entry.id.split(":").getOrNull(1).orEmpty() else entry.id
            val cleanTitle = entry.title.substringBefore(" - T").substringBefore(" - E").trim()
            val media = MediaItemModel(
                id = seriesId.ifBlank { entry.id },
                title = cleanTitle.ifBlank { entry.title },
                posterUrl = entry.posterUrl,
                streamUrl = entry.streamUrl,
                isSeries = true
            )
            context.startActivity(DetailsActivity.createIntent(context, media))
        } else {
            context.startActivity(
                PlaybackActivity.createIntent(
                    context = context,
                    title = entry.title,
                    subtitle = null,
                    streamUrl = entry.streamUrl,
                    isLive = false,
                    mediaId = entry.id,
                    isSeries = false,
                    posterUrl = entry.posterUrl
                )
            )
        }
    }

    // ---------------------------------------------------------------------------------------
    // Configuración rápida
    // ---------------------------------------------------------------------------------------

    fun showSettingsDialog(context: Context, onServersChanged: (() -> Unit)? = null) {
        val base = createBaseDialog(context, large = true)
        base.icon.setImageResource(R.drawable.ic_account)
        base.title.text = "Configuración y Cuenta Smart IPTV"

        fun accountMessage(info: Map<String, String?>): String {
            val username = info["username"] ?: "No conectado"
            val server = info["server"] ?: "—"
            val status = info["status"] ?: "Inactivo"
            val maxConn = info["max_connections"] ?: "1"
            val activeConn = info["active_connections"] ?: "—"
            val expDate = info["exp_date"] ?: "—"
            val currentUa = UserAgentManager.getUserAgent(context)
            val serverCount = info["servers_count"] ?: "0"
            return "👤 Usuario: $username\n🌐 Servidor: $server\n🖥 Servidores guardados: $serverCount\n" +
                "🟢 Estado: $status | 👥 Conexiones activas: $activeConn · Máximas: $maxConn\n" +
                "⏳ Vencimiento: $expDate\n🤖 User-Agent: $currentUa"
        }

        val account = XtreamManager.getAccountInfo(context)
        val currentUa = UserAgentManager.getUserAgent(context)
        val serverCount = account["servers_count"] ?: "0"
        base.message.text = accountMessage(account)

        base.container.removeAllViews()
        val btnServer = optionButton(context, "🖥 Gestionar Servidores ($serverCount)", heightDp = 44) {
            base.dialog.dismiss()
            showServerManager(context, onServersChanged ?: {})
        }
        base.container.addView(btnServer)
        base.container.addView(optionButton(context, "🌐 Cambiar User-Agent (Actual: $currentUa)", heightDp = 44) {
            base.dialog.dismiss()
            showUserAgentPicker(context) {}
        })
        base.container.addView(optionButton(context, "⚙️ Panel de Ajustes Avanzados", heightDp = 44) {
            base.dialog.dismiss()
            openSettingsProtected(context)
        })

        base.dialog.show()
        btnServer.requestFocus()

        val refreshScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
        base.dialog.setOnDismissListener { refreshScope.cancel() }
        refreshScope.launch {
            val refreshed = withContext(Dispatchers.IO) {
                try { XtreamManager.refreshActiveServerInfo(context) } catch (_: Throwable) { null }
            }
            if (refreshed != null && base.dialog.isShowing) {
                base.message.text = accountMessage(XtreamManager.getAccountInfo(context))
            }
        }
    }

    /** Abre Ajustes; con Modo Kids o control parental activos pide el PIN primero. */
    fun openSettingsProtected(context: Context) {
        val open = { context.startActivity(android.content.Intent(context, SettingsActivity::class.java)) }
        if ((ParentalManager.isKidsModeOn(context) || ParentalManager.isEnabled(context)) &&
            !ParentalManager.sessionUnlocked
        ) {
            SettingsActivity.showPinVerify(context, onSuccess = {
                ParentalManager.sessionUnlocked = true
                open()
            })
        } else {
            open()
        }
    }

    fun showCategoryPicker(
        context: Context,
        title: String,
        categories: List<XtreamCategory>,
        categoryType: String,
        onSelected: (XtreamCategory) -> Unit
    ) {
        val kidsMode = ParentalManager.isKidsModeOn(context)
        val visibleCategories = categories.filter {
            !CategoryManager.isHidden(context, categoryType, it.id) &&
                !(kidsMode && ParentalManager.isAdultName(it.name))
        }

        val options = mutableListOf(DialogOption("📂 Todas las categorías") {
            onSelected(XtreamCategory("", "Todas"))
        })
        visibleCategories.forEach { cat ->
            val locked = ParentalManager.requiresPin(context, cat.name)
            options += DialogOption((if (locked) "🔒 " else "📁 ") + cat.name) {
                if (ParentalManager.requiresPin(context, cat.name)) {
                    SettingsActivity.showPinVerify(context, onSuccess = {
                        ParentalManager.sessionUnlocked = true
                        onSelected(cat)
                    })
                } else {
                    onSelected(cat)
                }
            }
        }
        showSectionedOptions(
            context, R.drawable.ic_filter, "Categorías - $title",
            "Selecciona una categoría para filtrar el contenido:",
            listOf("" to options)
        )
    }

    /** Ocultar / mostrar secciones del menú lateral y categorías del servidor. */
    fun showCategoryManagerDialog(context: Context, onUpdated: () -> Unit) {
        val base = createBaseDialog(context, large = true)
        base.icon.setImageResource(R.drawable.ic_filter)
        base.title.text = "Ocultar / Mostrar Categorías"
        base.message.text = "Cargando categorías..."
        base.container.removeAllViews()
        val (scroll, listLayout) = scrollList(context, 340)
        base.container.addView(scroll)

        val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
        base.dialog.setOnDismissListener { scope.cancel() }

        fun addToggle(type: String, typeLabel: String, catId: String, catName: String) {
            fun label(hidden: Boolean) =
                (if (hidden) "🚫 [Oculta] " else "👁 [Visible] ") + "[$typeLabel] $catName"
            val hiddenNow = CategoryManager.isHidden(context, type, catId)
            val btn = optionButton(
                context, label(hiddenNow),
                textColorRes = if (hiddenNow) R.color.text_dim else R.color.white
            ) {}
            btn.setOnClickListener {
                val newHidden = !CategoryManager.isHidden(context, type, catId)
                CategoryManager.setHidden(context, type, catId, newHidden)
                btn.text = label(newHidden)
                btn.setTextColor(ContextCompat.getColor(context, if (newHidden) R.color.text_dim else R.color.white))
                onUpdated()
            }
            listLayout.addView(btn)
        }

        // Secciones del menú lateral (se aplican al volver a la pantalla principal).
        IptvChannelsProvider.getCategories().forEach {
            addToggle(CategoryManager.TYPE_MENU, "Menú", it.id, it.title)
        }

        base.dialog.show()
        base.view.post { if (listLayout.childCount > 0) listLayout.getChildAt(0).requestFocus() }

        scope.launch {
            if (XtreamManager.getSavedCredentials(context) == null) {
                base.message.text = "Selecciona una sección para ocultarla o mostrarla. " +
                    "Conecta un servidor para gestionar también sus categorías."
                return@launch
            }
            val liveCats = withContext(Dispatchers.IO) { XtreamManager.getLiveCategories().getOrNull().orEmpty() }
            val vodCats = withContext(Dispatchers.IO) { XtreamManager.getVodCategories().getOrNull().orEmpty() }
            val seriesCats = withContext(Dispatchers.IO) { XtreamManager.getSeriesCategories().getOrNull().orEmpty() }
            liveCats.forEach { addToggle(CategoryManager.TYPE_LIVE, "TV", it.id, it.name) }
            vodCats.forEach { addToggle(CategoryManager.TYPE_VOD, "Película", it.id, it.name) }
            seriesCats.forEach { addToggle(CategoryManager.TYPE_SERIES, "Serie", it.id, it.name) }
            base.message.text = "Selecciona una sección o categoría para ocultarla o mostrarla:"
        }
    }

    fun showUserAgentPicker(context: Context, onChanged: (String) -> Unit) {
        val options = UserAgentManager.PRESET_USER_AGENTS
        val currentUa = UserAgentManager.getUserAgent(context)
        val currentIdx = options.indexOf(currentUa)
        val items = options.mapIndexed { idx, ua ->
            DialogOption(ua, idx == currentIdx) {
                applyUserAgent(context, ua)
                onChanged(ua)
            }
        } + DialogOption("✏️ Personalizado…", currentIdx < 0) {
            showTextInput(
                context, R.drawable.ic_wifi, "User-Agent Personalizado",
                "Ingresa la cadena de agente de usuario para peticiones HTTP e IPTV:",
                currentUa, "Ej: Ultramax-v7.0"
            ) { custom ->
                applyUserAgent(context, custom)
                onChanged(custom)
            }
        }
        showSectionedOptions(
            context, R.drawable.ic_wifi, "User-Agent de Conexión",
            "Predeterminado: ${UserAgentManager.DEFAULT_USER_AGENT}. Se aplica al reconectar el canal.",
            listOf("" to items)
        )
    }

    private fun applyUserAgent(context: Context, ua: String) {
        UserAgentManager.setUserAgent(context, ua)
        XtreamManager.updateUserAgent(ua)
        Toast.makeText(context, "User-Agent configurado: $ua", Toast.LENGTH_SHORT).show()
    }

    fun showPlaybackConfigDialog(
        context: Context,
        aspectLabel: String,
        seasons: List<String> = emptyList(),
        onAspectClick: () -> Unit,
        onAudioClick: () -> Unit,
        onSubtitleClick: () -> Unit,
        onResolutionClick: () -> Unit,
        onSeasonClick: (String) -> Unit = {}
    ) {
        val base = createBaseDialog(context)
        base.icon.setImageResource(R.drawable.ic_subtitles)
        base.title.text = "Configuración de Reproducción"
        base.message.visibility = View.GONE

        base.container.removeAllViews()
        val list = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        seasons.forEach { seasonName ->
            val btnSeason = optionButton(context, "📺 $seasonName") {
                base.dialog.dismiss()
                onSeasonClick(seasonName)
            }
            list.addView(btnSeason)
        }

        val btnAspect = optionButton(context, "Formato de pantalla: $aspectLabel") {
            base.dialog.dismiss()
            onAspectClick()
        }
        list.addView(btnAspect)

        val btnAudio = optionButton(context, "Idioma de Audio") {
            base.dialog.dismiss()
            onAudioClick()
        }
        list.addView(btnAudio)

        val btnSub = optionButton(context, "Subtítulos") {
            base.dialog.dismiss()
            onSubtitleClick()
        }
        list.addView(btnSub)

        val btnRes = optionButton(context, "Resolución Máxima") {
            base.dialog.dismiss()
            onResolutionClick()
        }
        list.addView(btnRes)

        base.container.addView(list)
        base.dialog.show()
        list.getChildAt(0)?.requestFocus()
    }

    /**
     * Diálogo de actualización OTA desde GitHub Releases con barra de progreso y
     * navegación completa mediante D-pad en Android TV.
     */
    fun showAppUpdateDialog(
        context: Context,
        release: GitHubUpdateManager.ReleaseInfo,
        allowSkip: Boolean = false,
        onDismiss: (() -> Unit)? = null
    ) {
        if (context is Activity && (context.isFinishing || context.isDestroyed)) return

        val base = createBaseDialog(context)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        var downloadJob: Job? = null
        var downloadedApk: File? = null

        base.icon.setImageResource(R.drawable.ic_notifications)
        base.title.text = "Nueva versión disponible"
        base.message.text = "Versión v${release.versionName}"

        base.container.removeAllViews()
        val notes = release.notes.trim()
        if (notes.isNotEmpty()) {
            val (notesScroll, notesList) = scrollList(context, 150)
            notesList.addView(TextView(context).apply {
                text = notes
                setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
                textSize = 12f
                setLineSpacing(dpToPx(context, 2).toFloat(), 1f)
            })
            base.container.addView(notesScroll)
        }

        val progressBar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dpToPx(context, 14)
            ).apply { setMargins(0, dpToPx(context, 12), 0, dpToPx(context, 4)) }
        }
        val statusView = TextView(context).apply {
            setTextColor(ContextCompat.getColor(context, R.color.gold_rating))
            textSize = 12f
            visibility = View.GONE
        }
        base.container.addView(progressBar)
        base.container.addView(statusView)

        var btnSkip: Button? = null
        if (allowSkip) {
            btnSkip = optionButton(context, "Omitir versión ${release.versionName}") {
                GitHubUpdateManager.skipVersion(context, release.versionName)
                NotificationCenter.clearUpdateAvailable(context)
                base.dialog.dismiss()
            }
            base.container.addView(btnSkip)
        }

        fun launchInstaller(apkFile: File) {
            if (!GitHubUpdateManager.canInstallPackages(context)) {
                statusView.visibility = View.VISIBLE
                statusView.text = "Autoriza «Instalar aplicaciones desconocidas» y luego pulsa «Instalar ahora»."
                base.btnPositive.isEnabled = true
                base.btnPositive.text = "Instalar ahora"
                try {
                    context.startActivity(GitHubUpdateManager.createUnknownSourcesIntent(context))
                } catch (_: Exception) {
                    Toast.makeText(
                        context,
                        "Habilita la instalación desde orígenes desconocidos en Ajustes del TV",
                        Toast.LENGTH_LONG
                    ).show()
                }
                return
            }
            try {
                context.startActivity(GitHubUpdateManager.createInstallIntent(context, apkFile))
                NotificationCenter.clearUpdateAvailable(context)
                base.dialog.dismiss()
            } catch (e: Exception) {
                statusView.visibility = View.VISIBLE
                statusView.text = "No se pudo abrir el instalador: ${e.message ?: "error desconocido"}"
                base.btnPositive.isEnabled = true
                base.btnPositive.text = "Reintentar"
            }
        }

        base.btnPositive.visibility = View.VISIBLE
        base.btnPositive.text = "Actualizar ahora"
        base.btnClose.text = if (allowSkip) "Más tarde" else "Cerrar"

        base.btnPositive.setOnClickListener {
            val readyApk = downloadedApk
            if (readyApk != null && readyApk.exists()) {
                launchInstaller(readyApk)
                return@setOnClickListener
            }
            if (downloadJob?.isActive == true) return@setOnClickListener

            base.btnPositive.isEnabled = false
            base.btnPositive.text = "Descargando…"
            btnSkip?.isEnabled = false
            progressBar.visibility = View.VISIBLE
            progressBar.isIndeterminate = release.apkSizeBytes <= 0L
            progressBar.progress = 0
            statusView.visibility = View.VISIBLE
            statusView.text = "Conectando…"

            downloadJob = scope.launch {
                val result = GitHubUpdateManager.downloadApk(context, release) { percent, downloaded, total ->
                    if (percent >= 0) {
                        progressBar.isIndeterminate = false
                        progressBar.progress = percent
                        statusView.text = "Descargando… $percent% (${GitHubUpdateManager.formatSizeMb(downloaded)} / ${GitHubUpdateManager.formatSizeMb(total)})"
                    } else {
                        progressBar.isIndeterminate = true
                        statusView.text = "Descargando… ${GitHubUpdateManager.formatSizeMb(downloaded)}"
                    }
                }
                result.onSuccess { apkFile ->
                    downloadedApk = apkFile
                    progressBar.isIndeterminate = false
                    progressBar.progress = 100
                    statusView.text = "Descarga completa. Abriendo instalador…"
                    launchInstaller(apkFile)
                }.onFailure { err ->
                    progressBar.visibility = View.GONE
                    statusView.text = "Error: ${err.message ?: "no se pudo descargar el APK"}"
                    base.btnPositive.isEnabled = true
                    base.btnPositive.text = "Reintentar"
                    btnSkip?.isEnabled = true
                }
            }
        }

        base.btnClose.setOnClickListener { base.dialog.dismiss() }
        base.dialog.setOnDismissListener {
            downloadJob?.cancel()
            scope.cancel()
            onDismiss?.invoke()
        }

        base.dialog.show()
        base.btnPositive.requestFocus()
    }

    fun accentColor(context: Context): Int = ThemeManager.accentColor(context)

    private fun dpToPx(context: Context, dp: Int): Int =
        (dp * context.resources.displayMetrics.density).toInt()
}
