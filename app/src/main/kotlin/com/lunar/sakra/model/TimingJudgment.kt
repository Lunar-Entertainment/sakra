package com.lunar.sakra.model

/** Timing evaluation outcome for player inputs and resolved enemy beats. */
enum class TimingJudgment(val label: String, val colorHex: Long) {
  PERFECT("PERFECT!", 0xFF00F0FF),
  PARRY("PARRY!", 0xFFFFD000),
  GOOD("GOOD", 0xFF00FF9D),
  FEINT_READ("FEINT!", 0xFFB537F2),
  MISS("MISS", 0xFFFF2A54),
}
