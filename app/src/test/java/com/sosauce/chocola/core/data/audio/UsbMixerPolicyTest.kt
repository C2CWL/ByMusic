package com.sosauce.chocola.core.data.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UsbMixerPolicyTest {
    private val stereoPcm = UsbPcmFormat(2, 44100, 12)

    @Test fun requiresBitPerfectWithExactEncodingRateAndChannelMask() {
        val profiles = listOf(
            UsbMixerProfile("mixer", false, stereoPcm),
            UsbMixerProfile("rate", true, stereoPcm.copy(sampleRate = 48000)),
            UsbMixerProfile("channels", true, stereoPcm.copy(channelMask = 4)),
            UsbMixerProfile("encoding", true, stereoPcm.copy(encoding = 4)),
        )
        assertNull(exactUsbMixerProfile(stereoPcm, profiles))
        assertEquals("exact", exactUsbMixerProfile(stereoPcm, profiles + UsbMixerProfile("exact", true, stereoPcm)))
    }

    @Test fun unknownPreferencesDoNotEnableNativeOutput() {
        assertEquals(AudioOutputMode.SYSTEM, AudioOutputMode.parse(null))
        assertEquals(AudioOutputMode.SYSTEM, AudioOutputMode.parse("invalid"))
        assertEquals(AudioOutputMode.OBOE_USB_EXCLUSIVE, AudioOutputMode.parse("oboe_usb_exclusive"))
    }
}
