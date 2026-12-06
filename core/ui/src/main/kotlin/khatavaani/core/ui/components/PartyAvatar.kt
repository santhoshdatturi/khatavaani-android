package khatavaani.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import khatavaani.core.ui.common.initialsFor
import khatavaani.core.ui.theme.KhataVaaniTheme

@Composable
fun PartyAvatar(
  name: String,
  photoUrl: String?,
  size: Dp = 48.dp,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.size(size),
    shape = CircleShape,
    color = KhataVaaniTheme.colors.accent,
    contentColor = KhataVaaniTheme.colors.accentForeground,
  ) {
    if (!photoUrl.isNullOrBlank()) {
      AsyncImage(
        model = photoUrl,
        contentDescription = name,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .clip(CircleShape),
      )
    } else {
      Box(contentAlignment = Alignment.Center) {
        Text(
          text = initialsFor(name),
          style = if (size >= 44.dp) {
            MaterialTheme.typography.titleMedium
          } else {
            MaterialTheme.typography.labelLarge
          },
        )
      }
    }
  }
}
