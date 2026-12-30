package com.example.tvsmart.epg

import com.example.tvsmart.epg.model.EpgProgramItem
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

object XmltvParser {

    private val dateFormats = listOf(
        SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US),
        SimpleDateFormat("yyyyMMddHHmmss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
    )

    /**
     * @param wantedChannels si no es null, solo se guardan esos canales (ahorra mucha memoria).
     * @param fromMs / toMs ventana de tiempo a conservar.
     */
    fun parse(
        inputStream: InputStream,
        wantedChannels: Set<String>? = null,
        fromMs: Long = Long.MIN_VALUE,
        toMs: Long = Long.MAX_VALUE
    ): Map<String, List<EpgProgramItem>> {
        val result = mutableMapOf<String, MutableList<EpgProgramItem>>()

        try {
            val factory = XmlPullParserFactory.newInstance()
            factory.isNamespaceAware = false
            val parser = factory.newPullParser()
            parser.setInput(inputStream, "UTF-8")

            var eventType = parser.eventType
            var currentChannelId: String? = null
            var currentStartEpoch: Long = 0
            var currentEndEpoch: Long = 0
            var currentTitle = ""
            var currentDesc: String? = null

            while (eventType != XmlPullParser.END_DOCUMENT) {
                val tagName = parser.name

                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        when (tagName.lowercase(Locale.ROOT)) {
                            "programme" -> {
                                val channelAttr = (parser.getAttributeValue(null, "channel") ?: "").trim()
                                currentTitle = ""
                                currentDesc = null
                                if (wantedChannels != null && channelAttr !in wantedChannels) {
                                    currentChannelId = null
                                } else {
                                    val startAttr = parser.getAttributeValue(null, "start") ?: ""
                                    val stopAttr = parser.getAttributeValue(null, "stop") ?: ""
                                    currentChannelId = channelAttr
                                    currentStartEpoch = parseDate(startAttr)
                                    currentEndEpoch = parseDate(stopAttr)
                                    if (currentEndEpoch < fromMs || currentStartEpoch > toMs) {
                                        currentChannelId = null
                                    }
                                }
                            }
                            "title" -> {
                                if (currentChannelId != null && currentTitle.isEmpty()) {
                                    currentTitle = parser.nextText().trim()
                                }
                            }
                            "desc" -> {
                                if (currentChannelId != null && currentDesc == null) {
                                    currentDesc = parser.nextText().trim()
                                }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (tagName.equals("programme", ignoreCase = true) && !currentChannelId.isNullOrBlank()) {
                            if (currentTitle.isNotBlank() && currentStartEpoch > 0 && currentEndEpoch > currentStartEpoch) {
                                val item = EpgProgramItem(
                                    channelId = currentChannelId!!,
                                    title = currentTitle,
                                    description = currentDesc,
                                    startTimeEpoch = currentStartEpoch,
                                    endTimeEpoch = currentEndEpoch
                                )
                                result.getOrPut(currentChannelId) { mutableListOf() }.add(item)
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (_: Exception) {}

        // Sort each channel's programmes chronologically
        result.values.forEach { list ->
            list.sortBy { it.startTimeEpoch }
        }

        return result
    }

    private fun parseDate(dateStr: String): Long {
        if (dateStr.isBlank()) return 0L
        for (format in dateFormats) {
            try {
                val parsed = format.parse(dateStr.trim())
                if (parsed != null) return parsed.time
            } catch (_: Exception) {}
        }
        return 0L
    }
}
