package com.lunar.sakra.ui.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lunar.sakra.model.Modifier as GameModifier
import com.lunar.sakra.ui.GameViewModel
import com.lunar.sakra.ui.components.ModifierEmblemIcon
import com.lunar.sakra.ui.components.NeonPanel
import com.lunar.sakra.ui.components.ScreenTopBar
import com.lunar.sakra.ui.theme.CyberBorder
import com.lunar.sakra.ui.theme.DeepVoid
import com.lunar.sakra.ui.theme.NeonMint
import com.lunar.sakra.ui.theme.NeonPurple
import com.lunar.sakra.ui.theme.TextMuted
import com.lunar.sakra.ui.theme.TextPrimary

@Composable
fun CodexScreen(
    viewModel: GameViewModel,
    onBack: () -> Unit,
) {
  val progress by viewModel.progress.collectAsStateWithLifecycle()

  LaunchedEffect(Unit) { viewModel.onEnterMenuRoute() }

  Column(
      modifier =
          Modifier.fillMaxSize().background(DeepVoid).safeDrawingPadding().padding(horizontal = 20.dp, vertical = 16.dp),
  ) {
    ScreenTopBar(
        title = "MODIFIER CODEX",
        accent = NeonPurple,
        onBack = onBack,
        trailing = {
          Text(
              text = "${progress.discoveredModifiers.size}/${GameModifier.entries.size}",
              color = NeonPurple,
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.Bold,
              fontSize = 14.sp,
          )
        },
    )

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
      items(GameModifier.entries) { mod ->
        val discovered = mod.id in progress.discoveredModifiers
        val accent = if (discovered) Color(mod.accentColorHex) else CyberBorder

        NeonPanel(accent = accent, modifier = Modifier.fillMaxWidth().height(174.dp)) {
          Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
              ModifierEmblemIcon(
                  accent = if (discovered) accent else TextMuted.copy(alpha = 0.45f),
                  size = 28.dp,
              )
              Box(
                  modifier =
                      Modifier.clip(RoundedCornerShape(6.dp))
                          .background(DeepVoid)
                          .border(
                              1.dp,
                              if (discovered) NeonMint.copy(alpha = 0.6f) else CyberBorder,
                              RoundedCornerShape(6.dp),
                          )
                          .padding(horizontal = 6.dp, vertical = 3.dp),
              ) {
                Text(
                    text = if (discovered) "DISCOVERED" else "UNDISCOVERED",
                    color = if (discovered) NeonMint else TextMuted,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                )
              }
            }

            Column {
              Text(
                  text = mod.title,
                  color = if (discovered) TextPrimary else TextMuted,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.ExtraBold,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                  text = mod.description,
                  color = TextMuted,
                  fontSize = 11.sp,
                  lineHeight = 15.sp,
              )
            }
          }
        }
      }
    }
  }
}
