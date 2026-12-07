package khatavaani.core.ui.voice

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Truck
import com.composables.icons.lucide.Users
import com.composables.icons.lucide.X
import khatavaani.core.model.Party
import khatavaani.core.model.PartyType
import khatavaani.core.ui.components.BalanceDisplay
import khatavaani.core.ui.components.PartyAvatar
import khatavaani.core.ui.theme.KhataVaaniTheme

enum class DisambiguationMode {
  TRANSACTION,
  SEARCH,
}

@Composable
fun PartyDisambiguationDialog(
  candidates: List<Party>,
  mode: DisambiguationMode,
  query: String?,
  onSelect: (Party) -> Unit,
  onDismiss: () -> Unit,
) {
  val isSearch = mode == DisambiguationMode.SEARCH
  val hasCustomers = candidates.any { it.type == PartyType.CUSTOMER }
  val hasSuppliers = candidates.any { it.type == PartyType.SUPPLIER }
  val isMixed = hasCustomers && hasSuppliers

  val heading = when {
    isSearch && isMixed -> "Open match"
    isSearch && hasSuppliers && !hasCustomers -> "Open supplier"
    isSearch -> "Open customer"
    hasSuppliers && !hasCustomers -> "Select supplier"
    else -> "Select customer"
  }
  val subtitle = when {
    !query.isNullOrBlank() && isSearch -> "Multiple matches for $query · tap to open"
    !query.isNullOrBlank() -> "Multiple matches for $query"
    isMixed -> "Multiple matching customers and suppliers"
    hasSuppliers && !hasCustomers -> "Multiple matching suppliers"
    else -> "Multiple matching customers"
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp),
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
    ) {
      Column {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = heading,
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
            Text(
              text = subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = KhataVaaniTheme.colors.mutedForeground,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Lucide.X, contentDescription = "Close dialog", modifier = Modifier.size(18.dp))
          }
        }

        HorizontalDivider(color = KhataVaaniTheme.colors.border)

        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 340.dp)
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(candidates, key = { "${it.type.name}_${it.id}" }) { candidate ->
            val isSupplier = candidate.type == PartyType.SUPPLIER

            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { onSelect(candidate) },
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.background,
              border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  PartyAvatar(name = candidate.name, photoUrl = candidate.photoUrl, size = 40.dp)
                  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Text(
                        text = candidate.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      if (isSearch) {
                        Surface(
                          shape = CircleShape,
                          color = KhataVaaniTheme.colors.muted,
                          border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
                        ) {
                          Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                          ) {
                            Icon(
                              imageVector = if (isSupplier) Lucide.Truck else Lucide.Users,
                              contentDescription = null,
                              tint = KhataVaaniTheme.colors.mutedForeground,
                              modifier = Modifier.size(10.dp),
                            )
                            Text(
                              text = if (isSupplier) "Supplier" else "Customer",
                              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                              color = KhataVaaniTheme.colors.mutedForeground,
                            )
                          }
                        }
                      }
                    }
                    Text(
                      text = candidate.phone?.takeIf { it.isNotBlank() }
                        ?: candidate.aliases.firstOrNull()
                        ?: "No phone or alias",
                      style = MaterialTheme.typography.bodySmall,
                      color = KhataVaaniTheme.colors.mutedForeground,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }

                BalanceDisplay(
                  balancePaise = candidate.outstandingBalancePaise,
                  partyType = candidate.type,
                  fontSize = 15.sp,
                  iconSize = 16.dp,
                )
              }
            }
          }
        }
      }
    }
  }
}
