package khatavaani.core.ui.components

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.composables.icons.lucide.Camera
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Phone
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Tag
import com.composables.icons.lucide.Truck
import com.composables.icons.lucide.User
import com.composables.icons.lucide.UserPlus
import com.composables.icons.lucide.Users
import com.composables.icons.lucide.X
import khatavaani.core.model.PartyType
import khatavaani.core.ui.theme.KhataVaaniTheme

@Composable
fun CreatePartyDialog(
  initialType: PartyType,
  allowTypeSwitch: Boolean = false,
  initialName: String = "",
  initialPhone: String = "",
  initialAliases: String = "",
  isSubmitting: Boolean,
  isUploadingPhoto: Boolean,
  photoPreviewUrl: String?,
  onUploadPhoto: (bytes: ByteArray, filename: String, mimeType: String) -> Unit,
  onClearPhoto: () -> Unit,
  onDismiss: () -> Unit,
  onConfirm: (type: PartyType, name: String, phone: String, aliases: String) -> Unit,
) {
  val context = LocalContext.current
  var selectedType by remember(initialType) { mutableStateOf(initialType) }
  val isSupplier = selectedType == PartyType.SUPPLIER
  var name by remember(initialName) { mutableStateOf(initialName) }
  var phone by remember(initialPhone) { mutableStateOf(initialPhone) }
  var aliases by remember(initialAliases) { mutableStateOf(initialAliases) }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    uri ?: return@rememberLauncherForActivityResult
    val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
    var filename = "party-photo.jpg"
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
      ?.use { cursor ->
        if (cursor.moveToFirst()) {
          val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (idx >= 0) {
            filename = cursor.getString(idx) ?: filename
          }
        }
      }
    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
      ?: return@rememberLauncherForActivityResult
    onUploadPhoto(bytes, filename, mimeType)
  }

  val textFieldColors = OutlinedTextFieldDefaults.colors(
    unfocusedBorderColor = KhataVaaniTheme.colors.inputBorder,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
  )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp),
      shape = MaterialTheme.shapes.medium,
      color = KhataVaaniTheme.colors.card,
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
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Surface(
              modifier = Modifier.size(36.dp),
              shape = CircleShape,
              color = KhataVaaniTheme.colors.muted,
            ) {
              Box(contentAlignment = Alignment.Center) {
                NewPartyBadgeIcon(isSupplier = isSupplier, iconSize = 18)
              }
            }
            Text(
              text = if (isSupplier) "New supplier" else "New customer",
              style = MaterialTheme.typography.titleLarge,
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(44.dp),
          ) {
            Icon(
              imageVector = Lucide.X,
              contentDescription = "Close",
              tint = KhataVaaniTheme.colors.mutedForeground,
              modifier = Modifier.size(18.dp),
            )
          }
        }

        HorizontalDivider(color = KhataVaaniTheme.colors.border)

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          if (allowTypeSwitch) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(
                onClick = { selectedType = PartyType.CUSTOMER },
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(
                  1.dp,
                  if (selectedType == PartyType.CUSTOMER) MaterialTheme.colorScheme.primary else KhataVaaniTheme.colors.border,
                ),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 44.dp),
              ) {
                Icon(Lucide.Users, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text("Customer")
              }
              OutlinedButton(
                onClick = { selectedType = PartyType.SUPPLIER },
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(
                  1.dp,
                  if (selectedType == PartyType.SUPPLIER) MaterialTheme.colorScheme.primary else KhataVaaniTheme.colors.border,
                ),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 44.dp),
              ) {
                Icon(Lucide.Truck, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text("Supplier")
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Box(contentAlignment = Alignment.BottomEnd) {
              Surface(
                modifier = Modifier
                  .size(60.dp)
                  .clip(CircleShape)
                  .clickable(enabled = !isUploadingPhoto) {
                    photoPickerLauncher.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                  },
                shape = CircleShape,
                color = KhataVaaniTheme.colors.muted,
                border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
              ) {
                if (isUploadingPhoto) {
                  Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(20.dp),
                      strokeWidth = 2.dp,
                    )
                  }
                } else if (!photoPreviewUrl.isNullOrBlank()) {
                  AsyncImage(
                    model = photoPreviewUrl,
                    contentDescription = "Party photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                      .fillMaxSize()
                      .clip(CircleShape),
                  )
                } else {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Lucide.Camera,
                      contentDescription = "Add photo",
                      tint = KhataVaaniTheme.colors.mutedForeground,
                      modifier = Modifier.size(22.dp),
                    )
                  }
                }
              }

              if (!photoPreviewUrl.isNullOrBlank()) {
                Surface(
                  modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClearPhoto),
                  shape = CircleShape,
                  color = KhataVaaniTheme.colors.card,
                  border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Lucide.X,
                      contentDescription = "Remove photo",
                      modifier = Modifier.size(12.dp),
                    )
                  }
                }
              }
            }

            OutlinedTextField(
              value = name,
              onValueChange = { name = it },
              label = { Text(if (isSupplier) "Supplier name *" else "Customer name *") },
              placeholder = { Text(if (isSupplier) "Sri Sai Traders" else "Ramesh Kumar") },
              leadingIcon = {
                Icon(
                  imageVector = if (isSupplier) Lucide.Truck else Lucide.User,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
              },
              singleLine = true,
              shape = MaterialTheme.shapes.medium,
              colors = textFieldColors,
              modifier = Modifier.weight(1f),
            )
          }

          OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Phone number") },
            placeholder = { Text("9876543210") },
            leadingIcon = {
              Icon(
                imageVector = Lucide.Phone,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            shape = MaterialTheme.shapes.medium,
            colors = textFieldColors,
            modifier = Modifier.fillMaxWidth(),
          )

          OutlinedTextField(
            value = aliases,
            onValueChange = { aliases = it },
            label = { Text("Aliases") },
            placeholder = { Text("Temple Ramesh, Ramesh anna") },
            leadingIcon = {
              Icon(
                imageVector = Lucide.Tag,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            colors = textFieldColors,
            modifier = Modifier.fillMaxWidth(),
          )

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 4.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedButton(
              onClick = onDismiss,
              shape = MaterialTheme.shapes.medium,
              border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
              modifier = Modifier.height(44.dp),
            ) {
              Text("Cancel")
            }
            Spacer(modifier = Modifier.size(8.dp))
            Button(
              onClick = { onConfirm(selectedType, name, phone, aliases) },
              enabled = name.isNotBlank() && !isSubmitting && !isUploadingPhoto,
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier.height(44.dp),
            ) {
              if (isSubmitting) {
                CircularProgressIndicator(
                  modifier = Modifier.size(16.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
              } else {
                Text(if (isSupplier) "Add supplier" else "Add customer")
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun NewPartyBadgeIcon(
  isSupplier: Boolean,
  iconSize: Int = 18,
) {
  if (isSupplier) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = Lucide.Truck,
        contentDescription = null,
        modifier = Modifier.size(iconSize.dp),
      )
      Icon(
        imageVector = Lucide.Plus,
        contentDescription = null,
        modifier = Modifier
          .size(10.dp)
          .align(Alignment.TopEnd)
          .offset(x = 3.dp, y = (-2).dp),
      )
    }
  } else {
    Icon(
      imageVector = Lucide.UserPlus,
      contentDescription = null,
      modifier = Modifier.size(iconSize.dp),
    )
  }
}
