package com.audiobookshelf.app.player

/**
 * A playback command sent by another app (Tasker, Home Assistant companion app, a launcher
 * shortcut) through [com.audiobookshelf.app.PlaybackControlActivity].
 *
 * Only the commands below are accepted, each with checked arguments. Nothing is returned
 * to the sender. Commands other than play only act on a running player.
 */
data class PlaybackControlRequest(
  val command: Command,
  val libraryItemId: String? = null,
  val episodeId: String? = null,
  val sleepTimerMinutes: Int? = null,
  val sleepTimerEndOfChapter: Boolean = false,
  val speed: Float? = null
) {
  enum class Command {
    PLAY, PAUSE, PLAY_PAUSE, NEXT_CHAPTER, PREVIOUS_CHAPTER, SET_SLEEP_TIMER, CANCEL_SLEEP_TIMER, SET_SPEED;

    /** Only play may start the player; the rest need it running. */
    val startsPlayback get() = this == PLAY || this == PLAY_PAUSE
  }

  companion object {
    private const val P = "com.audiobookshelf.app.action."

    /** Resume the last item (or the paused one); with [EXTRA_LIBRARY_ITEM_ID], play that item. */
    const val ACTION_PLAY = P + "PLAY"
    const val ACTION_PAUSE = P + "PAUSE"
    /** Pause when playing, otherwise like [ACTION_PLAY] without an item. */
    const val ACTION_PLAY_PAUSE = P + "PLAY_PAUSE"
    /** Start of the next chapter. */
    const val ACTION_NEXT_CHAPTER = P + "NEXT_CHAPTER"
    /** Start of the current chapter, or of the previous one within its first 3 seconds. */
    const val ACTION_PREVIOUS_CHAPTER = P + "PREVIOUS_CHAPTER"
    /** [EXTRA_MINUTES] (1-720), or [EXTRA_END_OF_CHAPTER] true. */
    const val ACTION_SET_SLEEP_TIMER = P + "SET_SLEEP_TIMER"
    const val ACTION_CANCEL_SLEEP_TIMER = P + "CANCEL_SLEEP_TIMER"
    /** [EXTRA_SPEED] 0.5-3.0, also saved as the playback speed. */
    const val ACTION_SET_SPEED = P + "SET_SPEED"

    /** Server library item id (current server) or local item id ("local_..."). */
    const val EXTRA_LIBRARY_ITEM_ID = "libraryItemId"
    /** Podcast episode id, with [EXTRA_LIBRARY_ITEM_ID]. */
    const val EXTRA_EPISODE_ID = "episodeId"
    const val EXTRA_MINUTES = "minutes"
    const val EXTRA_END_OF_CHAPTER = "endOfChapter"
    const val EXTRA_SPEED = "speed"

    const val MIN_SPEED = 0.5f
    const val MAX_SPEED = 3.0f
    const val MAX_SLEEP_MINUTES = 720

    private val idPattern = Regex("^[A-Za-z0-9_.:-]{1,128}$")

    /** Old signature, kept for callers with only ids. */
    fun parse(action: String?, libraryItemId: String?, episodeId: String?): PlaybackControlRequest? =
      parse(action, mapOf(EXTRA_LIBRARY_ITEM_ID to libraryItemId, EXTRA_EPISODE_ID to episodeId))

    /**
     * [extras] are the intent's extras; values may be typed or strings (Tasker and Home
     * Assistant often send strings). Returns null for anything that is not a valid request.
     */
    fun parse(action: String?, extras: Map<String, Any?>): PlaybackControlRequest? {
      return when (action) {
        ACTION_PLAY -> parsePlay(extras)
        ACTION_PAUSE -> PlaybackControlRequest(Command.PAUSE)
        ACTION_PLAY_PAUSE -> PlaybackControlRequest(Command.PLAY_PAUSE)
        ACTION_NEXT_CHAPTER -> PlaybackControlRequest(Command.NEXT_CHAPTER)
        ACTION_PREVIOUS_CHAPTER -> PlaybackControlRequest(Command.PREVIOUS_CHAPTER)
        ACTION_CANCEL_SLEEP_TIMER -> PlaybackControlRequest(Command.CANCEL_SLEEP_TIMER)
        ACTION_SET_SLEEP_TIMER -> parseSleepTimer(extras)
        ACTION_SET_SPEED -> {
          val speed = asFloat(extras[EXTRA_SPEED]) ?: return null
          if (speed.isNaN() || speed < MIN_SPEED || speed > MAX_SPEED) return null
          PlaybackControlRequest(Command.SET_SPEED, speed = speed)
        }
        else -> null
      }
    }

    private fun parsePlay(extras: Map<String, Any?>): PlaybackControlRequest? {
      val itemId = (extras[EXTRA_LIBRARY_ITEM_ID] as? String)?.trim()?.takeIf { it.isNotEmpty() }
      val epId = (extras[EXTRA_EPISODE_ID] as? String)?.trim()?.takeIf { it.isNotEmpty() }
      if (itemId == null) {
        // An episode without its podcast is not a valid request
        return if (epId == null) PlaybackControlRequest(Command.PLAY) else null
      }
      if (!idPattern.matches(itemId) || (epId != null && !idPattern.matches(epId))) return null
      return PlaybackControlRequest(Command.PLAY, itemId, epId)
    }

    private fun parseSleepTimer(extras: Map<String, Any?>): PlaybackControlRequest? {
      if (asBoolean(extras[EXTRA_END_OF_CHAPTER]) == true) {
        return PlaybackControlRequest(Command.SET_SLEEP_TIMER, sleepTimerEndOfChapter = true)
      }
      val minutes = asInt(extras[EXTRA_MINUTES]) ?: return null
      if (minutes < 1 || minutes > MAX_SLEEP_MINUTES) return null
      return PlaybackControlRequest(Command.SET_SLEEP_TIMER, sleepTimerMinutes = minutes)
    }

    private fun asFloat(v: Any?): Float? = when (v) {
      is Number -> v.toFloat()
      is String -> v.trim().toFloatOrNull()
      else -> null
    }

    private fun asInt(v: Any?): Int? = when (v) {
      is Int, is Long, is Short, is Byte -> (v as Number).toInt()
      is String -> v.trim().toIntOrNull()
      else -> null
    }

    private fun asBoolean(v: Any?): Boolean? = when (v) {
      is Boolean -> v
      is String -> when (v.trim().lowercase()) { "true", "1", "yes" -> true; "false", "0", "no" -> false; else -> null }
      else -> null
    }
  }
}
