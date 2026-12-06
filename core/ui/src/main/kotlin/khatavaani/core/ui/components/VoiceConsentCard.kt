package khatavaani.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import khatavaani.core.ui.theme.KhataVaaniTheme

/**
 * Light, full-width clickable card that toggles voice recording consent when tapped anywhere on the label.
 */
@Composable
fun VoiceConsentCard(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val shape = MaterialTheme.shapes.medium
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .clip(shape)
      .clickable(role = Role.Switch) { onCheckedChange(!checked) },
    shape = shape,
    color = KhataVaaniTheme.colors.muted.copy(alpha = 0.55f),
    border = BorderStroke(
      width = 1.dp,
      color = if (checked) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
      } else {
        KhataVaaniTheme.colors.border
      },
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(
        modifier = Modifier
          .weight(1f)
          .padding(end = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = "Voice Recording Consent",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "Allow recording audio commands to log ledger entries.",
          style = MaterialTheme.typography.bodySmall,
          color = KhataVaaniTheme.colors.mutedForeground,
        )
      }
      Switch(
        checked = checked,
        onCheckedChange = null,
      )
    }
  }
}
