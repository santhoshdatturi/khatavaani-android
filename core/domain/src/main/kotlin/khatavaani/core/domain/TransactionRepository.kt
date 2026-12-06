package khatavaani.core.domain

import khatavaani.core.model.AppResult
import khatavaani.core.model.LedgerTransaction
import khatavaani.core.model.NewTransactionInput
import khatavaani.core.model.Party
import khatavaani.core.model.PartyType
import kotlinx.coroutines.flow.Flow

/**
 * Manages manual and voice-backed credit/payment transactions and chronological history.
 */
interface TransactionRepository {
  fun observeParty(partyId: String, partyType: PartyType): Flow<Party?>
  fun observePartyTransactions(partyId: String, partyType: PartyType): Flow<List<LedgerTransaction>>
  fun observeHistory(partyType: PartyType? = null): Flow<List<LedgerTransaction>>
  suspend fun refreshPartyTransactions(partyId: String, partyType: PartyType): AppResult<Unit>
  suspend fun refreshHistory(partyType: PartyType? = null): AppResult<Unit>
  suspend fun addTransaction(input: NewTransactionInput): AppResult<LedgerTransaction>
}
