package com.audiobookshelf.app.player

import com.audiobookshelf.app.player.SearchMatcher.Candidate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchMatcherTest {
  private val hobbit = Candidate("1", "The Hobbit", "J.R.R. Tolkien")
  private val fellowship = Candidate("2", "The Fellowship of the Ring", "J.R.R. Tolkien")
  private val dune = Candidate("3", "Dune", "Frank Herbert")
  private val duneMessiah = Candidate("4", "Dune Messiah", "Frank Herbert")
  private val all = listOf(fellowship, hobbit, duneMessiah, dune)

  @Test
  fun exactTitleWins() {
    assertEquals(dune, SearchMatcher.pickBest("dune", all))
    assertEquals(hobbit, SearchMatcher.pickBest("The Hobbit", all))
    assertEquals(hobbit, SearchMatcher.pickBest("hobbit", all))
  }

  @Test
  fun prefixAndWords() {
    assertEquals(duneMessiah, SearchMatcher.pickBest("dune mess", all))
    assertEquals(fellowship, SearchMatcher.pickBest("fellowship ring", all))
    assertEquals(duneMessiah, SearchMatcher.pickBest("messiah herbert", all))
  }

  @Test
  fun ignoresCaseAccentsPunctuationAndFiller() {
    val c = Candidate("5", "Les Misérables", "Victor Hugo")
    assertEquals(c, SearchMatcher.pickBest("les miserables", listOf(c)))
    assertEquals(hobbit, SearchMatcher.pickBest("the audiobook the hobbit", all))
    assertEquals(hobbit, SearchMatcher.pickBest("  THE HOBBIT!! ", all))
  }

  @Test
  fun noMatchIsNull() {
    assertNull(SearchMatcher.pickBest("neuromancer", all))
    assertNull(SearchMatcher.pickBest("", all))
    assertNull(SearchMatcher.pickBest("dune", emptyList()))
  }

  @Test
  fun cleanQuery() {
    assertEquals("", SearchMatcher.cleanQuery(null))
    assertEquals("", SearchMatcher.cleanQuery("  ...  "))
    assertEquals("dune", SearchMatcher.cleanQuery("Book Dune"))
  }
}
