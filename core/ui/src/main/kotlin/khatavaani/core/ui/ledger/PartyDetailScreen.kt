package khatavaani.core.ui.ledger

import android.Manifest
import android.content.pm.PackageManager
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.composables.icons.lucide.ArrowDownLeft
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.ArrowUpRight
import com.composables.icons.lucide.Camera
import com.composables.icons.lucide.FileText
import com.composables.icons.lucide.IndianRupee
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Mic
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Phone
import com.composables.icons.lucide.ReceiptText
import com.composables.icons.lucide.Square
import com.composables.icons.lucide.Tag
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.Truck
import com.composables.icons.lucide.User
import com.composables.icons.lucide.Users
import com.composables.icons.lucide.X
import khatavaani.core.model.Party
import khatavaani.core.model.PartyType
import khatavaani.core.model.TransactionDirection
import khatavaani.core.mvi.PartyDetailIntent
import khatavaani.core.mvi.PartyDetailViewModel
import khatavaani.core.mvi.VoiceIntent
import khatavaani.core.mvi.VoiceViewModel
import khatavaani.core.ui.common.formatInr
import khatavaani.core.ui.common.toUserMessage
import khatavaani.core.ui.components.BalanceDisplay
import khatavaani.core.ui.components.PartyAvatar
import khatavaani.core.ui.components.TopToastHost
import khatavaani.core.ui.components.TransactionFormDialog
import khatavaani.core.ui.components.TransactionRow
import khatavaani.core.ui.theme.FigtreeFontFamily
import khatavaani.core.ui.theme.KhataVaaniTheme
import khatavaani.core.ui.voice.FloatingVoiceButton
import khatavaani.core.ui.voice.VoiceReviewDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartyDetailScreen(
  partyId: String,
  partyType: PartyType,
  onBack: () -> Unit,
  viewModel: PartyDetailViewModel = hiltViewModel(),
  voiceViewModel: VoiceViewModel = hiltViewModel(),
  modifier: Modifier = Modifier,
) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  val voiceState by voiceViewModel.state.collectAsStateWithLifecycle()
  val customers by voiceViewModel.customersFlow.collectAsStateWithLifecycle(emptyList())
  val suppliers by voiceViewModel.suppliersFlow.collectAsStateWithLifecycle(emptyList())
  var activeDirectionDialog by remember { mutableStateOf<TransactionDirection?>(null) }
  var showEditDialog by remember { mutableStateOf(false) }
  var localVoiceToast by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(partyId, partyType) {
    viewModel.onIntent(PartyDetailIntent.Load(partyId, partyType))
  }

  val party = state.party
  val isSupplier = partyType == PartyType.SUPPLIER
  val partyIcon = if (isSupplier) Lucide.Truck else Lucide.Users
  val partyLabel = if (isSupplier) "Supplier" else "Customer"
  val creditDirection = TransactionDirection.creditFor(partyType)
  val paymentDirection = TransactionDirection.paymentFor(partyType)
  val activeToast = localVoiceToast
    ?: voiceState.error?.toUserMessage()
    ?: voiceState.serverMessage
    ?: voiceState.toastMessage
    ?: state.error?.toUserMessage()
    ?: state.toastMessage
  val isToastError = localVoiceToast != null || voiceState.error != null || voiceState.serverMessage != null || state.error != null

  Box(modifier = modifier.fillMaxSize()) {
    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      topBar = {
        TopAppBar(
          navigationIcon = {
            IconButton(onClick = onBack) {
              Icon(
                imageVector = Lucide.ArrowLeft,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.onBackground,
              )
            }
          },
          title = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = partyIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = partyLabel,
                style = MaterialTheme.typography.titleLarge,
              )
            }
          },
          actions = {
            if (party != null) {
              OutlinedButton(
                onClick = {
                  viewModel.onIntent(PartyDetailIntent.ResetEditPhotoState)
                  showEditDialog = true
                },
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                  .padding(end = 12.dp)
                  .heightIn(min = 40.dp),
              ) {
                Icon(
                  imageVector = Lucide.Pencil,
                  contentDescription = null,
                  modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text("Edit")
              }
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
          ),
        )
      },
    ) { innerPadding ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {

      // Flat party header & balance (React frontend layout, no card wrapper)
      val balancePaise = party?.outstandingBalancePaise ?: 0L
      val isNegative = balancePaise < 0L
      val isPositive = balancePaise > 0L
      val balanceLabel = when {
        isNegative -> "Advance"
        isSupplier -> "To pay"
        else -> "To collect"
      }
      val balanceColor = when {
        balancePaise == 0L -> KhataVaaniTheme.colors.mutedForeground
        isSupplier -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier
            .weight(1f)
            .padding(end = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          PartyAvatar(
            name = party?.name ?: partyLabel,
            photoUrl = party?.photoUrl,
            size = 56.dp,
          )

          Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
              text = party?.name ?: partyLabel,
              style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
              ),
              color = MaterialTheme.colorScheme.onBackground,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            party?.phone?.takeIf { it.isNotBlank() }?.let { phone ->
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Icon(
                  imageVector = Lucide.Phone,
                  contentDescription = null,
                  tint = KhataVaaniTheme.colors.mutedForeground,
                  modifier = Modifier.size(13.dp),
                )
                Text(
                  text = phone,
                  style = MaterialTheme.typography.bodyMedium,
                  color = KhataVaaniTheme.colors.mutedForeground,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        Column(
          horizontalAlignment = Alignment.End,
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = balanceLabel,
            style = MaterialTheme.typography.bodySmall,
            color = KhataVaaniTheme.colors.mutedForeground,
          )
          BalanceDisplay(
            balancePaise = balancePaise,
            partyType = partyType,
            fontSize = 22.sp,
            iconSize = 18.dp,
          )
        }
      }

      // Action buttons row (flat, no card)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = { activeDirectionDialog = creditDirection },
          shape = MaterialTheme.shapes.medium,
          border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
          colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.onBackground,
          ),
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp),
        ) {
          Icon(
            imageVector = Lucide.ArrowUpRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.size(6.dp))
          Text(if (isSupplier) "Add credit owed" else "Add credit", maxLines = 1)
        }

        Button(
          onClick = { activeDirectionDialog = paymentDirection },
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp),
        ) {
          Icon(Lucide.ArrowDownLeft, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.size(6.dp))
          Text("Record payment", maxLines = 1)
        }
      }

      HorizontalDivider(
        color = KhataVaaniTheme.colors.border,
        modifier = Modifier.padding(top = 8.dp),
      )

      // Transactions section header
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Lucide.ReceiptText,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "Transactions",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        )
      }

      when {
        state.isLoading && state.transactions.isEmpty() -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        }
        state.transactions.isEmpty() -> {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(32.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                modifier = Modifier.size(52.dp),
                shape = CircleShape,
                color = KhataVaaniTheme.colors.muted,
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Lucide.ReceiptText,
                    contentDescription = null,
                    tint = KhataVaaniTheme.colors.mutedForeground,
                    modifier = Modifier.size(24.dp),
                  )
                }
              }
              Text(
                text = "No transactions recorded yet",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
              )
              Text(
                text = "Use Add credit or Record payment above to log an entry.",
                style = MaterialTheme.typography.bodySmall,
                color = KhataVaaniTheme.colors.mutedForeground,
                textAlign = TextAlign.Center,
              )
            }
          }
        }
        else -> {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
          ) {
            itemsIndexed(state.transactions, key = { _, tx -> tx.id }) { index, tx ->
              TransactionRow(
                transaction = tx,
                showPartyInfo = false,
                resolveAudioUrl = { viewModel.resolveAudioUrl(it) },
              )
              if (index < state.transactions.lastIndex) {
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
    }

    FloatingVoiceButton(
      isProcessing = voiceState.isProcessing,
      hasError = voiceState.error != null || voiceState.serverMessage != null,
      onAudioCaptured = { bytes, mimeType, durationSeconds ->
        voiceViewModel.onIntent(
          VoiceIntent.SubmitAudio(
            bytes = bytes,
            mimeType = mimeType,
            durationSeconds = durationSeconds,
            scopedPartyId = partyId,
            scopedPartyType = partyType,
          ),
        )
      },
      onPermissionDenied = {
        localVoiceToast = "Microphone permission is required to record voice entries."
      },
      onRecorderError = { msg -> localVoiceToast = msg },
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 16.dp, bottom = 96.dp),
    )

    TopToastHost(
      message = activeToast,
      isError = isToastError,
      onDismiss = {
        localVoiceToast = null
        if (voiceState.error != null || voiceState.serverMessage != null) {
          voiceViewModel.onIntent(VoiceIntent.DismissError)
        } else if (voiceState.toastMessage != null) {
          voiceViewModel.onIntent(VoiceIntent.DismissToast)
        } else if (state.error != null) {
          viewModel.onIntent(PartyDetailIntent.DismissError)
        } else {
          viewModel.onIntent(PartyDetailIntent.DismissToast)
        }
      },
    )
  }

  if (voiceState.parseResult != null) {
    VoiceReviewDialog(
      state = voiceState,
      customers = customers,
      suppliers = suppliers,
      scopedParty = party,
      onConfirmSingle = { id, type, direction, rawAmount, note ->
        voiceViewModel.onIntent(
          VoiceIntent.ConfirmSingleTransaction(id, type, direction, rawAmount, note),
        )
      },
      onConfirmBatch = { items ->
        voiceViewModel.onIntent(VoiceIntent.ConfirmBatchTransactions(items))
      },
      onConfirmCreateParty = { type, name, phone, rawAliases ->
        voiceViewModel.onIntent(VoiceIntent.ConfirmCreateParty(type, name, phone, rawAliases))
      },
      onUploadPartyPhoto = { bytes, filename, mimeType ->
        voiceViewModel.onIntent(VoiceIntent.UploadPartyPhoto(bytes, filename, mimeType))
      },
      onClearPartyPhoto = { voiceViewModel.onIntent(VoiceIntent.ClearPartyPhoto) },
      onOpenParty = { _, _ -> },
      onDismiss = { voiceViewModel.onIntent(VoiceIntent.DismissReview) },
    )
  }

  activeDirectionDialog?.let { direction ->
    TransactionFormDialog(
      party = party,
      direction = direction,
      isSubmitting = state.isSubmitting,
      onDismiss = { activeDirectionDialog = null },
      onConfirm = { chosenDirection, amount, note, audioBytes ->
        viewModel.onIntent(
          PartyDetailIntent.AddTransaction(
            direction = chosenDirection,
            rawAmount = amount,
            note = note,
            audioBytes = audioBytes,
          ),
        )
        activeDirectionDialog = null
      },
    )
  }

  if (showEditDialog && party != null) {
    EditPartyDialog(
      party = party,
      isSupplier = isSupplier,
      isSubmitting = state.isSubmitting,
      isUploadingPhoto = state.isUploadingPhoto,
      uploadedPhotoPreviewUrl = state.uploadedPhotoPreviewUrl,
      photoCleared = state.photoCleared,
      onPickPhoto = { bytes, filename, mimeType ->
        viewModel.onIntent(PartyDetailIntent.UploadPartyPhoto(bytes, filename, mimeType))
      },
      onClearPhoto = { viewModel.onIntent(PartyDetailIntent.ClearPartyPhoto) },
      onDismiss = {
        viewModel.onIntent(PartyDetailIntent.ResetEditPhotoState)
        showEditDialog = false
      },
      onConfirm = { name, phone, rawAliases ->
        viewModel.onIntent(PartyDetailIntent.UpdateParty(name, phone, rawAliases))
        showEditDialog = false
      },
    )
  }
}

@Composable
private fun EditPartyDialog(
  party: Party,
  isSupplier: Boolean,
  isSubmitting: Boolean,
  isUploadingPhoto: Boolean,
  uploadedPhotoPreviewUrl: String?,
  photoCleared: Boolean,
  onPickPhoto: (bytes: ByteArray, filename: String, mimeType: String) -> Unit,
  onClearPhoto: () -> Unit,
  onDismiss: () -> Unit,
  onConfirm: (name: String, phone: String, rawAliases: String) -> Unit,
) {
  var name by remember(party.id) { mutableStateOf(party.name) }
  var phone by remember(party.id) { mutableStateOf(party.phone.orEmpty()) }
  var aliases by remember(party.id) { mutableStateOf(party.aliases.joinToString(", ")) }
  val context = LocalContext.current

  val displayPhotoUrl = when {
    uploadedPhotoPreviewUrl != null -> uploadedPhotoPreviewUrl
    photoCleared -> null
    else -> party.photoUrl
  }

  val photoLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      val resolver = context.contentResolver
      val mimeType = resolver.getType(uri) ?: "image/jpeg"
      val filename = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
      } ?: "party-photo.jpg"
      val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
      if (bytes != null && bytes.isNotEmpty()) {
        onPickPhoto(bytes, filename, mimeType)
      }
    }
  }

  val textFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = KhataVaaniTheme.colors.border,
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
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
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
                Icon(
                  imageVector = if (isSupplier) Lucide.Truck else Lucide.Users,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
            Text(
              text = if (isSupplier) "Edit supplier" else "Edit customer",
              style = MaterialTheme.typography.titleLarge,
            )
          }

          IconButton(onClick = onDismiss) {
            Icon(Lucide.X, contentDescription = "Close", modifier = Modifier.size(18.dp))
          }
        }

        // Photo picker + Name field
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(modifier = Modifier.size(64.dp)) {
            Surface(
              modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .clickable(enabled = !isUploadingPhoto) {
                  photoLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                  )
                },
              shape = CircleShape,
              color = KhataVaaniTheme.colors.muted,
              border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
            ) {
              if (!displayPhotoUrl.isNullOrBlank()) {
                AsyncImage(
                  model = displayPhotoUrl,
                  contentDescription = "Party photo",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              } else {
                Box(contentAlignment = Alignment.Center) {
                  if (isUploadingPhoto) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                  } else {
                    Icon(
                      imageVector = Lucide.Camera,
                      contentDescription = "Change photo",
                      tint = KhataVaaniTheme.colors.mutedForeground,
                      modifier = Modifier.size(22.dp),
                    )
                  }
                }
              }
            }

            if (!displayPhotoUrl.isNullOrBlank() && !isUploadingPhoto) {
              Surface(
                modifier = Modifier
                  .size(22.dp)
                  .align(Alignment.TopEnd)
                  .clickable(onClick = onClearPhoto),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(Lucide.X, contentDescription = "Remove photo", modifier = Modifier.size(12.dp))
                }
              }
            }
          }

          OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(if (isSupplier) "Supplier name *" else "Customer name *") },
            placeholder = { Text(if (isSupplier) "Metro Wholesale" else "Ramesh Kumar") },
            leadingIcon = {
              Icon(
                imageVector = if (isSupplier) Lucide.Truck else Lucide.User,
                contentDescription = null,
                tint = KhataVaaniTheme.colors.mutedForeground,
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
              tint = KhataVaaniTheme.colors.mutedForeground,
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
              tint = KhataVaaniTheme.colors.mutedForeground,
              modifier = Modifier.size(18.dp),
            )
          },
          singleLine = true,
          shape = MaterialTheme.shapes.medium,
          colors = textFieldColors,
          modifier = Modifier.fillMaxWidth(),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(onClick = onDismiss, enabled = !isSubmitting) {
            Text("Cancel")
          }
          Spacer(modifier = Modifier.size(8.dp))
          Button(
            onClick = { onConfirm(name, phone, aliases) },
            enabled = name.isNotBlank() && !isSubmitting && !isUploadingPhoto,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.heightIn(min = 44.dp),
          ) {
            if (isSubmitting) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
              Spacer(modifier = Modifier.size(8.dp))
              Text("Saving")
            } else {
              Text("Save")
            }
          }
        }
      }
    }
  }
}
