package com.audiobookshelf.app.plugins

import com.audiobookshelf.app.player.MediaBrowserAccess
import com.getcapacitor.JSArray
import com.getcapacitor.JSObject
import com.getcapacitor.Plugin
import com.getcapacitor.PluginCall
import com.getcapacitor.PluginMethod
import com.getcapacitor.annotation.CapacitorPlugin

/** Settings > "Apps that can browse your library" (see MediaBrowserAccess). */
@CapacitorPlugin(name = "AbsMediaBrowserAccess")
class AbsMediaBrowserAccess : Plugin() {
  @PluginMethod
  fun getApps(call: PluginCall) {
    val apps = JSArray()
    MediaBrowserAccess.listApps(context).forEach {
      val o = JSObject()
      o.put("packageName", it.packageName)
      o.put("label", it.label)
      o.put("allowed", it.allowed)
      o.put("preApproved", it.preApproved)
      it.lastRequestedAt?.let { t -> o.put("lastRequestedAt", t) }
      apps.put(o)
    }
    val ret = JSObject()
    ret.put("apps", apps)
    call.resolve(ret)
  }

  @PluginMethod
  fun setAllowed(call: PluginCall) {
    val packageName = call.getString("packageName")
    val allowed = call.getBoolean("allowed")
    if (packageName.isNullOrEmpty() || allowed == null) {
      call.reject("packageName and allowed are required")
      return
    }
    val ret = JSObject()
    ret.put("success", MediaBrowserAccess.setAllowed(context, packageName, allowed))
    call.resolve(ret)
  }
}
