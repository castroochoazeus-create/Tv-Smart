package com.example.tvsmart.xtream.model

/**
 * A saved Xtream Codes account. The app can keep several of these and switch between them;
 * favorites/history are isolated using [id].
 *
 * The empty id is reserved for the account migrated from the old single-account storage,
 * so existing favorites keep working after the update.
 */
data class XtreamServerProfile(
    val id: String,
    val serverUrl: String,
    val username: String,
    val password: String,
    val expDate: String? = null,
    val status: String? = null,
    val maxConnections: String? = null,
    val activeConnections: String? = null
) {
    fun toCredentials(): XtreamCredentials = XtreamCredentials(serverUrl, username, password)

    val displayName: String
        get() {
            val host = serverUrl
                .trimEnd('/')
                .removePrefix("http://")
                .removePrefix("https://")
            return "$username · $host"
        }
}
