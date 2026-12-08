package khatavaani.data.cloud

import javax.inject.Inject
import javax.inject.Singleton
import khatavaani.core.domain.CustomerRepository
import khatavaani.core.model.AppResult
import khatavaani.core.model.NewPartyInput
import khatavaani.core.model.Party
import khatavaani.core.model.PartyType
import khatavaani.data.cloud.api.CustomersApi
import khatavaani.data.cloud.api.PartyAliasCreateDto
import kotlinx.coroutines.flow.Flow

@Singleton
class CloudCustomerRepository @Inject constructor(
  private val api: CustomersApi,
) : CustomerRepository {

  private val store = CloudPartyStore(PartyType.CUSTOMER)

  override fun observeCustomers(query: String): Flow<List<Party>> =
    store.observe(query) { cleaned -> api.searchCustomers(cleaned) }

  override suspend fun refreshCustomers(): AppResult<Unit> =
    store.refresh { api.listCustomers() }

  override suspend fun createCustomer(input: NewPartyInput): AppResult<Party> =
    store.create(input) { payload -> api.createCustomer(payload) }

  override suspend fun updateCustomer(customerId: String, input: NewPartyInput): AppResult<Party> =
    store.update(input) { payload -> api.updateCustomer(customerId, payload) }

  override suspend fun addAlias(customerId: String, alias: String): AppResult<Party> =
    store.addAlias(alias) { cleaned ->
      api.addCustomerAlias(customerId, PartyAliasCreateDto(cleaned))
    }
}
