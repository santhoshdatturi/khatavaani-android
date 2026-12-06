package khatavaani.data.cloud

import java.io.IOException
import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.NewPartyInput
import khatavaani.core.model.PartyType
import khatavaani.data.cloud.api.CustomersApi
import khatavaani.data.cloud.api.PartyAliasCreateDto
import khatavaani.data.cloud.api.PartyCreateDto
import khatavaani.data.cloud.api.PartyDto
import khatavaani.data.cloud.api.PartyUpdateDto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudLedgerRepositoryTest {

  private class FakeCustomersApi : CustomersApi {
    var customers = mutableListOf(
      PartyDto(
        id = "c-1",
        name = "Suresh General",
        phone = "9876543210",
        aliases = listOf("Suresh Bhai"),
        outstandingBalance = "1250.50",
      ),
    )
    var failure: Throwable? = null

    override suspend fun listCustomers(): List<PartyDto> {
      failure?.let { throw it }
      return customers
    }

    override suspend fun createCustomer(payload: PartyCreateDto): PartyDto {
      failure?.let { throw it }
      val created = PartyDto(
        id = "c-${customers.size + 1}",
        name = payload.name,
        phone = payload.phone,
        aliases = payload.aliases,
        outstandingBalance = "0.00",
      )
      customers.add(0, created)
      return created
    }

    override suspend fun updateCustomer(customerId: String, payload: PartyUpdateDto): PartyDto {
      failure?.let { throw it }
      val index = customers.indexOfFirst { it.id == customerId }
      val updated = customers[index].copy(
        name = payload.name,
        phone = payload.phone,
        aliases = payload.aliases,
        photoFileId = payload.photoFileId,
      )
      customers[index] = updated
      return updated
    }

    override suspend fun addCustomerAlias(customerId: String, payload: PartyAliasCreateDto): PartyDto {
      failure?.let { throw it }
      val index = customers.indexOfFirst { it.id == customerId }
      val existing = customers[index]
      val updated = existing.copy(aliases = existing.aliases + payload.alias)
      customers[index] = updated
      return updated
    }
  }

  @Test
  fun `refresh, create, fuzzy filter, and addAlias work for cloud customer repository`() = runTest {
    val api = FakeCustomersApi()
    val repo = CloudCustomerRepository(api)

    assertTrue(repo.refreshCustomers() is AppResult.Success)
    val initial = repo.observeCustomers("").first()
    assertEquals(1, initial.size)
    assertEquals(125050L, initial.first().outstandingBalancePaise)

    val created = repo.createCustomer(
      NewPartyInput(
        type = PartyType.CUSTOMER,
        name = "Meena Dairy",
        aliases = listOf("Milk Didi"),
      ),
    )
    assertTrue(created is AppResult.Success)

    val filtered = repo.observeCustomers("Didi").first()
    assertEquals(1, filtered.size)
    assertEquals("Meena Dairy", filtered.first().name)

    val aliased = repo.addAlias(filtered.first().id, "Dairy Shop")
    assertTrue(aliased is AppResult.Success)
    assertEquals(listOf("Milk Didi", "Dairy Shop"), (aliased as AppResult.Success).data.aliases)

    api.failure = IOException("offline")
    assertEquals(AppResult.Failure(AppError.NetworkUnavailable), repo.refreshCustomers())
  }
}
