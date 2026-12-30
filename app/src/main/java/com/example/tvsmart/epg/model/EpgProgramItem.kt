package com.example.tvsmart.epg.model

import java.io.Serializable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class EpgProgramItem(
    val channelId: String,
    val title: String,
    val description: String? = null,
    val startTimeEpoch: Long, // in millis
    val endTimeEpoch: Long   // in millis
) : Serializable {

    val isCurrent: Boolean
        get() {
            val now = System.currentTimeMillis()
            return now in startTimeEpoch..endTimeEpoch
        }

    val isPast: Boolean
        get() = System.currentTimeMillis() > endTimeEpoch

    val isFuture: Boolean
        get() = System.currentTimeMillis() < startTimeEpoch

    val progressPercent: Int
        get() {
            val now = System.currentTimeMillis()
            if (now < startTimeEpoch) return 0
            if (now >= endTimeEpoch) return 100
            val duration = endTimeEpoch - startTimeEpoch
            if (duration <= 0) return 0
            return (((now - startTimeEpoch) * 100) / duration).toInt().coerceIn(0, 100)
        }

    val formattedTimeRange: String
        get() {
            val sdf = SimpleDateFormat(timePattern, Locale.getDefault())
            return "${sdf.format(Date(startTimeEpoch))} - ${sdf.format(Date(endTimeEpoch))}"
        }

    companion object {
        /** Formato de hora (12h/24h) elegido en Ajustes > Apariencia. */
        @Volatile
        var timePattern: String = "hh:mm a"
    }
}
