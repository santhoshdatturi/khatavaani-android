package khatavaani.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.ArrowDownLeft
import com.composables.icons.lucide.ArrowUpRight
import com.composables.icons.lucide.Lucide
import khatavaani.core.model.PartyType
import khatavaani.core.ui.common.formatInr
import khatavaani.core.ui.theme.FigtreeFontFamily
import khatavaani.core.ui.theme.KhataVaaniTheme

@Composable
fun BalanceDisplay(
  balancePaise: Long,
  partyType: PartyType,
  fontSize: TextUnit = 16.sp,
  iconSize: Dp = 16.dp,
  modifier: Modifier = Modifier,
) {
  val isSupplier = partyType == PartyType.SUPPLIER
  val isPositive = balancePaise > 0L
  val isNegative = balancePaise < 0L

  val symbolColor = when {
    !isSupplier && isPositive -> MaterialTheme.colorScheme.primary
    isSupplier && isPositive -> MaterialTheme.colorScheme.error
    isSupplier && isNegative -> MaterialTheme.colorScheme.primary
    !isSupplier && isNegative -> MaterialTheme.colorScheme.error
    else -> KhataVaaniTheme.colors.mutedForeground
  }

  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    if (!isSupplier && isPositive) {
      Icon(
        imageVector = Lucide.ArrowDownLeft,
        contentDescription = null,
        tint = symbolColor,
        modifier = Modifier.size(iconSize),
      )
    } else if (isSupplier && isPositive) {
      Icon(
        imageVector = Lucide.ArrowUpRight,
        contentDescription = null,
        tint = symbolColor,
        modifier = Modifier.size(iconSize),
      )
    } else if (isNegative) {
      Text(
        text = "-",
        style = MaterialTheme.typography.titleMedium.copy(
          fontFamily = FigtreeFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = fontSize,
        ),
        color = symbolColor,
      )
    }

    Text(
      text = formatInr(balancePaise),
      style = MaterialTheme.typography.titleMedium.copy(
        fontFamily = FigtreeFontFamily,
        fontFeatureSettings = "tnum",
        fontWeight = FontWeight.Bold,
        fontSize = fontSize,
      ),
      color = if (balancePaise == 0L) {
        KhataVaaniTheme.colors.mutedForeground
      } else {
        MaterialTheme.colorScheme.onBackground
      },
    )
  }
}
