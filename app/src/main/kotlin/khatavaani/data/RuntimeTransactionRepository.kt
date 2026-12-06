package khatavaani.data

import javax.inject.Inject
import javax.inject.Singleton
import khatavaani.core.domain.AppModeRepository
import khatavaani.core.domain.CloudData
import khatavaani.core.domain.LocalData
import khatavaani.core.domain.TransactionRepository
import khatavaani.core.model.AppMode
import khatavaani.core.model.AppResult
import khatavaani.core.model.LedgerTransaction
import khatavaani.core.model.NewTransactionInput
import khatavaani.core.model.Party
import khatavaani.core.model.PartyType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class RuntimeTransactionRepository @Inject constructor(
  private val appModeRepository: AppModeRepository,
  @param:CloudData private val cloudTransactionRepository: TransactionRepository,
  @param:LocalData private val localTransactionRepository: TransactionRepository,
) : TransactionRepository {

  private fun delegateFor(mode: AppMode): TransactionRepository = when (mode) {
    AppMode.CLOUD -> cloudTransactionRepository
    AppMode.LOCAL -> localTransactionRepository
  }

  override fun observeParty(partyId: String, partyType: PartyType): Flow<Party?> =
    appModeRepository.activeMode.flatMapLatest { mode ->
      delegateFor(mode).observeParty(partyId, partyType)
    }

  override fun observePartyTransactions(
    partyId: String,
    partyType: PartyType,
  ): Flow<List<LedgerTransaction>> =
    appModeRepository.activeMode.flatMapLatest { mode ->
      delegateFor(mode).observePartyTransactions(partyId, partyType)
    }

  override fun observeHistory(partyType: PartyType?): Flow<List<LedgerTransaction>> =
    appModeRepository.activeMode.flatMapLatest { mode ->
      delegateFor(mode).observeHistory(partyType)
    }

  override suspend fun refreshPartyTransactions(
    partyId: String,
    partyType: PartyType,
  ): AppResult<Unit> =
    delegateFor(appModeRepository.activeMode.first()).refreshPartyTransactions(partyId, partyType)

  override suspend fun refreshHistory(partyType: PartyType?): AppResult<Unit> =
    delegateFor(appModeRepository.activeMode.first()).refreshHistory(partyType)

  override suspend fun addTransaction(input: NewTransactionInput): AppResult<LedgerTransaction> =
    delegateFor(appModeRepository.activeMode.first()).addTransaction(input)
}
