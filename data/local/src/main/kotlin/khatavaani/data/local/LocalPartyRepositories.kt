package khatavaani.data.local

import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import khatavaani.core.domain.CustomerRepository
import khatavaani.core.domain.PartyFuzzyMatcher
import khatavaani.core.domain.SupplierRepository
import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.NewPartyInput
import khatavaani.core.model.Party
import khatavaani.core.model.PartyType
import khatavaani.data.local.db.PartyAliasEntity
import khatavaani.data.local.db.PartyDao
import khatavaani.data.local.db.PartyEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class LocalPartyStore @Inject constructor(
  private val partyDao: PartyDao,
) {
  fun observeParties(type: PartyType, query: String): Flow<List<Party>> =
    partyDao.observePartiesWithAliases(type.name).map { rows ->
      val parties = rows.map { it.toDomain() }
      if (query.isBlank()) parties else parties.filter { PartyFuzzyMatcher.matchesQuery(it, query) }
    }

  suspend fun createParty(type: PartyType, input: NewPartyInput): AppResult<Party> {
    val cleanedName = input.name.trim().replace(Regex("\\s+"), " ")
    if (cleanedName.isEmpty()) {
      return AppResult.Failure(AppError.Validation("partyName"))
    }
    val cleanedPhone = input.phone?.trim()?.ifEmpty { null }
    val partyId = UUID.randomUUID().toString()
    val now = System.currentTimeMillis()

    val entity = PartyEntity(
      id = partyId,
      type = type.name,
      name = cleanedName,
      phone = cleanedPhone,
      photoFileId = input.photoFileId,
      photoUrl = input.photoUrl,
      outstandingBalancePaise = 0L,
      isArchived = false,
      lastTxnAtMillis = now,
      createdAtMillis = now,
    )
    val aliasEntities = input.aliases
      .map { it.trim().replace(Regex("\\s+"), " ") }
      .filter { it.isNotEmpty() }
      .distinctBy { it.lowercase() }
      .map { alias ->
        PartyAliasEntity(
          partyId = partyId,
          alias = alias,
          normalizedAlias = alias.lowercase(),
        )
      }

    return try {
      partyDao.createPartyWithAliases(entity, aliasEntities)
      val created = partyDao.getPartyWithAliases(partyId)?.toDomain()
        ?: return AppResult.Failure(AppError.StorageFailure)
      AppResult.Success(created)
    } catch (e: Exception) {
      AppResult.Failure(AppError.StorageFailure)
    }
  }

  suspend fun updateParty(partyId: String, input: NewPartyInput): AppResult<Party> {
    val cleanedName = input.name.trim().replace(Regex("\\s+"), " ")
    if (cleanedName.isEmpty()) {
      return AppResult.Failure(AppError.Validation("partyName"))
    }
    val cleanedPhone = input.phone?.trim()?.ifEmpty { null }
    val aliasEntities = input.aliases
      .map { it.trim().replace(Regex("\\s+"), " ") }
      .filter { it.isNotEmpty() }
      .distinctBy { it.lowercase() }
      .map { alias ->
        PartyAliasEntity(
          partyId = partyId,
          alias = alias,
          normalizedAlias = alias.lowercase(),
        )
      }
    return try {
      partyDao.updatePartyWithAliases(
        partyId = partyId,
        name = cleanedName,
        phone = cleanedPhone,
        photoFileId = input.photoFileId,
        photoUrl = input.photoUrl,
        aliases = aliasEntities,
      )
      val updated = partyDao.getPartyWithAliases(partyId)?.toDomain()
        ?: return AppResult.Failure(AppError.Unknown)
      AppResult.Success(updated)
    } catch (e: Exception) {
      AppResult.Failure(AppError.StorageFailure)
    }
  }

  suspend fun addAlias(partyId: String, alias: String): AppResult<Party> {
    val cleanedAlias = alias.trim().replace(Regex("\\s+"), " ")
    if (cleanedAlias.isEmpty()) {
      return AppResult.Failure(AppError.Validation("alias"))
    }
    return try {
      partyDao.insertAliases(
        listOf(
          PartyAliasEntity(
            partyId = partyId,
            alias = cleanedAlias,
            normalizedAlias = cleanedAlias.lowercase(),
          ),
        ),
      )
      val updated = partyDao.getPartyWithAliases(partyId)?.toDomain()
        ?: return AppResult.Failure(AppError.Unknown)
      AppResult.Success(updated)
    } catch (e: Exception) {
      AppResult.Failure(AppError.StorageFailure)
    }
  }
}

@Singleton
class LocalCustomerRepository @Inject constructor(
  private val store: LocalPartyStore,
) : CustomerRepository {
  override fun observeCustomers(query: String): Flow<List<Party>> =
    store.observeParties(PartyType.CUSTOMER, query)

  override suspend fun refreshCustomers(): AppResult<Unit> = AppResult.Success(Unit)

  override suspend fun createCustomer(input: NewPartyInput): AppResult<Party> =
    store.createParty(PartyType.CUSTOMER, input)

  override suspend fun updateCustomer(customerId: String, input: NewPartyInput): AppResult<Party> =
    store.updateParty(customerId, input)

  override suspend fun addAlias(customerId: String, alias: String): AppResult<Party> =
    store.addAlias(customerId, alias)
}

@Singleton
class LocalSupplierRepository @Inject constructor(
  private val store: LocalPartyStore,
) : SupplierRepository {
  override fun observeSuppliers(query: String): Flow<List<Party>> =
    store.observeParties(PartyType.SUPPLIER, query)

  override suspend fun refreshSuppliers(): AppResult<Unit> = AppResult.Success(Unit)

  override suspend fun createSupplier(input: NewPartyInput): AppResult<Party> =
    store.createParty(PartyType.SUPPLIER, input)

  override suspend fun updateSupplier(supplierId: String, input: NewPartyInput): AppResult<Party> =
    store.updateParty(supplierId, input)

  override suspend fun addAlias(supplierId: String, alias: String): AppResult<Party> =
    store.addAlias(supplierId, alias)
}
