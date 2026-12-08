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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

private const val MAX_BATCH_ITEMS = 10
private const val GEMINI_MODEL = "gemini-3.5-flash-lite"
private const val GEMINI_RETRY_ATTEMPTS = 2
private const val GEMINI_RETRY_DELAY_MS = 500L
private const val FUZZY_MIN_SCORE = 45.0
private const val FUZZY_STRONG_SCORE = 85.0
private const val UNKNOWN_FALLBACK_MESSAGE =
  "Could not understand the command. Please speak clearly again."

private const val LANGUAGE_NOTE =
  "Language context: the shopkeeper may speak in ANY language—including Telugu, Hindi, Tamil, " +
    "Kannada, Malayalam, Bengali, Marathi, Gujarati, Punjabi, Odia, Assamese, Urdu, English, " +
    "regional dialects, or mixed/code-switched speech (e.g., Tenglish, Hinglish, Tanglish, Kanglish)—" +
    "and may switch languages mid-sentence or between commands. " +
    "Interpret intent semantically across whatever language(s) are spoken; any language phrases shown " +
    "below are purely illustrative examples, never a closed list."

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

    val prompt = buildGlobalPrompt()
    val rawJson = when (
      val gemini = callGemini(
        apiKey = apiKey,
        prompt = prompt,
        schema = GLOBAL_VOICE_SCHEMA,
        audioBytes = audioBytes,
        mimeType = mimeType,
      )
    ) {
      is AppResult.Success -> gemini.data
      is AppResult.Failure -> return gemini
    }

    val parsed = decodeJson<GeminiVoiceResponseDto>(rawJson)
      ?: return AppResult.Failure(AppError.InvalidResponse)

    val customers = partyDao.observePartiesWithAliases(PartyType.CUSTOMER.name).first().map { it.toDomain() }
    val suppliers = partyDao.observePartiesWithAliases(PartyType.SUPPLIER.name).first().map { it.toDomain() }

    return AppResult.Success(mapGlobalResponse(apiKey, parsed, customers, suppliers))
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
    val partyName = party?.name ?: "Party"

    val prompt = buildPartyPrompt(partyName, partyType)
    val schema = if (partyType == PartyType.SUPPLIER) PARTY_SUPPLIER_SCHEMA else PARTY_CUSTOMER_SCHEMA
    val rawJson = when (
      val gemini = callGemini(
        apiKey = apiKey,
        prompt = prompt,
        schema = schema,
        audioBytes = audioBytes,
        mimeType = mimeType,
      )
    ) {
      is AppResult.Success -> gemini.data
      is AppResult.Failure -> return gemini
    }

    val parsed = decodeJson<GeminiVoiceResponseDto>(rawJson)
      ?: return AppResult.Failure(AppError.InvalidResponse)

    val action = VoiceAction.fromApi(parsed.action)
    val tx = when {
      action == VoiceAction.PAYMENT_REQUEST || action == VoiceAction.UNKNOWN -> null
      partyType == PartyType.CUSTOMER ->
        (parsed.transaction ?: parsed.customerTransaction)?.toCustomerDraft()
      else ->
        (parsed.transaction ?: parsed.supplierTransaction)?.toSupplierDraft()
    }
    return AppResult.Success(
      VoiceParseResult(
        action = action,
        partyType = partyType,
        transaction = tx,
        partyResolution = party?.let { PartyResolution(ResolutionStatus.MATCHED, it, listOf(it)) },
        errorMessage = cleanErrorMessage(action, parsed.errorMessage),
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

    val cleanCurrentName = currentName?.trim()?.replace(Regex("\\s+"), " ")?.takeIf { it.isNotEmpty() }
    val cleanCurrentPhone = cleanPhoneValue(currentPhone)
    val cleanCurrentAliases = cleanAliasesText(currentAliases).orEmpty()

    val currentStateJson = buildJsonObject {
      put("name", cleanCurrentName)
      put("phone", cleanCurrentPhone)
      put("aliases_text", cleanCurrentAliases.ifEmpty { null })
    }.toString()

    val prompt = buildPartyFormPrompt(partyType, currentStateJson)
    val rawJson = when (
      val gemini = callGemini(
        apiKey = apiKey,
        prompt = prompt,
        schema = PARTY_FORM_SCHEMA,
        audioBytes = audioBytes,
        mimeType = mimeType,
      )
    ) {
      is AppResult.Success -> gemini.data
      is AppResult.Failure -> return gemini
    }

    val parsed = decodeJson<GeminiVoiceResponseDto>(rawJson)
      ?: return AppResult.Failure(AppError.InvalidResponse)

    val action = VoiceAction.fromApi(parsed.action)
    val sanitized = sanitizePartyDetails(parsed.partyDetails)
    if (action == VoiceAction.UNKNOWN || sanitized == null) {
      return AppResult.Failure(
        AppError.Message(cleanErrorMessage(VoiceAction.UNKNOWN, parsed.errorMessage) ?: UNKNOWN_FALLBACK_MESSAGE),
      )
    }

    val nextName = sanitized.name?.takeIf { !it.equals(cleanCurrentName.orEmpty(), ignoreCase = true) }
    val nextPhone = sanitized.phone?.takeIf { it != cleanCurrentPhone }
    val clearPhone = sanitized.clearPhone && nextPhone == null && cleanCurrentPhone != null
    val nextAliases = sanitized.aliasesText?.takeIf {
      !it.equals(cleanCurrentAliases, ignoreCase = true)
    }

    if (nextName == null && nextPhone == null && !clearPhone && nextAliases == null) {
      return AppResult.Failure(
        AppError.Message("No changes detected. Please clearly say the field you want to update."),
      )
    }

    return AppResult.Success(
      VoicePartyDetailsDraft(
        name = nextName,
        phone = nextPhone,
        clearPhone = clearPhone,
        aliasesText = nextAliases,
      ),
    )
  }

  private inline fun <reified T> decodeJson(raw: String): T? {
    val cleaned = raw.trim()
      .removePrefix("```json")
      .removePrefix("```")
      .removeSuffix("```")
      .trim()
    return runCatching { json.decodeFromString<T>(cleaned) }.getOrNull()
  }

  private suspend fun callGemini(
    apiKey: String,
    prompt: String,
    schema: JsonObject,
    audioBytes: ByteArray? = null,
    mimeType: String = "audio/mp4",
  ): AppResult<String> {
    val parts = buildList {
      if (audioBytes != null) {
        add(
          GeminiPart(
            inlineData = GeminiInlineData(
              mimeType = mimeType.ifBlank { "audio/mp4" },
              data = Base64.getEncoder().encodeToString(audioBytes),
            ),
          ),
        )
      }
      add(GeminiPart(text = prompt))
    }

    var lastFailure: AppError = AppError.Unknown
    for (attempt in 0 until GEMINI_RETRY_ATTEMPTS) {
      val result = executeGeminiRequest(apiKey, parts, schema)
      when (result) {
        is AppResult.Success -> return result
        is AppResult.Failure -> {
          lastFailure = result.error
          val retryable = result.error == AppError.RateLimited ||
            result.error == AppError.ServiceUnavailable ||
            result.error == AppError.RequestTimeout
          if (!retryable || attempt == GEMINI_RETRY_ATTEMPTS - 1) {
            return result
          }
          delay(GEMINI_RETRY_DELAY_MS * (attempt + 1))
        }
      }
    }
    return AppResult.Failure(lastFailure)
  }

  private suspend fun executeGeminiRequest(
    apiKey: String,
    parts: List<GeminiPart>,
    schema: JsonObject,
  ): AppResult<String> = try {
    val response: HttpResponse = httpClient.post(
      "https://generativelanguage.googleapis.com/v1beta/models/$GEMINI_MODEL:generateContent?key=$apiKey",
    ) {
      contentType(ContentType.Application.Json)
      setBody(
        GeminiGenerateRequest(
          contents = listOf(GeminiContent(parts = parts)),
          generationConfig = GeminiGenerationConfig(
            temperature = 0.0,
            responseMimeType = "application/json",
            responseSchema = schema,
          ),
        ),
      )
    }
    val rawBody = response.bodyAsText()
    if (!response.status.isSuccess()) {
      val apiError = runCatching { json.decodeFromString<GeminiErrorEnvelope>(rawBody) }.getOrNull()?.error
      val safeApiMessage = apiError?.message
        ?.takeIf { it.isNotBlank() && !it.contains("API_KEY", ignoreCase = true) }
      val mapped = when (response.status.value) {
        401, 403 -> AppError.Unauthorized
        429 -> AppError.RateLimited
        502, 503, 504 -> AppError.ServiceUnavailable
        400, 422 -> safeApiMessage?.let { AppError.Message(it) } ?: AppError.Validation("audio")
        else -> safeApiMessage?.let { AppError.Message(it) } ?: AppError.ServiceUnavailable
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

  private suspend fun mapGlobalResponse(
    apiKey: String,
    dto: GeminiVoiceResponseDto,
    customers: List<Party>,
    suppliers: List<Party>,
  ): VoiceParseResult {
    val action = VoiceAction.fromApi(dto.action)
    if (action == VoiceAction.BATCH) {
      return mapBatchResponse(apiKey, dto, customers, suppliers)
    }

    val resolvable = action == VoiceAction.CUSTOMER_TRANSACTION ||
      action == VoiceAction.SUPPLIER_TRANSACTION ||
      action == VoiceAction.PAYMENT_REQUEST ||
      action == VoiceAction.SEARCH_CUSTOMER ||
      action == VoiceAction.SEARCH_SUPPLIER ||
      action == VoiceAction.SEARCH_PARTY

    val variants = if (resolvable) cleanVariants(dto.partyVariants) else emptyList()
    val primaryQuery = variants.firstOrNull()

    val (resolution, resolvedPartyType) = when (action) {
      VoiceAction.CUSTOMER_TRANSACTION,
      VoiceAction.SEARCH_CUSTOMER,
      VoiceAction.PAYMENT_REQUEST,
      -> resolvePool(
        apiKey = apiKey,
        variants = variants,
        customers = customers,
        suppliers = emptyList(),
        partyRole = "customer",
      ) to PartyType.CUSTOMER

      VoiceAction.SUPPLIER_TRANSACTION,
      VoiceAction.SEARCH_SUPPLIER,
      -> resolvePool(
        apiKey = apiKey,
        variants = variants,
        customers = emptyList(),
        suppliers = suppliers,
        partyRole = "supplier",
      ) to PartyType.SUPPLIER

      VoiceAction.SEARCH_PARTY -> resolvePool(
        apiKey = apiKey,
        variants = variants,
        customers = customers,
        suppliers = suppliers,
        partyRole = "customer or supplier",
      ) to null

      VoiceAction.CREATE_CUSTOMER -> null to PartyType.CUSTOMER
      VoiceAction.CREATE_SUPPLIER -> null to PartyType.SUPPLIER
      else -> null to null
    }

    val tx = when (action) {
      VoiceAction.CUSTOMER_TRANSACTION -> dto.customerTransaction?.toCustomerDraft()
      VoiceAction.SUPPLIER_TRANSACTION -> dto.supplierTransaction?.toSupplierDraft()
      else -> null
    }

    val partyDetails = if (
      action == VoiceAction.CREATE_CUSTOMER ||
      action == VoiceAction.CREATE_SUPPLIER ||
      action == VoiceAction.CREATE_PARTY
    ) {
      sanitizePartyDetails(dto.partyDetails) ?: VoicePartyDetailsDraft()
    } else null

    return VoiceParseResult(
      action = action,
      partyQuery = primaryQuery,
      partyType = resolvedPartyType,
      transaction = tx,
      partyResolution = resolution,
      partyDetails = partyDetails,
      errorMessage = cleanErrorMessage(action, dto.errorMessage),
    )
  }

  private suspend fun mapBatchResponse(
    apiKey: String,
    dto: GeminiVoiceResponseDto,
    customers: List<Party>,
    suppliers: List<Party>,
  ): VoiceParseResult {
    val batchKind = dto.batchItems.firstNotNullOfOrNull { item ->
      when (VoiceAction.fromApi(item.action)) {
        VoiceAction.SUPPLIER_TRANSACTION -> PartyType.SUPPLIER
        VoiceAction.CUSTOMER_TRANSACTION -> PartyType.CUSTOMER
        else -> null
      }
    } ?: PartyType.CUSTOMER
    val allowedAction = if (batchKind == PartyType.SUPPLIER) {
      VoiceAction.SUPPLIER_TRANSACTION
    } else {
      VoiceAction.CUSTOMER_TRANSACTION
    }

    val batchItems = mutableListOf<VoiceBatchItemDraft>()
    for (item in dto.batchItems) {
      val itemAction = VoiceAction.fromApi(item.action)
      if (itemAction != allowedAction) continue
      val variants = cleanVariants(item.partyVariants)
      val isSupplier = batchKind == PartyType.SUPPLIER
      val res = resolvePool(
        apiKey = apiKey,
        variants = variants,
        customers = if (isSupplier) emptyList() else customers,
        suppliers = if (isSupplier) suppliers else emptyList(),
        partyRole = if (isSupplier) "supplier" else "customer",
      )
      val itemTx = if (isSupplier) {
        item.supplierTransaction?.toSupplierDraft()
      } else {
        item.customerTransaction?.toCustomerDraft()
      }
      batchItems += VoiceBatchItemDraft(
        action = itemAction,
        partyQuery = variants.firstOrNull(),
        partyType = batchKind,
        direction = itemTx?.direction ?: TransactionDirection.creditFor(batchKind),
        amountPaise = itemTx?.amountPaise,
        resolution = res,
      )
      if (batchItems.size >= MAX_BATCH_ITEMS) break
    }

    if (batchItems.isEmpty()) {
      return VoiceParseResult(
        action = VoiceAction.UNKNOWN,
        errorMessage = cleanErrorMessage(VoiceAction.UNKNOWN, dto.errorMessage),
      )
    }

    // Mirror backend: unwrap a single-item batch into a direct transaction result
    if (batchItems.size == 1) {
      val only = batchItems.first()
      return VoiceParseResult(
        action = only.action,
        partyQuery = only.partyQuery,
        partyType = only.partyType,
        transaction = VoiceTransactionDraft(only.direction, only.amountPaise),
        partyResolution = only.resolution,
      )
    }

    return VoiceParseResult(
      action = VoiceAction.BATCH,
      batchItems = batchItems,
    )
  }

  private suspend fun resolvePool(
    apiKey: String,
    variants: List<String>,
    customers: List<Party>,
    suppliers: List<Party>,
    partyRole: String,
  ): PartyResolution {
    if (variants.isEmpty()) return PartyResolution(ResolutionStatus.NOT_FOUND)

    val combined = buildList {
      if (customers.isNotEmpty()) {
        addAll(LocalPartyRanker.rankCandidates(customers, variants, minScore = FUZZY_MIN_SCORE, limit = 10))
      }
      if (suppliers.isNotEmpty()) {
        addAll(LocalPartyRanker.rankCandidates(suppliers, variants, minScore = FUZZY_MIN_SCORE, limit = 10))
      }
    }.sortedByDescending { it.score }

    if (combined.isEmpty()) return PartyResolution(ResolutionStatus.NOT_FOUND)

    val strong = combined.filter { it.score >= FUZZY_STRONG_SCORE }.take(5)
    val selected: List<Party> = if (strong.isNotEmpty()) {
      strong.map { it.party }
    } else {
      disambiguateWithAi(apiKey, partyRole, variants, combined.take(10))
    }

    return when {
      selected.isEmpty() -> PartyResolution(ResolutionStatus.NOT_FOUND)
      selected.size == 1 -> PartyResolution(ResolutionStatus.MATCHED, selected.first(), selected)
      else -> PartyResolution(ResolutionStatus.AMBIGUOUS, null, selected)
    }
  }

  private suspend fun disambiguateWithAi(
    apiKey: String,
    partyRole: String,
    variants: List<String>,
    candidates: List<ScoredPartyMatch>,
  ): List<Party> {
    if (candidates.isEmpty()) return emptyList()
    val byShortId = candidates.mapIndexed { idx, match -> (idx + 1).toString() to match.party }.toMap()
    val candidatePayload = buildJsonArray {
      candidates.forEachIndexed { idx, match ->
        add(
          buildJsonObject {
            put("id", (idx + 1).toString())
            put("type", match.party.type.name.lowercase())
            put("name", match.party.name)
            put(
              "aliases",
              buildJsonArray {
                match.party.aliases.forEach { add(it) }
              },
            )
          },
        )
      }
    }.toString()
    val variantsPayload = buildJsonArray { variants.forEach { add(it) } }.toString()

    val prompt = """
      You are matching a kirana shopkeeper's spoken $partyRole reference against saved ledger records.
      Spoken reference variants: $variantsPayload
      Database candidates (JSON): $candidatePayload
      Matching rules:
      - Match Indian spelling/phonetic equivalents (e.g. Lakshmi <-> Laxmi, Subbaiah <-> Subbayya, Santosh <-> Santhosh, Reddy <-> Reddi, Sri <-> Sree, ksh <-> x, ph <-> f, th <-> t).
      - Match shortened or expanded business names where middle/descriptor words are omitted or added (e.g. 'Lakshmi Mill' <-> 'Laxmi Rice Mill', 'Subbaiah Limited' <-> 'Subbayya Ltd', 'Ramesh' <-> 'Ramesh Traders').
      - Include any plausibly matching candidate ID(s) so the user can confirm; return [] ONLY if none plausibly match.
      - Only return `id` values present in the candidates JSON.
    """.trimIndent()

    val raw = when (
      val res = callGemini(
        apiKey = apiKey,
        prompt = prompt,
        schema = CANDIDATE_SELECTION_SCHEMA,
      )
    ) {
      is AppResult.Success -> res.data
      is AppResult.Failure -> return emptyList()
    }

    val selection = decodeJson<GeminiCandidateSelectionDto>(raw) ?: return emptyList()
    val picked = mutableListOf<Party>()
    val seenIds = mutableSetOf<String>()
    for (rawId in selection.selectedIds) {
      val cid = rawId.trim()
      val party = byShortId[cid] ?: continue
      if (seenIds.add(cid)) {
        picked += party
        if (picked.size >= 5) break
      }
    }
    return picked
  }

  private fun cleanVariants(variants: List<String>): List<String> {
    val seen = mutableSetOf<String>()
    val cleaned = mutableListOf<String>()
    for (raw in variants) {
      val variant = raw.trim().replace(Regex("\\s+"), " ")
      val key = variant.lowercase()
      if (variant.isNotEmpty() && seen.add(key)) {
        cleaned += variant
        if (cleaned.size >= 5) break
      }
    }
    return cleaned
  }

  private fun cleanErrorMessage(action: VoiceAction, raw: String?): String? {
    if (action != VoiceAction.UNKNOWN) return null
    val cleaned = raw?.trim()?.replace(Regex("\\s+"), " ")?.takeIf { it.isNotEmpty() }
    return cleaned ?: UNKNOWN_FALLBACK_MESSAGE
  }

  private fun cleanPhoneValue(raw: String?): String? {
    if (raw == null) return null
    val trimmed = raw.trim()
    val digits = trimmed.filter(Char::isDigit)
    if (digits.isEmpty()) return null
    return (if (trimmed.startsWith("+")) "+$digits" else digits).take(20)
  }

  private fun cleanAliasesText(raw: String?): String? {
    if (raw == null) return null
    val seen = mutableSetOf<String>()
    val items = mutableListOf<String>()
    for (part in raw.split(',')) {
      val cleaned = part.trim().replace(Regex("\\s+"), " ").take(120)
      val key = cleaned.lowercase()
      if (cleaned.isNotEmpty() && seen.add(key)) {
        items += cleaned
      }
    }
    return items.joinToString(", ")
  }

  private fun sanitizePartyDetails(details: GeminiPartyDetailsDto?): VoicePartyDetailsDraft? {
    if (details == null) return null
    val name = details.name?.trim()?.replace(Regex("\\s+"), " ")?.take(120)?.takeIf { it.isNotEmpty() }
    val phone = cleanPhoneValue(details.phone)
    val clearPhone = details.clearPhone && phone == null
    val aliasesText = cleanAliasesText(details.aliasesText)
    if (name == null && phone == null && !clearPhone && aliasesText == null) return null
    return VoicePartyDetailsDraft(
      name = name,
      phone = phone,
      clearPhone = clearPhone,
      aliasesText = aliasesText,
    )
  }

  private fun buildGlobalPrompt(): String = """
    You are interpreting a kirana shopkeeper's voice command.
    $LANGUAGE_NOTE
    First summarize meaning and tense in `spoken_intent`, then classify `action` and extract structured fields.
    1. Payment Request / QR / Reminder (`payment_request`):
    - Choose when asking to request/collect money, send a QR, payment link, message, WhatsApp, or reminder—including when a customer wants, intends, or promised to pay later (not yet paid). Never log future/wanted payments as transactions.
    2. Question / Search (`search_party` / `search_customer` / `search_supplier`):
    - Use for any balance question, account enquiry, or open/find request with no transaction to record (e.g. 'How much do I pay Subbayya?', 'Ramesh kitna dega?', 'Open 9876543210').
    - Default to `search_party` (searches both) unless 'customer' (`search_customer`) or 'supplier'/'vendor' (`search_supplier`) is explicitly stated.
    3. Party Creation (`create_customer` / `create_supplier` / `create_party`):
    - E.g. 'Add customer Ramesh Kumar 9876543210 Temple Ramesh' -> `create_customer`, 'Add supplier Subbayya Ltd 2390857023' -> `create_supplier`, or `create_party` if customer/supplier is unspecified.
    4. Completed Transactions (`customer_transaction` / `supplier_transaction` / `batch`):
    - ONLY when money or goods ALREADY changed hands. Default completed transactions to customer unless supplier/vendor/mill is indicated.
    - Examples: 'Ramesh account lo 200 add cheyyi' -> customer/credit_given 200; 'Ramesh paid 100' -> customer/payment_received 100; 'I owe rice supplier 2000' -> supplier/credit_received 2000; 'paid milk supplier 500' -> supplier/payment_made 500.
    - If 2+ completed entries of ONE party kind are spoken together ('Ramesh credit 3300, Santosh 5000'), set `action='batch'` and populate `batch_items`.
    5. `unknown`: only if unintelligible or incomplete (set brief `error_message`).
    For `party_variants`, put the exact spoken name/phone first plus up to 4 Indian phonetic spellings (e.g. ['Subbaiah Limited', 'Subbayya Ltd'], ['Lakshmi Mill', 'Laxmi Mill'], ['Sri Sai Traders', 'Sree Sai Traders']).
    Never guess or invent values.
  """.trimIndent()

  private fun buildPartyPrompt(
    partyName: String,
    partyType: PartyType,
  ): String = if (partyType == PartyType.SUPPLIER) {
    """
      You are interpreting a kirana shopkeeper's voice command for supplier '$partyName'.
      $LANGUAGE_NOTE
      Determine:
      - action: 'supplier_transaction' if recording supplier credit or payment; 'unknown' if unintelligible or unrelated.
      - transaction (when action is 'supplier_transaction'):
        - type: 'credit_received' when the shopkeeper owes the supplier for goods/stock (e.g. 'I owe 2000', 'add 2000 credit', '2000 baki hai'); 'payment_made' when the shopkeeper paid the supplier (e.g. 'paid 1000', 'gave 500'). Return null if unclear.
        - amount: positive numeric rupee amount (e.g. 2000 or 150.50), or null if unclear.
      - error_message (when action is 'unknown'): brief clear prompt asking the user to say it again clearly.
      Never guess or invent values.
    """.trimIndent()
  } else {
    """
      You are interpreting a kirana shopkeeper's voice command for customer '$partyName'.
      $LANGUAGE_NOTE
      First summarize meaning and tense in `spoken_intent`, then classify:
      - 'payment_request': user wants to collect/request payment, send QR/message/WhatsApp/reminder, or says the customer wants/promised/will pay later.
      - 'customer_transaction': ONLY when a credit or payment ALREADY happened (past/completed).
        - transaction.type: 'credit_given' (added credit) or 'payment_received' (customer already paid).
      - 'unknown': only if unintelligible or unrelated (set brief error_message).
      Never invent values.
    """.trimIndent()
  }

  private fun buildPartyFormPrompt(
    partyType: PartyType,
    currentStateJson: String,
  ): String = """
    You are filling or updating a ${partyType.name.lowercase()} profile form for a kirana shopkeeper.
    $LANGUAGE_NOTE
    Current form state (JSON): $currentStateJson
    Instructions:
    - Set action='create_party' if the user gave details to fill, add, change, or remove; 'unknown' ONLY if unintelligible.
    - Update ONLY the specific field(s) the user asked to set/change/remove—keep all untouched fields as null!
    - Example: if user only says 'change name to Subbayya Ltd', return name='Subbayya Ltd', phone=null, aliases_text=null.
    - Example: if user says 'add landmark Kadapa highway', return name=null, phone=null, and aliases_text with the existing aliases_text plus 'Kadapa highway' separated by ', '.
    - Example: if user says 'change landmark to Kadapa highway', return name=null, phone=null, and aliases_text with the updated comma-separated aliases (without duplicating the replaced landmark).
    - Example: if user says 'remove landmarks' / 'clear aliases', return aliases_text=''.
    - Keep field labels like 'landmark', 'alias', 'name', 'phone' out of values.
    Never guess or invent values.
  """.trimIndent()

  companion object {
    private fun customerTxSchema(description: String? = null) = buildJsonObject {
      put("type", "OBJECT")
      put("nullable", true)
      if (description != null) put("description", description)
      putJsonObject("properties") {
        putJsonObject("type") {
          put("type", "STRING")
          put("nullable", true)
          put("enum", buildJsonArray { add("credit_given"); add("payment_received") })
          put(
            "description",
            "'credit_given' when adding credit/dues to the customer account; " +
              "'payment_received' when the customer paid money; null if unclear.",
          )
        }
        putJsonObject("amount") {
          put("type", "NUMBER")
          put("nullable", true)
          put("description", "Positive numeric rupee amount (e.g. 200 or 12.50), or null if unclear.")
        }
      }
    }

    private fun supplierTxSchema(description: String? = null) = buildJsonObject {
      put("type", "OBJECT")
      put("nullable", true)
      if (description != null) put("description", description)
      putJsonObject("properties") {
        putJsonObject("type") {
          put("type", "STRING")
          put("nullable", true)
          put("enum", buildJsonArray { add("credit_received"); add("payment_made") })
          put(
            "description",
            "'credit_received' when the shopkeeper owes the supplier for goods/stock; " +
              "'payment_made' when the shopkeeper paid the supplier; null if unclear.",
          )
        }
        putJsonObject("amount") {
          put("type", "NUMBER")
          put("nullable", true)
          put("description", "Positive numeric rupee amount (e.g. 2000 or 150.50), or null if unclear.")
        }
      }
    }

    private fun partyDetailsSchema(description: String) = buildJsonObject {
      put("type", "OBJECT")
      put("nullable", true)
      put("description", description)
      putJsonObject("properties") {
        putJsonObject("name") {
          put("type", "STRING")
          put("nullable", true)
          put(
            "description",
            "Full person or business name ONLY if creating a party or explicitly asked to set/change the name " +
              "(e.g. 'Ramesh Kumar', 'Subbayya Ltd'). Return null if the name should not change.",
          )
        }
        putJsonObject("phone") {
          put("type", "STRING")
          put("nullable", true)
          put("description", "Spoken phone digits ONLY if setting or changing the phone (e.g. '9876543210'), else null.")
        }
        putJsonObject("clear_phone") {
          put("type", "BOOLEAN")
          put("description", "True ONLY when explicitly asked to remove/clear the phone number; otherwise false.")
        }
        putJsonObject("aliases_text") {
          put("type", "STRING")
          put("nullable", true)
          put(
            "description",
            "Final comma-separated nicknames or landmarks string ONLY when the user explicitly asked to add, change, " +
              "or remove landmarks/nicknames (append onto existing aliases_text if adding, update changed item if replacing, " +
              "or return '' to clear). MUST be null if landmarks/nicknames were not mentioned.",
          )
        }
      }
    }

    private val GLOBAL_VOICE_SCHEMA = buildJsonObject {
      put("type", "OBJECT")
      put("required", buildJsonArray { add("action") })
      putJsonObject("properties") {
        putJsonObject("spoken_intent") {
          put("type", "STRING")
          put("nullable", true)
          put(
            "description",
            "Short English summary of the speaker's intent and tense: completed transaction, " +
              "requesting payment / sending QR or message, account enquiry/search, or adding a party.",
          )
        }
        putJsonObject("action") {
          put("type", "STRING")
          put(
            "description",
            "'payment_request' when collecting/requesting payment or sending a QR, message, WhatsApp, or reminder " +
              "(including when a customer wants/intends/promised to pay—never classify future/wanted payments as transactions); " +
              "'search_party' / 'search_customer' / 'search_supplier' for balance questions or finding/opening an account; " +
              "'create_customer' / 'create_supplier' / 'create_party' when adding a new party; " +
              "'customer_transaction' / 'supplier_transaction' ONLY for a single COMPLETED credit or payment event; " +
              "'batch' ONLY for 2+ completed transactions in one recording; " +
              "'unknown' if unintelligible or incomplete.",
          )
          put(
            "enum",
            buildJsonArray {
              add("customer_transaction")
              add("supplier_transaction")
              add("create_customer")
              add("create_supplier")
              add("create_party")
              add("search_customer")
              add("search_supplier")
              add("search_party")
              add("payment_request")
              add("batch")
              add("unknown")
            },
          )
        }
        putJsonObject("party_variants") {
          put("type", "ARRAY")
          put(
            "description",
            "Spoken customer or supplier reference(s) for database matching when recording a transaction, searching, or requesting payment. " +
              "Put the primary exact spoken name, alias, or phone number first, followed by up to 4 likely " +
              "Indian phonetic spelling variants, spoken aliases, phone number forms, or business suffix " +
              "abbreviations/expansions (e.g. ['Subbaiah Limited', 'Subbayya Ltd', 'Subbaiah Ltd']). " +
              "Empty list for party creation, filtered overdue payment_request, 'batch', or 'unknown'.",
          )
          putJsonObject("items") { put("type", "STRING") }
        }
        put(
          "customer_transaction",
          customerTxSchema("Populate ONLY when action is 'customer_transaction', otherwise null."),
        )
        put(
          "supplier_transaction",
          supplierTxSchema("Populate ONLY when action is 'supplier_transaction', otherwise null."),
        )
        put(
          "party_details",
          partyDetailsSchema(
            "Populate ONLY when action is 'create_customer', 'create_supplier', or 'create_party', otherwise null.",
          ),
        )
        putJsonObject("batch_items") {
          put("type", "ARRAY")
          put(
            "description",
            "Populate ONLY when action is 'batch' (2 or more customer_transaction items OR 2 or more supplier_transaction items, up to 10 items). " +
              "Empty list for all single-command actions.",
          )
          putJsonObject("items") {
            put("type", "OBJECT")
            put("required", buildJsonArray { add("action") })
            putJsonObject("properties") {
              putJsonObject("action") {
                put("type", "STRING")
                put(
                  "description",
                  "Transaction action for this item inside a multi-entry dictation. " +
                    "All items in a batch MUST use the same party type: either 'customer_transaction' OR 'supplier_transaction'. " +
                    "DEFAULT TO 'customer_transaction' unless the speaker explicitly mentions a supplier/vendor/wholesaler/mill.",
                )
                put("enum", buildJsonArray { add("customer_transaction"); add("supplier_transaction") })
              }
              putJsonObject("party_variants") {
                put("type", "ARRAY")
                put(
                  "description",
                  "Spoken customer or supplier reference(s) for database matching. " +
                    "Put primary exact spoken name/alias/phone first, followed by up to 4 likely " +
                    "Indian phonetic spelling variants (e.g. ['Santosh', 'Santhosh']).",
                )
                putJsonObject("items") { put("type", "STRING") }
              }
              put(
                "customer_transaction",
                customerTxSchema("Populate ONLY when item action is 'customer_transaction', otherwise null."),
              )
              put(
                "supplier_transaction",
                supplierTxSchema("Populate ONLY when item action is 'supplier_transaction', otherwise null."),
              )
            }
          }
        }
        putJsonObject("error_message") {
          put("type", "STRING")
          put("nullable", true)
          put(
            "description",
            "Short user-facing message ONLY when action is 'unknown', explaining clearly what was missing or unclear " +
              "and asking the shopkeeper to say it again clearly. Null otherwise.",
          )
        }
      }
    }

    private val PARTY_CUSTOMER_SCHEMA = buildJsonObject {
      put("type", "OBJECT")
      put("required", buildJsonArray { add("action") })
      putJsonObject("properties") {
        putJsonObject("spoken_intent") {
          put("type", "STRING")
          put("nullable", true)
          put(
            "description",
            "Short English summary of what the speaker wants and whether money ALREADY moved (completed) " +
              "or is being requested/collected via QR, message, or reminder (not yet paid).",
          )
        }
        putJsonObject("action") {
          put("type", "STRING")
          put(
            "description",
            "'payment_request' when asking to send a QR, payment link, message, WhatsApp, or reminder, OR when the " +
              "customer wants/promised/intends to pay (not yet completed); " +
              "'customer_transaction' ONLY when credit or payment ALREADY happened; " +
              "'unknown' if unintelligible or unrelated.",
          )
          put("enum", buildJsonArray { add("customer_transaction"); add("payment_request"); add("unknown") })
        }
        put("transaction", customerTxSchema("Populate ONLY when action is 'customer_transaction'."))
        putJsonObject("error_message") {
          put("type", "STRING")
          put("nullable", true)
          put(
            "description",
            "Short clear message to ask the user to repeat ONLY when action is 'unknown' " +
              "(e.g. 'Could not understand the amount or type. Please speak clearly again.'). Null otherwise.",
          )
        }
      }
    }

    private val PARTY_SUPPLIER_SCHEMA = buildJsonObject {
      put("type", "OBJECT")
      put("required", buildJsonArray { add("action") })
      putJsonObject("properties") {
        putJsonObject("action") {
          put("type", "STRING")
          put(
            "description",
            "'supplier_transaction' if recording supplier credit or payment; 'unknown' if unintelligible or unrelated.",
          )
          put("enum", buildJsonArray { add("supplier_transaction"); add("unknown") })
        }
        put("transaction", supplierTxSchema("Extracted supplier transaction details when action is 'supplier_transaction'."))
        putJsonObject("error_message") {
          put("type", "STRING")
          put("nullable", true)
          put(
            "description",
            "Short clear message to ask the user to repeat ONLY when action is 'unknown' " +
              "(e.g. 'Could not understand the amount or type. Please speak clearly again.'). Null otherwise.",
          )
        }
      }
    }

    private val PARTY_FORM_SCHEMA = buildJsonObject {
      put("type", "OBJECT")
      put("required", buildJsonArray { add("action") })
      putJsonObject("properties") {
        putJsonObject("action") {
          put("type", "STRING")
          put(
            "description",
            "'create_party' if at least one field was asked to be set/changed/removed; 'unknown' otherwise.",
          )
          put("enum", buildJsonArray { add("create_party"); add("unknown") })
        }
        put(
          "party_details",
          partyDetailsSchema("Form fields to update when action is 'create_party'; null if unknown."),
        )
        putJsonObject("error_message") {
          put("type", "STRING")
          put("nullable", true)
          put("description", "Short message asking user to repeat ONLY when action is 'unknown'. Null otherwise.")
        }
      }
    }

    private val CANDIDATE_SELECTION_SCHEMA = buildJsonObject {
      put("type", "OBJECT")
      put("required", buildJsonArray { add("selected_ids") })
      putJsonObject("properties") {
        putJsonObject("selected_ids") {
          put("type", "ARRAY")
          put(
            "description",
            "Short ID strings (e.g. '1', '2') copied from the provided candidates list. " +
              "Pick 1 ID for an unambiguous single match; pick multiple IDs (up to 5, best first) if multiple candidates " +
              "share the spoken name/prefix or are plausibly matching for the user to confirm; return [] ONLY if none are plausibly related.",
          )
          putJsonObject("items") { put("type", "STRING") }
        }
      }
    }
  }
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
  val temperature: Double = 0.0,
  val responseMimeType: String,
  val responseSchema: JsonObject,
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
private data class GeminiCandidateSelectionDto(
  @SerialName("selected_ids") val selectedIds: List<String> = emptyList(),
)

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
    val paise = amount
      ?.takeIf { it > 0.0 }
      ?.let { runCatching { BigDecimal.valueOf(it).movePointRight(2).toLong() }.getOrNull() }
      ?.takeIf { it > 0L }
    return VoiceTransactionDraft(dir, paise)
  }

  fun toSupplierDraft(): VoiceTransactionDraft? {
    val dir = when (type) {
      "payment_made" -> TransactionDirection.PAYMENT_MADE
      "credit_received" -> TransactionDirection.CREDIT_RECEIVED
      else -> return null
    }
    val paise = amount
      ?.takeIf { it > 0.0 }
      ?.let { runCatching { BigDecimal.valueOf(it).movePointRight(2).toLong() }.getOrNull() }
      ?.takeIf { it > 0L }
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
