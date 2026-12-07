package khatavaani.core.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.History
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Truck
import com.composables.icons.lucide.Users
import khatavaani.core.model.PartyType
import khatavaani.core.mvi.HistoryIntent
import khatavaani.core.mvi.HistoryViewModel
import khatavaani.core.ui.common.toUserMessage
import khatavaani.core.ui.components.TopToastHost
import khatavaani.core.ui.components.TransactionRow
import khatavaani.core.ui.theme.KhataVaaniTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
  onPartyClick: (partyId: String, partyType: PartyType) -> Unit,
  viewModel: HistoryViewModel = hiltViewModel(),
  modifier: Modifier = Modifier,
) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  val selectedTabIndex = when (state.selectedFilter) {
    null -> 0
    PartyType.CUSTOMER -> 1
    PartyType.SUPPLIER -> 2
  }

  Box(modifier = modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize()) {
      PrimaryTabRow(
        selectedTabIndex = selectedTabIndex,
        containerColor = MaterialTheme.colorScheme.background,
      ) {
        Tab(
          selected = selectedTabIndex == 0,
          onClick = { viewModel.onIntent(HistoryIntent.SelectFilter(null)) },
          text = { Text("All") },
        )
        Tab(
          selected = selectedTabIndex == 1,
          onClick = { viewModel.onIntent(HistoryIntent.SelectFilter(PartyType.CUSTOMER)) },
          text = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(Lucide.Users, contentDescription = null, modifier = Modifier.size(16.dp))
              Text("Customers")
            }
          },
        )
        Tab(
          selected = selectedTabIndex == 2,
          onClick = { viewModel.onIntent(HistoryIntent.SelectFilter(PartyType.SUPPLIER)) },
          text = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(Lucide.Truck, contentDescription = null, modifier = Modifier.size(16.dp))
              Text("Suppliers")
            }
          },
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
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Surface(
                modifier = Modifier.size(52.dp),
                shape = CircleShape,
                color = KhataVaaniTheme.colors.muted,
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Lucide.History,
                    contentDescription = null,
                    tint = KhataVaaniTheme.colors.mutedForeground,
                    modifier = Modifier.size(24.dp),
                  )
                }
              }
              Text(
                text = "No transactions yet",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
              )
              Text(
                text = "All credit and payment entries across customers and suppliers appear here.",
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
            contentPadding = PaddingValues(bottom = 88.dp),
          ) {
            itemsIndexed(state.transactions, key = { _, tx -> tx.id }) { index, tx ->
              TransactionRow(
                transaction = tx,
                showPartyInfo = true,
                showPartyBadge = state.selectedFilter == null,
                resolveAudioUrl = { viewModel.resolveAudioUrl(it) },
                onClick = { onPartyClick(tx.partyId, tx.partyType) },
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

    TopToastHost(
      message = state.error?.toUserMessage(),
      isError = true,
      onDismiss = { viewModel.onIntent(HistoryIntent.DismissError) },
    )
  }
}
