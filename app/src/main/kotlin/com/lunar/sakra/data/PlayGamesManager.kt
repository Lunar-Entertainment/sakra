package com.lunar.sakra.data

import android.app.Activity
import android.content.Context
import androidx.annotation.StringRes
import com.google.android.gms.games.PlayGames
import com.google.android.gms.games.PlayGamesSdk
import com.lunar.sakra.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PlayAchievement(
    val key: String,
    @param:StringRes val resId: Int,
    val title: String,
    val description: String,
) {
  FIRST_PARRY(
      key = "first_parry",
      resId = R.string.achievement_first_parry,
      title = "First Deflection",
      description = "Land your first Gold Heavy Parry in combat.",
  ),
  NEON_RONIN_CLEARED(
      key = "neon_ronin_cleared",
      resId = R.string.achievement_neon_ronin,
      title = "Ronin Down",
      description = "Defeat Wave 2 — Neon Ronin.",
  ),
  SYNCOPATOR_CLEARED(
      key = "syncopator_cleared",
      resId = R.string.achievement_syncopator,
      title = "Off-Beat Master",
      description = "Defeat Wave 3 — Syncopator.",
  ),
  APEX_BREAKER(
      key = "apex_breaker",
      resId = R.string.achievement_apex_breaker,
      title = "Apex Breaker",
      description = "Defeat Wave 4 — Apex Pulse and unlock Endless Overdrive.",
  ),
  COMBO_30(
      key = "combo_30",
      resId = R.string.achievement_combo_30,
      title = "Flow State",
      description = "Reach a 30x combo streak in a single run.",
  ),
  CODEX_HUNTER(
      key = "codex_hunter",
      resId = R.string.achievement_codex_hunter,
      title = "Codex Collector",
      description = "Discover at least 6 roguelite modifiers.",
  ),
}

data class PlayGamesUiState(
    val isAuthenticated: Boolean = false,
    val playerDisplayName: String? = null,
    val isCloudConfigured: Boolean = false,
    val statusSubtitle: String = "Checking Play Games...",
)

/**
 * Google Play Games Services v2 integration.
 * Handles sign-in, player profile loading, leaderboard score submission, achievement unlocks,
 * and launches native Play Games UI overlays when configured, or falls back cleanly to the
 * built-in Play Games Hub when running offline or with the placeholder Play Console App ID.
 */
class PlayGamesManager(private val context: Context) {

  private val _uiState = MutableStateFlow(PlayGamesUiState())
  val uiState: StateFlow<PlayGamesUiState> = _uiState.asStateFlow()

  private val isAppIdConfigured: Boolean
    get() = context.getString(R.string.game_services_project_id) != PLACEHOLDER_APP_ID

  init {
    val configured = isAppIdConfigured
    _uiState.value =
        PlayGamesUiState(
            isAuthenticated = false,
            playerDisplayName = null,
            isCloudConfigured = configured,
            statusSubtitle =
                if (configured) "Connecting to Play Games..."
                else "Local Mode (Set Play Console App ID for Cloud Sync)",
        )
  }

  fun initializeSdk() {
    runCatching { PlayGamesSdk.initialize(context) }
  }

  fun checkAndRefreshAuth(activity: Activity) {
    val configured = isAppIdConfigured
    if (!configured) {
      _uiState.value =
          PlayGamesUiState(
              isAuthenticated = false,
              playerDisplayName = null,
              isCloudConfigured = false,
              statusSubtitle = "Local Play Hub Active",
          )
      return
    }

    runCatching {
          val signInClient = PlayGames.getGamesSignInClient(activity)
          signInClient.isAuthenticated
              .addOnSuccessListener { result ->
                if (result.isAuthenticated) {
                  fetchCurrentPlayer(activity)
                } else {
                  _uiState.value =
                      PlayGamesUiState(
                          isAuthenticated = false,
                          playerDisplayName = null,
                          isCloudConfigured = true,
                          statusSubtitle = "Tap to Sign In with Play Games",
                      )
                }
              }
              .addOnFailureListener {
                _uiState.value =
                    PlayGamesUiState(
                        isAuthenticated = false,
                        playerDisplayName = null,
                        isCloudConfigured = true,
                        statusSubtitle = "Play Games Unavailable",
                    )
              }
        }
        .onFailure {
          _uiState.value =
              PlayGamesUiState(
                  isAuthenticated = false,
                  playerDisplayName = null,
                  isCloudConfigured = configured,
                  statusSubtitle = "Play Games Unavailable",
              )
        }
  }

  fun requestSignIn(activity: Activity, onFallbackHub: () -> Unit) {
    if (!isAppIdConfigured) {
      onFallbackHub()
      return
    }
    runCatching {
          PlayGames.getGamesSignInClient(activity)
              .signIn()
              .addOnSuccessListener { result ->
                if (result.isAuthenticated) {
                  fetchCurrentPlayer(activity)
                } else {
                  onFallbackHub()
                }
              }
              .addOnFailureListener { onFallbackHub() }
        }
        .onFailure { onFallbackHub() }
  }

  private fun fetchCurrentPlayer(activity: Activity) {
    runCatching {
      PlayGames.getPlayersClient(activity)
          .currentPlayer
          .addOnSuccessListener { player ->
            _uiState.value =
                PlayGamesUiState(
                    isAuthenticated = true,
                    playerDisplayName = player.displayName,
                    isCloudConfigured = true,
                    statusSubtitle = "Signed in as ${player.displayName}",
                )
          }
          .addOnFailureListener {
            _uiState.value =
                PlayGamesUiState(
                    isAuthenticated = true,
                    playerDisplayName = "Runner",
                    isCloudConfigured = true,
                    statusSubtitle = "Play Games Connected",
                )
          }
    }
  }

  fun submitScoreAndWave(activity: Activity?, score: Int, wave: Int) {
    if (activity == null || !isAppIdConfigured || !_uiState.value.isAuthenticated) return
    runCatching {
      val client = PlayGames.getLeaderboardsClient(activity)
      if (score > 0) {
        client.submitScore(context.getString(R.string.leaderboard_high_score), score.toLong())
      }
      if (wave > 0) {
        client.submitScore(context.getString(R.string.leaderboard_best_wave), wave.toLong())
      }
    }
  }

  fun unlockAchievement(
      activity: Activity?,
      achievement: PlayAchievement,
      onLocalUnlock: (String) -> Unit,
  ) {
    onLocalUnlock(achievement.key)
    if (activity == null || !isAppIdConfigured || !_uiState.value.isAuthenticated) return
    runCatching {
      PlayGames.getAchievementsClient(activity).unlock(context.getString(achievement.resId))
    }
  }

  fun showLeaderboards(activity: Activity, onShowLocalHub: () -> Unit) {
    if (!isAppIdConfigured || !_uiState.value.isAuthenticated) {
      onShowLocalHub()
      return
    }
    runCatching {
          PlayGames.getLeaderboardsClient(activity)
              .allLeaderboardsIntent
              .addOnSuccessListener { intent -> activity.startActivityForResult(intent, RC_PLAY_GAMES) }
              .addOnFailureListener { onShowLocalHub() }
        }
        .onFailure { onShowLocalHub() }
  }

  fun showAchievements(activity: Activity, onShowLocalHub: () -> Unit) {
    if (!isAppIdConfigured || !_uiState.value.isAuthenticated) {
      onShowLocalHub()
      return
    }
    runCatching {
          PlayGames.getAchievementsClient(activity)
              .achievementsIntent
              .addOnSuccessListener { intent -> activity.startActivityForResult(intent, RC_PLAY_GAMES) }
              .addOnFailureListener { onShowLocalHub() }
        }
        .onFailure { onShowLocalHub() }
  }

  companion object {
    private const val PLACEHOLDER_APP_ID = "000000000000"
    private const val RC_PLAY_GAMES = 9001
  }
}
