package com.example.core.datastore

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ProfileBackupManager(
  context: Context,
  private val settingsRepository: SettingsRepository,
) {
  private val appContext = context.applicationContext

  suspend fun exportToUri(uri: Uri): Result<Unit> =
    withContext(Dispatchers.IO) {
      runCatching {
        val json = settingsRepository.exportProfileJson()
        appContext.contentResolver.openOutputStream(uri)?.use { out ->
          out.write(json.toByteArray(Charsets.UTF_8))
          out.flush()
        } ?: error("Cannot open output stream")
      }
    }

  suspend fun importFromUri(uri: Uri): Result<Unit> =
    withContext(Dispatchers.IO) {
      runCatching {
        val raw =
          appContext.contentResolver.openInputStream(uri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
          } ?: error("Cannot open input stream")
        settingsRepository.importProfileJson(raw).getOrThrow()
        Unit
      }
    }
}
