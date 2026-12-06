package khatavaani.core.domain

import khatavaani.core.model.AppResult
import khatavaani.core.model.NewPartyInput
import khatavaani.core.model.Party
import kotlinx.coroutines.flow.Flow

/**
 * Manages supplier ledger entries, search, creation, and aliases.
 */
interface SupplierRepository {
  fun observeSuppliers(query: String): Flow<List<Party>>
  suspend fun refreshSuppliers(): AppResult<Unit>
  suspend fun createSupplier(input: NewPartyInput): AppResult<Party>
  suspend fun updateSupplier(supplierId: String, input: NewPartyInput): AppResult<Party>
  suspend fun addAlias(supplierId: String, alias: String): AppResult<Party>
}
