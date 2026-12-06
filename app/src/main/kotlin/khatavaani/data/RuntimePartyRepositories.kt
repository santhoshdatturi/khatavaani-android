package khatavaani.data

import javax.inject.Inject
import javax.inject.Singleton
import khatavaani.core.domain.AppModeRepository
import khatavaani.core.domain.CloudData
import khatavaani.core.domain.CustomerRepository
import khatavaani.core.domain.LocalData
import khatavaani.core.domain.SupplierRepository
import khatavaani.core.model.AppMode
import khatavaani.core.model.AppResult
import khatavaani.core.model.NewPartyInput
import khatavaani.core.model.Party
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest

@Singleton
class RuntimeCustomerRepository @Inject constructor(
  private val appModeRepository: AppModeRepository,
  @param:CloudData private val cloudCustomerRepository: CustomerRepository,
  @param:LocalData private val localCustomerRepository: CustomerRepository,
) : CustomerRepository {

  private fun delegateFor(mode: AppMode): CustomerRepository = when (mode) {
    AppMode.CLOUD -> cloudCustomerRepository
    AppMode.LOCAL -> localCustomerRepository
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  override fun observeCustomers(query: String): Flow<List<Party>> =
    appModeRepository.activeMode.flatMapLatest { mode ->
      delegateFor(mode).observeCustomers(query)
    }

  override suspend fun refreshCustomers(): AppResult<Unit> =
    delegateFor(appModeRepository.activeMode.first()).refreshCustomers()

  override suspend fun createCustomer(input: NewPartyInput): AppResult<Party> =
    delegateFor(appModeRepository.activeMode.first()).createCustomer(input)

  override suspend fun updateCustomer(customerId: String, input: NewPartyInput): AppResult<Party> =
    delegateFor(appModeRepository.activeMode.first()).updateCustomer(customerId, input)

  override suspend fun addAlias(customerId: String, alias: String): AppResult<Party> =
    delegateFor(appModeRepository.activeMode.first()).addAlias(customerId, alias)
}

@Singleton
class RuntimeSupplierRepository @Inject constructor(
  private val appModeRepository: AppModeRepository,
  @param:CloudData private val cloudSupplierRepository: SupplierRepository,
  @param:LocalData private val localSupplierRepository: SupplierRepository,
) : SupplierRepository {

  private fun delegateFor(mode: AppMode): SupplierRepository = when (mode) {
    AppMode.CLOUD -> cloudSupplierRepository
    AppMode.LOCAL -> localSupplierRepository
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  override fun observeSuppliers(query: String): Flow<List<Party>> =
    appModeRepository.activeMode.flatMapLatest { mode ->
      delegateFor(mode).observeSuppliers(query)
    }

  override suspend fun refreshSuppliers(): AppResult<Unit> =
    delegateFor(appModeRepository.activeMode.first()).refreshSuppliers()

  override suspend fun createSupplier(input: NewPartyInput): AppResult<Party> =
    delegateFor(appModeRepository.activeMode.first()).createSupplier(input)

  override suspend fun updateSupplier(supplierId: String, input: NewPartyInput): AppResult<Party> =
    delegateFor(appModeRepository.activeMode.first()).updateSupplier(supplierId, input)

  override suspend fun addAlias(supplierId: String, alias: String): AppResult<Party> =
    delegateFor(appModeRepository.activeMode.first()).addAlias(supplierId, alias)
}
