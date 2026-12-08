package khatavaani.data.local

import khatavaani.core.model.Party
import khatavaani.core.model.PartyType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalPartyRankerTest {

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
  fun `rankCandidates scores phone, exact name, alias, tokens, and fuzzy variants`() {
    val phoneHit = LocalPartyRanker.rankCandidates(parties, listOf("9123456780"))
    assertEquals(1, phoneHit.size)
    assertEquals("2", phoneHit.first().party.id)
    assertEquals("phone", phoneHit.first().matchedBy)
    assertEquals(100.0, phoneHit.first().score, 0.01)

    val aliasHit = LocalPartyRanker.rankCandidates(parties, listOf("Milk Center"))
    assertEquals("2", aliasHit.first().party.id)
    assertEquals("alias", aliasHit.first().matchedBy)

    val tokenHit = LocalPartyRanker.rankCandidates(parties, listOf("kirana ramesh"))
    assertEquals("1", tokenHit.first().party.id)
    assertEquals("tokens", tokenHit.first().matchedBy)

    val fuzzyPool = listOf(
      Party(id = "3", type = PartyType.SUPPLIER, name = "Subbayya Ltd"),
      Party(id = "4", type = PartyType.SUPPLIER, name = "Laxmi Rice Mill"),
    )
    val phonetic = LocalPartyRanker.rankCandidates(fuzzyPool, listOf("Subbaiah Limited"))
    assertTrue(phonetic.isNotEmpty())
    assertEquals("3", phonetic.first().party.id)
    assertEquals("fuzzy", phonetic.first().matchedBy)
    assertTrue(phonetic.first().score >= 45.0)
  }
}
