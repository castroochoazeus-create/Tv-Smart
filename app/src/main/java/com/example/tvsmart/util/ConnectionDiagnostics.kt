package com.example.tvsmart.util

import android.app.Activity
import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Bundle
import android.os.SystemClock
import android.os.Handler
import android.os.Looper
import com.example.tvsmart.SplashActivity
import com.example.tvsmart.dialogs.IptvDialogHelper
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

/**
 * Monitor global de diagnóstico de red y servidor.
 *
 * Se inicializa desde [com.example.tvsmart.TvSmartApplication] y sigue a la
 * actividad en primer plano con [Application.ActivityLifecycleCallbacks], por lo
 * que la ventana de diagnóstico aparece en todas las pantallas mientras dure el
 * fallo y se oculta sola al restablecerse (la lógica de ocultado vive en el
 * diálogo, que repite las pruebas cada 8 s).
 *
 * Disparadores:
 * - pérdida de la red ([NetworkCallback.onLost]): aviso inmediato;
 * - vuelta de la red: comprobación inmediata y cierre si todo está bien;
 * - fallo del reproductor ([onPlayerFailure], invocado por MainActivity tras
 *   varios reintentos): comprobación completa y aviso;
 * - sondeo periódico cada 25 s: detecta el servidor caído aunque no haya
 *   reproductor activo en la pantalla actual.
 */
object ConnectionDiagnostics {

    private var application: Application? = null
    private var currentActivityRef: WeakReference<Activity>? = null
    private var diagnosticsHandle: IptvDialogHelper.DiagnosticsHandle? = null

    /** Estado del equipo para el nodo «Equipo» del diagrama. Lo aporta MainActivity cuando existe. */
    private var appStatusProvider: (() -> String)? = null

    /** Indica si la reproducción está activa y estable; evita sondear la red mientras se ve TV. */
    private var playbackHealthyProvider: (() -> Boolean)? = null

    /** Acción al restablecerse (reintentar el reproductor, recargar canales…). */
    private var onRestored: () -> Unit = {}

    private var connectivityCallback: ConnectivityManager.NetworkCallback? = null
    private var checkJob: Job? = null
    private var periodicJob: Job? = null
    private var lastCheckAt = 0L

    /** Último fallo confirmado ( null = sin fallo visible). */
    private var offlineReason: String? = null

    /** Cooldown tras cierre manual para no reabrir al instante. */
    private var dismissedAt = 0L

    private val mainHandler = Handler(Looper.getMainLooper())

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private val lifecycleCallbacks = object : Application.ActivityLifecycleCallbacks {
        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivityStarted(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityStopped(activity: Activity) = Unit
        override fun onActivityDestroyed(activity: Activity) {
            val current = currentActivityRef?.get()
            if (current === activity) currentActivityRef = null
            // Evita fugas si la actividad que mostraba el diagnóstico se destruye.
            val handle = diagnosticsHandle
            if (handle != null && handle.dialog.context === activity) {
                runCatching { if (handle.dialog.isShowing) handle.dialog.dismiss() }
                diagnosticsHandle = null
            }
        }

        override fun onActivityResumed(activity: Activity) {
            currentActivityRef = WeakReference(activity)
            // Al volver a una pantalla con un fallo activo, el diagnóstico debe seguir visible.
            val reason = offlineReason
            if (reason != null) showIfNeeded(reason) else {
                // Comprobación silenciosa al volver a una pantalla (con cooldown).
                maybeCheck(reason = null, force = false)
            }
        }

        override fun onActivityPaused(activity: Activity) = Unit
    }

    fun init(app: Application) {
        if (application === app) return
        application = app
        app.registerActivityLifecycleCallbacks(lifecycleCallbacks)
        registerNetworkCallback(app)
        startPeriodicCheck(app)
    }

    /** MainActivity aporta el estado real del canal en reproducción. */
    fun setAppStatusProvider(provider: (() -> String)?) {
        appStatusProvider = provider
    }

    /** MainActivity indica si hay reproducción activa sin errores. */
    fun setPlaybackHealthyProvider(provider: (() -> Boolean)?) {
        playbackHealthyProvider = provider
    }

    private fun isPlaybackHealthy(): Boolean =
        try { playbackHealthyProvider?.invoke() == true } catch (_: Throwable) { false }

    /** MainActivity aporta cómo reanudar al restablecerse. */
    fun setOnRestored(callback: () -> Unit) {
        onRestored = callback
    }

    private fun appStatus(): String =
        appStatusProvider?.invoke() ?: "Funcionando"

    // ---------------------------------------------------------------------------------------
    // Disparadores
    // ---------------------------------------------------------------------------------------

    /** Fallo de reproducción: comprueba red + servidor y muestra el diagnóstico si algo falla. */
    fun onPlayerFailure(reason: String = "No se pudo reproducir el contenido.") {
        maybeCheck(reason = reason, force = false)
    }

    /** Pérdida de red: muestra el diagnóstico sin esperar a la comprobación. */
    fun onNetworkLost() {
        val reason = "Se perdió la conexión de red. La reproducción se reanudará automáticamente al volver la conexión."
        offlineReason = reason
        showIfNeeded(reason)
        // Además comprueba en segundo plano para pintar el diagrama con el detalle real.
        maybeCheck(reason = reason, force = true)
    }

    /** Vuelta de la red: comprueba al instante; el diálogo se cierra si todo está bien. */
    fun onNetworkAvailable() {
        if (diagnosticsHandle?.isShowing == true) {
            diagnosticsHandle?.refresh?.invoke()
        } else {
            maybeCheck(reason = null, force = true)
        }
    }

    /** Cierra el diagnóstico visible (al restablecerse o por salida de la app). */
    fun hide() {
        offlineReason = null
        runCatching {
            if (diagnosticsHandle?.isShowing == true) diagnosticsHandle?.dismiss()
        }
        diagnosticsHandle = null
    }

    /** Registrado tras un cierre manual: no reabrir hasta el próximo sondeo. */
    fun onManuallyDismissed() {
        dismissedAt = SystemClock.elapsedRealtime()
    }

    // ---------------------------------------------------------------------------------------
    // Comprobación
    // ---------------------------------------------------------------------------------------

    private fun maybeCheck(reason: String?, force: Boolean) {
        val app = application ?: return
        val now = SystemClock.elapsedRealtime()
        if (!force && now - lastCheckAt < CHECK_COOLDOWN_MS) return
        if (checkJob?.isActive == true) return
        // Sin servidor configurado no hay nada que diagnosticar (el login lo explica).
        if (try {
                com.example.tvsmart.xtream.XtreamManager.getSavedCredentials(app) == null
            } catch (_: Throwable) {
                true
            }
        ) return
        // Las comprobaciones silenciosas no deben competir con una reproducción saludable.
        if (reason == null && offlineReason == null && isPlaybackHealthy()) return
        lastCheckAt = now
        checkJob = scope.launch {
            val report = try {
                NetworkDiagnostics.runFullCheck(app)
            } catch (_: Throwable) {
                return@launch
            }
            if (report.allOk) {
                offlineReason = null
                return@launch
            }
            val effectiveReason = reason ?: when {
                report.internet.level == NetworkDiagnostics.Level.FAIL ->
                    "Se perdió la conexión a Internet."
                report.modem.level == NetworkDiagnostics.Level.FAIL ->
                    "Se perdió la conexión con el router."
                else -> "El servidor IPTV no responde o está saturado."
            }
            offlineReason = effectiveReason
            showIfNeeded(effectiveReason)
        }
    }

    private fun startPeriodicCheck(app: Application) {
        periodicJob?.cancel()
        periodicJob = scope.launch {
            while (true) {
                delay(PERIODIC_INTERVAL_MS)
                try {
                    if (diagnosticsHandle?.isShowing == true) continue
                    maybeCheck(reason = null, force = false)
                } catch (_: Throwable) {}
            }
        }
    }

    // ---------------------------------------------------------------------------------------
    // Ventana
    // ---------------------------------------------------------------------------------------

    /** Acepta Activity genérica: las actividades de la app son ComponentActivity. */
    private fun isStarted(activity: Activity): Boolean = try {
        (activity as ComponentActivity)
            .lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
    } catch (_: Throwable) {
        true
    }

    private fun showIfNeeded(reason: String) {
        val activity = currentActivityRef?.get() ?: return
        if (activity.isFinishing || activity.isDestroyed) return
        if (activity is SplashActivity) return
        if (!isStarted(activity)) return
        if (try { com.example.tvsmart.xtream.XtreamManager.getSavedCredentials(activity) == null } catch (_: Throwable) { true }) return
        val existing = diagnosticsHandle
        if (existing?.isShowing == true) {
            if (existing.dialog.context === activity) {
                try { existing.refresh?.invoke() } catch (_: Throwable) {}
                return
            }
            runCatching { existing.dismiss() }
            diagnosticsHandle = null
            dismissedAt = 0L
        }
        if (SystemClock.elapsedRealtime() - dismissedAt < DISMISS_RESHOW_DELAY_MS) return
        mainHandler.post {
            try {
                val current = currentActivityRef?.get() ?: return@post
                if (current.isFinishing || current.isDestroyed) return@post
                if (current is SplashActivity) return@post
                if (!isStarted(current)) return@post
                if (current is com.example.tvsmart.MainActivity) {
                    try { current.exitFullscreenForDiagnostics() } catch (_: Throwable) {}
                }
                if (diagnosticsHandle?.isShowing == true) return@post
                diagnosticsHandle = IptvDialogHelper.showConnectionDiagnostics(
                    context = current,
                    reason = reason,
                    appStatus = { try { appStatus() } catch (_: Throwable) { "Funcionando" } },
                    onRestored = {
                        offlineReason = null
                        try { onRestored() } catch (_: Throwable) {}
                    },
                    onDismissed = {
                        diagnosticsHandle = null
                        if (offlineReason != null) onManuallyDismissed()
                    }
                )
            } catch (_: Throwable) {
                diagnosticsHandle = null
            }
        }
    }

    // ---------------------------------------------------------------------------------------
    // NetworkCallback global
    // ---------------------------------------------------------------------------------------

    private fun registerNetworkCallback(app: Application) {
        if (connectivityCallback != null) return
        val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onLost(network: Network) {
                // Si queda otra red activa (p. ej. Wi-Fi → Ethernet) no hay corte real.
                if (cm.activeNetwork != null) return
                mainHandler.post { onNetworkLost() }
            }

            override fun onAvailable(network: Network) {
                mainHandler.post { onNetworkAvailable() }
            }
        }
        try {
            cm.registerNetworkCallback(request, callback)
            connectivityCallback = callback
        } catch (_: Exception) {
        }
    }

    private const val CHECK_COOLDOWN_MS = 20_000L
    private const val PERIODIC_INTERVAL_MS = 60_000L
    private const val DISMISS_RESHOW_DELAY_MS = 12_000L
}
