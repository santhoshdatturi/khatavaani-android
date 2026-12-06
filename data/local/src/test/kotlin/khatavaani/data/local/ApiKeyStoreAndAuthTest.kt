package khatavaani.data.local

import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.AuthStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiKeyStoreAndAuthTest {

  private class FakeKeyCipher : KeyCipher {
    override fun encrypt(plaintext: String): String = "enc:$plaintext"
    override fun decrypt(ciphertext: String): String = ciphertext.removePrefix("enc:")
  }

  private fun createAuthRepo(): Pair<ApiKeyStore, LocalAuthSessionRepository> {
    val store = ApiKeyStore(InMemoryDataStore(), FakeKeyCipher())
    return store to LocalAuthSessionRepository(store)
  }

  @Test
  fun `saving and clearing Gemini API key updates auth status`() = runTest {
    val (store, repo) = createAuthRepo()

    assertEquals(AuthStatus.Unauthenticated, repo.observeAuthStatus().first())

    val emptyResult = repo.saveGeminiApiKey("   ")
    assertTrue(emptyResult is AppResult.Failure)
    assertEquals(AppError.MissingApiKey, (emptyResult as AppResult.Failure).error)

    val saveResult = repo.saveGeminiApiKey("  AIzaTestKey123  ")
    assertTrue(saveResult is AppResult.Success)
    assertEquals("AIzaTestKey123", store.getApiKey())
    assertTrue(repo.observeAuthStatus().first() is AuthStatus.Authenticated)

    val signOutResult = repo.signOut()
    assertTrue(signOutResult is AppResult.Success)
    assertEquals(AuthStatus.Unauthenticated, repo.observeAuthStatus().first())
  }
}
