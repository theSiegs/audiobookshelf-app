package com.audiobookshelf.app.player

/**
 * A playback command sent by another app (Tasker, Home Assistant companion app, a launcher
 * shortcut) through [com.audiobookshelf.app.PlaybackControlActivity].
 *
 * Only play, pause and play/pause are accepted, with an optional library item to play.
 * Nothing is returned to the sender.
 */
data class PlaybackControlRequest(
  val command: Command,
  val libraryItemId: String? = null,
  val episodeId: String? = null
) {
  enum class Command { PLAY, PAUSE, PLAY_PAUSE }

  companion object {
    /** Resume the last item (or the paused one); with [EXTRA_LIBRARY_ITEM_ID], play that item. */
    const val ACTION_PLAY = "com.audiobookshelf.app.action.PLAY"
    const val ACTION_PAUSE = "com.audiobookshelf.app.action.PAUSE"
    /** Pause when playing, otherwise like [ACTION_PLAY] without an item. */
    const val ACTION_PLAY_PAUSE = "com.audiobookshelf.app.action.PLAY_PAUSE"

    /** Server library item id (current server) or local item id ("local_..."). */
    const val EXTRA_LIBRARY_ITEM_ID = "libraryItemId"
    /** Podcast episode id, with [EXTRA_LIBRARY_ITEM_ID]. */
    const val EXTRA_EPISODE_ID = "episodeId"

    private val idPattern = Regex("^[A-Za-z0-9_.:-]{1,128}$")

    /** Returns null for anything that is not a valid request. */
    fun parse(action: String?, libraryItemId: String?, episodeId: String?): PlaybackControlRequest? {
      val command = when (action) {
        ACTION_PLAY -> Command.PLAY
        ACTION_PAUSE -> Command.PAUSE
        ACTION_PLAY_PAUSE -> Command.PLAY_PAUSE
        else -> return null
      }
      if (command != Command.PLAY) {
        return PlaybackControlRequest(command)
      }

      val itemId = libraryItemId?.trim()?.takeIf { it.isNotEmpty() }
      val epId = episodeId?.trim()?.takeIf { it.isNotEmpty() }
      if (itemId == null) {
        // An episode without its podcast is not a valid request
        return if (epId == null) PlaybackControlRequest(command) else null
      }
      if (!idPattern.matches(itemId) || (epId != null && !idPattern.matches(epId))) return null
      return PlaybackControlRequest(command, itemId, epId)
    }
  }
}
