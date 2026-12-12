package com.example.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.AppLanguage
import com.example.core.model.AppThemeMode
import com.example.core.model.CapsuleIconMode
import com.example.core.model.EqualizerStyle
import com.example.core.model.ExpandedCapsuleBehavior
import com.example.core.model.IslandOrientation
import com.example.core.model.IslandSettings
import com.example.core.model.MotionPreset
import com.example.core.model.MusicColorMode
import com.example.core.model.MusicCoverShape
import com.example.core.model.NotificationCategory
import com.example.core.model.SuppressMode
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dynamicMotionDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "dynamic_motion_settings")

class SettingsRepository(context: Context) {

  private val appContext = context.applicationContext

  val settingsFlow: Flow<IslandSettings> =
    appContext.dynamicMotionDataStore.data
      .catch { exception ->
        if (exception is IOException) emit(emptyPreferences()) else throw exception
      }
      .map { prefs ->
        val raw = prefs[KEY_SETTINGS_JSON]
        if (raw.isNullOrBlank()) IslandSettings() else decodeJson(raw)
      }

  suspend fun update(transform: (IslandSettings) -> IslandSettings) {
    appContext.dynamicMotionDataStore.edit { prefs ->
      val current = prefs[KEY_SETTINGS_JSON]?.let { decodeJson(it) } ?: IslandSettings()
      val updated = transform(current)
      prefs[KEY_SETTINGS_JSON] = encodeJson(updated)
    }
  }

  suspend fun setThemeMode(mode: AppThemeMode) = update { it.copy(themeMode = mode) }

  suspend fun setLanguage(language: AppLanguage) = update { it.copy(language = language) }

  suspend fun setOnboardingCompleted(completed: Boolean) = update {
    it.copy(onboardingCompleted = completed)
  }

  suspend fun setOemAutostartConfirmed(confirmed: Boolean) = update {
    it.copy(oemAutostartConfirmed = confirmed)
  }

  suspend fun exportProfileJson(): String {
    val current = settingsFlow.first()
    return encodeJson(current, pretty = true)
  }

  suspend fun importProfileJson(rawJson: String): Result<IslandSettings> {
    return runCatching {
      val obj = JSONObject(rawJson)
      if (!obj.has("themeMode") && !obj.has("capsuleHeightDp")) {
        error("Invalid MyIsland profile JSON")
      }
      val parsed = decodeJson(rawJson)
      appContext.dynamicMotionDataStore.edit { prefs ->
        prefs[KEY_SETTINGS_JSON] = encodeJson(parsed)
      }
      parsed
    }
  }

  suspend fun resetAll() {
    appContext.dynamicMotionDataStore.edit { it.clear() }
  }

  companion object {
    private val KEY_SETTINGS_JSON = stringPreferencesKey("settings_json_v2")

    fun encodeJson(s: IslandSettings, pretty: Boolean = false): String {
      val obj =
        JSONObject().apply {
          put("themeMode", s.themeMode.name)
          put("language", s.language.name)
          put("onboardingCompleted", s.onboardingCompleted)
          put("oemAutostartConfirmed", s.oemAutostartConfirmed)

          put("idleModeHidden", s.idleModeHidden)
          put("expandedCapsuleBehavior", s.expandedCapsuleBehavior.name)
          put("prioritizeCallsAndMedia", s.prioritizeCallsAndMedia)
          put("musicPriorityOverCalls", s.musicPriorityOverCalls)
          put("preferredMusicSlot", s.preferredMusicSlot)
          put("offsetXDp", s.offsetXDp.toDouble())
          put("offsetYDp", s.offsetYDp.toDouble())
          put("scale", s.scale.toDouble())
          put("orientation", s.orientation.name)
          put("cutoutWidthDp", s.cutoutWidthDp.toDouble())

          put("capsuleHeightDp", s.capsuleHeightDp.toDouble())
          put("capsuleGapDp", s.capsuleGapDp.toDouble())
          put("capsuleStatusBarOffsetDp", s.capsuleStatusBarOffsetDp.toDouble())
          put("capsuleCornerRadiusDp", s.capsuleCornerRadiusDp.toDouble())
          put("capsuleFillColorArgb", s.capsuleFillColorArgb)
          put("capsuleBorderEnabled", s.capsuleBorderEnabled)
          put("capsuleBorderColorArgb", s.capsuleBorderColorArgb)
          put("capsuleIconMode", s.capsuleIconMode.name)

          put("panelBlurRadiusDp", s.panelBlurRadiusDp.toDouble())
          put("panelTransparencyPercent", s.panelTransparencyPercent)
          put("panelTintColorArgb", s.panelTintColorArgb)
          put("panelReflectionEnabled", s.panelReflectionEnabled)
          put("panelReflectionAngleDeg", s.panelReflectionAngleDeg.toDouble())
          put("panelRefractionEnabled", s.panelRefractionEnabled)
          put("panelSaturationPercent", s.panelSaturationPercent)
          put("panelBorderEnabled", s.panelBorderEnabled)
          put("panelShadowEnabled", s.panelShadowEnabled)
          put("panelContrastAutoSolid", s.panelContrastAutoSolid)

          put("motionPreset", s.motionPreset.name)
          put("animationsEnabled", s.animationsEnabled)
          put("bouncinessPercent", s.bouncinessPercent)
          put("stiffness", s.stiffness.toDouble())
          put("durationMs", s.durationMs)
          put("squashStretchIntensity", s.squashStretchIntensity.toDouble())
          put("liquidGooEnabled", s.liquidGooEnabled)

          put("musicEnabled", s.musicEnabled)
          put("musicCoverShape", s.musicCoverShape.name)
          put("musicEqualizerStyle", s.musicEqualizerStyle.name)
          put("musicColorMode", s.musicColorMode.name)
          put("musicFixedColorArgb", s.musicFixedColorArgb)
          put("musicPauseTimeoutSeconds", s.musicPauseTimeoutSeconds)
          put("musicShowPrevNext", s.musicShowPrevNext)
          put("musicShowOutputButton", s.musicShowOutputButton)
          put("disabledMusicPackages", JSONArray(s.disabledMusicPackages.toList()))

          put("panelTimeoutSeconds", s.panelTimeoutSeconds)
          put("hapticsEnabled", s.hapticsEnabled)
          put("hideInFullscreenGames", s.hideInFullscreenGames)
          put("suppressMode", s.suppressMode.name)
          put("disabledCategories", JSONArray(s.disabledCategories.map { it.name }))
          put("disabledPackages", JSONArray(s.disabledPackages.toList()))
          put("priorityPackages", JSONArray(s.priorityPackages.toList()))
          put("excludedSystemPackages", JSONArray(s.excludedSystemPackages.toList()))

          put("panelTextScalePercent", s.panelTextScalePercent)
          put("forceHighContrastSolid", s.forceHighContrastSolid)
          put("forceBoldText", s.forceBoldText)
          put("monochromeMode", s.monochromeMode)
          put("followSystemReduceMotion", s.followSystemReduceMotion)
          put("soundFeedbackEnabled", s.soundFeedbackEnabled)

          put("foregroundServiceEnabled", s.foregroundServiceEnabled)
          put("watchdogEnabled", s.watchdogEnabled)
        }
      return if (pretty) obj.toString(2) else obj.toString()
    }

    fun decodeJson(raw: String): IslandSettings {
      val d = IslandSettings()
      return runCatching {
        val o = JSONObject(raw)
        fun <T : Enum<T>> enumVal(key: String, def: T, parse: (String) -> T): T =
          o.optString(key, "").takeIf { it.isNotEmpty() }?.let { runCatching { parse(it) }.getOrNull() }
            ?: def

        fun strSet(key: String, def: Set<String>): Set<String> {
          val arr = o.optJSONArray(key) ?: return def
          return buildSet {
            for (i in 0 until arr.length()) {
              arr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
            }
          }
        }

        val disabledCats =
          o.optJSONArray("disabledCategories")?.let { arr ->
            buildSet {
              for (i in 0 until arr.length()) {
                runCatching { NotificationCategory.valueOf(arr.getString(i)) }.getOrNull()?.let(::add)
              }
            }
          } ?: d.disabledCategories

        IslandSettings(
          themeMode = enumVal("themeMode", d.themeMode, AppThemeMode::valueOf),
          language = enumVal("language", d.language, AppLanguage::valueOf),
          onboardingCompleted = o.optBoolean("onboardingCompleted", d.onboardingCompleted),
          oemAutostartConfirmed = o.optBoolean("oemAutostartConfirmed", d.oemAutostartConfirmed),
          idleModeHidden = o.optBoolean("idleModeHidden", d.idleModeHidden),
          expandedCapsuleBehavior =
            enumVal(
              "expandedCapsuleBehavior",
              d.expandedCapsuleBehavior,
              ExpandedCapsuleBehavior::valueOf,
            ),
          prioritizeCallsAndMedia =
            o.optBoolean("prioritizeCallsAndMedia", d.prioritizeCallsAndMedia),
          musicPriorityOverCalls =
            o.optBoolean("musicPriorityOverCalls", d.musicPriorityOverCalls),
          preferredMusicSlot = o.optString("preferredMusicSlot", d.preferredMusicSlot),
          offsetXDp = o.optDouble("offsetXDp", d.offsetXDp.toDouble()).toFloat(),
          offsetYDp = o.optDouble("offsetYDp", d.offsetYDp.toDouble()).toFloat(),
          scale = o.optDouble("scale", d.scale.toDouble()).toFloat(),
          orientation = enumVal("orientation", d.orientation, IslandOrientation::valueOf),
          cutoutWidthDp = o.optDouble("cutoutWidthDp", d.cutoutWidthDp.toDouble()).toFloat(),
          capsuleHeightDp = o.optDouble("capsuleHeightDp", d.capsuleHeightDp.toDouble()).toFloat(),
          capsuleGapDp = o.optDouble("capsuleGapDp", d.capsuleGapDp.toDouble()).toFloat(),
          capsuleStatusBarOffsetDp =
            o.optDouble("capsuleStatusBarOffsetDp", d.capsuleStatusBarOffsetDp.toDouble()).toFloat(),
          capsuleCornerRadiusDp =
            o.optDouble("capsuleCornerRadiusDp", d.capsuleCornerRadiusDp.toDouble()).toFloat(),
          capsuleFillColorArgb = o.optLong("capsuleFillColorArgb", d.capsuleFillColorArgb),
          capsuleBorderEnabled = o.optBoolean("capsuleBorderEnabled", d.capsuleBorderEnabled),
          capsuleBorderColorArgb = o.optLong("capsuleBorderColorArgb", d.capsuleBorderColorArgb),
          capsuleIconMode = enumVal("capsuleIconMode", d.capsuleIconMode, CapsuleIconMode::valueOf),
          panelBlurRadiusDp =
            o.optDouble("panelBlurRadiusDp", d.panelBlurRadiusDp.toDouble()).toFloat(),
          panelTransparencyPercent =
            o.optInt("panelTransparencyPercent", d.panelTransparencyPercent),
          panelTintColorArgb = o.optLong("panelTintColorArgb", d.panelTintColorArgb),
          panelReflectionEnabled = o.optBoolean("panelReflectionEnabled", d.panelReflectionEnabled),
          panelReflectionAngleDeg =
            o.optDouble("panelReflectionAngleDeg", d.panelReflectionAngleDeg.toDouble()).toFloat(),
          panelRefractionEnabled = o.optBoolean("panelRefractionEnabled", d.panelRefractionEnabled),
          panelSaturationPercent = o.optInt("panelSaturationPercent", d.panelSaturationPercent),
          panelBorderEnabled = o.optBoolean("panelBorderEnabled", d.panelBorderEnabled),
          panelShadowEnabled = o.optBoolean("panelShadowEnabled", d.panelShadowEnabled),
          panelContrastAutoSolid = o.optBoolean("panelContrastAutoSolid", d.panelContrastAutoSolid),
          motionPreset = enumVal("motionPreset", d.motionPreset, MotionPreset::valueOf),
          animationsEnabled = o.optBoolean("animationsEnabled", d.animationsEnabled),
          bouncinessPercent = o.optInt("bouncinessPercent", d.bouncinessPercent),
          stiffness = o.optDouble("stiffness", d.stiffness.toDouble()).toFloat(),
          durationMs = o.optInt("durationMs", d.durationMs),
          squashStretchIntensity =
            o.optDouble("squashStretchIntensity", d.squashStretchIntensity.toDouble()).toFloat(),
          liquidGooEnabled = o.optBoolean("liquidGooEnabled", d.liquidGooEnabled),
          musicEnabled = o.optBoolean("musicEnabled", d.musicEnabled),
          musicCoverShape = enumVal("musicCoverShape", d.musicCoverShape, MusicCoverShape::valueOf),
          musicEqualizerStyle =
            enumVal("musicEqualizerStyle", d.musicEqualizerStyle, EqualizerStyle::valueOf),
          musicColorMode = enumVal("musicColorMode", d.musicColorMode, MusicColorMode::valueOf),
          musicFixedColorArgb = o.optLong("musicFixedColorArgb", d.musicFixedColorArgb),
          musicPauseTimeoutSeconds =
            o.optInt("musicPauseTimeoutSeconds", d.musicPauseTimeoutSeconds),
          musicShowPrevNext = o.optBoolean("musicShowPrevNext", d.musicShowPrevNext),
          musicShowOutputButton = o.optBoolean("musicShowOutputButton", d.musicShowOutputButton),
          disabledMusicPackages = strSet("disabledMusicPackages", d.disabledMusicPackages),
          panelTimeoutSeconds = o.optInt("panelTimeoutSeconds", d.panelTimeoutSeconds),
          hapticsEnabled = o.optBoolean("hapticsEnabled", d.hapticsEnabled),
          hideInFullscreenGames = o.optBoolean("hideInFullscreenGames", d.hideInFullscreenGames),
          suppressMode = enumVal("suppressMode", d.suppressMode, SuppressMode::valueOf),
          disabledCategories = disabledCats,
          disabledPackages = strSet("disabledPackages", d.disabledPackages),
          priorityPackages = strSet("priorityPackages", d.priorityPackages),
          excludedSystemPackages = strSet("excludedSystemPackages", d.excludedSystemPackages),
          panelTextScalePercent = o.optInt("panelTextScalePercent", d.panelTextScalePercent),
          forceHighContrastSolid = o.optBoolean("forceHighContrastSolid", d.forceHighContrastSolid),
          forceBoldText = o.optBoolean("forceBoldText", d.forceBoldText),
          monochromeMode = o.optBoolean("monochromeMode", d.monochromeMode),
          followSystemReduceMotion =
            o.optBoolean("followSystemReduceMotion", d.followSystemReduceMotion),
          soundFeedbackEnabled = o.optBoolean("soundFeedbackEnabled", d.soundFeedbackEnabled),
          foregroundServiceEnabled =
            o.optBoolean("foregroundServiceEnabled", d.foregroundServiceEnabled),
          watchdogEnabled = o.optBoolean("watchdogEnabled", d.watchdogEnabled),
        )
      }.getOrDefault(d)
    }
  }
}
