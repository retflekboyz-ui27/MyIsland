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

  // Idle & Slots & Position
  val idleModeHidden: Boolean = false,
  val expandedCapsuleBehavior: ExpandedCapsuleBehavior = ExpandedCapsuleBehavior.HIDE_ALL,
  val prioritizeCallsAndMedia: Boolean = true,
  val musicPriorityOverCalls: Boolean = false,
  val preferredMusicSlot: String = "CENTER",
  val offsetXDp: Float = 0f,
  val offsetYDp: Float = 0f,
  val scale: Float = 1.0f,
  val orientation: IslandOrientation = IslandOrientation.FOLLOW_CUTOUT,
  val cutoutWidthDp: Float = 32f,

  // Capsule (Solid)
  val capsuleHeightDp: Float = 36f,
  val capsuleGapDp: Float = 8f,
  val capsuleStatusBarOffsetDp: Float = 0f,
  val capsuleCornerRadiusDp: Float = 24f,
  val capsuleFillColorArgb: Long = 0xFF000000L,
  val capsuleBorderEnabled: Boolean = false,
  val capsuleBorderColorArgb: Long = 0x33FFFFFFL,
  val capsuleIconMode: CapsuleIconMode = CapsuleIconMode.APP_ICON,

  // Panel (Liquid Glass)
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

  // Animation & Motion
  val motionPreset: MotionPreset = MotionPreset.SMOOTH,
  val animationsEnabled: Boolean = true,
  val bouncinessPercent: Int = 70,
  val stiffness: Float = 280f,
  val durationMs: Int = 340,
  val squashStretchIntensity: Float = 0.7f,
  val liquidGooEnabled: Boolean = true,

  // Music
  val musicEnabled: Boolean = true,
  val musicCoverShape: MusicCoverShape = MusicCoverShape.VINYL_DISC,
  val musicEqualizerStyle: EqualizerStyle = EqualizerStyle.BARS,
  val musicColorMode: MusicColorMode = MusicColorMode.FROM_COVER,
  val musicFixedColorArgb: Long = 0xFF6355F5L,
  val musicPauseTimeoutSeconds: Int = 15, // -1 = never
  val musicShowPrevNext: Boolean = true,
  val musicShowOutputButton: Boolean = true,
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

  // Resilience
  val foregroundServiceEnabled: Boolean = false,
  val watchdogEnabled: Boolean = true,
)
