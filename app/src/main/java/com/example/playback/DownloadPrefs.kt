package com.example.playback

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import uniffi.ytm_core.Track
import java.io.File

/**
 * Where offline downloads go and whether a copy is also written to a folder the user
 * picked on Android storage (SAF tree URI). The downloaded file keeps its real format
 * (M4A/WebM/Opus; `.mp3` only when the stream itself is MP3).
 */
object DownloadPrefs {
  private const val PREFS = "aeri_downloads"
  private const val KEY_EXTERNAL = "save_external"
  private const val KEY_TREE_URI = "tree_uri"

  @Volatile
  private var appContext: Context? = null

  fun init(context: Context) {
    if (appContext != null) return
    appContext = context.applicationContext
  }

  private fun prefs() = appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

  fun externalEnabled(): Boolean = prefs()?.getBoolean(KEY_EXTERNAL, false) ?: false

  fun setExternalEnabled(enabled: Boolean) {
    if (enabled && treeUri().isNullOrBlank()) return
    prefs()?.edit()?.putBoolean(KEY_EXTERNAL, enabled)?.apply()
  }

  fun treeUri(): String? = prefs()?.getString(KEY_TREE_URI, null)

  fun setTreeUri(uri: String?) {
    val p = prefs() ?: return
    val editor = p.edit()
    if (uri.isNullOrBlank()) {
      editor.remove(KEY_TREE_URI).putBoolean(KEY_EXTERNAL, false)
    } else {
      editor.putString(KEY_TREE_URI, uri)
    }
    editor.apply()
  }

  fun folderLabel(): String? {
    val uri = treeUri() ?: return null
    return runCatching {
      val docId = DocumentsContract.getTreeDocumentId(Uri.parse(uri))
      docId.substringAfterLast(':').ifBlank { "Folder terpilih" }
    }.getOrDefault("Folder terpilih")
  }

  fun persistPermission(context: Context, uri: Uri) {
    runCatching {
      context.contentResolver.takePersistableUriPermission(
        uri,
        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
      )
    }
  }

  /** Extension that matches the audio's real MIME type. */
  fun extensionFor(mimeType: String): String {
    val mime = mimeType.lowercase()
    return when {
      mime.contains("webm") -> "webm"
      mime.contains("mpeg") || mime.contains("mp3") -> "mp3"
      mime.contains("ogg") || mime.contains("opus") -> "opus"
      mime.contains("flac") -> "flac"
      else -> "m4a"
    }
  }

  private fun safeName(s: String): String =
    s.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_").trim().take(80).ifBlank { "audio" }

  /**
   * Copies a downloaded audio file into the chosen SAF folder. Runs on IO; returns the
   * display name written, or fails when no folder is chosen or the tree is unreachable.
   */
  fun exportToChosenFolder(context: Context, sourcePath: String, track: Track, mimeType: String): Result<String> {
    return runCatching {
      val tree = treeUri() ?: error("Folder belum dipilih")
      val source = File(sourcePath)
      if (!source.isFile) error("File unduhan tidak ditemukan")
      val resolver = context.contentResolver
      val treeUri = Uri.parse(tree)
      val parentDoc = DocumentsContract.buildDocumentUriUsingTree(
        treeUri,
        DocumentsContract.getTreeDocumentId(treeUri),
      )
      val ext = extensionFor(mimeType)
      val base = safeName(if (track.artist.isNotBlank()) "${track.title} - ${track.artist}" else track.title)
      val mime = mimeType.ifBlank { "application/octet-stream" }
      val docUri = DocumentsContract.createDocument(resolver, parentDoc, mime, "$base.$ext")
        ?: error("Tidak bisa membuat file di folder pilihan")
      resolver.openOutputStream(docUri)?.use { out ->
        source.inputStream().use { input -> input.copyTo(out) }
      } ?: error("Tidak bisa menulis ke folder pilihan")
      "$base.$ext"
    }
  }
}
