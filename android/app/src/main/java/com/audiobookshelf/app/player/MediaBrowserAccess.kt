package com.audiobookshelf.app.player

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.audiobookshelf.app.BuildConfig
import java.security.MessageDigest

/**
 * Which apps may browse the library through the media browser service.
 *
 * - Built in: Android Auto, Wear, Google, Automotive and this app (always allowed).
 * - Pre-approved at build time: BuildConfig.TRUSTED_MEDIA_BROWSERS, "package:sha256,..." with the
 *   app's signing certificate SHA-256 (hex, colons optional). Empty in the default build.
 * - Approved by the user in Settings. An app that asks and is not allowed is remembered so it
 *   shows up there; approving pins its current signing certificate, so a different app
 *   installed later under the same package name is not trusted.
 *
 * The calling uid must own the package name, so an app cannot pose as another.
 */
object MediaBrowserAccess {
  private const val tag = "MediaBrowserAccess"
  private const val PREFS = "media_browser_access"
  private const val KEY_ALLOWED_PREFIX = "allowed:" // value = pinned cert sha256
  private const val KEY_REQUESTED_PREFIX = "requested:" // value = last request time

  data class AppEntry(
    val packageName: String,
    val label: String,
    val allowed: Boolean,
    val preApproved: Boolean,
    val lastRequestedAt: Long?
  )

  /** Parses "pkg:sha256,pkg2:sha256" into package to normalized hash. Bad entries are skipped. */
  fun parseTrustedList(raw: String?): Map<String, String> {
    if (raw.isNullOrBlank()) return emptyMap()
    return raw.split(",").mapNotNull { entry ->
      val i = entry.indexOf(':')
      if (i <= 0) return@mapNotNull null
      val pkg = entry.substring(0, i).trim()
      val hash = normalizeHash(entry.substring(i + 1))
      if (pkg.isEmpty() || hash == null) null else pkg to hash
    }.toMap()
  }

  /** Lowercase hex without separators, or null unless it is 64 hex digits. */
  fun normalizeHash(raw: String?): String? {
    val h = raw?.replace(":", "")?.trim()?.lowercase() ?: return null
    return if (h.length == 64 && h.all { it in '0'..'9' || it in 'a'..'f' }) h else null
  }

  private val preApproved: Map<String, String> by lazy { parseTrustedList(BuildConfig.TRUSTED_MEDIA_BROWSERS) }

  private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

  /**
   * True if [packageName] (calling as [uid]) may browse. [builtIn] are the always-allowed packages.
   * Records the request when it is not allowed.
   */
  fun isAllowed(ctx: Context, packageName: String, uid: Int, builtIn: Collection<String>): Boolean {
    if (!uidOwnsPackage(ctx, packageName, uid)) {
      Log.w(tag, "$packageName is not owned by uid $uid")
      return false
    }
    if (builtIn.contains(packageName)) return true

    val certs = signingCertHashes(ctx, packageName)
    preApproved[packageName]?.let { pinned ->
      if (certs.contains(pinned)) return true
      Log.w(tag, "$packageName is pre-approved but its signing certificate does not match")
    }
    prefs(ctx).getString(KEY_ALLOWED_PREFIX + packageName, null)?.let { pinned ->
      if (certs.contains(pinned)) return true
      Log.w(tag, "$packageName was approved with a different signing certificate")
    }

    prefs(ctx).edit().putLong(KEY_REQUESTED_PREFIX + packageName, System.currentTimeMillis()).apply()
    return false
  }

  /** Apps that asked, were approved, or are pre-approved and installed (for Settings). */
  fun listApps(ctx: Context): List<AppEntry> {
    val all = prefs(ctx).all
    val packages = mutableSetOf<String>()
    all.keys.forEach { key ->
      if (key.startsWith(KEY_ALLOWED_PREFIX)) packages += key.removePrefix(KEY_ALLOWED_PREFIX)
      if (key.startsWith(KEY_REQUESTED_PREFIX)) packages += key.removePrefix(KEY_REQUESTED_PREFIX)
    }
    packages += preApproved.keys
    return packages.mapNotNull { pkg ->
      val label = appLabel(ctx, pkg) ?: return@mapNotNull null // not installed
      val certs = signingCertHashes(ctx, pkg)
      val isPreApproved = preApproved[pkg]?.let { certs.contains(it) } == true
      val userPinned = all[KEY_ALLOWED_PREFIX + pkg] as? String
      AppEntry(
        packageName = pkg,
        label = label,
        allowed = isPreApproved || (userPinned != null && certs.contains(userPinned)),
        preApproved = isPreApproved,
        lastRequestedAt = all[KEY_REQUESTED_PREFIX + pkg] as? Long
      )
    }.sortedBy { it.label.lowercase() }
  }

  /** Approves (pinning the app's current signing certificate) or revokes. */
  fun setAllowed(ctx: Context, packageName: String, allowed: Boolean): Boolean {
    val editor = prefs(ctx).edit()
    if (allowed) {
      val cert = signingCertHashes(ctx, packageName).firstOrNull() ?: return false
      editor.putString(KEY_ALLOWED_PREFIX + packageName, cert)
    } else {
      editor.remove(KEY_ALLOWED_PREFIX + packageName)
    }
    editor.apply()
    return true
  }

  private fun uidOwnsPackage(ctx: Context, packageName: String, uid: Int): Boolean {
    return ctx.packageManager.getPackagesForUid(uid)?.contains(packageName) == true
  }

  private fun appLabel(ctx: Context, packageName: String): String? {
    return try {
      val info = ctx.packageManager.getApplicationInfo(packageName, 0)
      ctx.packageManager.getApplicationLabel(info).toString()
    } catch (e: PackageManager.NameNotFoundException) {
      null
    }
  }

  @Suppress("DEPRECATION")
  fun signingCertHashes(ctx: Context, packageName: String): List<String> {
    return try {
      val signatures =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
          val info = ctx.packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
          val signingInfo = info.signingInfo ?: return emptyList()
          if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners else signingInfo.signingCertificateHistory
        } else {
          ctx.packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNATURES).signatures
        }
      signatures?.map { sig ->
        MessageDigest.getInstance("SHA-256").digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
      } ?: emptyList()
    } catch (e: Exception) {
      emptyList()
    }
  }
}
