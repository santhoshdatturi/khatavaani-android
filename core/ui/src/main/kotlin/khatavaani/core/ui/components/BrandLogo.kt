package khatavaani.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Vector-exact Compose rendering of kathavaani-frontend's BrandLogo (32x32 viewBox).
 */
@Composable
fun BrandLogo(
  modifier: Modifier = Modifier,
  size: Dp = 28.dp,
  bookColor: Color = MaterialTheme.colorScheme.onSurface,
  accentColor: Color = MaterialTheme.colorScheme.primary,
) {
  Canvas(
    modifier = modifier
      .size(size)
      .semantics { contentDescription = "Khata Vaani" },
  ) {
    val scale = this.size.minDimension / 32f

    // Ledger book outline
    drawRoundRect(
      color = bookColor,
      topLeft = Offset(3.5f * scale, 5.5f * scale),
      size = Size(14.5f * scale, 21f * scale),
      cornerRadius = CornerRadius(2.5f * scale, 2.5f * scale),
      style = Stroke(width = 2.1f * scale),
    )

    // Spine
    drawLine(
      color = bookColor.copy(alpha = 0.55f),
      start = Offset(8f * scale, 5.5f * scale),
      end = Offset(8f * scale, 26.5f * scale),
      strokeWidth = 1.7f * scale,
    )

    // Page lines
    drawLine(
      color = bookColor.copy(alpha = 0.65f),
      start = Offset(11f * scale, 11.5f * scale),
      end = Offset(15f * scale, 11.5f * scale),
      strokeWidth = 1.7f * scale,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = bookColor.copy(alpha = 0.65f),
      start = Offset(11f * scale, 16f * scale),
      end = Offset(14f * scale, 16f * scale),
      strokeWidth = 1.7f * scale,
      cap = StrokeCap.Round,
    )

    // Money-green curved sound arcs
    val innerArc = Path().apply {
      moveTo(21.5f * scale, 11.5f * scale)
      cubicTo(
        24f * scale,
        14f * scale,
        24f * scale,
        18f * scale,
        21.5f * scale,
        20.5f * scale,
      )
    }
    drawPath(
      path = innerArc,
      color = accentColor,
      style = Stroke(width = 2.2f * scale, cap = StrokeCap.Round),
    )

    val outerArc = Path().apply {
      moveTo(25.5f * scale, 8f * scale)
      cubicTo(
        29.5f * scale,
        12f * scale,
        29.5f * scale,
        20f * scale,
        25.5f * scale,
        24f * scale,
      )
    }
    drawPath(
      path = outerArc,
      color = accentColor,
      style = Stroke(width = 2.2f * scale, cap = StrokeCap.Round),
    )
  }
}
