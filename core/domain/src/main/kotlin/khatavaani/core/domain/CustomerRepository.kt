package khatavaani.core.domain

import khatavaani.core.model.AppResult
import khatavaani.core.model.NewPartyInput
import khatavaani.core.model.Party
import kotlinx.coroutines.flow.Flow

/**
 * Manages customer ledger entries, search, creation, and aliases.
 */
interface CustomerRepository {
  fun observeCustomers(query: String): Flow<List<Party>>
  suspend fun refreshCustomers(): AppResult<Unit>
  suspend fun createCustomer(input: NewPartyInput): AppResult<Party>
  suspend fun updateCustomer(customerId: String, input: NewPartyInput): AppResult<Party>
  suspend fun addAlias(customerId: String, alias: String): AppResult<Party>
}
