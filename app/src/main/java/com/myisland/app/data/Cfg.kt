package com.myisland.app.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private val Context.ds by preferencesDataStore("myisland_cfg")

/** Semua pengaturan disimpan sebagai pasangan teks; properti di bawah memberi nilai bawaan. */
class Cfg(val m: Map<String, String> = emptyMap()) {
    fun s(k: String, d: String) = m[k] ?: d
    fun f(k: String, d: Float) = m[k]?.toFloatOrNull() ?: d
    fun i(k: String, d: Int) = m[k]?.toIntOrNull() ?: d
    fun b(k: String, d: Boolean) = m[k]?.toBooleanStrictOrNull() ?: d
    fun l(k: String, d: Long) = m[k]?.toLongOrNull() ?: d

    // umum
    val enabled get() = b("enabled", true)
    val styleMode get() = s("styleMode", "default")
    val idleMode get() = s("idleMode", "hidden")          // hidden | widget
    val idleWidget get() = s("idleWidget", "clock")       // clock | battery | text
    val idleText get() = s("idleText", "MyIsland")
    val font get() = s("font", "bold")                    // medium | bold | black
    val iconMode get() = s("iconMode", "app")             // app | type
    val haptics get() = b("haptics", true)
    val expireSec get() = i("expireSec", 8)
    val autoCloseSec get() = i("autoCloseSec", 0)
    val keepRow get() = b("keepRow", false)
    val fontWeight: FontWeight
        get() = when (font) { "medium" -> FontWeight.Medium; "black" -> FontWeight.Black; else -> FontWeight.Bold }

    // kapsul
    val capH get() = f("capH", 36f)
    val capGap get() = f("capGap", 8f)
    val capRadius get() = f("capRadius", 50f)
    val capColor get() = Color(l("capColor", 0xFF000000))
    val capScale get() = f("capScale", 1f)
    val capX get() = f("capX", 0f)
    val capY get() = f("capY", 0f)
    val capStiff get() = f("capStiff", 320f)
    val capDamp get() = f("capDamp", 0.6f)
    val capSquash get() = f("capSquash", 1f)
    val capLiquid get() = f("capLiquid", 0.6f)

    // panel
    val pnlWPct get() = f("pnlWPct", 94f)
    val pnlMaxW get() = f("pnlMaxW", 480f)
    val pnlRadius get() = f("pnlRadius", 36f)
    val pnlGap get() = f("pnlGap", 8f)
    val pnlX get() = f("pnlX", 0f)
    val pnlY get() = f("pnlY", 0f)
    val pnlStiff get() = f("pnlStiff", 260f)
    val pnlDamp get() = f("pnlDamp", 0.65f)
    val pnlSquash get() = f("pnlSquash", 1f)
    val pnlLiquid get() = f("pnlLiquid", 0.6f)
    val glass get() = b("glass", true)
    val glassOn get() = glass && !highContrast
    val glassBlur get() = f("glassBlur", 24f)
    val glassAlpha get() = f("glassAlpha", 0.62f)
    val glassTint get() = Color(l("glassTint", 0xFF1C1C1E))
    val glassReflect get() = f("glassReflect", 0.5f)
    val glassBorder get() = f("glassBorder", 0.5f)

    // peristiwa sistem
    val evCharging get() = b("evCharging", true)
    val evUnlock get() = b("evUnlock", true)
    val evWifi get() = b("evWifi", true)
    val evHotspot get() = b("evHotspot", true)
    val evDnd get() = b("evDnd", true)
    val evAirplane get() = b("evAirplane", true)
    val evBluetooth get() = b("evBluetooth", true)
    val evRinger get() = b("evRinger", true)
    val evLowBattery get() = b("evLowBattery", true)

    // musik
    val lyrics get() = b("lyrics", false)
    val mediaHideSec get() = i("mediaHideSec", 30)
    val eqStyle get() = s("eqStyle", "bars")              // bars | dots | off
    val coverStyle get() = s("coverStyle", "disc")        // disc | round | square

    // aplikasi dan aksesibilitas
    val appTheme get() = s("appTheme", "system")
    val reduceMotion get() = b("reduceMotion", true)
    val textScale get() = f("textScale", 1f)
    val highContrast get() = b("highContrast", false)
    val blocked: Set<String> get() = s("blocked", "").split(",").filter { it.isNotBlank() }.toSet()

    val springKey get() = listOf(capStiff, capDamp, pnlStiff, pnlDamp).hashCode()
}

object Store {
    private lateinit var ctx: Context
    private val _cfg = MutableStateFlow(Cfg())
    val cfg: StateFlow<Cfg> = _cfg
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun init(app: Context) {
        ctx = app.applicationContext
        scope.launch {
            ctx.ds.data.collect { p ->
                _cfg.value = Cfg(p.asMap().entries.associate { it.key.name to it.value.toString() })
            }
        }
    }

    fun set(k: String, v: Any) = setAll(mapOf(k to v))

    fun setAll(map: Map<String, Any>) {
        // perubahan langsung terlihat, penyimpanan menyusul
        _cfg.value = Cfg(_cfg.value.m + map.mapValues { it.value.toString() })
        scope.launch { ctx.ds.edit { p -> map.forEach { (k, v) -> p[stringPreferencesKey(k)] = v.toString() } } }
    }
}

object Presets {
    private val base = mapOf<String, Any>(
        "capH" to 36f, "capGap" to 8f, "capRadius" to 50f, "capStiff" to 320f, "capDamp" to 0.6f,
        "capSquash" to 1f, "capLiquid" to 0.6f, "pnlRadius" to 36f, "pnlWPct" to 94f,
        "pnlStiff" to 260f, "pnlDamp" to 0.65f, "pnlSquash" to 1f, "pnlLiquid" to 0.6f, "font" to "bold"
    )
    private val ios = mapOf<String, Any>(
        "capH" to 37f, "capGap" to 8f, "capRadius" to 50f, "capStiff" to 380f, "capDamp" to 0.55f,
        "capSquash" to 1.2f, "capLiquid" to 0.8f, "pnlRadius" to 44f, "pnlWPct" to 94f,
        "pnlStiff" to 300f, "pnlDamp" to 0.6f, "pnlSquash" to 1.2f, "pnlLiquid" to 0.85f,
        "font" to "bold", "glass" to true
    )
    private val oneui = mapOf<String, Any>(
        "capH" to 32f, "capGap" to 6f, "capRadius" to 50f, "capStiff" to 300f, "capDamp" to 0.8f,
        "capSquash" to 0.6f, "capLiquid" to 0.3f, "pnlRadius" to 32f, "pnlWPct" to 96f,
        "pnlStiff" to 280f, "pnlDamp" to 0.85f, "pnlSquash" to 0.6f, "pnlLiquid" to 0.3f, "font" to "medium"
    )
    fun of(mode: String): Map<String, Any> = when (mode) { "ios" -> ios; "oneui" -> oneui; else -> base }
}
