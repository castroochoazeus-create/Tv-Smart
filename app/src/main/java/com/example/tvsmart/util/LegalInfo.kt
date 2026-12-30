package com.example.tvsmart.util

import java.util.Calendar

/** Textos legales que se muestran en "Acerca de" (Ajustes y logo de la barra superior). */
object LegalInfo {

    data class Section(val title: String, val body: String)

    fun sections(): List<Section> {
        val year = Calendar.getInstance().get(Calendar.YEAR)
        return listOf(
            Section(
                "Desarrollador",
                "Aplicación desarrollada por Wilson C."
            ),
            Section(
                "Aviso legal",
                "Smart IPTV Player es únicamente un reproductor multimedia. La aplicación no incluye, " +
                    "aloja, vende ni distribuye canales, películas, series ni ningún otro contenido " +
                    "audiovisual. Todo el contenido proviene del servidor IPTV que el usuario configura " +
                    "con sus propias credenciales."
            ),
            Section(
                "Responsabilidad del usuario",
                "El usuario es el único responsable de contar con los derechos o licencias necesarios " +
                    "para el contenido que reproduce y de cumplir la legislación de propiedad intelectual " +
                    "y derechos de autor de su país. El desarrollador no se hace responsable del uso " +
                    "indebido de la aplicación ni del contenido ofrecido por servidores de terceros, ni " +
                    "tiene relación alguna con dichos proveedores."
            ),
            Section(
                "Privacidad y datos",
                "Los datos de la cuenta (servidor, usuario y contraseña), favoritos, historial, PIN de " +
                    "control parental y preferencias se guardan solo en este dispositivo. La aplicación " +
                    "no recopila datos personales ni los envía a terceros: únicamente se comunica con el " +
                    "servidor IPTV configurado por el usuario. Al cerrar la sesión de un servidor se " +
                    "eliminan sus favoritos e historial."
            ),
            Section(
                "Términos de uso",
                "La aplicación se ofrece «tal cual», sin garantías de ningún tipo sobre la " +
                    "disponibilidad, calidad o continuidad del servicio de los servidores IPTV. Al usar " +
                    "Smart IPTV Player aceptas estos términos. Las marcas, logotipos y nombres de canales " +
                    "pertenecen a sus respectivos propietarios."
            ),
            Section(
                "Licencias de código abierto",
                "• AndroidX (AppCompat, Core, ConstraintLayout, RecyclerView, Leanback) — Apache License 2.0\n" +
                    "• AndroidX Media3 / ExoPlayer — Apache License 2.0\n" +
                    "• Kotlin y kotlinx.coroutines — Apache License 2.0\n" +
                    "• Retrofit, OkHttp y Gson — Apache License 2.0\n" +
                    "• Glide — BSD, MIT y Apache License 2.0"
            ),
            Section(
                "Derechos de autor",
                "© $year Smart IPTV Player. Desarrollado por Wilson C. Todos los derechos reservados."
            )
        )
    }

    /** Versión en texto plano (para diálogos). */
    fun fullText(): String = sections().joinToString("\n\n") { "${it.title.uppercase()}\n${it.body}" }
}
