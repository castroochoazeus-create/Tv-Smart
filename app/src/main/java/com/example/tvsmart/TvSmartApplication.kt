package com.example.tvsmart

import android.app.Application
import android.util.Log

/**
 * Punto de entrada de la app. Registra el monitor global de diagnóstico de red
 * para que la ventana de fallo se muestre en todas las pantallas.
 */
class TvSmartApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        setupUncaughtExceptionHandler()
        com.example.tvsmart.util.ConnectionDiagnostics.init(this)
    }

    private fun setupUncaughtExceptionHandler() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e("TvSmart", "Excepción no capturada en hilo ${thread.name}: ${throwable.message}", throwable)
            // Absorbe excepciones de red/hilos de fondo para evitar el cierre inesperado de la app
            if (thread.name.contains("main", ignoreCase = true)) {
                defaultHandler?.uncaughtException(thread, throwable)
            }
        }
    }
}
