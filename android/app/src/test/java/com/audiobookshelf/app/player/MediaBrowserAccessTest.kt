package com.audiobookshelf.app.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaBrowserAccessTest {
  private val hash = "AB:CD:" + "0".repeat(60)
  private val norm = "abcd" + "0".repeat(60)

  @Test
  fun normalizeHash() {
    assertEquals(norm, MediaBrowserAccess.normalizeHash(hash))
    assertEquals(norm, MediaBrowserAccess.normalizeHash(" $norm "))
    assertNull(MediaBrowserAccess.normalizeHash("abcd"))
    assertNull(MediaBrowserAccess.normalizeHash("z".repeat(64)))
    assertNull(MediaBrowserAccess.normalizeHash(null))
  }

  @Test
  fun parseTrustedList() {
    assertEquals(mapOf("com.example.launcher" to norm), MediaBrowserAccess.parseTrustedList("com.example.launcher:$hash"))
    assertEquals(
      mapOf("a.b" to norm),
      MediaBrowserAccess.parseTrustedList("a.b:$norm, bad, :$norm, c.d:short")
    )
    assertEquals(emptyMap<String, String>(), MediaBrowserAccess.parseTrustedList(""))
    assertEquals(emptyMap<String, String>(), MediaBrowserAccess.parseTrustedList(null))
  }
}
