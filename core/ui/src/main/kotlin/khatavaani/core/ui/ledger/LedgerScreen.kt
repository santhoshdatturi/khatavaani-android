package khatavaani.core.ui.ledger

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.composables.icons.lucide.ArrowDownLeft
import com.composables.icons.lucide.ArrowUpRight
import com.composables.icons.lucide.Camera
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Phone
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Tag
import com.composables.icons.lucide.Truck
import com.composables.icons.lucide.User
import com.composables.icons.lucide.UserPlus
import com.composables.icons.lucide.Users
import com.composables.icons.lucide.X
import java.text.NumberFormat
import java.util.Locale
import khatavaani.core.model.Party
import khatavaani.core.model.PartyType
import khatavaani.core.mvi.LedgerIntent
import khatavaani.core.mvi.LedgerViewModel
import khatavaani.core.ui.common.toUserMessage
import khatavaani.core.ui.components.TopToastHost
import khatavaani.core.ui.theme.FigtreeFontFamily
import khatavaani.core.ui.theme.KhataVaaniTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerScreen(
  viewModel: LedgerViewModel = hiltViewModel(),
  modifier: Modifier = Modifier,
) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  var showCreateDialog by remember { mutableStateOf(false) }
  var aliasTargetParty by remember { mutableStateOf<Party?>(null) }

  val isSupplier = state.selectedType == PartyType.SUPPLIER
  val selectedTabIndex = if (isSupplier) 1 else 0
  val activeToast = state.error?.toUserMessage() ?: state.toastMessage
  val isToastError = state.error != null

  val textFieldColors = OutlinedTextFieldDefaults.colors(
    unfocusedBorderColor = KhataVaaniTheme.colors.inputBorder,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
  )

  Box(modifier = modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Android Native PrimaryTabRow
      PrimaryTabRow(
        selectedTabIndex = selectedTabIndex,
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.primary,
      ) {
        Tab(
          selected = !isSupplier,
          onClick = { viewModel.onIntent(LedgerIntent.SelectPartyType(PartyType.CUSTOMER)) },
          text = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Lucide.Users,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Text("Customers", style = MaterialTheme.typography.titleSmall)
            }
          },
          selectedContentColor = MaterialTheme.colorScheme.primary,
          unselectedContentColor = KhataVaaniTheme.colors.mutedForeground,
        )
        Tab(
          selected = isSupplier,
          onClick = { viewModel.onIntent(LedgerIntent.SelectPartyType(PartyType.SUPPLIER)) },
          text = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Lucide.Truck,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Text("Suppliers", style = MaterialTheme.typography.titleSmall)
            }
          },
          selectedContentColor = MaterialTheme.colorScheme.primary,
          unselectedContentColor = KhataVaaniTheme.colors.mutedForeground,
        )
      }

      // Search Bar
      OutlinedTextField(
        value = state.searchQuery,
        onValueChange = { viewModel.onIntent(LedgerIntent.UpdateSearchQuery(it)) },
        placeholder = { Text("Search by name, alias, or phone") },
        leadingIcon = {
          Icon(
            imageVector = Lucide.Search,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
        },
        trailingIcon = {
          if (state.searchQuery.isNotEmpty()) {
            IconButton(onClick = { viewModel.onIntent(LedgerIntent.UpdateSearchQuery("")) }) {
              Icon(
                imageVector = Lucide.X,
                contentDescription = "Clear search",
                modifier = Modifier.size(18.dp),
              )
            }
          }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        colors = textFieldColors,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
      )

      when {
        state.isLoading && state.parties.isEmpty() -> {
          Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator()
          }
        }
        state.parties.isEmpty() -> {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 24.dp, vertical = 32.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Surface(
                modifier = Modifier.size(52.dp),
                shape = CircleShape,
                color = KhataVaaniTheme.colors.muted,
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = if (isSupplier) Lucide.Truck else Lucide.Users,
                    contentDescription = null,
                    tint = KhataVaaniTheme.colors.mutedForeground,
                    modifier = Modifier.size(24.dp),
                  )
                }
              }

              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = when {
                    state.searchQuery.isNotBlank() && isSupplier -> "No matching suppliers"
                    state.searchQuery.isNotBlank() -> "No matching customers"
                    isSupplier -> "No suppliers yet"
                    else -> "No customers yet"
                  },
                  style = MaterialTheme.typography.titleMedium,
                  textAlign = TextAlign.Center,
                )
                Text(
                  text = when {
                    state.searchQuery.isNotBlank() -> "Try another name, alias, or phone number."
                    isSupplier -> "Add your first supplier to track stock credit and payments separately."
                    else -> "Add your first customer to start tracking khata credit and payments."
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = KhataVaaniTheme.colors.mutedForeground,
                  textAlign = TextAlign.Center,
                )
              }

              if (state.searchQuery.isBlank()) {
                Button(
                  onClick = { showCreateDialog = true },
                  shape = MaterialTheme.shapes.medium,
                  modifier = Modifier.heightIn(min = 48.dp),
                ) {
                  NewPartyBadgeIcon(isSupplier = isSupplier, iconSize = 18)
                  Spacer(modifier = Modifier.size(8.dp))
                  Text(if (isSupplier) "Add supplier" else "Add customer")
                }
              }
            }
          }
        }
        else -> {
          // WhatsApp-style full-width list with hairline dividers (no bordered cards)
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 88.dp),
          ) {
            itemsIndexed(state.parties, key = { _, party -> party.id }) { index, party ->
              PartyWhatsAppRow(
                party = party,
                isSupplier = isSupplier,
                onRowClick = { aliasTargetParty = party },
              )
              if (index < state.parties.lastIndex) {
                HorizontalDivider(
                  color = KhataVaaniTheme.colors.border.copy(alpha = 0.55f),
                  modifier = Modifier.padding(start = 76.dp, end = 16.dp),
                )
              }
            }
          }
        }
      }
    }

    FloatingActionButton(
      onClick = { showCreateDialog = true },
      containerColor = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary,
      shape = MaterialTheme.shapes.medium,
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(16.dp),
    ) {
      Icon(Lucide.Plus, contentDescription = if (isSupplier) "New supplier" else "New customer")
    }

    TopToastHost(
      message = activeToast,
      isError = isToastError,
      onDismiss = {
        if (state.error != null) {
          viewModel.onIntent(LedgerIntent.DismissError)
        } else {
          viewModel.onIntent(LedgerIntent.DismissToast)
        }
      },
    )
  }

  if (showCreateDialog) {
    CreatePartyDialog(
      type = state.selectedType,
      isSubmitting = state.isSubmitting,
      isUploadingPhoto = state.isUploadingPhoto,
      photoPreviewUrl = state.uploadedPhotoPreviewUrl,
      onUploadPhoto = { bytes, filename, mimeType ->
        viewModel.onIntent(LedgerIntent.UploadPartyPhoto(bytes, filename, mimeType))
      },
      onClearPhoto = { viewModel.onIntent(LedgerIntent.ClearPartyPhoto) },
      onDismiss = {
        viewModel.onIntent(LedgerIntent.ClearPartyPhoto)
        showCreateDialog = false
      },
      onConfirm = { name, phone, aliases ->
        viewModel.onIntent(LedgerIntent.CreateParty(name, phone, aliases))
        showCreateDialog = false
      },
    )
  }

  aliasTargetParty?.let { target ->
    AddAliasDialog(
      party = target,
      isSubmitting = state.isSubmitting,
      onDismiss = { aliasTargetParty = null },
      onConfirm = { alias ->
        viewModel.onIntent(LedgerIntent.AddAlias(target.id, alias))
        aliasTargetParty = null
      },
    )
  }
}

@Composable
private fun NewPartyBadgeIcon(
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

@Composable
private fun PartyWhatsAppRow(
  party: Party,
  isSupplier: Boolean,
  onRowClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onRowClick)
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier = Modifier
        .weight(1f)
        .padding(end = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Surface(
        modifier = Modifier.size(48.dp),
        shape = CircleShape,
        color = KhataVaaniTheme.colors.accent,
        contentColor = KhataVaaniTheme.colors.accentForeground,
      ) {
        if (!party.photoUrl.isNullOrBlank()) {
          AsyncImage(
            model = party.photoUrl,
            contentDescription = party.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .fillMaxSize()
              .clip(CircleShape),
          )
        } else {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = initialsFor(party.name),
              style = MaterialTheme.typography.titleMedium,
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = party.name,
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
          color = MaterialTheme.colorScheme.onBackground,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val subtitle = party.phone?.takeIf { it.isNotBlank() }
          ?: party.aliases.firstOrNull()
          ?: "No phone or alias"
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = KhataVaaniTheme.colors.mutedForeground,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (!isSupplier && party.outstandingBalancePaise > 0L) {
        Icon(
          imageVector = Lucide.ArrowDownLeft,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
      } else if (isSupplier && party.outstandingBalancePaise > 0L) {
        Icon(
          imageVector = Lucide.ArrowUpRight,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.error,
          modifier = Modifier.size(18.dp),
        )
      }
      Text(
        text = formatInr(kotlin.math.abs(party.outstandingBalancePaise)),
        style = MaterialTheme.typography.titleMedium.copy(
          fontFamily = FigtreeFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 16.sp,
          fontFeatureSettings = "tnum",
        ),
        color = if (party.outstandingBalancePaise != 0L) {
          MaterialTheme.colorScheme.onBackground
        } else {
          KhataVaaniTheme.colors.mutedForeground
        },
      )
    }
  }
}

@Composable
private fun CreatePartyDialog(
  type: PartyType,
  isSubmitting: Boolean,
  isUploadingPhoto: Boolean,
  photoPreviewUrl: String?,
  onUploadPhoto: (bytes: ByteArray, filename: String, mimeType: String) -> Unit,
  onClearPhoto: () -> Unit,
  onDismiss: () -> Unit,
  onConfirm: (name: String, phone: String, aliases: String) -> Unit,
) {
  val context = LocalContext.current
  val isSupplier = type == PartyType.SUPPLIER
  var name by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var aliases by remember { mutableStateOf("") }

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
        // Header matching kathavaani-frontend CustomerFormDialog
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
              shape = MaterialTheme.shapes.medium,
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
          // Photo Avatar + Name Row matching frontend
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
            Spacer(modifier = Modifier.size(10.dp))
            Button(
              onClick = { onConfirm(name, phone, aliases) },
              enabled = name.isNotBlank() && !isSubmitting && !isUploadingPhoto,
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier.height(44.dp),
            ) {
              Text(if (isSupplier) "Add supplier" else "Add customer")
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AddAliasDialog(
  party: Party,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (alias: String) -> Unit,
) {
  var alias by remember { mutableStateOf("") }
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
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            modifier = Modifier.size(36.dp),
            shape = MaterialTheme.shapes.medium,
            color = KhataVaaniTheme.colors.muted,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Lucide.UserPlus,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
            }
          }
          Text(
            text = "Aliases for ${party.name}",
            style = MaterialTheme.typography.titleLarge,
          )
        }

        if (party.aliases.isNotEmpty()) {
          Text(
            text = "Current • ${party.aliases.joinToString(", ")}",
            style = MaterialTheme.typography.bodySmall,
            color = KhataVaaniTheme.colors.mutedForeground,
          )
        }

        OutlinedTextField(
          value = alias,
          onValueChange = { alias = it },
          label = { Text("Aliases") },
          placeholder = { Text("Temple Ramesh, Ramesh anna") },
          singleLine = true,
          shape = MaterialTheme.shapes.medium,
          colors = textFieldColors,
          modifier = Modifier.fillMaxWidth(),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(onClick = onDismiss) {
            Text("Cancel")
          }
          Spacer(modifier = Modifier.size(8.dp))
          Button(
            onClick = { onConfirm(alias) },
            enabled = alias.isNotBlank() && !isSubmitting,
            shape = MaterialTheme.shapes.medium,
          ) {
            Text("Add")
          }
        }
      }
    }
  }
}

private fun initialsFor(name: String): String {
  val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
  return when {
    parts.isEmpty() -> "?"
    parts.size == 1 -> parts[0].take(2).uppercase()
    else -> "${parts[0].first()}${parts[1].first()}".uppercase()
  }
}

private fun formatInr(paise: Long): String {
  val rupees = paise / 100.0
  val formatter = NumberFormat.getCurrencyInstance(Locale.Builder().setLanguage("en").setRegion("IN").build())
  return formatter.format(rupees)
}
