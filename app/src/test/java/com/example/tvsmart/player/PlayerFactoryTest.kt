package com.example.tvsmart.player

import androidx.media3.common.MimeTypes
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerFactoryTest {

    @Test
    fun buildPreferredVideoMimeTypes_prioritizesHevcWhenSupportedOrSoftwareAllowed() {
        assertArrayEquals(
            arrayOf(MimeTypes.VIDEO_H265, MimeTypes.VIDEO_H264),
            PlayerFactory.buildPreferredVideoMimeTypes(
                preferHevc = true,
                hwDecode = true,
                hasHardwareHevc = true
            )
        )
        assertArrayEquals(
            arrayOf(MimeTypes.VIDEO_H265, MimeTypes.VIDEO_H264),
            PlayerFactory.buildPreferredVideoMimeTypes(
                preferHevc = true,
                hwDecode = false,
                hasHardwareHevc = false
            )
        )
    }

    @Test
    fun buildPreferredVideoMimeTypes_fallsBackToH264WhenHardwareHevcUnavailableOrDisabled() {
        assertArrayEquals(
            arrayOf(MimeTypes.VIDEO_H264),
            PlayerFactory.buildPreferredVideoMimeTypes(
                preferHevc = true,
                hwDecode = true,
                hasHardwareHevc = false
            )
        )
        assertArrayEquals(
            arrayOf(MimeTypes.VIDEO_H264),
            PlayerFactory.buildPreferredVideoMimeTypes(
                preferHevc = false,
                hwDecode = true,
                hasHardwareHevc = true
            )
        )
    }

    @Test
    fun isSoftwareCodec_distinguishesHardwareFromSoftwareDecoders() {
        assertTrue(PlayerFactory.isSoftwareCodec("OMX.google.hevc.decoder"))
        assertTrue(PlayerFactory.isSoftwareCodec("c2.android.hevc.decoder"))
        assertTrue(PlayerFactory.isSoftwareCodec("OMX.vendor.hevc.sw.decoder"))
        assertTrue(PlayerFactory.isSoftwareCodec("custom.decoder", isSoftwareOnly = true))

        assertFalse(PlayerFactory.isSoftwareCodec("OMX.amlogic.hevc.decoder.awesome"))
        assertFalse(PlayerFactory.isSoftwareCodec("c2.mtk.hevc.decoder"))
        assertFalse(PlayerFactory.isSoftwareCodec("OMX.qcom.video.decoder.hevc"))
    }

    @Test
    fun codecLabel_mapsVideoMimeTypesAndCodecStrings() {
        assertEquals("H.265", TrackUtils.codecLabel(MimeTypes.VIDEO_H265))
        assertEquals("H.265", TrackUtils.codecLabel("hvc1.1.6.L120.90"))
        assertEquals("H.264", TrackUtils.codecLabel(MimeTypes.VIDEO_H264))
        assertEquals("H.264", TrackUtils.codecLabel("avc1.640028"))
        assertEquals("AV1", TrackUtils.codecLabel(MimeTypes.VIDEO_AV1))
        assertEquals("VP9", TrackUtils.codecLabel(MimeTypes.VIDEO_VP9))
        assertNull(TrackUtils.codecLabel(null))
    }
}
