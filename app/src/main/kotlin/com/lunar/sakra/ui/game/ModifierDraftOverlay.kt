package com.lunar.sakra.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lunar.sakra.model.Modifier as GameModifier
import com.lunar.sakra.ui.components.ModifierEmblemIcon
import com.lunar.sakra.ui.components.NeonPanel
import com.lunar.sakra.ui.theme.NeonGold
import com.lunar.sakra.ui.theme.NeonMint
import com.lunar.sakra.ui.theme.TextMuted
import com.lunar.sakra.ui.theme.TextPrimary

@Composable
fun ModifierDraftOverlay(
    waveCleared: Int,
    choices: List<GameModifier>,
    onSelectModifier: (GameModifier) -> Unit,
) {
  Box(
      modifier = Modifier.fillMaxSize().background(Color(0xDD04060D)).padding(20.dp),
      contentAlignment = Alignment.Center,
  ) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
          text = "WAVE $waveCleared CLEARED",
          color = NeonMint,
          fontSize = 13.sp,
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Bold,
          letterSpacing = 2.sp,
      )
      Text(
          text = "SELECT AN UPGRADE",
          color = TextPrimary,
          fontSize = 24.sp,
          fontWeight = FontWeight.Black,
          letterSpacing = 2.sp,
      )
      Text(
          text = "Choose one system modifier for the next wave",
          color = TextMuted,
          fontSize = 12.sp,
      )

      Spacer(modifier = Modifier.height(6.dp))

      choices.forEach { mod ->
        val accent = Color(mod.accentColorHex)
        NeonPanel(
            accent = accent,
            onClick = { onSelectModifier(mod) },
            modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
          ) {
            ModifierEmblemIcon(accent = accent, size = 38.dp)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                  text = mod.title,
                  color = accent,
                  fontSize = 16.sp,
                  fontWeight = FontWeight.ExtraBold,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                  text = mod.description,
                  color = TextPrimary,
                  fontSize = 13.sp,
              )
            }
            Text(
                text = "INSTALL",
                color = NeonGold,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}
