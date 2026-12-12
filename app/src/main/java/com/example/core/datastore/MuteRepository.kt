package com.example.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.MuteDuration
import com.example.core.model.MuteRule
import com.example.core.model.MuteTarget
import java.io.IOException
import java.util.Calendar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.muteDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "dynamic_motion_mutes")

class MuteRepository(context: Context) {

  private val appContext = context.applicationContext

  val rulesFlow: Flow<List<MuteRule>> =
    appContext.muteDataStore.data
      .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
      .map { prefs -> decodeRules(prefs[KEY_MUTE_RULES].orEmpty()) }

  suspend fun mute(
    key: String,
    label: String,
    target: MuteTarget,
    duration: MuteDuration,
  ) {
    val now = System.currentTimeMillis()
    val expiresAt =
      when (duration) {
        MuteDuration.ONE_HOUR -> now + 3_600_000L
        MuteDuration.TODAY -> endOfTodayMs()
        MuteDuration.FOREVER -> Long.MAX_VALUE
      }
    appContext.muteDataStore.edit { prefs ->
      val current = decodeRules(prefs[KEY_MUTE_RULES].orEmpty())
        .filterNot { it.key == key || it.expiresAtEpochMs <= now }
      val updated = current + MuteRule(key = key, label = label, target = target, expiresAtEpochMs = expiresAt)
      prefs[KEY_MUTE_RULES] = encodeRules(updated)
    }
  }

  suspend fun unmute(key: String) {
    appContext.muteDataStore.edit { prefs ->
      val current = decodeRules(prefs[KEY_MUTE_RULES].orEmpty()).filterNot { it.key == key }
      prefs[KEY_MUTE_RULES] = encodeRules(current)
    }
  }

  suspend fun isMuted(packageName: String, conversationId: String): Boolean {
    val now = System.currentTimeMillis()
    val rules = rulesFlow.first()
    return rules.any { rule ->
      rule.expiresAtEpochMs > now &&
        (rule.key == appKey(packageName) ||
          (conversationId.isNotBlank() && rule.key == conversationKey(packageName, conversationId)))
    }
  }

  private fun endOfTodayMs(): Long {
    return Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, 23)
      set(Calendar.MINUTE, 59)
      set(Calendar.SECOND, 59)
      set(Calendar.MILLISECOND, 999)
    }.timeInMillis
  }

  private fun encodeRules(rules: List<MuteRule>): String {
    val arr = JSONArray()
    rules.forEach { r ->
      arr.put(
        JSONObject().apply {
          put("key", r.key)
          put("label", r.label)
          put("target", r.target.name)
          put("expiresAt", r.expiresAtEpochMs)
        }
      )
    }
    return arr.toString()
  }

  private fun decodeRules(raw: String): List<MuteRule> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          add(
            MuteRule(
              key = o.getString("key"),
              label = o.optString("label", ""),
              target = runCatching { MuteTarget.valueOf(o.getString("target")) }.getOrDefault(MuteTarget.APP),
              expiresAtEpochMs = o.getLong("expiresAt"),
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  companion object {
    private val KEY_MUTE_RULES = stringPreferencesKey("mute_rules_json")

    fun appKey(packageName: String): String = "app:$packageName"

    fun conversationKey(packageName: String, conversationId: String): String =
      "conv:$packageName:$conversationId"
  }
}
