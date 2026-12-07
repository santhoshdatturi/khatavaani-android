package khatavaani.core.ui.ledger

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Truck
import com.composables.icons.lucide.Users
import com.composables.icons.lucide.X
import khatavaani.core.model.Party
import khatavaani.core.model.PartyType
import khatavaani.core.mvi.LedgerIntent
import khatavaani.core.mvi.LedgerViewModel
import khatavaani.core.ui.common.toUserMessage
import khatavaani.core.ui.components.BalanceDisplay
import khatavaani.core.ui.components.CreatePartyDialog
import khatavaani.core.ui.components.NewPartyBadgeIcon
import khatavaani.core.ui.components.PartyAvatar
import khatavaani.core.ui.components.TopToastHost
import khatavaani.core.ui.theme.KhataVaaniTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerScreen(
  onPartyClick: (Party) -> Unit,
  viewModel: LedgerViewModel = hiltViewModel(),
  modifier: Modifier = Modifier,
) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  var showCreateDialog by remember { mutableStateOf(false) }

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
                onRowClick = { onPartyClick(party) },
              )
              if (index < state.parties.lastIndex) {
                HorizontalDivider(
                  color = KhataVaaniTheme.colors.border,
                  modifier = Modifier.padding(horizontal = 16.dp),
                )
              }
            }
          }
        }
      }
    }

    FloatingActionButton(
      onClick = { showCreateDialog = true },
      containerColor = MaterialTheme.colorScheme.surface,
      contentColor = MaterialTheme.colorScheme.onSurface,
      shape = CircleShape,
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 20.dp, bottom = 84.dp)
        .size(48.dp),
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
      initialType = state.selectedType,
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
      onConfirm = { _, name, phone, aliases ->
        viewModel.onIntent(LedgerIntent.CreateParty(name, phone, aliases))
        showCreateDialog = false
      },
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
      PartyAvatar(
        name = party.name,
        photoUrl = party.photoUrl,
        size = 48.dp,
      )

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

    BalanceDisplay(
      balancePaise = party.outstandingBalancePaise,
      partyType = party.type,
      fontSize = 16.sp,
      iconSize = 18.dp,
    )
  }
}
