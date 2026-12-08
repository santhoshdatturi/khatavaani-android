package khatavaani.data.cloud

import java.io.IOException
import khatavaani.core.domain.PartyFuzzyMatcher
import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.NewPartyInput
import khatavaani.core.model.Party
import khatavaani.core.model.PartyType
import khatavaani.data.cloud.api.PartyCreateDto
import khatavaani.data.cloud.api.PartyDto
import khatavaani.data.cloud.api.PartyUpdateDto
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import retrofit2.HttpException

private const val SEARCH_DEBOUNCE_MS = 250L

internal class CloudPartyStore(
  private val type: PartyType,
) {
  private val state = MutableStateFlow<List<Party>>(emptyList())

  fun observe(
    query: String,
    searchRemote: suspend (String) -> List<PartyDto>,
  ): Flow<List<Party>> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) {
      return state.map { list -> list.filter { !it.isArchived } }
    }
    return flow {
      // Quick view from in-memory cache while debouncing; also acts as offline fallback
      val localFallback = state.value.filter { !it.isArchived && PartyFuzzyMatcher.matchesQuery(it, trimmed) }
      emit(localFallback)
      delay(SEARCH_DEBOUNCE_MS)
      runCatching {
        searchRemote(trimmed).map { it.toDomain(type) }.filter { !it.isArchived }
      }.onSuccess { remoteParties ->
        emit(remoteParties)
      }
    }
  }

  suspend fun refresh(fetch: suspend () -> List<PartyDto>): AppResult<Unit> = try {
    state.value = fetch().map { it.toDomain(type) }
    AppResult.Success(Unit)
  } catch (e: HttpException) {
    AppResult.Failure(mapHttpError(e))
  } catch (e: IOException) {
    AppResult.Failure(AppError.NetworkUnavailable)
  } catch (e: Exception) {
    AppResult.Failure(AppError.Unknown)
  }

  suspend fun create(
    input: NewPartyInput,
    submit: suspend (PartyCreateDto) -> PartyDto,
  ): AppResult<Party> {
    val cleanedName = input.name.trim().replace(Regex("\\s+"), " ")
    if (cleanedName.isEmpty()) {
      return AppResult.Failure(AppError.Validation("partyName"))
    }
    val payload = PartyCreateDto(
      name = cleanedName,
      phone = input.phone?.trim()?.ifEmpty { null },
      aliases = input.aliases.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
      photoFileId = input.photoFileId,
    )
    return try {
      val created = submit(payload).toDomain(type)
      state.value = listOf(created) + state.value.filterNot { it.id == created.id }
      AppResult.Success(created)
    } catch (e: HttpException) {
      AppResult.Failure(mapHttpError(e))
    } catch (e: IOException) {
      AppResult.Failure(AppError.NetworkUnavailable)
    } catch (e: Exception) {
      AppResult.Failure(AppError.Unknown)
    }
  }

  suspend fun update(
    input: NewPartyInput,
    submit: suspend (PartyUpdateDto) -> PartyDto,
  ): AppResult<Party> {
    val cleanedName = input.name.trim().replace(Regex("\\s+"), " ")
    if (cleanedName.isEmpty()) {
      return AppResult.Failure(AppError.Validation("partyName"))
    }
    val payload = PartyUpdateDto(
      name = cleanedName,
      phone = input.phone?.trim()?.ifEmpty { null },
      aliases = input.aliases.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
      photoFileId = input.photoFileId,
    )
    return try {
      val updated = submit(payload).toDomain(type)
      state.value = state.value.map { if (it.id == updated.id) updated else it }
      AppResult.Success(updated)
    } catch (e: HttpException) {
      AppResult.Failure(mapHttpError(e))
    } catch (e: IOException) {
      AppResult.Failure(AppError.NetworkUnavailable)
    } catch (e: Exception) {
      AppResult.Failure(AppError.Unknown)
    }
  }

  suspend fun addAlias(
    alias: String,
    submit: suspend (String) -> PartyDto,
  ): AppResult<Party> {
    val cleanedAlias = alias.trim().replace(Regex("\\s+"), " ")
    if (cleanedAlias.isEmpty()) {
      return AppResult.Failure(AppError.Validation("alias"))
    }
    return try {
      val updated = submit(cleanedAlias).toDomain(type)
      state.value = state.value.map { if (it.id == updated.id) updated else it }
      AppResult.Success(updated)
    } catch (e: HttpException) {
      AppResult.Failure(mapHttpError(e))
    } catch (e: IOException) {
      AppResult.Failure(AppError.NetworkUnavailable)
    } catch (e: Exception) {
      AppResult.Failure(AppError.Unknown)
    }
  }

  private fun mapHttpError(exception: HttpException): AppError = when (exception.code()) {
    401, 403 -> AppError.Unauthorized
    422 -> AppError.Validation("partyName")
    else -> AppError.Unknown
  }
}
