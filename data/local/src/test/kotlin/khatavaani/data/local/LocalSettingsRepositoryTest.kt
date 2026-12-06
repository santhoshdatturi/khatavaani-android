package khatavaani.data.local

import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.ShopPreferencesUpdate
import khatavaani.core.model.SupportedLanguage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalSettingsRepositoryTest {

  private fun createRepository(): LocalSettingsRepository =
    LocalSettingsRepository(InMemoryDataStore())

  @Test
  fun `default preferences are returned initially`() = runTest {
    val repo = createRepository()
    val prefs = repo.observePreferences().first()
    assertNull(prefs.shopName)
    assertNull(prefs.upiId)
    assertEquals(SupportedLanguage.ENGLISH, prefs.preferredLanguage)
    assertFalse(prefs.voiceConsent)
    assertFalse(prefs.isOnboarded)
  }

  @Test
  fun `updatePreferences persists valid fields and clears when requested`() = runTest {
    val repo = createRepository()

    val result = repo.updatePreferences(
      ShopPreferencesUpdate(
        shopName = "  Sri   Lakshmi Kirana  ",
        upiId = "lakshmi@sbi",
        preferredLanguage = SupportedLanguage.TELUGU,
        voiceConsent = true,
        isOnboarded = true,
      ),
    )

    assertTrue(result is AppResult.Success)
    val saved = (result as AppResult.Success).data
    assertEquals("Sri Lakshmi Kirana", saved.shopName)
    assertEquals("lakshmi@sbi", saved.upiId)
    assertEquals(SupportedLanguage.TELUGU, saved.preferredLanguage)
    assertTrue(saved.voiceConsent)
    assertTrue(saved.isOnboarded)

    val cleared = repo.updatePreferences(
      ShopPreferencesUpdate(clearShopName = true, clearUpiId = true),
    )
    assertTrue(cleared is AppResult.Success)
    val afterClear = repo.observePreferences().first()
    assertNull(afterClear.shopName)
    assertNull(afterClear.upiId)
    assertEquals(SupportedLanguage.TELUGU, afterClear.preferredLanguage)
  }

  @Test
  fun `updatePreferences rejects invalid UPI ID`() = runTest {
    val repo = createRepository()
    val result = repo.updatePreferences(
      ShopPreferencesUpdate(upiId = "not-a-valid-upi"),
    )
    assertTrue(result is AppResult.Failure)
    assertEquals(AppError.Validation("upiId"), (result as AppResult.Failure).error)
  }
}
