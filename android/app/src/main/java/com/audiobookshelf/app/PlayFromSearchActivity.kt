package com.audiobookshelf.app

import android.app.Activity
import android.app.SearchManager
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import com.audiobookshelf.app.player.PlayerNotificationService

/**
 * Handles MEDIA_PLAY_FROM_SEARCH ("play <title> on Audiobookshelf" from a voice assistant)
 * without opening the app: hands the query to [PlayerNotificationService] and finishes.
 */
class PlayFromSearchActivity : Activity() {
  private val tag = "PlayFromSearchActivity"

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    try {
      val query = intent?.getStringExtra(SearchManager.QUERY)
      val title = intent?.getStringExtra(MediaStore.EXTRA_MEDIA_TITLE)
      Log.i(tag, "Play from search \"$query\" title=\"$title\"")
      PlayerNotificationService.startPlayFromSearch(this, query, title)
    } catch (e: Exception) {
      Log.e(tag, "Could not handle play from search: ${e.message}")
    }
    finish()
    @Suppress("DEPRECATION")
    overridePendingTransition(0, 0)
  }
}
