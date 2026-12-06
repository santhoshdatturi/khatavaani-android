package khatavaani.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.crypto.tink.Aead
import java.nio.charset.StandardCharsets
import java.util.Base64
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

interface KeyCipher {
  fun encrypt(plaintext: String): String
  fun decrypt(ciphertext: String): String
}

@Singleton
class TinkKeyCipher @Inject constructor(
  private val aead: Aead,
) : KeyCipher {
  override fun encrypt(plaintext: String): String {
    val encrypted = aead.encrypt(
      plaintext.toByteArray(StandardCharsets.UTF_8),
      ASSOCIATED_DATA,
    )
    return Base64.getEncoder().encodeToString(encrypted)
  }

  override fun decrypt(ciphertext: String): String {
    val decoded = Base64.getDecoder().decode(ciphertext)
    val decrypted = aead.decrypt(decoded, ASSOCIATED_DATA)
    return String(decrypted, StandardCharsets.UTF_8)
  }

  private companion object {
    val ASSOCIATED_DATA = "khatavaani_gemini_api_key".toByteArray(StandardCharsets.UTF_8)
  }
}

@Singleton
class ApiKeyStore @Inject constructor(
  @param:Named("local_apikey_datastore") private val dataStore: DataStore<Preferences>,
  private val cipher: KeyCipher,
) {
  private val encryptedKey = stringPreferencesKey("encrypted_gemini_api_key")

  val hasApiKey: Flow<Boolean> = dataStore.data
    .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
    .map { prefs -> !prefs[encryptedKey].isNullOrBlank() }

  suspend fun saveApiKey(apiKey: String) {
    val encrypted = cipher.encrypt(apiKey.trim())
    dataStore.edit { prefs ->
      prefs[encryptedKey] = encrypted
    }
  }

  suspend fun getApiKey(): String? {
    val stored = dataStore.data
      .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
      .first()[encryptedKey]
      ?.takeIf { it.isNotBlank() }
      ?: return null
    return cipher.decrypt(stored)
  }

  suspend fun clearApiKey() {
    dataStore.edit { prefs ->
      prefs.remove(encryptedKey)
    }
  }
}
