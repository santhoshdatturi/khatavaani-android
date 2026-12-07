package khatavaani.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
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
import com.composables.icons.lucide.ArrowDownLeft
import com.composables.icons.lucide.ArrowUpRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Truck
import com.composables.icons.lucide.Users
import khatavaani.core.model.AppResult
import khatavaani.core.model.LedgerTransaction
import khatavaani.core.model.PartyType
import khatavaani.core.model.TransactionDirection
import khatavaani.core.ui.common.formatInr
import khatavaani.core.ui.common.formatTransactionTime
import khatavaani.core.ui.theme.FigtreeFontFamily
import khatavaani.core.ui.theme.KhataVaaniTheme

@Composable
fun TransactionRow(
  transaction: LedgerTransaction,
  showPartyInfo: Boolean,
  showPartyBadge: Boolean = false,
  resolveAudioUrl: (suspend (String) -> AppResult<String>)? = null,
  onClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val isCredit = transaction.direction.isCreditIncrease
  val amountColor = if (isCredit) {
    MaterialTheme.colorScheme.error
  } else {
    MaterialTheme.colorScheme.primary
  }
  val directionIcon = if (isCredit) Lucide.ArrowUpRight else Lucide.ArrowDownLeft
  val timeLabel = formatTransactionTime(transaction.createdAtMillis)

  Row(
    modifier = modifier
      .fillMaxWidth()
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.Top,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier = Modifier
        .weight(1f)
        .padding(end = 12.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (showPartyInfo) {
        val partyTitle = transaction.partyName.ifBlank {
          if (transaction.partyType == PartyType.SUPPLIER) "Supplier" else "Customer"
        }
        if (showPartyBadge) {
          Box(modifier = Modifier.size(46.dp)) {
            PartyAvatar(
              name = partyTitle,
              photoUrl = transaction.partyPhotoUrl,
              size = 46.dp,
            )
            Surface(
              modifier = Modifier
                .size(20.dp)
                .align(Alignment.BottomEnd)
                .offset(x = 2.dp, y = 2.dp),
              shape = CircleShape,
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = if (transaction.partyType == PartyType.SUPPLIER) {
                    Lucide.Truck
                  } else {
                    Lucide.Users
                  },
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(11.dp),
                )
              }
            }
          }
        } else {
          PartyAvatar(
            name = partyTitle,
            photoUrl = transaction.partyPhotoUrl,
            size = 46.dp,
          )
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Text(
            text = partyTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          val subtitleText = if (!transaction.note.isNullOrBlank()) {
            "$timeLabel · ${transaction.note}"
          } else {
            timeLabel
          }
          Text(
            text = subtitleText,
            style = MaterialTheme.typography.bodyMedium,
            color = KhataVaaniTheme.colors.mutedForeground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      } else {
        Surface(
          modifier = Modifier
            .padding(top = 2.dp)
            .size(34.dp),
          shape = CircleShape,
          color = amountColor.copy(alpha = 0.12f),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = directionIcon,
              contentDescription = null,
              tint = amountColor,
              modifier = Modifier.size(16.dp),
            )
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = directionLabel(transaction.direction),
            style = MaterialTheme.typography.titleMedium.copy(
              fontSize = 15.sp,
              fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          transaction.note?.takeIf { it.isNotBlank() }?.let { noteText ->
            Text(
              text = noteText,
              style = MaterialTheme.typography.bodySmall,
              color = KhataVaaniTheme.colors.mutedForeground,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Text(
            text = timeLabel,
            style = MaterialTheme.typography.bodySmall,
            color = KhataVaaniTheme.colors.mutedForeground,
            maxLines = 1,
          )
          transaction.audioFileId?.takeIf { it.isNotBlank() }?.let { audioId ->
            if (resolveAudioUrl != null) {
              VoiceNotePlayer(
                fileId = audioId,
                resolveAudioUrl = resolveAudioUrl,
                modifier = Modifier.padding(top = 6.dp),
              )
            }
          }
        }
      }
    }

    if (showPartyInfo) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = directionIcon,
          contentDescription = null,
          tint = amountColor,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = formatInr(transaction.amountPaise),
          style = MaterialTheme.typography.titleMedium.copy(
            fontFamily = FigtreeFontFamily,
            fontFeatureSettings = "tnum",
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
          ),
          color = amountColor,
        )
      }
    } else {
      Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = formatInr(transaction.amountPaise),
          style = MaterialTheme.typography.titleMedium.copy(
            fontFamily = FigtreeFontFamily,
            fontFeatureSettings = "tnum",
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
          ),
          color = amountColor,
        )
        Text(
          text = "Bal ${formatInr(transaction.balanceAfterPaise)}",
          style = MaterialTheme.typography.bodySmall.copy(
            fontFamily = FigtreeFontFamily,
            fontFeatureSettings = "tnum",
          ),
          color = KhataVaaniTheme.colors.mutedForeground,
        )
      }
    }
  }
}

private fun directionLabel(direction: TransactionDirection): String = when (direction) {
  TransactionDirection.CREDIT_GIVEN -> "Credit given"
  TransactionDirection.PAYMENT_RECEIVED -> "Payment received"
  TransactionDirection.CREDIT_RECEIVED -> "Credit owed"
  TransactionDirection.PAYMENT_MADE -> "Payment made"
}
