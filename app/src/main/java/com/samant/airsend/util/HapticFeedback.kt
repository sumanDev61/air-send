package com.samant.airsend.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat

/**
 * Utility class for haptic feedback
 * Provides iOS-like haptic feedback patterns
 */
object HapticFeedback {
    private const val LIGHT_IMPACT_DURATION = 10L // milliseconds
    private const val MEDIUM_IMPACT_DURATION = 20L
    private const val HEAVY_IMPACT_DURATION = 30L

    /**
     * Light impact haptic feedback (for device taps)
     */
    fun lightImpact(context: Context) {
        vibrate(context, LIGHT_IMPACT_DURATION)
    }

    /**
     * Medium impact haptic feedback (for connections)
     */
    fun mediumImpact(context: Context) {
        vibrate(context, MEDIUM_IMPACT_DURATION)
    }

    /**
     * Heavy impact haptic feedback (for completion)
     */
    fun heavyImpact(context: Context) {
        vibrate(context, HEAVY_IMPACT_DURATION)
    }

    /**
     * Success haptic pattern (completion)
     */
    fun success(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val vibrator = getVibrator(context) ?: return
            val effect = VibrationEffect.createWaveform(
                longArrayOf(0, 30, 50, 30),
                -1
            )
            vibrator.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            vibrator?.vibrate(100)
        }
    }

    /**
     * Error haptic pattern
     */
    fun error(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val vibrator = getVibrator(context) ?: return
            val effect = VibrationEffect.createWaveform(
                longArrayOf(0, 50, 100, 50),
                -1
            )
            vibrator.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            vibrator?.vibrate(200)
        }
    }

    /**
     * Selection haptic feedback
     */
    fun selection(context: Context) {
        lightImpact(context)
    }

    private fun vibrate(context: Context, duration: Long) {
        val vibrator = getVibrator(context) ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE)
            vibrator.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(duration)
        }
    }

    @Suppress("DEPRECATION")
    private fun getVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = ContextCompat.getSystemService(context, VibratorManager::class.java)
            vibratorManager?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
