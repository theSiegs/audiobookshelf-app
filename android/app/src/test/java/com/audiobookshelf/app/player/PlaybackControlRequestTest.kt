package com.audiobookshelf.app.player

import com.audiobookshelf.app.player.PlaybackControlRequest.Command
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackControlRequestTest {
  private val play = PlaybackControlRequest.ACTION_PLAY

  @Test
  fun acceptsTheThreeCommands() {
    assertEquals(Command.PLAY, PlaybackControlRequest.parse(play, null, null)?.command)
    assertEquals(Command.PAUSE, PlaybackControlRequest.parse(PlaybackControlRequest.ACTION_PAUSE, null, null)?.command)
    assertEquals(Command.PLAY_PAUSE, PlaybackControlRequest.parse(PlaybackControlRequest.ACTION_PLAY_PAUSE, null, null)?.command)
  }

  @Test
  fun rejectsOtherActions() {
    assertNull(PlaybackControlRequest.parse(null, null, null))
    assertNull(PlaybackControlRequest.parse("android.intent.action.MAIN", null, null))
    assertNull(PlaybackControlRequest.parse("com.audiobookshelf.app.action.STOP", null, null))
    assertNull(PlaybackControlRequest.parse("com.audiobookshelf.app.action.play", null, null))
  }

  @Test
  fun playKeepsAValidItem() {
    val r = PlaybackControlRequest.parse(play, " 0b9e8c2a-1f7d-4e55-9a3b-2c1d4e5f6a7b ", "ep_abc123")
    assertEquals(PlaybackControlRequest(Command.PLAY, "0b9e8c2a-1f7d-4e55-9a3b-2c1d4e5f6a7b", "ep_abc123"), r)
    assertEquals("local_abc", PlaybackControlRequest.parse(play, "local_abc", "")?.libraryItemId)
  }

  @Test
  fun playWithoutAnItemResumes() {
    assertEquals(PlaybackControlRequest(Command.PLAY), PlaybackControlRequest.parse(play, "", "  "))
  }

  @Test
  fun rejectsMalformedIds() {
    assertNull(PlaybackControlRequest.parse(play, "../../etc", null))
    assertNull(PlaybackControlRequest.parse(play, "id with spaces", null))
    assertNull(PlaybackControlRequest.parse(play, "a".repeat(129), null))
    assertNull(PlaybackControlRequest.parse(play, "li_1", "ep/1"))
    assertNull(PlaybackControlRequest.parse(play, null, "ep_1"))
  }

  @Test
  fun pauseIgnoresItems() {
    assertEquals(PlaybackControlRequest(Command.PAUSE), PlaybackControlRequest.parse(PlaybackControlRequest.ACTION_PAUSE, "li_1", "ep_1"))
  }
}

class PlaybackControlRequestCommandsTest {
  private fun parse(action: String, vararg extras: Pair<String, Any?>) =
    PlaybackControlRequest.parse("com.audiobookshelf.app.action.$action", mapOf(*extras))

  @Test
  fun chapterAndCancelCommands() {
    assertEquals(Command.NEXT_CHAPTER, parse("NEXT_CHAPTER")?.command)
    assertEquals(Command.PREVIOUS_CHAPTER, parse("PREVIOUS_CHAPTER")?.command)
    assertEquals(Command.CANCEL_SLEEP_TIMER, parse("CANCEL_SLEEP_TIMER")?.command)
  }

  @Test
  fun sleepTimer() {
    assertEquals(PlaybackControlRequest(Command.SET_SLEEP_TIMER, sleepTimerMinutes = 30), parse("SET_SLEEP_TIMER", "minutes" to 30))
    assertEquals(30, parse("SET_SLEEP_TIMER", "minutes" to " 30 ")?.sleepTimerMinutes)
    assertEquals(true, parse("SET_SLEEP_TIMER", "endOfChapter" to "true")?.sleepTimerEndOfChapter)
    assertEquals(true, parse("SET_SLEEP_TIMER", "endOfChapter" to true, "minutes" to 5)?.sleepTimerEndOfChapter)
    assertNull(parse("SET_SLEEP_TIMER"))
    assertNull(parse("SET_SLEEP_TIMER", "minutes" to 0))
    assertNull(parse("SET_SLEEP_TIMER", "minutes" to 721))
    assertNull(parse("SET_SLEEP_TIMER", "minutes" to "soon"))
    assertNull(parse("SET_SLEEP_TIMER", "minutes" to 2.5))
  }

  @Test
  fun speed() {
    assertEquals(1.5f, parse("SET_SPEED", "speed" to 1.5f)?.speed)
    assertEquals(1.25f, parse("SET_SPEED", "speed" to "1.25")?.speed)
    assertEquals(2.0f, parse("SET_SPEED", "speed" to 2.0)?.speed)
    assertNull(parse("SET_SPEED"))
    assertNull(parse("SET_SPEED", "speed" to 0.25f))
    assertNull(parse("SET_SPEED", "speed" to 3.5f))
    assertNull(parse("SET_SPEED", "speed" to "NaN"))
  }

  @Test
  fun onlyPlayStartsPlayback() {
    assertEquals(listOf(Command.PLAY, Command.PLAY_PAUSE), Command.values().filter { it.startsPlayback })
  }
}
