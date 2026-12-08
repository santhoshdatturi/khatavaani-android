package khatavaani.data.cloud

import javax.inject.Inject
import javax.inject.Singleton
import khatavaani.core.domain.SupplierRepository
import khatavaani.core.model.AppResult
import khatavaani.core.model.NewPartyInput
import khatavaani.core.model.Party
import khatavaani.core.model.PartyType
import khatavaani.data.cloud.api.PartyAliasCreateDto
import khatavaani.data.cloud.api.SuppliersApi
import kotlinx.coroutines.flow.Flow

@Singleton
class CloudSupplierRepository @Inject constructor(
  private val api: SuppliersApi,
) : SupplierRepository {

  private val store = CloudPartyStore(PartyType.SUPPLIER)

  override fun observeSuppliers(query: String): Flow<List<Party>> =
    store.observe(query) { cleaned -> api.searchSuppliers(cleaned) }

  override suspend fun refreshSuppliers(): AppResult<Unit> =
    store.refresh { api.listSuppliers() }

  override suspend fun createSupplier(input: NewPartyInput): AppResult<Party> =
    store.create(input) { payload -> api.createSupplier(payload) }

  override suspend fun updateSupplier(supplierId: String, input: NewPartyInput): AppResult<Party> =
    store.update(input) { payload -> api.updateSupplier(supplierId, payload) }

  override suspend fun addAlias(supplierId: String, alias: String): AppResult<Party> =
    store.addAlias(alias) { cleaned ->
      api.addSupplierAlias(supplierId, PartyAliasCreateDto(cleaned))
    }
}
