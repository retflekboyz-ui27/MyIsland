package com.example.core.model

enum class AppThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
}

enum class AppLanguage(val tag: String) {
  INDONESIAN("in"),
  ENGLISH("en"),
}

enum class IslandStyleMode {
  DEFAULT,
  IOS,
  ONE_UI,
}

enum class MotionPreset(
  val defaultBounciness: Int,
  val defaultStiffness: Float,
  val defaultDurationMs: Int,
  val defaultSquashStretch: Float,
) {
  BOUNCY(defaultBounciness = 82, defaultStiffness = 260f, defaultDurationMs = 420, defaultSquashStretch = 1.0f),
  SMOOTH(defaultBounciness = 55, defaultStiffness = 300f, defaultDurationMs = 340, defaultSquashStretch = 0.65f),
  FAST(defaultBounciness = 32, defaultStiffness = 480f, defaultDurationMs = 220, defaultSquashStretch = 0.45f),
  MINIMAL(defaultBounciness = 0, defaultStiffness = 620f, defaultDurationMs = 150, defaultSquashStretch = 0.0f),
}

enum class LiquidMorphStyle {
  LIQUID_SQUEEZY,
  METABALL_DROP,
  ELASTIC_POP,
  SMOOTH_FLOW,
  NONE,
}

enum class IdleMode {
  HIDDEN,
  CAMERA_PILL,
  WIDGET_CAPSULE,
}

enum class IdleWidgetType {
  CLOCK_AND_BATTERY,
  CLOCK,
  BATTERY,
  DATE,
  STOPWATCH,
  TORCH_SHORTCUT,
  APP_SHORTCUT,
}

enum class IslandFontFamily {
  SF_PRO_STYLE,
  INTER,
  PLUS_JAKARTA,
  MONO,
}

enum class IslandFontWeight {
  MEDIUM,
  BOLD,
  BLACK,
}

enum class CapsuleIconMode {
  APP_ICON,
  CATEGORY_ICON,
}

enum class ExpandedCapsuleBehavior {
  HIDE_ALL,
  KEEP_ONE_LONG_ONE_ROUND,
}

enum class IslandOrientation {
  FOLLOW_CUTOUT,
  PORTRAIT_TOP,
}

enum class MusicCoverShape {
  CIRCLE,
  ROUNDED_SQUARE,
  VINYL_DISC,
}

enum class EqualizerStyle {
  BARS,
  WAVE,
  DOTS,
  OFF,
}

enum class MusicColorMode {
  FROM_COVER,
  FIXED,
  GRADIENT,
}

enum class NotificationCategory {
  CALL,
  CHAT,
  MEDIA,
  ACTIVITY,
  INFO,
}

enum class SuppressMode {
  NONE,
  SNOOZE_AND_LOG,
  CANCEL_AND_LOG,
}

data class IslandSettings(
  // App & Onboarding
  val themeMode: AppThemeMode = AppThemeMode.DARK,
  val language: AppLanguage = AppLanguage.INDONESIAN,
  val onboardingCompleted: Boolean = false,
  val oemAutostartConfirmed: Boolean = false,
  val islandStyleMode: IslandStyleMode = IslandStyleMode.DEFAULT,

  // Idle & Widgets
  val idleMode: IdleMode = IdleMode.HIDDEN,
  val idleWidgetType: IdleWidgetType = IdleWidgetType.CLOCK_AND_BATTERY,
  val idleShortcutPackage: String = "",

  // Slots & Position (Capsule)
  val expandedCapsuleBehavior: ExpandedCapsuleBehavior = ExpandedCapsuleBehavior.HIDE_ALL,
  val prioritizeCallsAndMedia: Boolean = true,
  val musicPriorityOverCalls: Boolean = false,
  val preferredMusicSlot: String = "CENTER",
  val offsetXDp: Float = 0f,
  val offsetYDp: Float = 0f,
  val scale: Float = 1.0f,
  val orientation: IslandOrientation = IslandOrientation.FOLLOW_CUTOUT,
  val cutoutWidthDp: Float = 32f,

  // Capsule (Solid Shape, Size, Style)
  val capsuleHeightDp: Float = 36f,
  val capsuleWidthScale: Float = 1.0f,
  val capsuleGapDp: Float = 8f,
  val capsuleStatusBarOffsetDp: Float = 0f,
  val capsuleCornerRadiusDp: Float = 24f,
  val capsuleFillColorArgb: Long = 0xFF000000L,
  val capsuleBorderEnabled: Boolean = false,
  val capsuleBorderColorArgb: Long = 0x33FFFFFFL,
  val capsuleIconMode: CapsuleIconMode = CapsuleIconMode.APP_ICON,

  // Panel (Shape, Size, Position, Liquid Glass)
  val panelWidthPercent: Int = 94,
  val panelCornerRadiusDp: Float = 32f,
  val panelPaddingDp: Float = 16f,
  val panelMinHeightDp: Float = 0f,
  val panelOffsetXDp: Float = 0f,
  val panelOffsetYDp: Float = 10f,
  val panelScale: Float = 1.0f,
  val panelBlurRadiusDp: Float = 24f,
  val panelTransparencyPercent: Int = 82,
  val panelTintColorArgb: Long = 0xFF1A1A22L,
  val panelReflectionEnabled: Boolean = true,
  val panelReflectionAngleDeg: Float = 35f,
  val panelRefractionEnabled: Boolean = true,
  val panelSaturationPercent: Int = 135,
  val panelBorderEnabled: Boolean = true,
  val panelShadowEnabled: Boolean = true,
  val panelContrastAutoSolid: Boolean = true,

  // Typography in Island (Capsule + Panel)
  val islandFontFamily: IslandFontFamily = IslandFontFamily.SF_PRO_STYLE,
  val islandFontWeight: IslandFontWeight = IslandFontWeight.BOLD,

  // Animation & Motion (Separated for Capsule and Panel + Liquid Squeezy Morph)
  val animationsEnabled: Boolean = true,
  val capsuleMotionPreset: MotionPreset = MotionPreset.BOUNCY,
  val capsuleMorphStyle: LiquidMorphStyle = LiquidMorphStyle.LIQUID_SQUEEZY,
  val capsuleBouncinessPercent: Int = 76,
  val capsuleStiffness: Float = 270f,
  val capsuleDurationMs: Int = 360,
  val capsuleSquashStretch: Float = 0.9f,

  val panelMotionPreset: MotionPreset = MotionPreset.SMOOTH,
  val panelMorphStyle: LiquidMorphStyle = LiquidMorphStyle.LIQUID_SQUEEZY,
  val panelBouncinessPercent: Int = 68,
  val panelStiffness: Float = 250f,
  val panelDurationMs: Int = 380,
  val panelSquashStretch: Float = 0.8f,

  val liquidViscosityPercent: Int = 75,
  val liquidStretchPercent: Int = 80,
  val liquidGooEnabled: Boolean = true,

  // Legacy aliases kept for compatibility
  val motionPreset: MotionPreset = MotionPreset.SMOOTH,
  val bouncinessPercent: Int = 70,
  val stiffness: Float = 280f,
  val durationMs: Int = 340,
  val squashStretchIntensity: Float = 0.7f,

  // Music
  val musicEnabled: Boolean = true,
  val musicCoverShape: MusicCoverShape = MusicCoverShape.VINYL_DISC,
  val musicEqualizerStyle: EqualizerStyle = EqualizerStyle.BARS,
  val musicColorMode: MusicColorMode = MusicColorMode.FROM_COVER,
  val musicFixedColorArgb: Long = 0xFF6355F5L,
  val musicPauseTimeoutSeconds: Int = 15, // -1 = never
  val musicShowPrevNext: Boolean = true,
  val musicShowOutputButton: Boolean = true,
  val musicShowLyrics: Boolean = true,
  val disabledMusicPackages: Set<String> = emptySet(),

  // Behavior & Notifications
  val panelTimeoutSeconds: Int = 0, // 0 = never
  val hapticsEnabled: Boolean = true,
  val hideInFullscreenGames: Boolean = true,
  val suppressMode: SuppressMode = SuppressMode.NONE,
  val disabledCategories: Set<NotificationCategory> = emptySet(),
  val disabledPackages: Set<String> = emptySet(),
  val priorityPackages: Set<String> = emptySet(),
  val excludedSystemPackages: Set<String> = setOf("android", "com.android.systemui"),

  // Accessibility
  val panelTextScalePercent: Int = 100,
  val forceHighContrastSolid: Boolean = false,
  val forceBoldText: Boolean = false,
  val monochromeMode: Boolean = false,
  val followSystemReduceMotion: Boolean = true,
  val soundFeedbackEnabled: Boolean = false,

  // System Events (Charging, Unlock, Wi-Fi, Hotspot, DND, Airplane, Ringer)
  val systemEventsEnabled: Boolean = true,
  val systemEventAutoExpand: Boolean = true,
  val systemEventDurationSeconds: Int = 3,
  val sysEventCharging: Boolean = true,
  val sysEventUnlock: Boolean = true,
  val sysEventWifi: Boolean = true,
  val sysEventHotspot: Boolean = true,
  val sysEventDnd: Boolean = true,
  val sysEventAirplane: Boolean = true,
  val sysEventRinger: Boolean = true,

  // Resilience
  val foregroundServiceEnabled: Boolean = false,
  val watchdogEnabled: Boolean = true,
) {
  val idleModeHidden: Boolean
    get() = idleMode == IdleMode.HIDDEN

  companion object {
    fun applyStyleMode(current: IslandSettings, mode: IslandStyleMode): IslandSettings {
      return when (mode) {
        IslandStyleMode.DEFAULT ->
          current.copy(
            islandStyleMode = IslandStyleMode.DEFAULT,
            capsuleHeightDp = 36f,
            capsuleWidthScale = 1.0f,
            capsuleGapDp = 8f,
            capsuleCornerRadiusDp = 24f,
            capsuleFillColorArgb = 0xFF000000L,
            capsuleBorderEnabled = false,
            panelWidthPercent = 94,
            panelCornerRadiusDp = 32f,
            panelPaddingDp = 16f,
            panelTransparencyPercent = 82,
            panelTintColorArgb = 0xFF1A1A22L,
            panelBlurRadiusDp = 24f,
            panelReflectionEnabled = true,
            panelRefractionEnabled = true,
            panelBorderEnabled = true,
            islandFontFamily = IslandFontFamily.SF_PRO_STYLE,
            islandFontWeight = IslandFontWeight.BOLD,
            capsuleMotionPreset = MotionPreset.BOUNCY,
            capsuleMorphStyle = LiquidMorphStyle.LIQUID_SQUEEZY,
            panelMotionPreset = MotionPreset.SMOOTH,
            panelMorphStyle = LiquidMorphStyle.LIQUID_SQUEEZY,
            liquidGooEnabled = true,
          )
        IslandStyleMode.IOS ->
          current.copy(
            islandStyleMode = IslandStyleMode.IOS,
            capsuleHeightDp = 34f,
            capsuleWidthScale = 1.02f,
            capsuleGapDp = 6f,
            capsuleCornerRadiusDp = 99f,
            capsuleFillColorArgb = 0xFF000000L,
            capsuleBorderEnabled = true,
            capsuleBorderColorArgb = 0x29FFFFFFL,
            panelWidthPercent = 94,
            panelCornerRadiusDp = 38f,
            panelPaddingDp = 18f,
            panelTransparencyPercent = 95,
            panelTintColorArgb = 0xFF050507L,
            panelBlurRadiusDp = 18f,
            panelReflectionEnabled = false,
            panelRefractionEnabled = false,
            panelBorderEnabled = true,
            islandFontFamily = IslandFontFamily.SF_PRO_STYLE,
            islandFontWeight = IslandFontWeight.BOLD,
            capsuleMotionPreset = MotionPreset.BOUNCY,
            capsuleMorphStyle = LiquidMorphStyle.LIQUID_SQUEEZY,
            capsuleBouncinessPercent = 82,
            capsuleSquashStretch = 1.05f,
            panelMotionPreset = MotionPreset.BOUNCY,
            panelMorphStyle = LiquidMorphStyle.METABALL_DROP,
            panelBouncinessPercent = 78,
            panelSquashStretch = 0.95f,
            liquidViscosityPercent = 82,
            liquidStretchPercent = 85,
            liquidGooEnabled = true,
          )
        IslandStyleMode.ONE_UI ->
          current.copy(
            islandStyleMode = IslandStyleMode.ONE_UI,
            capsuleHeightDp = 38f,
            capsuleWidthScale = 1.08f,
            capsuleGapDp = 8f,
            capsuleCornerRadiusDp = 22f,
            capsuleFillColorArgb = 0xFF171923L,
            capsuleBorderEnabled = true,
            capsuleBorderColorArgb = 0x3BFFFFFFL,
            panelWidthPercent = 96,
            panelCornerRadiusDp = 28f,
            panelPaddingDp = 18f,
            panelTransparencyPercent = 88,
            panelTintColorArgb = 0xFF1C2030L,
            panelBlurRadiusDp = 28f,
            panelReflectionEnabled = true,
            panelRefractionEnabled = true,
            panelBorderEnabled = true,
            islandFontFamily = IslandFontFamily.INTER,
            islandFontWeight = IslandFontWeight.MEDIUM,
            capsuleMotionPreset = MotionPreset.SMOOTH,
            capsuleMorphStyle = LiquidMorphStyle.SMOOTH_FLOW,
            capsuleBouncinessPercent = 52,
            capsuleSquashStretch = 0.55f,
            panelMotionPreset = MotionPreset.SMOOTH,
            panelMorphStyle = LiquidMorphStyle.SMOOTH_FLOW,
            panelBouncinessPercent = 50,
            panelSquashStretch = 0.5f,
            liquidViscosityPercent = 55,
            liquidStretchPercent = 60,
            liquidGooEnabled = true,
          )
      }
    }
  }
}
