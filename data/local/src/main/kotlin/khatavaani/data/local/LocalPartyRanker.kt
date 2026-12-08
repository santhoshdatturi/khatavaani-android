package khatavaani.data.local

import khatavaani.core.model.Party
import me.xdrop.fuzzywuzzy.FuzzySearch

internal data class ScoredPartyMatch(
  val party: Party,
  val score: Double,
  val matchedBy: String,
)

/**
 * Local-only party ranker mirroring the backend's RapidFuzz WRatio + partial_ratio +
 * exact/token ranking pipeline. Kept inside `data:local` because Cloud mode resolves parties on the server.
 */
internal object LocalPartyRanker {

  fun rankCandidates(
    parties: List<Party>,
    rawQueries: List<String>,
    minScore: Double = 45.0,
    limit: Int = 10,
  ): List<ScoredPartyMatch> {
    if (parties.isEmpty()) return emptyList()
    val queries = rawQueries.map(::normalize).filter { it.isNotEmpty() }.distinct()
    if (queries.isEmpty()) return emptyList()

    // 1. Exact phone / exact name / exact alias / all-tokens pass (mirrors _match_exact_or_tokens)
    for (query in queries) {
      val queryDigits = digitsOnly(query)
      if (queryDigits.length >= 6) {
        val phoneMatches = parties.filter {
          !it.phone.isNullOrBlank() && digitsOnly(it.phone.orEmpty()) == queryDigits
        }
        if (phoneMatches.isNotEmpty()) {
          return phoneMatches.map { ScoredPartyMatch(it, 100.0, "phone") }
        }
      }

      val hits = mutableListOf<ScoredPartyMatch>()
      val seenIds = mutableSetOf<String>()

      for (party in parties) {
        if (normalize(party.name) == query) {
          hits += ScoredPartyMatch(party, 100.0, "exact_name")
          seenIds += party.id
        }
      }

      for (party in parties) {
        if (party.id !in seenIds && party.aliases.any { normalize(it) == query }) {
          hits += ScoredPartyMatch(party, 100.0, "alias")
          seenIds += party.id
        }
      }

      val tokens = query.split(' ').filter { it.length >= 2 }
      if (tokens.isNotEmpty()) {
        for (party in parties) {
          if (party.id in seenIds) continue
          val searchable = buildList {
            add(normalize(party.name))
            addAll(party.aliases.map(::normalize))
          }.joinToString(" ")
          if (tokens.all { searchable.contains(it) }) {
            hits += ScoredPartyMatch(party, 100.0, "tokens")
            seenIds += party.id
          }
        }
      }

      if (hits.isNotEmpty()) return hits
    }

    // 2. Fuzzy scoring with WRatio + partialRatio (mirrors _fuzzy_score / _fuzzy_rank_parties)
    return parties
      .mapNotNull { party ->
        val score = bestFuzzyScore(queries, party.name, party.aliases)
        if (score >= minScore) ScoredPartyMatch(party, score, "fuzzy") else null
      }
      .sortedByDescending { it.score }
      .take(limit)
  }

  private fun bestFuzzyScore(queries: List<String>, name: String, aliases: List<String>): Double =
    queries.maxOfOrNull { query -> fuzzyScore(query, name, aliases) } ?: 0.0

  private fun fuzzyScore(normalizedQuery: String, name: String, aliases: List<String>): Double {
    val haystacks = buildList {
      add(normalize(name))
      addAll(aliases.map(::normalize))
    }.filter { it.isNotEmpty() }
    val usePartial = normalizedQuery.length >= 4
    var best = 0.0
    for (h in haystacks) {
      var score = FuzzySearch.weightedRatio(normalizedQuery, h).toDouble()
      if (usePartial) {
        score = maxOf(score, FuzzySearch.partialRatio(normalizedQuery, h).toDouble())
      }
      best = maxOf(best, score)
    }
    return best
  }

  private fun normalize(value: String): String =
    value.trim().lowercase().replace(Regex("\\s+"), " ")

  private fun digitsOnly(value: String): String = value.filter(Char::isDigit)
}
