package com.lunar.sakra.ui.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.lunar.sakra.data.PlayAchievement
import com.lunar.sakra.data.PlayGamesUiState
import com.lunar.sakra.model.PlayerProgress
import com.lunar.sakra.ui.components.MedalIcon
import com.lunar.sakra.ui.components.NeonOutlineButton
import com.lunar.sakra.ui.components.NeonPrimaryButton
import com.lunar.sakra.ui.components.TrophyIcon
import com.lunar.sakra.ui.theme.CyberBorder
import com.lunar.sakra.ui.theme.CyberCard
import com.lunar.sakra.ui.theme.DeepVoid
import com.lunar.sakra.ui.theme.NeonCyan
import com.lunar.sakra.ui.theme.NeonGold
import com.lunar.sakra.ui.theme.NeonMint
import com.lunar.sakra.ui.theme.TextMuted
import com.lunar.sakra.ui.theme.TextPrimary

@Composable
fun PlayGamesHubDialog(
    playGamesState: PlayGamesUiState,
    progress: PlayerProgress,
    onRequestSignIn: () -> Unit,
    onDismiss: () -> Unit,
) {
  Dialog(onDismissRequest = onDismiss) {
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(DeepVoid)
                .border(1.5.dp, NeonCyan.copy(alpha = 0.75f), RoundedCornerShape(20.dp))
                .padding(18.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        TrophyIcon(color = NeonGold, size = 24.dp)
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "PLAY GAMES HUB",
            color = TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.6.sp,
        )
      }

      Spacer(modifier = Modifier.height(6.dp))
      Text(
          text = playGamesState.statusSubtitle,
          color = if (playGamesState.isAuthenticated) NeonMint else TextMuted,
          fontSize = 12.sp,
          fontFamily = FontFamily.Monospace,
      )

      if (playGamesState.isCloudConfigured && !playGamesState.isAuthenticated) {
        Spacer(modifier = Modifier.height(10.dp))
        NeonOutlineButton(
            text = "SIGN IN WITH PLAY GAMES",
            accent = NeonMint,
            onClick = onRequestSignIn,
            modifier = Modifier.fillMaxWidth(),
        )
      }

      Spacer(modifier = Modifier.height(14.dp))
      Text(
          text = "LEADERBOARDS",
          color = NeonCyan,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 1.5.sp,
      )
      Spacer(modifier = Modifier.height(6.dp))

      Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        StatTile(
            label = "HIGH SCORE",
            value = progress.bestScore.toString(),
            accent = NeonCyan,
            modifier = Modifier.weight(1f),
        )
        StatTile(
            label = "BEST WAVE",
            value = "W${progress.highestWave}",
            accent = NeonGold,
            modifier = Modifier.weight(1f),
        )
      }

      Spacer(modifier = Modifier.height(14.dp))
      Text(
          text = "ACHIEVEMENTS (${progress.unlockedAchievements.size}/${PlayAchievement.entries.size})",
          color = NeonGold,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 1.5.sp,
      )
      Spacer(modifier = Modifier.height(6.dp))

      LazyColumn(
          modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(PlayAchievement.entries) { ach ->
          val unlocked = ach.key in progress.unlockedAchievements
          Row(
              modifier =
                  Modifier.fillMaxWidth()
                      .clip(RoundedCornerShape(12.dp))
                      .background(CyberCard)
                      .border(
                          1.dp,
                          if (unlocked) NeonMint.copy(alpha = 0.7f) else CyberBorder,
                          RoundedCornerShape(12.dp),
                      )
                      .padding(10.dp),
              verticalAlignment = Alignment.CenterVertically,
          ) {
            MedalIcon(color = if (unlocked) NeonMint else TextMuted.copy(alpha = 0.4f), size = 22.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                  text = ach.title,
                  color = if (unlocked) TextPrimary else TextMuted,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
              )
              Text(
                  text = ach.description,
                  color = TextMuted,
                  fontSize = 11.sp,
              )
            }
            Text(
                text = if (unlocked) "UNLOCKED" else "LOCKED",
                color = if (unlocked) NeonMint else TextMuted.copy(alpha = 0.6f),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
      NeonPrimaryButton(
          text = "CLOSE",
          accent = NeonCyan,
          onClick = onDismiss,
          modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@Composable
private fun StatTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
  Box(
      modifier =
          modifier
              .clip(RoundedCornerShape(12.dp))
              .background(CyberCard)
              .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
              .padding(10.dp),
  ) {
    Column {
      Text(text = label, color = TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
      Spacer(modifier = Modifier.height(2.dp))
      Text(
          text = value,
          color = accent,
          fontSize = 20.sp,
          fontWeight = FontWeight.Black,
          fontFamily = FontFamily.Monospace,
      )
    }
  }
}
