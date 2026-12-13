package com.lunar.sakra.engine.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Tactile feedback controller using Android VibrationEffect predefined effects on API 29+. */
class HapticsController(context: Context) {

  @Volatile var enabled: Boolean = true

  @Suppress("DEPRECATION")
  private val vibrator: Vibrator? =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)
            ?.defaultVibrator
      } else {
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      }

  fun tick() {
    triggerPredefinedOrOneShot(
        predefinedId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.EFFECT_TICK else 0,
        fallbackMs = 12L,
        fallbackAmplitude = 85,
    )
  }

  fun click() {
    triggerPredefinedOrOneShot(
        predefinedId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.EFFECT_CLICK else 0,
        fallbackMs = 22L,
        fallbackAmplitude = 150,
    )
  }

  fun heavyClick() {
    triggerPredefinedOrOneShot(
        predefinedId =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.EFFECT_HEAVY_CLICK else 0,
        fallbackMs = 45L,
        fallbackAmplitude = 255,
    )
  }

  @Suppress("DEPRECATION")
  private fun triggerPredefinedOrOneShot(
      predefinedId: Int,
      fallbackMs: Long,
      fallbackAmplitude: Int,
  ) {
    if (!enabled) return
    val vib = vibrator ?: return
    if (!vib.hasVibrator()) return
    runCatching {
      when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
          vib.vibrate(VibrationEffect.createPredefined(predefinedId))
        }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
          vib.vibrate(VibrationEffect.createOneShot(fallbackMs, fallbackAmplitude))
        }
        else -> {
          vib.vibrate(fallbackMs)
        }
      }
    }
  }
}
