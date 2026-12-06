package khatavaani.core.domain

import khatavaani.core.model.Party
import khatavaani.core.model.PartyType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PartyFuzzyMatcherTest {

  private val parties = listOf(
    Party(
      id = "1",
      type = PartyType.CUSTOMER,
      name = "Ramesh Kirana",
      phone = "+91 9876543210",
      aliases = listOf("Ramu Anna", "Kirana Shop"),
    ),
    Party(
      id = "2",
      type = PartyType.CUSTOMER,
      name = "Suresh Dairy",
      phone = "9123456780",
      aliases = listOf("Milk Center"),
    ),
  )

  @Test
  fun `matchesQuery matches name, alias, phone, and typos`() {
    assertTrue(PartyFuzzyMatcher.matchesQuery(parties[0], "ramesh"))
    assertTrue(PartyFuzzyMatcher.matchesQuery(parties[0], "ramu"))
    assertTrue(PartyFuzzyMatcher.matchesQuery(parties[0], "98765"))
    assertTrue(PartyFuzzyMatcher.matchesQuery(parties[0], "Ramsh"))
    assertFalse(PartyFuzzyMatcher.matchesQuery(parties[0], "Suresh"))
  }

  @Test
  fun `findBestMatch prioritizes exact then substring then fuzzy`() {
    assertEquals("1", PartyFuzzyMatcher.findBestMatch(parties, "Ramu Anna")?.id)
    assertEquals("2", PartyFuzzyMatcher.findBestMatch(parties, "Milk")?.id)
    assertEquals("1", PartyFuzzyMatcher.findBestMatch(parties, "Rmesh Kirana")?.id)
    assertNull(PartyFuzzyMatcher.findBestMatch(parties, "Nonexistent Party"))
  }
}
