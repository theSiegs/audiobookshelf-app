package com.audiobookshelf.app.plugins

import com.audiobookshelf.app.ShortcutHelper
import com.getcapacitor.Plugin
import com.getcapacitor.PluginCall
import com.getcapacitor.PluginMethod
import com.getcapacitor.annotation.CapacitorPlugin

/** Lets the web app update the "Continue reading" launcher shortcut when an ebook is opened. */
@CapacitorPlugin(name = "AbsShortcuts")
class AbsShortcuts : Plugin() {
  private val idPattern = Regex("^[A-Za-z0-9_.:-]{1,128}$")

  @PluginMethod
  fun setContinueReading(call: PluginCall) {
    val libraryItemId = call.getString("libraryItemId")
    if (libraryItemId == null || !idPattern.matches(libraryItemId)) {
      call.reject("Invalid libraryItemId")
      return
    }
    ShortcutHelper.publishContinueReading(context, libraryItemId, call.getString("title"))
    call.resolve()
  }
}
