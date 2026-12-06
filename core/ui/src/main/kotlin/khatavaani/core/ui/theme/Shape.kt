package khatavaani.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Shape tokens derived from kathavaani-frontend's `--radius: 0.45rem` (~7.2dp).
 */
object KhataVaaniRadius {
  val sm = 4.dp
  val md = 6.dp
  val lg = 8.dp
  val xl = 10.dp
  val xxl = 14.dp
}

val KhataVaaniShapes = Shapes(
  extraSmall = RoundedCornerShape(KhataVaaniRadius.sm),
  small = RoundedCornerShape(KhataVaaniRadius.md),
  medium = RoundedCornerShape(KhataVaaniRadius.lg),
  large = RoundedCornerShape(KhataVaaniRadius.xl),
  extraLarge = RoundedCornerShape(KhataVaaniRadius.xxl),
)
