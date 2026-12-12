package com.example.core.permissions

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.StringRes
import com.example.R

enum class OemBrand(
  @param:StringRes val displayNameRes: Int,
  @param:StringRes val guideRes: Int,
) {
  XOS(R.string.oem_xos_name, R.string.oem_xos_guide),
  XIAOMI(R.string.oem_xiaomi_name, R.string.oem_xiaomi_guide),
  COLOROS(R.string.oem_coloros_name, R.string.oem_coloros_guide),
  VIVO(R.string.oem_vivo_name, R.string.oem_vivo_guide),
  SAMSUNG(R.string.oem_samsung_name, R.string.oem_samsung_guide),
  GENERIC(R.string.oem_generic_name, R.string.oem_generic_guide),
}

object OemGuideProvider {

  fun detectBrand(): OemBrand {
    val manufacturer = Build.MANUFACTURER.lowercase()
    val brand = Build.BRAND.lowercase()
    val combined = "$manufacturer $brand"

    return when {
      listOf("infinix", "tecno", "itel", "transsion").any { it in combined } -> OemBrand.XOS
      listOf("xiaomi", "redmi", "poco").any { it in combined } -> OemBrand.XIAOMI
      listOf("oppo", "realme", "oneplus").any { it in combined } -> OemBrand.COLOROS
      listOf("vivo", "iqoo").any { it in combined } -> OemBrand.VIVO
      "samsung" in combined -> OemBrand.SAMSUNG
      else -> OemBrand.GENERIC
    }
  }

  /**
   * Attempts to open OEM-specific autostart/background manager.
   * Returns true if a brand-specific activity opened, false if it fell back to App Info.
   */
  fun openOemBackgroundSettings(context: Context): Boolean {
    val candidates =
      when (detectBrand()) {
        OemBrand.XOS ->
          listOf(
            ComponentName(
              "com.transsion.phonemaster",
              "com.cyin.himgr.autostart.AutoStartActivity",
            ),
            ComponentName(
              "com.transsion.phonemaster",
              "com.transsion.phonemaster.module.autostart.AutoStartActivity",
            ),
            ComponentName(
              "com.infinix.xmanager",
              "com.infinix.xmanager.autostart.AutoStartActivity",
            ),
          )
        OemBrand.XIAOMI ->
          listOf(
            ComponentName(
              "com.miui.securitycenter",
              "com.miui.permcenter.autostart.AutoStartManagementActivity",
            )
          )
        OemBrand.COLOROS ->
          listOf(
            ComponentName(
              "com.coloros.safecenter",
              "com.coloros.safecenter.permission.startup.StartupAppListActivity",
            ),
            ComponentName(
              "com.oplus.safecenter",
              "com.oplus.safecenter.permission.startup.StartupAppListActivity",
            ),
          )
        OemBrand.VIVO ->
          listOf(
            ComponentName(
              "com.iqoo.secure",
              "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity",
            ),
            ComponentName(
              "com.vivo.permissionmanager",
              "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
            ),
          )
        OemBrand.SAMSUNG ->
          listOf(
            ComponentName(
              "com.samsung.android.lool",
              "com.samsung.android.sm.battery.ui.BatteryActivity",
            )
          )
        OemBrand.GENERIC -> emptyList()
      }

    for (component in candidates) {
      val intent = Intent().setComponent(component)
      if (intent.resolveActivity(context.packageManager) != null &&
        PermissionChecker.launchSafely(context, intent)
      ) {
        return true
      }
    }

    PermissionChecker.launchSafely(context, PermissionChecker.appInfoSettingsIntent(context))
    return false
  }
}
