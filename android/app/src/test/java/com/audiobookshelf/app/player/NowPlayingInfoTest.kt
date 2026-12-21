package com.audiobookshelf.app.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NowPlayingInfoTest {
  private fun info(position: Long, duration: Long, speed: Float) = NowPlayingInfo(
    "li", null, 0, 1, "One", 0L, duration, duration, position, 0L, speed, false, null, false
  )

  @Test
  fun timeLeftUsesSpeed() {
    assertEquals(60_000L, info(40_000L, 100_000L, 1f).timeLeftMs)
    assertEquals(30_000L, info(40_000L, 100_000L, 2f).timeLeftMs)
    assertEquals(0L, info(120_000L, 100_000L, 1f).timeLeftMs)
    assertEquals(60_000L, info(40_000L, 100_000L, 0f).timeLeftMs)
  }

  @Test
  fun progressIsClamped() {
    assertEquals(0.4, info(40_000L, 100_000L, 1f).progress, 1e-9)
    assertEquals(1.0, info(150_000L, 100_000L, 1f).progress, 1e-9)
    assertEquals(0.0, info(10L, 0L, 1f).progress, 1e-9)
  }

  @Test
  fun chapterIndexAt() {
    val chapters = listOf(0L to 1000L, 1000L to 2500L, 2500L to 4000L)
    assertEquals(0, NowPlayingInfo.chapterIndexAt(chapters, 0L))
    assertEquals(1, NowPlayingInfo.chapterIndexAt(chapters, 1000L))
    assertEquals(2, NowPlayingInfo.chapterIndexAt(chapters, 3999L))
    assertNull(NowPlayingInfo.chapterIndexAt(chapters, 4000L))
    assertNull(NowPlayingInfo.chapterIndexAt(emptyList(), 5L))
  }
}
