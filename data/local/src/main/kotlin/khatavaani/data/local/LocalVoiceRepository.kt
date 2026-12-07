package khatavaani.data.local

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import java.io.IOException
import java.math.BigDecimal
import java.net.SocketTimeoutException
import java.util.Base64
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import khatavaani.core.domain.PartyFuzzyMatcher
import khatavaani.core.domain.VoiceRepository
import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.Party
import khatavaani.core.model.PartyResolution
import khatavaani.core.model.PartyType
import khatavaani.core.model.ResolutionStatus
import khatavaani.core.model.TransactionDirection
import khatavaani.core.model.VoiceAction
import khatavaani.core.model.VoiceBatchItemDraft
import khatavaani.core.model.VoiceParseResult
import khatavaani.core.model.VoicePartyDetailsDraft
import khatavaani.core.model.VoiceTransactionDraft
import khatavaani.data.local.db.PartyDao
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Singleton
class LocalVoiceRepository @Inject constructor(
  private val apiKeyStore: ApiKeyStore,
  private val partyDao: PartyDao,
  @param:Named("gemini_http_client") private val httpClient: HttpClient,
) : VoiceRepository {

  private val json = Json { ignoreUnknownKeys = true }

  override suspend fun parseGlobalVoice(
    audioBytes: ByteArray,
    mimeType: String,
    languageCode: String,
  ): AppResult<VoiceParseResult> {
    if (audioBytes.isEmpty()) return AppResult.Failure(AppError.Validation("audio"))
    val apiKey = apiKeyStore.getApiKey() ?: return AppResult.Failure(AppError.MissingApiKey)

    val customers = partyDao.observePartiesWithAliases(PartyType.CUSTOMER.name).first().map { it.toDomain() }
    val suppliers = partyDao.observePartiesWithAliases(PartyType.SUPPLIER.name).first().map { it.toDomain() }

    val prompt = buildGlobalPrompt(customers, suppliers, languageCode)
    val rawJson = when (val gemini = callGemini(apiKey, audioBytes, mimeType, prompt)) {
      is AppResult.Success -> gemini.data
      is AppResult.Failure -> return gemini
    }

    val parsed = decodeGeminiJson(rawJson)
      ?: return AppResult.Failure(AppError.InvalidResponse)

    return AppResult.Success(mapGlobalResponse(parsed, customers, suppliers))
  }

  override suspend fun parsePartyVoice(
    audioBytes: ByteArray,
    mimeType: String,
    partyId: String,
    partyType: PartyType,
    languageCode: String,
  ): AppResult<VoiceParseResult> {
    if (audioBytes.isEmpty()) return AppResult.Failure(AppError.Validation("audio"))
    val apiKey = apiKeyStore.getApiKey() ?: return AppResult.Failure(AppError.MissingApiKey)
    val party = partyDao.getPartyWithAliases(partyId)?.toDomain()

    val prompt = buildPartyPrompt(party?.name ?: "Party", partyType, languageCode)
    val rawJson = when (val gemini = callGemini(apiKey, audioBytes, mimeType, prompt)) {
      is AppResult.Success -> gemini.data
      is AppResult.Failure -> return gemini
    }

    val parsed = decodeGeminiJson(rawJson)
      ?: return AppResult.Failure(AppError.InvalidResponse)

    val action = VoiceAction.fromApi(parsed.action)
    val tx = when (partyType) {
      PartyType.CUSTOMER -> parsed.transaction?.toCustomerDraft() ?: parsed.customerTransaction?.toCustomerDraft()
      PartyType.SUPPLIER -> parsed.transaction?.toSupplierDraft() ?: parsed.supplierTransaction?.toSupplierDraft()
    }
    return AppResult.Success(
      VoiceParseResult(
        action = action,
        partyType = partyType,
        transaction = tx,
        partyResolution = party?.let { PartyResolution(ResolutionStatus.MATCHED, it, listOf(it)) },
        errorMessage = parsed.errorMessage,
      ),
    )
  }

  override suspend fun parsePartyFormVoice(
    audioBytes: ByteArray,
    mimeType: String,
    partyType: PartyType,
    currentName: String?,
    currentPhone: String?,
    currentAliases: String?,
    languageCode: String,
  ): AppResult<VoicePartyDetailsDraft> {
    if (audioBytes.isEmpty()) return AppResult.Failure(AppError.Validation("audio"))
    val apiKey = apiKeyStore.getApiKey() ?: return AppResult.Failure(AppError.MissingApiKey)

    val prompt = """
      Extract ${partyType.name.lowercase()} form details from this audio (shopkeeper language: $languageCode).
      Current name: ${currentName ?: "none"}, phone: ${currentPhone ?: "none"}, aliases: ${currentAliases ?: "none"}.
      Return JSON with keys: action ("create_party" or "unknown"), party_details { name, phone, clear_phone, aliases_text }, error_message.
    """.trimIndent()

    val rawJson = when (val gemini = callGemini(apiKey, audioBytes, mimeType, prompt)) {
      is AppResult.Success -> gemini.data
      is AppResult.Failure -> return gemini
    }

    val parsed = decodeGeminiJson(rawJson)
      ?: return AppResult.Failure(AppError.InvalidResponse)

    val details = parsed.partyDetails ?: return AppResult.Failure(AppError.InvalidResponse)
    return AppResult.Success(
      VoicePartyDetailsDraft(
        name = details.name,
        phone = details.phone,
        clearPhone = details.clearPhone,
        aliasesText = details.aliasesText,
      ),
    )
  }

  private fun decodeGeminiJson(raw: String): GeminiVoiceResponseDto? {
    val cleaned = raw.trim()
      .removePrefix("```json")
      .removePrefix("```")
      .removeSuffix("```")
      .trim()
    return runCatching { json.decodeFromString<GeminiVoiceResponseDto>(cleaned) }.getOrNull()
  }

  private suspend fun callGemini(
    apiKey: String,
    audioBytes: ByteArray,
    mimeType: String,
    prompt: String,
  ): AppResult<String> = try {
    val encoded = Base64.getEncoder().encodeToString(audioBytes)
    val response: HttpResponse = httpClient.post(
      "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey",
    ) {
      contentType(ContentType.Application.Json)
      setBody(
        GeminiGenerateRequest(
          contents = listOf(
            GeminiContent(
              parts = listOf(
                GeminiPart(text = prompt),
                GeminiPart(
                  inlineData = GeminiInlineData(
                    mimeType = mimeType.ifBlank { "audio/mp4" },
                    data = encoded,
                  ),
                ),
              ),
            ),
          ),
          generationConfig = GeminiGenerationConfig(responseMimeType = "application/json"),
        ),
      )
    }
    val rawBody = response.bodyAsText()
    if (!response.status.isSuccess()) {
      val apiError = runCatching { json.decodeFromString<GeminiErrorEnvelope>(rawBody) }.getOrNull()?.error
      val mapped = when (response.status.value) {
        401, 403 -> AppError.Unauthorized
        429 -> AppError.RateLimited
        502, 503, 504 -> AppError.ServiceUnavailable
        400, 422 -> apiError?.message?.takeIf { it.isNotBlank() && !it.contains("API_KEY", ignoreCase = true) }
          ?.let { AppError.Message(it) } ?: AppError.Validation("audio")
        else -> AppError.ServiceUnavailable
      }
      return AppResult.Failure(mapped)
    }
    val body = runCatching { json.decodeFromString<GeminiGenerateResponse>(rawBody) }.getOrNull()
      ?: return AppResult.Failure(AppError.InvalidResponse)
    val text = body.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text
      ?: return AppResult.Failure(AppError.InvalidResponse)
    AppResult.Success(text)
  } catch (e: HttpRequestTimeoutException) {
    AppResult.Failure(AppError.RequestTimeout)
  } catch (e: SocketTimeoutException) {
    AppResult.Failure(AppError.RequestTimeout)
  } catch (e: IOException) {
    AppResult.Failure(AppError.NetworkUnavailable)
  } catch (e: Exception) {
    AppResult.Failure(AppError.Unknown)
  }

  private fun mapGlobalResponse(
    dto: GeminiVoiceResponseDto,
    customers: List<Party>,
    suppliers: List<Party>,
  ): VoiceParseResult {
    val action = VoiceAction.fromApi(dto.action)
    val variants = dto.partyVariants
    val primaryQuery = variants.firstOrNull()

    val customerRes = if (
      action == VoiceAction.CUSTOMER_TRANSACTION ||
      action == VoiceAction.CREATE_CUSTOMER ||
      action == VoiceAction.SEARCH_CUSTOMER ||
      action == VoiceAction.SEARCH_PARTY
    ) {
      resolveParty(variants, customers)
    } else null

    val supplierRes = if (
      action == VoiceAction.SUPPLIER_TRANSACTION ||
      action == VoiceAction.CREATE_SUPPLIER ||
      action == VoiceAction.SEARCH_SUPPLIER ||
      action == VoiceAction.SEARCH_PARTY
    ) {
      resolveParty(variants, suppliers)
    } else null

    val partyType = when (action) {
      VoiceAction.SUPPLIER_TRANSACTION, VoiceAction.CREATE_SUPPLIER, VoiceAction.SEARCH_SUPPLIER -> PartyType.SUPPLIER
      VoiceAction.CUSTOMER_TRANSACTION, VoiceAction.CREATE_CUSTOMER, VoiceAction.SEARCH_CUSTOMER -> PartyType.CUSTOMER
      else -> null
    }

    val resolution = when (action) {
      VoiceAction.SEARCH_PARTY -> mergeResolutions(customerRes, supplierRes)
      else -> supplierRes ?: customerRes
    }
    val tx = when (action) {
      VoiceAction.CUSTOMER_TRANSACTION -> dto.customerTransaction?.toCustomerDraft()
      VoiceAction.SUPPLIER_TRANSACTION -> dto.supplierTransaction?.toSupplierDraft()
      else -> null
    }

    val batch = dto.batchItems.map { item ->
      val itemAction = VoiceAction.fromApi(item.action)
      val isSupplier = itemAction == VoiceAction.SUPPLIER_TRANSACTION
      val itemPartyType = if (isSupplier) PartyType.SUPPLIER else PartyType.CUSTOMER
      val pool = if (isSupplier) suppliers else customers
      val res = resolveParty(item.partyVariants, pool)
      val itemTx = if (isSupplier) {
        item.supplierTransaction?.toSupplierDraft()
      } else {
        item.customerTransaction?.toCustomerDraft()
      }
      VoiceBatchItemDraft(
        action = itemAction,
        partyQuery = item.partyVariants.firstOrNull(),
        partyType = itemPartyType,
        direction = itemTx?.direction ?: TransactionDirection.creditFor(itemPartyType),
        amountPaise = itemTx?.amountPaise,
        resolution = res,
      )
    }

    return VoiceParseResult(
      action = action,
      partyQuery = primaryQuery,
      partyType = partyType,
      transaction = tx,
      partyResolution = resolution,
      partyDetails = dto.partyDetails?.let {
        VoicePartyDetailsDraft(it.name, it.phone, it.clearPhone, it.aliasesText)
      },
      batchItems = batch,
      errorMessage = dto.errorMessage,
    )
  }

  private fun mergeResolutions(first: PartyResolution?, second: PartyResolution?): PartyResolution {
    val combined = ((first?.candidates ?: emptyList()) + (second?.candidates ?: emptyList())).distinctBy { it.id }
    return when {
      combined.size == 1 -> PartyResolution(ResolutionStatus.MATCHED, combined.first(), combined)
      combined.size > 1 -> PartyResolution(ResolutionStatus.AMBIGUOUS, null, combined.take(8))
      else -> PartyResolution(ResolutionStatus.NOT_FOUND)
    }
  }

  private fun resolveParty(variants: List<String>, pool: List<Party>): PartyResolution {
    if (variants.isEmpty()) return PartyResolution(ResolutionStatus.NOT_FOUND)
    val matched = variants
      .flatMap { query -> pool.filter { PartyFuzzyMatcher.matchesQuery(it, query) } }
      .distinctBy { it.id }
    return when {
      matched.size == 1 -> PartyResolution(ResolutionStatus.MATCHED, matched.first(), matched)
      matched.size > 1 -> PartyResolution(ResolutionStatus.AMBIGUOUS, null, matched.take(5))
      else -> PartyResolution(ResolutionStatus.NOT_FOUND)
    }
  }

  private fun buildGlobalPrompt(
    customers: List<Party>,
    suppliers: List<Party>,
    languageCode: String,
  ): String {
    val customerList = customers.take(40).joinToString("; ") {
      "${it.name}${if (it.aliases.isNotEmpty()) " (${it.aliases.joinToString(",")})" else ""}"
    }
    val supplierList = suppliers.take(40).joinToString("; ") {
      "${it.name}${if (it.aliases.isNotEmpty()) " (${it.aliases.joinToString(",")})" else ""}"
    }
    return """
      You are Khata Vaani's voice ledger parser (shopkeeper language: $languageCode).
      Customers: [$customerList]
      Suppliers: [$supplierList]
      Classify the audio into JSON with keys:
      - action: one of "customer_transaction", "supplier_transaction", "create_customer", "create_supplier", "create_party", "search_customer", "search_supplier", "search_party", "batch", "unknown"
      - party_variants: list of spoken party names/aliases/phones (exact first, then phonetic variants)
      - customer_transaction: { "type": "credit_given" | "payment_received", "amount": number } or null
      - supplier_transaction: { "type": "credit_received" | "payment_made", "amount": number } or null
      - party_details: { "name": string|null, "phone": string|null, "clear_phone": bool, "aliases_text": string|null } or null
      - batch_items: list of { "action": "customer_transaction"|"supplier_transaction", "party_variants": [...], "customer_transaction": ..., "supplier_transaction": ... }
      - error_message: short message if action is "unknown", else null
    """.trimIndent()
  }

  private fun buildPartyPrompt(
    partyName: String,
    partyType: PartyType,
    languageCode: String,
  ): String = """
    You are Khata Vaani's voice ledger parser for ${partyType.name.lowercase()} "$partyName" (language: $languageCode).
    Return JSON with keys:
    - action: "${if (partyType == PartyType.SUPPLIER) "supplier_transaction" else "customer_transaction"}" or "unknown"
    - transaction: { "type": "${if (partyType == PartyType.SUPPLIER) "credit_received\" | \"payment_made" else "credit_given\" | \"payment_received"}", "amount": number } or null
    - error_message: short message if action is "unknown", else null
  """.trimIndent()
}

@Serializable
private data class GeminiGenerateRequest(
  val contents: List<GeminiContent>,
  val generationConfig: GeminiGenerationConfig,
)

@Serializable
private data class GeminiContent(val parts: List<GeminiPart>)

@Serializable
private data class GeminiPart(
  val text: String? = null,
  val inlineData: GeminiInlineData? = null,
)

@Serializable
private data class GeminiInlineData(
  val mimeType: String,
  val data: String,
)

@Serializable
private data class GeminiGenerationConfig(
  val responseMimeType: String,
)

@Serializable
private data class GeminiGenerateResponse(
  val candidates: List<GeminiCandidate> = emptyList(),
)

@Serializable
private data class GeminiErrorEnvelope(
  val error: GeminiErrorBody? = null,
)

@Serializable
private data class GeminiErrorBody(
  val code: Int? = null,
  val message: String? = null,
)

@Serializable
private data class GeminiCandidate(val content: GeminiContent? = null)

@Serializable
private data class GeminiVoiceResponseDto(
  val action: String = "unknown",
  @SerialName("party_variants") val partyVariants: List<String> = emptyList(),
  val transaction: GeminiTxDto? = null,
  @SerialName("customer_transaction") val customerTransaction: GeminiTxDto? = null,
  @SerialName("supplier_transaction") val supplierTransaction: GeminiTxDto? = null,
  @SerialName("party_details") val partyDetails: GeminiPartyDetailsDto? = null,
  @SerialName("batch_items") val batchItems: List<GeminiBatchItemDto> = emptyList(),
  @SerialName("error_message") val errorMessage: String? = null,
)

@Serializable
private data class GeminiBatchItemDto(
  val action: String = "unknown",
  @SerialName("party_variants") val partyVariants: List<String> = emptyList(),
  @SerialName("customer_transaction") val customerTransaction: GeminiTxDto? = null,
  @SerialName("supplier_transaction") val supplierTransaction: GeminiTxDto? = null,
)

@Serializable
private data class GeminiTxDto(
  val type: String? = null,
  val amount: Double? = null,
) {
  fun toCustomerDraft(): VoiceTransactionDraft? {
    val dir = when (type) {
      "payment_received" -> TransactionDirection.PAYMENT_RECEIVED
      "credit_given" -> TransactionDirection.CREDIT_GIVEN
      else -> return null
    }
    val paise = amount?.let { runCatching { BigDecimal.valueOf(it).movePointRight(2).toLong() }.getOrNull() }
    return VoiceTransactionDraft(dir, paise)
  }

  fun toSupplierDraft(): VoiceTransactionDraft? {
    val dir = when (type) {
      "payment_made" -> TransactionDirection.PAYMENT_MADE
      "credit_received" -> TransactionDirection.CREDIT_RECEIVED
      else -> return null
    }
    val paise = amount?.let { runCatching { BigDecimal.valueOf(it).movePointRight(2).toLong() }.getOrNull() }
    return VoiceTransactionDraft(dir, paise)
  }
}

@Serializable
private data class GeminiPartyDetailsDto(
  val name: String? = null,
  val phone: String? = null,
  @SerialName("clear_phone") val clearPhone: Boolean = false,
  @SerialName("aliases_text") val aliasesText: String? = null,
)
