package com.lunar.sakra.model

enum class RunPhase {
  PLAYING,
  PAUSED,
  MODIFIER_DRAFT,
  GAME_OVER,
}

/** Observable HUD & screen state exposed to Jetpack Compose via StateFlow. */
data class GameState(
    val phase: RunPhase = RunPhase.PLAYING,
    val wave: Int = 1,
    val archetype: EnemyArchetype = EnemyArchetype.METRONOME,
    val effectiveBpm: Float = 105f,
    val playerHp: Int = 4,
    val playerMaxHp: Int = 4,
    val enemyHp: Int = 110,
    val enemyMaxHp: Int = 110,
    val score: Int = 0,
    val isNewBest: Boolean = false,
    val combo: Int = 0,
    val maxCombo: Int = 0,
    val perfectCount: Int = 0,
    val goodCount: Int = 0,
    val missCount: Int = 0,
    val activeModifiers: List<Modifier> = emptyList(),
    val draftChoices: List<Modifier> = emptyList(),
    val isPracticeStage: Boolean = false,
)
