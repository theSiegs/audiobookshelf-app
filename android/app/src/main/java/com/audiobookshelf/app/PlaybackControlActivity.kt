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
    val request = PlaybackControlRequest.parse(
      intent.action,
      intent.getStringExtra(PlaybackControlRequest.EXTRA_LIBRARY_ITEM_ID),
      intent.getStringExtra(PlaybackControlRequest.EXTRA_EPISODE_ID)
    )
    if (request == null) {
      Log.w(tag, "Ignoring invalid playback command ${intent.action}")
      return
    }
    Log.i(tag, "Playback command ${request.command} item=${request.libraryItemId} episode=${request.episodeId}")

    val serviceIntent = Intent(this, PlayerNotificationService::class.java).setAction(intent.action)
    request.libraryItemId?.let { serviceIntent.putExtra(PlaybackControlRequest.EXTRA_LIBRARY_ITEM_ID, it) }
    request.episodeId?.let { serviceIntent.putExtra(PlaybackControlRequest.EXTRA_EPISODE_ID, it) }

    if (request.command == PlaybackControlRequest.Command.PAUSE) {
      // Nothing to pause unless the player service is running
      if (PlayerNotificationService.isStarted) startService(serviceIntent)
    } else {
      ContextCompat.startForegroundService(this, serviceIntent)
    }
  }
}
