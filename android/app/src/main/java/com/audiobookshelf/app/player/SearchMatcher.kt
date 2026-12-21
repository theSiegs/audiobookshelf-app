package com.audiobookshelf.app.player

import java.text.Normalizer
import java.util.Locale

/**
 * Picks the item a spoken or typed search ("play <title> on Audiobookshelf") means, from the
 * server's search results and local downloads.
 */
object SearchMatcher {
  data class Candidate(val id: String, val title: String, val author: String?, val episodeId: String? = null)

  // Words voice assistants leave in the query that are not part of a title
  private val fillerPrefixes = listOf("the audiobook ", "audiobook ", "the book ", "book ")

  fun normalize(text: String?): String {
    if (text.isNullOrBlank()) return ""
    val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
    return decomposed.lowercase(Locale.ROOT)
      .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
      .trim()
  }

  /** The query to send to the server: normalized, without filler words. Empty means "resume". */
  fun cleanQuery(query: String?): String {
    var q = normalize(query)
    for (prefix in fillerPrefixes) {
      if (q.startsWith(prefix)) {
        q = q.removePrefix(prefix).trim()
        break
      }
    }
    return q
  }

  /**
   * Score of a candidate for the query, 0 when it does not match at all.
   * Exact title > title starts with query > whole words in title > words across title and author.
   */
  fun score(query: String, candidate: Candidate): Int {
    val q = cleanQuery(query)
    if (q.isEmpty()) return 0
    val title = normalize(candidate.title)
    val author = normalize(candidate.author)
    val titleNoArticle = title.removePrefix("the ").removePrefix("a ").removePrefix("an ")
    return when {
      title == q || titleNoArticle == q -> 100
      title.startsWith(q) || titleNoArticle.startsWith(q) -> 80
      " $title ".contains(" $q ") -> 60
      q.split(" ").all { " $title ".contains(" $it ") } -> 50
      q.split(" ").all { " $title $author ".contains(" $it ") } -> 30
      else -> 0
    }
  }

  /** Best candidate, earlier candidates winning ties (server order first), or null if none match. */
  fun pickBest(query: String, candidates: List<Candidate>): Candidate? {
    var best: Candidate? = null
    var bestScore = 0
    for (candidate in candidates) {
      val s = score(query, candidate)
      if (s > bestScore) {
        best = candidate
        bestScore = s
      }
    }
    return best
  }
}
