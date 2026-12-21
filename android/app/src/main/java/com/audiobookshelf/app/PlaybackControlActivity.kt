package com.audiobookshelf.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.core.content.ContextCompat
import com.audiobookshelf.app.player.PlaybackControlRequest
import com.audiobookshelf.app.player.PlayerNotificationService

/**
 * Invisible entry point for playback commands from other apps (Tasker, Home Assistant
 * companion app notification commands, launcher shortcuts), so playback can start or
 * resume without opening the app.
 *
 * It is an activity rather than a broadcast receiver because a briefly visible activity may
 * start the foreground player service on Android 12+, where a background receiver may not.
 * It forwards one validated command to [PlayerNotificationService] and finishes at once.
 */
class PlaybackControlActivity : Activity() {
  private val tag = "PlaybackControlActivity"

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    try {
      handle(intent)
    } catch (e: Exception) {
      Log.e(tag, "Could not handle playback command: ${e.message}")
    }
    finish()
    @Suppress("DEPRECATION")
    overridePendingTransition(0, 0)
  }

  private fun handle(intent: Intent?) {
    if (intent == null) return
    val request = PlaybackControlRequest.parse(intent.action, readExtras(intent))
    if (request == null) {
      Log.w(tag, "Ignoring invalid playback command ${intent.action}")
      return
    }
    Log.i(tag, "Playback command $request")

    val serviceIntent = Intent(this, PlayerNotificationService::class.java).setAction(intent.action)
    request.libraryItemId?.let { serviceIntent.putExtra(PlaybackControlRequest.EXTRA_LIBRARY_ITEM_ID, it) }
    request.episodeId?.let { serviceIntent.putExtra(PlaybackControlRequest.EXTRA_EPISODE_ID, it) }
    request.sleepTimerMinutes?.let { serviceIntent.putExtra(PlaybackControlRequest.EXTRA_MINUTES, it) }
    if (request.sleepTimerEndOfChapter) serviceIntent.putExtra(PlaybackControlRequest.EXTRA_END_OF_CHAPTER, true)
    request.speed?.let { serviceIntent.putExtra(PlaybackControlRequest.EXTRA_SPEED, it) }

    if (request.command.startsPlayback) {
      ContextCompat.startForegroundService(this, serviceIntent)
    } else if (PlayerNotificationService.isStarted) {
      // Everything else only acts on a running player
      startService(serviceIntent)
    }
  }

  // Only the known keys, read defensively (a malformed parcel throws on access)
  private fun readExtras(intent: Intent): Map<String, Any?> {
    val extras = intent.extras ?: return emptyMap()
    val keys = listOf(
      PlaybackControlRequest.EXTRA_LIBRARY_ITEM_ID,
      PlaybackControlRequest.EXTRA_EPISODE_ID,
      PlaybackControlRequest.EXTRA_MINUTES,
      PlaybackControlRequest.EXTRA_END_OF_CHAPTER,
      PlaybackControlRequest.EXTRA_SPEED
    )
    return keys.associateWith {
      @Suppress("DEPRECATION")
      extras.get(it)
    }
  }
}
