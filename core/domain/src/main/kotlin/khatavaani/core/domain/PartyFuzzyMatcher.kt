package khatavaani.core.domain

import khatavaani.core.model.Party

/**
 * Pure Kotlin fuzzy matcher for resolving spoken or typed party queries against names, aliases, and phone numbers.
 */
object PartyFuzzyMatcher {

  fun matchesQuery(party: Party, rawQuery: String): Boolean {
    val query = normalize(rawQuery)
    if (query.isEmpty()) return true

    val candidates = buildList {
      add(party.name)
      addAll(party.aliases)
    }.map(::normalize).filter { it.isNotEmpty() }

    if (candidates.any { it.contains(query) }) {
      return true
    }

    val queryDigits = rawQuery.filter(Char::isDigit)
    if (queryDigits.length >= 3) {
      val phoneDigits = party.phone.orEmpty().filter(Char::isDigit)
      if (phoneDigits.contains(queryDigits)) return true
    }

    if (query.length >= 3) {
      return candidates.any { candidate ->
        candidate.split(' ').any { token ->
          token.length >= 3 && levenshtein(token, query) <= maxDistanceFor(query.length)
        } || levenshtein(candidate, query) <= maxDistanceFor(query.length)
      }
    }

    return false
  }

  fun findBestMatch(parties: List<Party>, rawQuery: String): Party? {
    val query = normalize(rawQuery)
    if (query.isEmpty()) return null

    // 1. Exact name or alias match
    parties.firstOrNull { party ->
      normalize(party.name) == query || party.aliases.any { normalize(it) == query }
    }?.let { return it }

    // 2. Prefix or substring match
    parties.firstOrNull { party ->
      normalize(party.name).contains(query) || party.aliases.any { normalize(it).contains(query) }
    }?.let { return it }

    // 3. Closest Levenshtein match within threshold
    var bestParty: Party? = null
    var bestDistance = Int.MAX_VALUE
    val threshold = maxDistanceFor(query.length)

    for (party in parties) {
      val candidates = listOf(party.name) + party.aliases
      for (rawCandidate in candidates) {
        val candidate = normalize(rawCandidate)
        if (candidate.isEmpty()) continue
        val dist = levenshtein(candidate, query)
        if (dist <= threshold && dist < bestDistance) {
          bestDistance = dist
          bestParty = party
        }
      }
    }
    return bestParty
  }

  private fun normalize(value: String): String =
    value.trim().lowercase().replace(Regex("\\s+"), " ")

  private fun maxDistanceFor(length: Int): Int = when {
    length <= 4 -> 1
    else -> 2
  }

  internal fun levenshtein(a: String, b: String): Int {
    if (a == b) return 0
    if (a.isEmpty()) return b.length
    if (b.isEmpty()) return a.length

    val prev = IntArray(b.length + 1) { it }
    val curr = IntArray(b.length + 1)

    for (i in a.indices) {
      curr[0] = i + 1
      for (j in b.indices) {
        val cost = if (a[i] == b[j]) 0 else 1
        curr[j + 1] = minOf(
          curr[j] + 1,
          prev[j + 1] + 1,
          prev[j] + cost,
        )
      }
      curr.copyInto(prev)
    }
    return prev[b.length]
  }
}
