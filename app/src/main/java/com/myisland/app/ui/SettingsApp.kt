package com.myisland.app.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.myisland.app.core.IslandModel
import com.myisland.app.core.Perms
import com.myisland.app.data.Cfg
import com.myisland.app.data.Presets
import com.myisland.app.data.Store
import kotlin.math.min
import kotlin.math.roundToInt

// ------------------------------------------------------------------ tema liquid glass + gradien monokrom

class Pal(val bg: Brush, val text: Color, val sub: Color, val card: Color, val border: Color, val blob: Color, val chip: Color)

private val DarkPal = Pal(
    Brush.verticalGradient(listOf(Color(0xFF000000), Color(0xFF151518), Color(0xFF2B2B30))),
    Color.White, Color.White.copy(alpha = 0.6f), Color.White.copy(alpha = 0.07f), Color.White.copy(alpha = 0.3f),
    Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.10f)
)
private val LightPal = Pal(
    Brush.verticalGradient(listOf(Color(0xFFF7F7F9), Color(0xFFE3E3E8), Color(0xFFCDCDD3))),
    Color.Black, Color.Black.copy(alpha = 0.55f), Color.White.copy(alpha = 0.55f), Color.White,
    Color.Black.copy(alpha = 0.07f), Color.Black.copy(alpha = 0.07f)
)
val LocalPal = compositionLocalOf { DarkPal }

@Composable
fun AppRoot() {
    val cfg by Store.cfg.collectAsState()
    val dark = when (cfg.appTheme) { "light" -> false; "dark" -> true; else -> isSystemInDarkTheme() }
    val pal = if (dark) DarkPal else LightPal
    val scope = rememberCoroutineScope()
    val sim = remember { IslandModel(scope, autoExpire = false) { Store.cfg.value } }
    LaunchedEffect(Unit) { Sim.seed(sim) }
    var tab by rememberSaveable { mutableStateOf(0) }
    CompositionLocalProvider(LocalPal provides pal) {
        MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
            Box(Modifier.fillMaxSize().background(pal.bg)) {
                Box(Modifier.size(280.dp).offset((-70).dp, 90.dp).background(pal.blob, CircleShape).blur(90.dp))
                Box(Modifier.size(320.dp).align(Alignment.BottomEnd).offset(90.dp, 50.dp).background(pal.blob, CircleShape).blur(100.dp))
                Column(Modifier.fillMaxSize().statusBarsPadding()) {
                    when (tab) {
                        0 -> PreviewScreen(sim, cfg)
                        1 -> CustomScreen(sim, cfg)
                        else -> SettingsScreen(cfg)
                    }
                }
                NavPill(tab, { tab = it }, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 12.dp))
            }
        }
    }
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPal.current
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(p.card)
            .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent)))
            .border(1.dp, Brush.linearGradient(listOf(p.border, p.border.copy(alpha = 0.06f), p.border.copy(alpha = 0.3f))), shape),
        content = content
    )
}

@Composable
private fun Label(text: String, size: Float = 15f, sub: Boolean = false, bold: Boolean = false, modifier: Modifier = Modifier) {
    val p = LocalPal.current
    Text(text, color = if (sub) p.sub else p.text, fontSize = size.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium, modifier = modifier)
}

@Composable
private fun SectionTitle(text: String) {
    Label(text, 13f, sub = true, bold = true, modifier = Modifier.padding(start = 8.dp, top = 8.dp))
}

@Composable
private fun NavPill(tab: Int, onSelect: (Int) -> Unit, modifier: Modifier) {
    val p = LocalPal.current
    val items = listOf("Preview" to Icons.Rounded.Visibility, "Kustom" to Icons.Rounded.Tune, "Pengaturan" to Icons.Rounded.Settings)
    val shape = RoundedCornerShape(50)
    Row(
        modifier.clip(shape).background(p.card).background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.12f), Color.Transparent)))
            .border(1.dp, Brush.linearGradient(listOf(p.border, p.border.copy(alpha = 0.08f))), shape).padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.forEachIndexed { i, (name, icon) ->
            val sel = tab == i
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(if (sel) p.chip else Color.Transparent)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(i) }
                    .padding(horizontal = if (sel) 18.dp else 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, null, tint = if (sel) p.text else p.sub, modifier = Modifier.size(22.dp))
                if (sel) Label(name, 14f, bold = true)
            }
        }
    }
}

// ------------------------------------------------------------------ baris pengaturan

@Composable
private fun RowBox(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp)) { content() }
}

@Composable
private fun ToggleRow(title: String, key: String, def: Boolean, sub: String? = null) {
    val cfg by Store.cfg.collectAsState()
    val p = LocalPal.current
    RowBox {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Label(title, 16f)
                if (sub != null) Label(sub, 12.5f, sub = true)
            }
            Switch(
                checked = cfg.b(key, def), onCheckedChange = { Store.set(key, it) },
                colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF30D158), checkedThumbColor = Color.White, uncheckedTrackColor = p.chip, uncheckedBorderColor = Color.Transparent)
            )
        }
    }
}

@Composable
private fun SliderRow(title: String, key: String, def: Float, range: ClosedFloatingPointRange<Float>, unit: String = "", decimals: Int = 0) {
    val cfg by Store.cfg.collectAsState()
    val v = cfg.f(key, def)
    val p = LocalPal.current
    RowBox {
        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Label(title, 16f)
                Label(if (decimals == 0) "${v.roundToInt()}$unit" else "${(v * 10f.pow(decimals)).roundToInt() / 10f.pow(decimals)}$unit", 14f, sub = true)
            }
            Slider(
                value = v.coerceIn(range.start, range.endInclusive), onValueChange = { Store.set(key, it) }, valueRange = range,
                colors = SliderDefaults.colors(thumbColor = p.text, activeTrackColor = p.text, inactiveTrackColor = p.chip)
            )
        }
    }
}

private fun Float.pow(n: Int): Float { var r = 1f; repeat(n) { r *= this }; return r }

@Composable
private fun ChoiceRow(title: String, key: String, def: String, options: List<Pair<String, String>>, onPick: ((String) -> Unit)? = null) {
    val cfg by Store.cfg.collectAsState()
    val cur = cfg.s(key, def)
    RowBox {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Label(title, 16f)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { (value, name) -> Chip(name, cur == value) { if (onPick != null) onPick(value) else Store.set(key, value) } }
            }
        }
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val p = LocalPal.current
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(if (selected) p.text else p.chip)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = if (selected) (if (p.text == Color.White) Color.Black else Color.White) else p.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun ColorRow(title: String, key: String, def: Long, options: List<Long>) {
    val cfg by Store.cfg.collectAsState()
    val cur = cfg.l(key, def)
    val p = LocalPal.current
    RowBox {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Label(title, 16f)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                options.forEach { c ->
                    Box(
                        Modifier.size(34.dp).clip(CircleShape).background(Color(c)).border(if (cur == c) 3.dp else 1.dp, if (cur == c) p.text else p.border, CircleShape)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { Store.set(key, c) }
                    )
                }
            }
        }
    }
}

@Composable
private fun Divider() {
    Box(Modifier.fillMaxWidth().height(1.dp).padding(horizontal = 18.dp).background(LocalPal.current.border.copy(alpha = 0.12f)))
}

// ------------------------------------------------------------------ preview (simulasi)

@Composable
fun PhoneMock(model: IslandModel, cfg: Cfg, height: Dp) {
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        val pw = min(maxWidth.value, 340f)
        val sb = 26f
        val originY = (sb - cfg.capH * cfg.capScale) / 2f + cfg.capY
        Box(
            Modifier.width(pw.dp).height(height).clip(RoundedCornerShape(38.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF8E8E93), Color(0xFF3A3A3E), Color(0xFF111113))))
                .border(1.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(38.dp))
        ) {
            Row(Modifier.fillMaxWidth().height(sb.dp).padding(horizontal = 22.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("09.41", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("5G  82%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
            Column(Modifier.align(Alignment.Center).offset(y = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Sabtu, 12 Desember", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("09.41", color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.18f)).padding(horizontal = 14.dp, vertical = 6.dp)
            ) { Text("Simulasi · tidak masuk ke island asli", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium) }
            Box(Modifier.align(Alignment.TopCenter).offset(x = cfg.capX.dp, y = (originY - com.myisland.app.core.PAD_Y).dp)) {
                IslandCanvas(model, cfg, pw, sb, showLens = true, live = false)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SimControls(sim: IslandModel) {
    GlassCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Label("Tambah ke simulasi", 15f, bold = true)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Sim.kinds.forEach { k -> Chip(k.label, false) { sim.post(k.make()) } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Buka / tutup panel", true) { if (sim.openId != null) sim.close() else sim.openKey('C') }
                Chip("Bersihkan", false) { sim.clear() }
                Chip("Isi ulang", false) { sim.clear(); Sim.seed(sim) }
            }
        }
    }
}

@Composable
private fun PreviewScreen(sim: IslandModel, cfg: Cfg) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Label("MyIsland", 32f, bold = true, modifier = Modifier.padding(top = 12.dp, start = 4.dp))
        AccessCard(compact = true)
        PhoneMock(sim, cfg, 440.dp)
        SimControls(sim)
    }
}

// ------------------------------------------------------------------ kustom

@Composable
private fun CustomScreen(sim: IslandModel, cfg: Cfg) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { PhoneMock(sim, cfg, 250.dp) }
        Row(Modifier.padding(horizontal = 16.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Buka / tutup panel", true) { if (sim.openId != null) sim.close() else sim.openKey('C') }
            Chip("Chat", false) { sim.post(Sim.kinds[1].make()) }
            Chip("Panggilan", false) { sim.post(Sim.kinds[0].make()) }
            Chip("Musik", false) { sim.post(Sim.kinds[5].make()) }
            Chip("Isi ulang", false) { sim.clear(); Sim.seed(sim) }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 12.dp, bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle("Gaya")
            GlassCard {
                ChoiceRow("Mode tampilan", "styleMode", "default", listOf("default" to "Default", "ios" to "iOS", "oneui" to "One UI")) { mode ->
                    Store.setAll(Presets.of(mode) + ("styleMode" to mode))
                }
                Divider()
                ChoiceRow("Font", "font", "bold", listOf("medium" to "Medium", "bold" to "Bold", "black" to "Black"))
                Divider()
                ChoiceRow("Ikon di kapsul", "iconMode", "app", listOf("app" to "Ikon aplikasi", "type" to "Ikon jenis"))
            }

            SectionTitle("Kapsul")
            GlassCard {
                SliderRow("Kebulatan sudut", "capRadius", 50f, 10f..50f, "%")
                Divider(); SliderRow("Tinggi", "capH", 36f, 26f..48f, " dp")
                Divider(); SliderRow("Skala ukuran", "capScale", 1f, 0.7f..1.4f, "x", 1)
                Divider(); SliderRow("Jarak antar kapsul", "capGap", 8f, 2f..20f, " dp")
                Divider(); SliderRow("Geser horizontal", "capX", 0f, -80f..80f, " dp")
                Divider(); SliderRow("Geser vertikal", "capY", 0f, -10f..20f, " dp")
                Divider(); ColorRow("Warna", "capColor", 0xFF000000, listOf(0xFF000000, 0xFF1C1C1E, 0xFF2C2C2E, 0xFF0A2540, 0xFF3A0D0D))
            }
            SectionTitle("Animasi kapsul")
            GlassCard {
                SliderRow("Kekakuan pegas", "capStiff", 320f, 100f..900f)
                Divider(); SliderRow("Redaman (kecil = kenyal)", "capDamp", 0.6f, 0.25f..1f, "", 2)
                Divider(); SliderRow("Gepeng dan melar", "capSquash", 1f, 0f..2f, "x", 1)
                Divider(); SliderRow("Efek cair (morph)", "capLiquid", 0.6f, 0f..1f, "", 2)
            }

            SectionTitle("Panel")
            GlassCard {
                SliderRow("Lebar panel", "pnlWPct", 94f, 70f..100f, "% layar")
                Divider(); SliderRow("Lebar maksimum", "pnlMaxW", 480f, 280f..640f, " dp")
                Divider(); SliderRow("Kebulatan sudut", "pnlRadius", 36f, 12f..56f, " dp")
                Divider(); SliderRow("Jarak dari status bar", "pnlGap", 8f, 0f..32f, " dp")
                Divider(); SliderRow("Geser horizontal", "pnlX", 0f, -80f..80f, " dp")
                Divider(); SliderRow("Geser vertikal", "pnlY", 0f, -10f..40f, " dp")
            }
            SectionTitle("Kaca panel (liquid glass)")
            GlassCard {
                ToggleRow("Efek kaca", "glass", true, "Mati = panel solid")
                Divider(); SliderRow("Buram latar (Android 12+)", "glassBlur", 24f, 0f..50f, " dp")
                Divider(); SliderRow("Kepekatan kaca", "glassAlpha", 0.62f, 0.15f..1f, "", 2)
                Divider(); SliderRow("Refleksi", "glassReflect", 0.5f, 0f..1f, "", 2)
                Divider(); SliderRow("Tepi bercahaya", "glassBorder", 0.5f, 0f..1f, "", 2)
                Divider(); ColorRow("Warna tint", "glassTint", 0xFF1C1C1E, listOf(0xFF1C1C1E, 0xFF000000, 0xFF2C2C2E, 0xFF10253F, 0xFF2A1033, 0xFFEFEFF4))
            }
            SectionTitle("Animasi panel")
            GlassCard {
                SliderRow("Kekakuan pegas", "pnlStiff", 260f, 100f..900f)
                Divider(); SliderRow("Redaman (kecil = kenyal)", "pnlDamp", 0.65f, 0.25f..1f, "", 2)
                Divider(); SliderRow("Gepeng dan melar", "pnlSquash", 1f, 0f..2f, "x", 1)
                Divider(); SliderRow("Efek cair (morph)", "pnlLiquid", 0.6f, 0f..1f, "", 2)
            }

            SectionTitle("Idle")
            GlassCard {
                ChoiceRow("Saat tidak ada notifikasi", "idleMode", "hidden", listOf("hidden" to "Hilang total", "widget" to "Tetap tampil + widget"))
                Divider(); ChoiceRow("Widget idle", "idleWidget", "clock", listOf("clock" to "Jam", "battery" to "Baterai", "text" to "Teks"))
                Divider()
                RowBox {
                    OutlinedTextField(
                        value = cfg.idleText, onValueChange = { Store.set("idleText", it.take(16)) },
                        label = { Text("Teks widget") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            SectionTitle("Perilaku")
            GlassCard {
                SliderRow("Tampil di kapsul selama", "expireSec", 8f, 2f..30f, " dtk")
                Divider(); SliderRow("Tutup panel otomatis (0 = tidak)", "autoCloseSec", 0f, 0f..20f, " dtk")
                Divider(); ToggleRow("Sisakan kapsul saat panel terbuka", "keepRow", false, "Satu panjang dan satu bulat")
            }
            SectionTitle("Peristiwa sistem")
            GlassCard {
                ToggleRow("Mengisi daya", "evCharging", true); Divider()
                ToggleRow("Layar kunci terbuka", "evUnlock", true); Divider()
                ToggleRow("Wi-Fi", "evWifi", true); Divider()
                ToggleRow("Hotspot", "evHotspot", true); Divider()
                ToggleRow("Jangan ganggu", "evDnd", true); Divider()
                ToggleRow("Mode pesawat", "evAirplane", true); Divider()
                ToggleRow("Bluetooth", "evBluetooth", true); Divider()
                ToggleRow("Senyap, getar, dering", "evRinger", true); Divider()
                ToggleRow("Baterai lemah", "evLowBattery", true)
            }
            SectionTitle("Musik")
            GlassCard {
                ChoiceRow("Bentuk cover", "coverStyle", "disc", listOf("disc" to "Piringan", "round" to "Bulat", "square" to "Persegi"))
                Divider(); ChoiceRow("Equalizer", "eqStyle", "bars", listOf("bars" to "Batang", "dots" to "Titik", "off" to "Mati"))
                Divider(); SliderRow("Sembunyi setelah dijeda (0 = tidak)", "mediaHideSec", 30f, 0f..300f, " dtk")
                Divider(); ToggleRow("Lirik online (LRCLIB)", "lyrics", false, "Mengirim judul, artis, dan durasi lagu ke lrclib.net. Mati secara bawaan.")
            }
        }
    }
}

// ------------------------------------------------------------------ akses dan pengaturan

@Composable
private fun rememberTick(): Int {
    var tick by remember { mutableIntStateOf(0) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) tick++ }
        owner.lifecycle.addObserver(o)
        onDispose { owner.lifecycle.removeObserver(o) }
    }
    return tick
}

@Composable
private fun AccessRow(title: String, sub: String, ok: Boolean, action: String, onClick: () -> Unit) {
    val p = LocalPal.current
    RowBox {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(if (ok) Color(0xFF30D158) else Color(0xFFFF453A)))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Label(title, 16f)
                Label(sub, 12.5f, sub = true)
            }
            if (!ok) Chip(action, true, onClick) else Text("Aktif", color = p.sub, fontSize = 13.sp)
        }
    }
}

@Composable
private fun AccessCard(compact: Boolean) {
    val ctx = LocalContext.current
    val tick = rememberTick()
    val listener = remember(tick) { Perms.listenerEnabled(ctx) }
    val a11y = remember(tick) { Perms.accessibilityEnabled(ctx) }
    val notif = remember(tick) { Perms.postNotifGranted(ctx) }
    val battery = remember(tick) { Perms.batteryIgnored(ctx) }
    if (compact && listener && a11y) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!compact) SectionTitle("Akses")
        GlassCard {
            AccessRow("Akses notifikasi", "Membaca notifikasi dan sesi media", listener, "Berikan") { Perms.openListener(ctx) }
            Divider()
            AccessRow("Layanan aksesibilitas", "Menggambar island di atas status bar", a11y, "Berikan") { Perms.openAccessibility(ctx) }
            if (!compact) {
                Divider(); AccessRow("Izin notifikasi", "Android 13 ke atas", notif, "Berikan") { Perms.openAppDetails(ctx) }
                Divider(); AccessRow("Hemat baterai dinonaktifkan", "Agar layanan tidak dimatikan sistem", battery, "Atur") { Perms.requestBattery(ctx) }
                Divider()
                RowBox {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Label("Aplikasi dipasang manual (APK)?", 15f, bold = true)
                        Label("Di Android 13 ke atas, buka Info aplikasi, ketuk titik tiga di kanan atas, lalu pilih \"Izinkan pengaturan terbatas\" sebelum mengaktifkan aksesibilitas. Di Infinix (XOS), aktifkan juga Autostart dan kunci aplikasi di recent apps.", 12.5f, sub = true)
                        Chip("Buka Info aplikasi", false) { Perms.openAppDetails(ctx) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(cfg: Cfg) {
    var showApps by rememberSaveable { mutableStateOf(false) }
    if (showApps) { AppsList { showApps = false }; return }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Label("Pengaturan", 32f, bold = true, modifier = Modifier.padding(top = 12.dp, start = 4.dp))
        SectionTitle("Umum")
        GlassCard { ToggleRow("Aktifkan MyIsland", "enabled", true, "Matikan untuk mengembalikan notifikasi bawaan") }
        AccessCard(compact = false)
        SectionTitle("Tampilan aplikasi")
        GlassCard { ChoiceRow("Tema", "appTheme", "system", listOf("system" to "Sistem", "light" to "Terang", "dark" to "Gelap")) }
        SectionTitle("Aplikasi")
        GlassCard {
            RowBox {
                Row(Modifier.fillMaxWidth().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { showApps = true }, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Label("Aplikasi yang tampil di island", 16f)
                        Label("${cfg.blocked.size} aplikasi dimatikan", 12.5f, sub = true)
                    }
                    Label("›", 22f, sub = true)
                }
            }
        }
        SectionTitle("Aksesibilitas")
        GlassCard {
            ToggleRow("Ikuti \"hapus animasi\" Android", "reduceMotion", true, "Pegas diganti transisi sederhana bila animasi sistem dimatikan")
            Divider(); SliderRow("Ukuran teks island", "textScale", 1f, 0.8f..2f, "x", 1)
            Divider(); ToggleRow("Kontras tinggi (panel solid)", "highContrast", false)
            Divider(); ToggleRow("Getaran", "haptics", true)
        }
        SectionTitle("Tentang")
        GlassCard { RowBox { Label("MyIsland 1.0 · semua data diproses di perangkat", 14f, sub = true) } }
    }
}

private data class AppRow(val pkg: String, val label: String)

@Composable
private fun AppsList(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val cfg by Store.cfg.collectAsState()
    val apps = remember { loadApps(ctx) }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(Modifier.padding(top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Chip("‹ Kembali", false, onBack)
            Spacer(Modifier.width(12.dp))
            Label("Aplikasi", 24f, bold = true)
        }
        GlassCard(Modifier.weight(1f).padding(bottom = 110.dp)) {
            LazyColumn(Modifier.fillMaxSize()) {
                items(apps, key = { it.pkg }) { a ->
                    val on = a.pkg !in cfg.blocked
                    RowBox {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            val icon = remember(a.pkg) { try { ctx.packageManager.getApplicationIcon(a.pkg).toBitmap(72, 72).asImageBitmap() } catch (e: Exception) { null } }
                            if (icon != null) Image(icon, null, Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)))
                            Label(a.label, 15f, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
                            Switch(checked = on, onCheckedChange = { checked ->
                                val set = if (checked) cfg.blocked - a.pkg else cfg.blocked + a.pkg
                                Store.set("blocked", set.joinToString(","))
                            })
                        }
                    }
                }
            }
        }
    }
}

private fun loadApps(ctx: Context): List<AppRow> {
    val pm = ctx.packageManager
    val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(i, PackageManager.MATCH_ALL)
        .map { AppRow(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
        .filter { it.pkg != ctx.packageName }
        .distinctBy { it.pkg }
        .sortedBy { it.label.lowercase() }
}
