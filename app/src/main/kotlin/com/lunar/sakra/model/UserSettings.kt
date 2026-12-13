package com.lunar.sakra.model

enum class ControlMode {
  BUTTONS_AND_SWIPE,
  BUTTONS_ONLY,
}

data class UserSettings(
    val latencyOffsetMs: Int = 0,
    val masterVolume: Float = 0.85f,
    val musicVolume: Float = 0.75f,
    val sfxVolume: Float = 0.95f,
    val hapticsEnabled: Boolean = true,
    val controlMode: ControlMode = ControlMode.BUTTONS_AND_SWIPE,
    val menuBeatBgEnabled: Boolean = true,
    val isMuted: Boolean = false,
)

data class PlayerProgress(
    val bestScore: Int = 0,
    val highestWave: Int = 1,
    val unlockedStageMax: Int = 1,
    val discoveredModifiers: Set<String> = emptySet(),
    val unlockedAchievements: Set<String> = emptySet(),
)
