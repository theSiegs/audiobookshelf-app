package com.audiobookshelf.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.audiobookshelf.app.player.PlaybackControlRequest

/**
 * Long-press launcher shortcuts:
 * - Resume: resumes the last book without opening the app (PlaybackControlActivity), its long
 *   label naming the book.
 * - Continue reading: opens the last ebook at the reading position, through the item link
 *   audiobookshelf://item/<id>?action=read.
 */
object ShortcutHelper {
  private const val tag = "ShortcutHelper"
  const val ID_RESUME = "resume_last"
  const val ID_CONTINUE_READING = "continue_reading"

  fun publishResume(ctx: Context, bookTitle: String?) {
    try {
      val intent = Intent(ctx, PlaybackControlActivity::class.java).setAction(PlaybackControlRequest.ACTION_PLAY)
      val longLabel = bookTitle?.takeIf { it.isNotBlank() }?.let { ctx.getString(R.string.shortcut_resume_long_title, it) }
              ?: ctx.getString(R.string.shortcut_resume_long)
      val shortcut = ShortcutInfoCompat.Builder(ctx, ID_RESUME)
        .setShortLabel(ctx.getString(R.string.shortcut_resume_short))
        .setLongLabel(longLabel.take(MAX_LABEL))
        .setIcon(IconCompat.createWithResource(ctx, R.drawable.shortcut_resume))
        .setIntent(intent)
        .setRank(0)
        .build()
      ShortcutManagerCompat.pushDynamicShortcut(ctx, shortcut)
    } catch (e: Exception) {
      Log.e(tag, "Could not publish resume shortcut: ${e.message}")
    }
  }

  fun publishContinueReading(ctx: Context, libraryItemId: String, bookTitle: String?) {
    try {
      val intent = Intent(Intent.ACTION_VIEW, Uri.parse("audiobookshelf://item/${Uri.encode(libraryItemId)}?action=read"))
        .setClass(ctx, MainActivity::class.java)
      val longLabel = bookTitle?.takeIf { it.isNotBlank() }?.let { ctx.getString(R.string.shortcut_continue_reading_long_title, it) }
              ?: ctx.getString(R.string.shortcut_continue_reading_short)
      val shortcut = ShortcutInfoCompat.Builder(ctx, ID_CONTINUE_READING)
        .setShortLabel(ctx.getString(R.string.shortcut_continue_reading_short))
        .setLongLabel(longLabel.take(MAX_LABEL))
        .setIcon(IconCompat.createWithResource(ctx, R.drawable.shortcut_continue_reading))
        .setIntent(intent)
        .setRank(1)
        .build()
      ShortcutManagerCompat.pushDynamicShortcut(ctx, shortcut)
    } catch (e: Exception) {
      Log.e(tag, "Could not publish continue reading shortcut: ${e.message}")
    }
  }

  private const val MAX_LABEL = 40
}
