package khatavaani.data.cloud

import java.io.IOException
import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.NewPartyInput
import khatavaani.core.model.NewTransactionInput
import khatavaani.core.model.PartyType
import khatavaani.core.model.TransactionDirection
import khatavaani.data.cloud.api.CustomerTransactionCreateDto
import khatavaani.data.cloud.api.CustomerTransactionDto
import khatavaani.data.cloud.api.CustomersApi
import khatavaani.data.cloud.api.PartyAliasCreateDto
import khatavaani.data.cloud.api.PartyCreateDto
import khatavaani.data.cloud.api.PartyDto
import khatavaani.data.cloud.api.PartyUpdateDto
import khatavaani.data.cloud.api.SupplierTransactionCreateDto
import khatavaani.data.cloud.api.SupplierTransactionDto
import khatavaani.data.cloud.api.SuppliersApi
import khatavaani.data.cloud.api.TransactionHistoryItemDto
import khatavaani.data.cloud.api.TransactionsApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudTransactionRepositoryTest {

  private class FakeCustomersApi : CustomersApi {
    var balance = "0.00"
    override suspend fun listCustomers(): List<PartyDto> = listOf(
      PartyDto(id = "c-1", name = "Suresh", outstandingBalance = balance),
    )
    override suspend fun searchCustomers(query: String): List<PartyDto> = listCustomers()
    override suspend fun createCustomer(payload: PartyCreateDto): PartyDto = error("unused")
    override suspend fun updateCustomer(customerId: String, payload: PartyUpdateDto): PartyDto = error("unused")
    override suspend fun addCustomerAlias(customerId: String, payload: PartyAliasCreateDto): PartyDto = error("unused")
  }

  private class FakeSuppliersApi : SuppliersApi {
    override suspend fun listSuppliers(): List<PartyDto> = emptyList()
    override suspend fun searchSuppliers(query: String): List<PartyDto> = emptyList()
    override suspend fun createSupplier(payload: PartyCreateDto): PartyDto = error("unused")
    override suspend fun updateSupplier(supplierId: String, payload: PartyUpdateDto): PartyDto = error("unused")
    override suspend fun addSupplierAlias(supplierId: String, payload: PartyAliasCreateDto): PartyDto = error("unused")
  }

  private class FakeTransactionsApi(
    private val customersApi: FakeCustomersApi,
  ) : TransactionsApi {
    private val customerTxns = mutableListOf<CustomerTransactionDto>()
    var failure: Throwable? = null

    override suspend fun listCustomerTransactions(
      customerId: String,
      limit: Int,
      offset: Int,
    ): List<CustomerTransactionDto> {
      failure?.let { throw it }
      return customerTxns.filter { it.customerId == customerId }
    }

    override suspend fun createCustomerTransaction(
      payload: CustomerTransactionCreateDto,
    ): CustomerTransactionDto {
      failure?.let { throw it }
      customersApi.balance = payload.amount
      val created = CustomerTransactionDto(
        id = "tx-${customerTxns.size + 1}",
        customerId = payload.customerId,
        type = payload.type,
        amount = payload.amount,
        balanceAfter = payload.amount,
        note = payload.note,
        createdAt = "2026-12-06T10:00:00Z",
      )
      customerTxns.add(0, created)
      return created
    }

    override suspend fun listSupplierTransactions(
      supplierId: String,
      limit: Int,
      offset: Int,
    ): List<SupplierTransactionDto> = emptyList()

    override suspend fun createSupplierTransaction(
      payload: SupplierTransactionCreateDto,
    ): SupplierTransactionDto = error("unused")

    override suspend fun listHistory(
      partyKind: String?,
      limit: Int,
      offset: Int,
    ): List<TransactionHistoryItemDto> {
      failure?.let { throw it }
      return customerTxns.map {
        TransactionHistoryItemDto(
          id = it.id,
          partyKind = "customer",
          partyId = it.customerId,
          partyName = "Suresh",
          type = it.type,
          amount = it.amount,
          note = it.note,
          createdAt = it.createdAt,
        )
      }
    }
  }

  @Test
  fun `addTransaction posts to api, updates party balance, and maps network errors`() = runTest {
    val customersApi = FakeCustomersApi()
    val customerRepo = CloudCustomerRepository(customersApi)
    val supplierRepo = CloudSupplierRepository(FakeSuppliersApi())
    val txApi = FakeTransactionsApi(customersApi)
    val repo = CloudTransactionRepository(txApi, customerRepo, supplierRepo)

    customerRepo.refreshCustomers()

    val created = repo.addTransaction(
      NewTransactionInput(
        partyId = "c-1",
        partyType = PartyType.CUSTOMER,
        direction = TransactionDirection.CREDIT_GIVEN,
        amountPaise = 25050L,
        note = "Sugar",
        idempotencyKey = "idem-1",
      ),
    )
    assertTrue(created is AppResult.Success)
    assertEquals(25050L, (created as AppResult.Success).data.amountPaise)

    val party = repo.observeParty("c-1", PartyType.CUSTOMER).first()
    assertEquals(25050L, party?.outstandingBalancePaise)

    assertTrue(repo.refreshHistory(null) is AppResult.Success)
    assertEquals(1, repo.observeHistory(null).first().size)

    txApi.failure = IOException("offline")
    assertEquals(
      AppResult.Failure(AppError.NetworkUnavailable),
      repo.refreshPartyTransactions("c-1", PartyType.CUSTOMER),
    )
  }
}
