package com.audiobookshelf.app.player

import android.os.Bundle
import kotlin.math.roundToLong

/**
 * Extra now-playing information published on the media session for other apps (launchers,
 * watches, automation): chapter, position in the whole book, time left, sleep timer and speed.
 *
 * Published two ways:
 * - Media metadata: standard METADATA_KEY_TRACK_NUMBER (chapter number, 1-based) and
 *   METADATA_KEY_NUM_TRACKS (chapter count), plus the string keys [META_LIBRARY_ITEM_ID],
 *   [META_EPISODE_ID] and [META_CHAPTER_TITLE].
 * - Session extras (MediaControllerCompat.getExtras / onExtrasChanged), keys below. They are a
 *   snapshot taken at [EXTRA_UPDATED_ELAPSED_REALTIME_MS] (SystemClock.elapsedRealtime); they are
 *   refreshed on chapter and track changes, seeks, play/pause, speed and sleep timer changes,
 *   not every second. Live position in the book = [EXTRA_TRACK_START_OFFSET_MS] + the
 *   PlaybackState position (which is relative to the current audio file).
 */
data class NowPlayingInfo(
  val libraryItemId: String?,
  val episodeId: String?,
  val chapterIndex: Int?, // 0-based, null when the item has no chapters
  val chapterCount: Int,
  val chapterTitle: String?,
  val chapterStartMs: Long?,
  val chapterEndMs: Long?,
  val bookDurationMs: Long,
  val bookPositionMs: Long,
  val trackStartOffsetMs: Long,
  val playbackSpeed: Float,
  val sleepTimerActive: Boolean,
  val sleepTimerRemainingMs: Long?, // null when not active
  val sleepTimerEndOfChapter: Boolean
) {
  /** Time left in the book at the current speed. */
  val timeLeftMs: Long
    get() {
      val left = (bookDurationMs - bookPositionMs).coerceAtLeast(0L)
      val speed = if (playbackSpeed > 0f) playbackSpeed else 1f
      return (left / speed).roundToLong()
    }

  /** Progress in the book, 0.0 to 1.0. */
  val progress: Double
    get() = if (bookDurationMs <= 0L) 0.0 else (bookPositionMs.toDouble() / bookDurationMs).coerceIn(0.0, 1.0)

  /** What the session extras would change if published now (ignores the snapshot timestamp). */
  fun sameExtrasAs(other: NowPlayingInfo?): Boolean = other != null && this == other

  fun toExtras(updatedElapsedRealtimeMs: Long): Bundle {
    val b = Bundle()
    b.putString(EXTRA_LIBRARY_ITEM_ID, libraryItemId)
    b.putString(EXTRA_EPISODE_ID, episodeId)
    chapterIndex?.let { b.putInt(EXTRA_CHAPTER_INDEX, it) }
    b.putInt(EXTRA_CHAPTER_COUNT, chapterCount)
    chapterTitle?.let { b.putString(EXTRA_CHAPTER_TITLE, it) }
    chapterStartMs?.let { b.putLong(EXTRA_CHAPTER_START_MS, it) }
    chapterEndMs?.let { b.putLong(EXTRA_CHAPTER_END_MS, it) }
    b.putLong(EXTRA_BOOK_DURATION_MS, bookDurationMs)
    b.putLong(EXTRA_BOOK_POSITION_MS, bookPositionMs)
    b.putLong(EXTRA_TRACK_START_OFFSET_MS, trackStartOffsetMs)
    b.putLong(EXTRA_TIME_LEFT_MS, timeLeftMs)
    b.putDouble(EXTRA_PROGRESS, progress)
    b.putFloat(EXTRA_PLAYBACK_SPEED, playbackSpeed)
    b.putBoolean(EXTRA_SLEEP_TIMER_ACTIVE, sleepTimerActive)
    sleepTimerRemainingMs?.let { b.putLong(EXTRA_SLEEP_TIMER_REMAINING_MS, it) }
    b.putBoolean(EXTRA_SLEEP_TIMER_END_OF_CHAPTER, sleepTimerEndOfChapter)
    b.putLong(EXTRA_UPDATED_ELAPSED_REALTIME_MS, updatedElapsedRealtimeMs)
    return b
  }

  companion object {
    private const val P = "com.audiobookshelf.app."

    const val META_LIBRARY_ITEM_ID = P + "metadata.LIBRARY_ITEM_ID"
    const val META_EPISODE_ID = P + "metadata.EPISODE_ID"
    const val META_CHAPTER_TITLE = P + "metadata.CHAPTER_TITLE"

    const val EXTRA_LIBRARY_ITEM_ID = P + "extra.LIBRARY_ITEM_ID"
    const val EXTRA_EPISODE_ID = P + "extra.EPISODE_ID"
    const val EXTRA_CHAPTER_INDEX = P + "extra.CHAPTER_INDEX"
    const val EXTRA_CHAPTER_COUNT = P + "extra.CHAPTER_COUNT"
    const val EXTRA_CHAPTER_TITLE = P + "extra.CHAPTER_TITLE"
    const val EXTRA_CHAPTER_START_MS = P + "extra.CHAPTER_START_MS"
    const val EXTRA_CHAPTER_END_MS = P + "extra.CHAPTER_END_MS"
    const val EXTRA_BOOK_DURATION_MS = P + "extra.BOOK_DURATION_MS"
    const val EXTRA_BOOK_POSITION_MS = P + "extra.BOOK_POSITION_MS"
    const val EXTRA_TRACK_START_OFFSET_MS = P + "extra.TRACK_START_OFFSET_MS"
    const val EXTRA_TIME_LEFT_MS = P + "extra.TIME_LEFT_MS"
    const val EXTRA_PROGRESS = P + "extra.PROGRESS"
    const val EXTRA_PLAYBACK_SPEED = P + "extra.PLAYBACK_SPEED"
    const val EXTRA_SLEEP_TIMER_ACTIVE = P + "extra.SLEEP_TIMER_ACTIVE"
    const val EXTRA_SLEEP_TIMER_REMAINING_MS = P + "extra.SLEEP_TIMER_REMAINING_MS"
    const val EXTRA_SLEEP_TIMER_END_OF_CHAPTER = P + "extra.SLEEP_TIMER_END_OF_CHAPTER"
    const val EXTRA_UPDATED_ELAPSED_REALTIME_MS = P + "extra.UPDATED_ELAPSED_REALTIME_MS"

    /** Chapter index for a position in the book, or null (chapters are [startMs, endMs)). */
    fun chapterIndexAt(chapterBounds: List<Pair<Long, Long>>, positionMs: Long): Int? {
      val i = chapterBounds.indexOfFirst { positionMs >= it.first && positionMs < it.second }
      return if (i >= 0) i else null
    }
  }
}
