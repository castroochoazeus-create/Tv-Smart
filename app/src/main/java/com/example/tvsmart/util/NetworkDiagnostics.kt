package com.example.tvsmart.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.tvsmart.xtream.XtreamManager
import com.example.tvsmart.xtream.model.XtreamServerProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.ConnectException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI

/** Estado real de la red del TV y prueba de respuesta del servidor IPTV. */
object NetworkDiagnostics {

    fun describe(context: Context): String {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(network)
            ?: return "Estado: Sin conexión de red"
        val type = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet (cable)"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Datos móviles"
            else -> "Otra"
        }
        val internet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        val downKbps = caps.linkDownstreamBandwidthKbps
        val ip = cm.getLinkProperties(network)?.linkAddresses
            ?.mapNotNull { it.address?.hostAddress }
            ?.firstOrNull { !it.contains(':') }
            ?: "—"
        val sb = StringBuilder()
        sb.append("Estado: ").append(if (internet) "Conectado a Internet" else "Conectado (sin Internet verificado)").append('\n')
        sb.append("Tipo de red: ").append(type).append('\n')
        sb.append("IP local: ").append(ip)
        if (downKbps > 0) sb.append('\n').append("Ancho de banda estimado: ").append(downKbps / 1000).append(" Mbps")
        return sb.toString()
    }

    // ---------------------------------------------------------------------------------------
    // Diagnóstico completo: módem/router, Internet y servidor IPTV
    // ---------------------------------------------------------------------------------------

    enum class Level { OK, WARN, FAIL }

    data class CheckResult(val level: Level, val detail: String)

    data class Report(
        val equipment: CheckResult,
        val modem: CheckResult,
        val internet: CheckResult,
        val server: CheckResult
    ) {
        /** Hay al menos un enlace caído. */
        val hasFailure: Boolean
            get() = equipment.level == Level.FAIL ||
                modem.level == Level.FAIL ||
                internet.level == Level.FAIL ||
                server.level == Level.FAIL

        /** La conexión es funcional (sin enlaces caídos; puede haber avisos de lentitud). */
        val allOk: Boolean
            get() = !hasFailure

        /** Todos los enlaces respondieron sin advertencias. */
        val allVerified: Boolean
            get() = equipment.level == Level.OK &&
                modem.level == Level.OK &&
                internet.level == Level.OK &&
                server.level == Level.OK
    }

    /** Ejecuta las pruebas en segundo plano. No envía credenciales a ningún sitio. */
    suspend fun runFullCheck(context: Context): Report = withContext(Dispatchers.IO) {
        val equipment = try {
            checkEquipment(context)
        } catch (e: Throwable) {
            CheckResult(Level.WARN, "Comprobación del equipo omitida (${e.javaClass.simpleName})")
        }
        val modem = try {
            if (equipment.level == Level.FAIL) {
                CheckResult(Level.FAIL, "No disponible (equipo sin conexión de red)")
            } else {
                checkModem(context)
            }
        } catch (e: Throwable) {
            CheckResult(Level.WARN, "Comprobación de módem omitida (${e.javaClass.simpleName})")
        }
        val internet = try {
            if (modem.level == Level.FAIL) {
                CheckResult(Level.FAIL, "No disponible (sin conexión al módem/router)")
            } else {
                checkInternet(context)
            }
        } catch (e: Throwable) {
            CheckResult(Level.FAIL, "Sin Internet (${e.javaClass.simpleName})")
        }
        val server = try {
            if (internet.level == Level.FAIL) {
                CheckResult(Level.FAIL, "No se puede comprobar sin Internet")
            } else {
                checkServer(context)
            }
        } catch (e: Throwable) {
            CheckResult(Level.FAIL, "El servidor no responde (${e.javaClass.simpleName})")
        }
        Report(equipment, modem, internet, server)
    }

    private fun checkEquipment(context: Context): CheckResult {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return CheckResult(Level.FAIL, "Sin servicio de conectividad en el equipo")
            val network = cm.activeNetwork
                ?: return CheckResult(Level.FAIL, "Equipo sin red: activa Wi-Fi o conecta el cable de red")
            val caps = try { cm.getNetworkCapabilities(network) } catch (_: Throwable) { null }
            val transport = when {
                caps == null -> "red local"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "datos móviles"
                else -> "red local"
            }
            CheckResult(Level.OK, "Equipo conectado por $transport")
        } catch (e: Throwable) {
            CheckResult(Level.FAIL, "Fallo de red en el equipo (${e.javaClass.simpleName})")
        }
    }

    private fun checkModem(context: Context): CheckResult {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return CheckResult(Level.FAIL, "Sin servicio de conectividad")
            val network = cm.activeNetwork
                ?: return CheckResult(Level.FAIL, "Sin conexión: revisa el cable de red o el Wi-Fi y que el módem esté encendido")
            val caps = try { cm.getNetworkCapabilities(network) } catch (_: Throwable) { null }
            val type = when {
                caps == null -> "red"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "cable (Ethernet)"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "datos móviles"
                else -> "red"
            }
            val gateway = try {
                cm.getLinkProperties(network)?.routes
                    ?.filter { it.isDefaultRoute }
                    ?.mapNotNull { it.gateway as? Inet4Address }
                    ?.firstOrNull { !it.isAnyLocalAddress }
            } catch (_: Throwable) {
                null
            } ?: return CheckResult(Level.WARN, "Conectado por $type (puerta de enlace desconocida)")

            val host = gateway.hostAddress ?: "router"
            if (probe(gateway, listOf(80, 53, 443), 1_500)) {
                CheckResult(Level.OK, "Conectado por $type · Router $host responde")
            } else {
                CheckResult(Level.WARN, "Conectado por $type · Router $host no responde a la prueba")
            }
        } catch (e: Throwable) {
            CheckResult(Level.WARN, "Verificación de router incompleta (${e.javaClass.simpleName})")
        }
    }

    private fun checkInternet(context: Context): CheckResult {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return CheckResult(Level.FAIL, "Sin conectividad")
            val validated = try {
                cm.getNetworkCapabilities(cm.activeNetwork)
                    ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
            } catch (_: Throwable) {
                false
            }
            if (validated) return CheckResult(Level.OK, "Conectado a Internet")
            val reachable = PUBLIC_DNS.any { ip ->
                try {
                    probe(InetAddress.getByName(ip), listOf(53, 443), 1_500)
                } catch (_: Throwable) {
                    false
                }
            }
            if (reachable) {
                CheckResult(Level.OK, "Conectado a Internet")
            } else {
                CheckResult(Level.FAIL, "Sin Internet: el módem está conectado pero no hay servicio del proveedor")
            }
        } catch (e: Throwable) {
            CheckResult(Level.FAIL, "Fallo al comprobar Internet (${e.javaClass.simpleName})")
        }
    }

    private fun checkServer(context: Context): CheckResult {
        return try {
            val server = try { XtreamManager.getActiveServer(context)?.serverUrl } catch (_: Throwable) { null }
                ?: return CheckResult(Level.WARN, "No hay un servidor configurado")
            val uri = URI(server)
            val host = uri.host ?: return CheckResult(Level.FAIL, "URL del servidor inválida")
            val port = if (uri.port > 0) uri.port else if (uri.scheme.equals("https", true)) 443 else 80
            val address = try {
                InetAddress.getByName(host)
            } catch (_: Throwable) {
                return CheckResult(Level.FAIL, "No se encuentra el servidor $host (fallo de DNS)")
            }
            val start = System.nanoTime()
            Socket().use { it.connect(InetSocketAddress(address, port), 4_000) }
            val ms = (System.nanoTime() - start) / 1_000_000
            if (ms > 800) CheckResult(Level.WARN, "$host responde lento ($ms ms)")
            else CheckResult(Level.OK, "$host responde ($ms ms)")
        } catch (e: Throwable) {
            CheckResult(Level.FAIL, "El servidor IPTV no responde (${e.javaClass.simpleName})")
        }
    }

    /** true si el equipo responde en alguno de los puertos (una conexión rechazada también cuenta). */
    private fun probe(address: InetAddress, ports: List<Int>, timeoutMs: Int): Boolean {
        for (port in ports) {
            try {
                Socket().use { it.connect(InetSocketAddress(address, port), timeoutMs) }
                return true
            } catch (e: ConnectException) {
                if (e.message?.contains("ECONNREFUSED") == true || e.message?.contains("refused", true) == true) return true
            } catch (_: Exception) {
            }
        }
        return false
    }

    private val PUBLIC_DNS = listOf("8.8.8.8", "1.1.1.1")

    private fun connectionsSummary(profile: XtreamServerProfile?): String {
        val active = profile?.activeConnections?.takeIf { it.isNotBlank() } ?: "No disponible"
        val max = profile?.maxConnections?.takeIf { it.isNotBlank() } ?: "No disponible"
        return "Conexiones activas: $active\nConexiones máximas de la cuenta: $max"
    }

    /** Mide el tiempo de conexión al servidor activo (3 intentos) y actualiza sus conexiones. */
    suspend fun measureServer(context: Context): String = withContext(Dispatchers.IO) {
        val profile = XtreamManager.getActiveServer(context)
        val server = profile?.serverUrl
            ?: return@withContext "Servidor: no hay una sesión activa.\n${connectionsSummary(null)}"
        try {
            val uri = URI(server)
            val host = uri.host ?: return@withContext "Servidor: URL inválida.\n${connectionsSummary(profile)}"
            val port = if (uri.port > 0) uri.port else if (uri.scheme.equals("https", true)) 443 else 80
            val times = mutableListOf<Long>()
            repeat(3) {
                val start = System.nanoTime()
                Socket().use { socket -> socket.connect(InetSocketAddress(host, port), 5_000) }
                times += (System.nanoTime() - start) / 1_000_000
            }
            val avg = times.average().toLong()
            val quality = when {
                avg < 80 -> "Excelente"
                avg < 200 -> "Buena"
                avg < 500 -> "Regular"
                else -> "Lenta (puede haber cortes)"
            }
            val refreshed = try {
                XtreamManager.refreshActiveServerInfo(context)
            } catch (_: Throwable) {
                null
            } ?: profile
            "Servidor: $host:$port\nRespuesta: $avg ms · $quality\n${connectionsSummary(refreshed)}"
        } catch (e: Exception) {
            "Servidor: no responde (${e.javaClass.simpleName}). Revisa la URL o tu conexión.\n${connectionsSummary(profile)}"
        }
    }
}
