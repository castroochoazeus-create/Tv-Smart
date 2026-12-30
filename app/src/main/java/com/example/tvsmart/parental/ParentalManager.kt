package com.example.tvsmart.parental

import android.content.Context
import android.content.SharedPreferences

/**
 * Manages parental control settings:
 * - Enable/disable parental lock
 * - PIN storage (hashed)
 * - Kids mode flag
 * - Age rating threshold
 */
object ParentalManager {

    private const val PREFS_NAME = "parental_prefs"
    private const val KEY_ENABLED = "parental_enabled"
    private const val KEY_PIN_HASH = "parental_pin_hash"
    private const val KEY_KIDS_MODE = "kids_mode"
    private const val KEY_AGE_RATING = "age_rating"
    private const val DEFAULT_PIN = "1234"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun isKidsModeOn(context: Context): Boolean =
        prefs(context).getBoolean(KEY_KIDS_MODE, false)

    fun setKidsMode(context: Context, on: Boolean) {
        prefs(context).edit().putBoolean(KEY_KIDS_MODE, on).apply()
    }

    fun getAgeRating(context: Context): String =
        prefs(context).getString(KEY_AGE_RATING, "PG-13") ?: "PG-13"

    fun setAgeRating(context: Context, rating: String) {
        prefs(context).edit().putString(KEY_AGE_RATING, rating).apply()
    }

    fun verifyPin(context: Context, inputPin: String): Boolean {
        val storedHash = prefs(context).getString(KEY_PIN_HASH, hashPin(DEFAULT_PIN))
        return hashPin(inputPin) == storedHash
    }

    fun setPin(context: Context, newPin: String) {
        prefs(context).edit().putString(KEY_PIN_HASH, hashPin(newPin)).apply()
    }

    fun hasCustomPin(context: Context): Boolean =
        prefs(context).contains(KEY_PIN_HASH)

    private fun hashPin(pin: String): String {
        // Simple SHA-256 hash
        return try {
            val md = java.security.MessageDigest.getInstance("SHA-256")
            val bytes = md.digest(pin.toByteArray())
            bytes.joinToString("") { "%02x".format(it) }
        } catch (e: Exception) {
            pin // fallback (plain text) if digest unavailable
        }
    }

    /** Age rating constants */
    val AGE_RATINGS = listOf("G", "PG", "PG-13", "R", "NC-17", "Sin restricción")

    /** Se pone en true cuando el usuario ingresa el PIN correcto (dura hasta cerrar la app). */
    @Volatile
    var sessionUnlocked: Boolean = false

    private val ADULT_KEYWORDS = listOf(
        "adult", "xxx", "+18", "18+", "porn", "erotic", "erótic", "sexy", "playboy", "hot club", "for adults"
    )

    private val KIDS_KEYWORDS = listOf(
        "kid", "infantil", "niños", "ninos", "niñ", "children", "child", "cartoon", "caricatura",
        "dibujo", "animad", "animation", "disney", "nick", "junior", "baby", "bebé", "familia", "family"
    )

    private val ANIME_KEYWORDS = listOf("anime", "manga", "otaku", "crunchyroll")

    fun isAdultName(name: String?): Boolean {
        val n = name?.lowercase() ?: return false
        return ADULT_KEYWORDS.any { n.contains(it) }
    }

    fun isKidsName(name: String?): Boolean {
        val n = name?.lowercase() ?: return false
        return KIDS_KEYWORDS.any { n.contains(it) } && !isAdultName(name)
    }

    fun isAnimeName(name: String?): Boolean {
        val n = name?.lowercase() ?: return false
        return ANIME_KEYWORDS.any { n.contains(it) }
    }

    /**
     * Contenido para adultos bloqueado: control parental activo y clasificación máxima inferior a
     * NC-17 ("Sin restricción" y "NC-17" permiten el contenido adulto).
     */
    fun isAdultBlocked(context: Context): Boolean {
        if (isKidsModeOn(context)) return true
        if (!isEnabled(context)) return false
        val idx = AGE_RATINGS.indexOf(getAgeRating(context))
        return idx in 0 until AGE_RATINGS.indexOf("NC-17")
    }

    /** true si la categoría necesita PIN antes de abrirse. */
    fun requiresPin(context: Context, categoryName: String?): Boolean =
        isAdultName(categoryName) && isAdultBlocked(context) && !sessionUnlocked
}
