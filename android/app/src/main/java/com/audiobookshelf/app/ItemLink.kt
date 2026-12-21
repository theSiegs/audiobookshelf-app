package com.audiobookshelf.app

import java.net.URI

/**
 * Item links: audiobookshelf://item/<libraryItemId>[?action=open|read|play][&episodeId=<id>],
 * handled by the web app (utils/itemLink.js).
 *
 * A link opened from a browser (the intent carries CATEGORY_BROWSABLE) must not start playback,
 * so a web page cannot make the phone play out loud: [withoutPlay] turns action=play into open.
 * Apps that send the intent directly (not browsable) may play.
 */
object ItemLink {
  /** Returns the link with action=play replaced by action=open, or null if nothing to change. */
  fun withoutPlay(url: String?): String? {
    if (url == null) return null
    val uri = try { URI(url) } catch (e: Exception) { return null }
    if (uri.scheme != "audiobookshelf" || uri.host != "item") return null
    val query = uri.rawQuery ?: return null
    val params = query.split("&")
    if (params.none { it.equals("action=play", ignoreCase = true) }) return null
    val newQuery = params.joinToString("&") { if (it.equals("action=play", ignoreCase = true)) "action=open" else it }
    return "audiobookshelf://item${uri.rawPath ?: ""}?$newQuery"
  }
}
