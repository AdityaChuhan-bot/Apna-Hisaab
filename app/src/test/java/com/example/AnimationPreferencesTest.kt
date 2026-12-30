package com.example

import com.example.data.local.AnimationPreferences
import com.example.data.local.AnimationSpeed
import com.example.data.local.AnimationStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimationPreferencesTest {

    @Test
    fun masterOff_disablesAllMotionAndZeroesDurations() {
        val prefs = AnimationPreferences(
            animationsEnabled = false,
            style = AnimationStyle.GLASS_MORPH,
            speed = AnimationSpeed.SLOW,
            reduceMotion = false
        )

        assertFalse(prefs.allowEssentialMotion)
        assertFalse(prefs.allowDecorativeMotion)
        assertEquals(0, prefs.duration(300, essential = true))
        assertEquals(0, prefs.duration(820, essential = false))
    }

    @Test
    fun reduceMotion_keepsEssentialShortAndDisablesDecorative() {
        val prefs = AnimationPreferences(
            animationsEnabled = true,
            style = AnimationStyle.SLIDE,
            speed = AnimationSpeed.NORMAL,
            reduceMotion = true
        )

        assertTrue(prefs.allowEssentialMotion)
        assertFalse(prefs.allowDecorativeMotion)
        assertEquals(0, prefs.duration(820, essential = false))
        val essentialMs = prefs.duration(260, essential = true)
        assertTrue("Expected short essential duration in 50..140ms, got $essentialMs", essentialMs in 50..140)
        assertTrue(prefs.damping(0.5f) >= 0.95f)
    }

    @Test
    fun animationSpeed_scalesDurationAndStiffnessPredictably() {
        val slow = AnimationPreferences(speed = AnimationSpeed.SLOW)
        val normal = AnimationPreferences(speed = AnimationSpeed.NORMAL)
        val fast = AnimationPreferences(speed = AnimationSpeed.FAST)

        assertTrue(slow.duration(300) > normal.duration(300))
        assertTrue(normal.duration(300) > fast.duration(300))
        assertTrue(slow.stiffness(300f) < normal.stiffness(300f))
        assertTrue(normal.stiffness(300f) < fast.stiffness(300f))
    }
}
