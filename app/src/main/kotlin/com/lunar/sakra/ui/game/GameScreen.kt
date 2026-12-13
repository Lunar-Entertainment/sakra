package com.lunar.sakra.ui.game

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lunar.sakra.engine.audio.SongTrack
import com.lunar.sakra.model.GameState
import com.lunar.sakra.model.PlayerAction
import com.lunar.sakra.model.RunPhase
import com.lunar.sakra.ui.GameViewModel
import com.lunar.sakra.ui.components.NeonOutlineButton
import com.lunar.sakra.ui.components.NeonPrimaryButton
import com.lunar.sakra.ui.components.PauseBarsIcon
import com.lunar.sakra.ui.components.ShieldHeartIcon
import com.lunar.sakra.ui.menu.PlayGamesHubDialog
import com.lunar.sakra.ui.theme.CyberBorder
import com.lunar.sakra.ui.theme.CyberCard
import com.lunar.sakra.ui.theme.DeepVoid
import com.lunar.sakra.ui.theme.NeonCyan
import com.lunar.sakra.ui.theme.NeonGold
import com.lunar.sakra.ui.theme.NeonMagenta
import com.lunar.sakra.ui.theme.NeonMint
import com.lunar.sakra.ui.theme.NeonRed
import com.lunar.sakra.ui.theme.TextMuted
import com.lunar.sakra.ui.theme.TextPrimary
import kotlin.math.roundToInt

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    startWave: Int,
    customPracticeBpm: Int?,
    onQuitToMenu: () -> Unit,
) {
  val state by viewModel.gameState.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val progress by viewModel.progress.collectAsStateWithLifecycle()
  val playGamesState by viewModel.playGamesState.collectAsStateWithLifecycle()
  val activity = LocalContext.current as? Activity

  var frameTick by remember { mutableLongStateOf(0L) }
  var showPlayGamesHub by remember { mutableStateOf(false) }

  LaunchedEffect(startWave, customPracticeBpm) {
    viewModel.startNewRun(
        startWave = startWave,
        customPracticeBpm = customPracticeBpm,
        isPracticeStage = customPracticeBpm != null,
    )
  }

  // Smooth 60/120fps monotonic frame loop
  LaunchedEffect(Unit) {
    var lastNanos = 0L
    while (true) {
      withFrameNanos { nanos ->
        if (lastNanos == 0L) lastNanos = nanos
        val dt = (nanos - lastNanos) / 1_000_000_000f
        lastNanos = nanos
        viewModel.updateCombatFrame(dt)
        frameTick = nanos
      }
    }
  }

  Box(modifier = Modifier.fillMaxSize().background(DeepVoid)) {
    Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
      // Top HUD
      CombatTopHud(
          state = state,
          onPauseClick = { viewModel.pauseCombat() },
      )

      // Center Arena Canvas
      ArenaCanvas(
          renderState = viewModel.renderState,
          archetype = state.archetype,
          frameTick = frameTick,
          controlMode = settings.controlMode,
          onSwipeAction = { action -> viewModel.onPlayerAction(action) },
          modifier = Modifier.fillMaxWidth().weight(1f),
      )

      // Bottom Thumb-Friendly Controls
      CombatControlsBar(
          onAction = { action -> viewModel.onPlayerAction(action) },
      )
    }

    // Overlays
    when (state.phase) {
      RunPhase.PLAYING -> Unit
      RunPhase.PAUSED -> {
        PauseOverlay(
            onResume = { viewModel.resumeCombat() },
            onRestart = {
              viewModel.startNewRun(
                  startWave = startWave,
                  customPracticeBpm = customPracticeBpm,
                  isPracticeStage = customPracticeBpm != null,
              )
            },
            onQuit = onQuitToMenu,
        )
      }
      RunPhase.MODIFIER_DRAFT -> {
        ModifierDraftOverlay(
            waveCleared = state.wave,
            choices = state.draftChoices,
            onSelectModifier = { mod -> viewModel.selectModifier(mod) },
        )
      }
      RunPhase.GAME_OVER -> {
        GameOverScreen(
            state = state,
            onRetry = {
              viewModel.startNewRun(
                  startWave = startWave,
                  customPracticeBpm = customPracticeBpm,
                  isPracticeStage = customPracticeBpm != null,
              )
            },
            onMainMenu = onQuitToMenu,
            onOpenLeaderboards = {
              viewModel.playUiClick()
              if (activity != null) {
                viewModel.playGames.showLeaderboards(activity) { showPlayGamesHub = true }
              } else {
                showPlayGamesHub = true
              }
            },
        )
      }
    }

    if (showPlayGamesHub) {
      PlayGamesHubDialog(
          playGamesState = playGamesState,
          progress = progress,
          onRequestSignIn = {
            if (activity != null) {
              viewModel.playGames.requestSignIn(activity) {}
            }
          },
          onDismiss = { showPlayGamesHub = false },
      )
    }
  }
}

@Composable
private fun CombatTopHud(
    state: GameState,
    onPauseClick: () -> Unit,
) {
  val enemyColor = Color(state.archetype.primaryColorHex)
  val hpFraction =
      if (state.enemyMaxHp > 0) (state.enemyHp.toFloat() / state.enemyMaxHp.toFloat()).coerceIn(0f, 1f)
      else 0f

  Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
      // Player HP Shields
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 0 until state.playerMaxHp) {
          ShieldHeartIcon(filled = i < state.playerHp, size = 22.dp)
        }
      }

      // Score & Combo
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = state.score.toString().padStart(5, '0'),
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
        )
        Text(
            text = if (state.combo > 0) "${state.combo}x COMBO" else "READY",
            color = if (state.combo >= 10) NeonGold else NeonMint,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
        )
      }

      // Pause Button
      Box(
          modifier =
              Modifier.size(40.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(CyberCard)
                  .border(1.2.dp, CyberBorder, RoundedCornerShape(10.dp))
                  .clickable(onClick = onPauseClick),
          contentAlignment = Alignment.Center,
      ) {
        PauseBarsIcon(color = NeonCyan, size = 18.dp)
      }
    }

    // Enemy Name, Wave, BPM & Health Bar
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
          text = "W${state.wave} // ${state.archetype.title}",
          color = enemyColor,
          fontSize = 12.sp,
          fontWeight = FontWeight.ExtraBold,
          fontFamily = FontFamily.Monospace,
      )
      Text(
          text = "♫ ${SongTrack.forArchetype(state.archetype).displayName} • ${state.effectiveBpm.roundToInt()} BPM",
          color = TextMuted,
          fontSize = 11.sp,
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Bold,
      )
    }

    Box(
        modifier =
            Modifier.fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(CyberCard)
                .border(1.dp, enemyColor.copy(alpha = 0.4f), RoundedCornerShape(5.dp)),
    ) {
      Box(
          modifier =
              Modifier.fillMaxHeight()
                  .fillMaxWidth(hpFraction)
                  .background(
                      Brush.horizontalGradient(
                          colors = listOf(enemyColor, enemyColor.copy(alpha = 0.7f)))),
      )
    }
  }
}

@Composable
private fun CombatControlsBar(
    onAction: (PlayerAction) -> Unit,
) {
  Row(
      modifier =
          Modifier.fillMaxWidth()
              .background(Color(0xFF070B16))
              .padding(horizontal = 14.dp, vertical = 14.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    ActionPadButton(
        label = "DODGE\nLEFT",
        subHint = "MAGENTA",
        accent = NeonMagenta,
        onClick = { onAction(PlayerAction.DODGE_LEFT) },
        modifier = Modifier.weight(1f),
    )
    ActionPadButton(
        label = "PARRY",
        subHint = "GOLD",
        accent = NeonGold,
        onClick = { onAction(PlayerAction.PARRY) },
        modifier = Modifier.weight(1.05f),
    )
    ActionPadButton(
        label = "DODGE\nRIGHT",
        subHint = "CYAN",
        accent = NeonCyan,
        onClick = { onAction(PlayerAction.DODGE_RIGHT) },
        modifier = Modifier.weight(1f),
    )
  }
}

@Composable
private fun ActionPadButton(
    label: String,
    subHint: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
  Box(
      modifier =
          modifier
              .height(76.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(
                  Brush.verticalGradient(
                      colors = listOf(accent.copy(alpha = 0.20f), CyberCard)))
              .border(1.8.dp, accent.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
              .clickable(onClick = onClick),
      contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
          text = label,
          color = TextPrimary,
          fontSize = 13.sp,
          fontWeight = FontWeight.Black,
          lineHeight = 16.sp,
          textAlign = TextAlign.Center,
          letterSpacing = 1.sp,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
          text = subHint,
          color = accent,
          fontSize = 9.sp,
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
private fun PauseOverlay(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onQuit: () -> Unit,
) {
  Box(
      modifier = Modifier.fillMaxSize().background(Color(0xCC04060D)),
      contentAlignment = Alignment.Center,
  ) {
    Column(
        modifier =
            Modifier.width(290.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(CyberCard)
                .border(1.5.dp, NeonCyan.copy(alpha = 0.75f), RoundedCornerShape(20.dp))
                .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
          text = "PAUSED",
          color = NeonCyan,
          fontSize = 24.sp,
          fontWeight = FontWeight.Black,
          letterSpacing = 3.sp,
      )
      Spacer(modifier = Modifier.height(4.dp))
      NeonPrimaryButton(
          text = "RESUME",
          accent = NeonCyan,
          onClick = onResume,
          modifier = Modifier.fillMaxWidth(),
      )
      NeonOutlineButton(
          text = "RESTART",
          accent = NeonGold,
          onClick = onRestart,
          modifier = Modifier.fillMaxWidth(),
      )
      NeonOutlineButton(
          text = "QUIT TO MENU",
          accent = NeonRed,
          onClick = onQuit,
          modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}
