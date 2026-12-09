package io.github.pierorivera1.dinogym.timer

import android.media.AudioManager
import org.junit.Assert.assertEquals
import org.junit.Test

/** The in-app "rest over" alert follows the ringer mode and the "rest over" channel (decision 125). */
class RestAlertPlanTest {
    private fun plan(ringerMode: Int, channelOn: Boolean = true, sound: Boolean = true, vibrates: Boolean = true) =
        RestAlertPlan.of(ringerMode, channelOn, sound, vibrates)

    @Test
    fun `ringer on sounds and vibrates`() {
        assertEquals(RestAlertPlan(sound = true, vibrate = true), plan(AudioManager.RINGER_MODE_NORMAL))
    }

    @Test
    fun `vibrate mode only vibrates`() {
        assertEquals(RestAlertPlan(sound = false, vibrate = true), plan(AudioManager.RINGER_MODE_VIBRATE))
    }

    @Test
    fun `silent mode does nothing`() {
        assertEquals(RestAlertPlan(sound = false, vibrate = false), plan(AudioManager.RINGER_MODE_SILENT))
    }

    @Test
    fun `a blocked channel does nothing`() {
        assertEquals(RestAlertPlan(sound = false, vibrate = false), plan(AudioManager.RINGER_MODE_NORMAL, channelOn = false))
    }

    @Test
    fun `the channel's own sound and vibration settings apply`() {
        assertEquals(RestAlertPlan(sound = false, vibrate = true), plan(AudioManager.RINGER_MODE_NORMAL, sound = false))
        assertEquals(RestAlertPlan(sound = true, vibrate = false), plan(AudioManager.RINGER_MODE_NORMAL, vibrates = false))
        assertEquals(RestAlertPlan(sound = false, vibrate = false), plan(AudioManager.RINGER_MODE_VIBRATE, vibrates = false))
    }
}
