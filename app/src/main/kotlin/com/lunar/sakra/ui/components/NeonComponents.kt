package com.lunar.sakra.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lunar.sakra.ui.theme.CyberBorder
import com.lunar.sakra.ui.theme.CyberCard
import com.lunar.sakra.ui.theme.DeepVoid
import com.lunar.sakra.ui.theme.NeonCyan
import com.lunar.sakra.ui.theme.NeonGold
import com.lunar.sakra.ui.theme.NeonMagenta
import com.lunar.sakra.ui.theme.NeonMint
import com.lunar.sakra.ui.theme.NeonPurple
import com.lunar.sakra.ui.theme.TextPrimary

@Composable
fun NeonPrimaryButton(
    text: String,
    accent: Color = NeonCyan,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
  Button(
      onClick = onClick,
      shape = RoundedCornerShape(14.dp),
      colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = DeepVoid),
      contentPadding = PaddingValues(vertical = 14.dp, horizontal = 20.dp),
      modifier = modifier.height(56.dp),
  ) {
    Text(
        text = text,
        fontWeight = FontWeight.Black,
        fontSize = 17.sp,
        letterSpacing = 2.sp,
        color = DeepVoid,
    )
  }
}

@Composable
fun NeonOutlineButton(
    text: String,
    accent: Color = NeonCyan,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
  OutlinedButton(
      onClick = onClick,
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(1.5.dp, accent.copy(alpha = 0.72f)),
      colors = ButtonDefaults.outlinedButtonColors(containerColor = CyberCard.copy(alpha = 0.85f)),
      contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
      modifier = modifier.height(48.dp),
  ) {
    if (leadingIcon != null) {
      leadingIcon()
      Spacer(modifier = Modifier.width(10.dp))
    }
    Text(
        text = text,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        letterSpacing = 1.4.sp,
        color = TextPrimary,
    )
  }
}

@Composable
fun NeonPanel(
    accent: Color = CyberBorder,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
  val shape = RoundedCornerShape(16.dp)
  val baseMod =
      modifier
          .clip(shape)
          .background(
              Brush.verticalGradient(
                  colors = listOf(CyberCard.copy(alpha = 0.94f), DeepVoid.copy(alpha = 0.92f))))
          .border(1.4.dp, accent.copy(alpha = 0.75f), shape)
  val clickableMod = if (onClick != null) baseMod.clickable(onClick = onClick) else baseMod
  Box(modifier = clickableMod.padding(16.dp), content = content)
}

@Composable
fun ScreenTopBar(
    title: String,
    accent: Color = NeonCyan,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
  Row(
      modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
        modifier =
            Modifier.size(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(CyberCard)
                .border(1.2.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                .clickable(onClick = onBack),
        contentAlignment = Alignment.Center,
    ) {
      BackChevronIcon(color = accent, size = 20.dp)
    }
    Spacer(modifier = Modifier.width(14.dp))
    Text(
        text = title,
        color = TextPrimary,
        fontSize = 20.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 2.sp,
        fontFamily = FontFamily.SansSerif,
        modifier = Modifier.weight(1f),
    )
    if (trailing != null) {
      trailing()
    }
  }
}

@Composable
fun BackChevronIcon(color: Color, size: Dp = 20.dp) {
  Canvas(modifier = Modifier.size(size)) {
    val path =
        Path().apply {
          moveTo(this@Canvas.size.width * 0.65f, this@Canvas.size.height * 0.2f)
          lineTo(this@Canvas.size.width * 0.3f, this@Canvas.size.height * 0.5f)
          lineTo(this@Canvas.size.width * 0.65f, this@Canvas.size.height * 0.8f)
        }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
  }
}

@Composable
fun SpeakerIcon(isMuted: Boolean, color: Color, size: Dp = 22.dp) {
  Canvas(modifier = Modifier.size(size)) {
    val w = this.size.width
    val h = this.size.height
    val body =
        Path().apply {
          moveTo(w * 0.16f, h * 0.38f)
          lineTo(w * 0.36f, h * 0.38f)
          lineTo(w * 0.60f, h * 0.18f)
          lineTo(w * 0.60f, h * 0.82f)
          lineTo(w * 0.36f, h * 0.62f)
          lineTo(w * 0.16f, h * 0.62f)
          close()
        }
    drawPath(body, color = color, style = Stroke(width = 3.6f, join = StrokeJoin.Round))
    if (isMuted) {
      drawLine(color, Offset(w * 0.68f, h * 0.34f), Offset(w * 0.90f, h * 0.66f), strokeWidth = 4f, cap = StrokeCap.Round)
      drawLine(color, Offset(w * 0.90f, h * 0.34f), Offset(w * 0.68f, h * 0.66f), strokeWidth = 4f, cap = StrokeCap.Round)
    } else {
      drawArc(
          color = color,
          startAngle = -45f,
          sweepAngle = 90f,
          useCenter = false,
          topLeft = Offset(w * 0.52f, h * 0.28f),
          size = androidx.compose.ui.geometry.Size(w * 0.30f, h * 0.44f),
          style = Stroke(width = 3.4f, cap = StrokeCap.Round),
      )
    }
  }
}

@Composable
fun TrophyIcon(color: Color = NeonGold, size: Dp = 20.dp) {
  Canvas(modifier = Modifier.size(size)) {
    val w = this.size.width
    val h = this.size.height
    val cup =
        Path().apply {
          moveTo(w * 0.24f, h * 0.18f)
          lineTo(w * 0.76f, h * 0.18f)
          lineTo(w * 0.68f, h * 0.56f)
          lineTo(w * 0.32f, h * 0.56f)
          close()
        }
    drawPath(cup, color = color, style = Stroke(width = 3.2f, join = StrokeJoin.Round))
    drawLine(color, Offset(w * 0.5f, h * 0.56f), Offset(w * 0.5f, h * 0.80f), strokeWidth = 3.2f)
    drawLine(color, Offset(w * 0.30f, h * 0.82f), Offset(w * 0.70f, h * 0.82f), strokeWidth = 3.6f, cap = StrokeCap.Round)
  }
}

@Composable
fun MedalIcon(color: Color = NeonMint, size: Dp = 20.dp) {
  Canvas(modifier = Modifier.size(size)) {
    val w = this.size.width
    val h = this.size.height
    drawLine(color, Offset(w * 0.32f, h * 0.12f), Offset(w * 0.5f, h * 0.42f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawLine(color, Offset(w * 0.68f, h * 0.12f), Offset(w * 0.5f, h * 0.42f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawCircle(
        color = color,
        radius = w * 0.26f,
        center = Offset(w * 0.5f, h * 0.64f),
        style = Stroke(width = 3.4f),
    )
  }
}

@Composable
fun ModifierEmblemIcon(accent: Color, size: Dp = 28.dp) {
  Canvas(modifier = Modifier.size(size)) {
    val cx = this.size.width * 0.5f
    val cy = this.size.height * 0.5f
    val r = this.size.minDimension * 0.38f
    val diamond =
        Path().apply {
          moveTo(cx, cy - r)
          lineTo(cx + r, cy)
          lineTo(cx, cy + r)
          lineTo(cx - r, cy)
          close()
        }
    drawPath(diamond, color = accent.copy(alpha = 0.22f))
    drawPath(diamond, color = accent, style = Stroke(width = 3.2f, join = StrokeJoin.Round))
    drawCircle(color = accent, radius = r * 0.28f, center = Offset(cx, cy))
  }
}

@Composable
fun ShieldHeartIcon(filled: Boolean, size: Dp = 22.dp) {
  Canvas(modifier = Modifier.size(size)) {
    val w = this.size.width
    val h = this.size.height
    val shield =
        Path().apply {
          moveTo(w * 0.5f, h * 0.10f)
          lineTo(w * 0.86f, h * 0.26f)
          lineTo(w * 0.80f, h * 0.64f)
          lineTo(w * 0.5f, h * 0.90f)
          lineTo(w * 0.20f, h * 0.64f)
          lineTo(w * 0.14f, h * 0.26f)
          close()
        }
    val color = if (filled) NeonCyan else Color(0xFF2B395E)
    if (filled) {
      drawPath(shield, color = NeonCyan.copy(alpha = 0.28f))
    }
    drawPath(shield, color = color, style = Stroke(width = 3.2f, join = StrokeJoin.Round))
  }
}

@Composable
fun PauseBarsIcon(color: Color = NeonCyan, size: Dp = 20.dp) {
  Canvas(modifier = Modifier.size(size)) {
    val w = this.size.width
    val h = this.size.height
    drawLine(color, Offset(w * 0.34f, h * 0.22f), Offset(w * 0.34f, h * 0.78f), strokeWidth = 5f, cap = StrokeCap.Round)
    drawLine(color, Offset(w * 0.66f, h * 0.22f), Offset(w * 0.66f, h * 0.78f), strokeWidth = 5f, cap = StrokeCap.Round)
  }
}

val ModifierAccentPalette = listOf(NeonCyan, NeonMagenta, NeonGold, NeonPurple, NeonMint)
