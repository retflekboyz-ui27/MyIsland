package com.myisland.app.ui

import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.AirplanemodeInactive
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.DoNotDisturbOff
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material.icons.rounded.WifiTetheringOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myisland.app.ReplyActivity
import com.myisland.app.core.Category
import com.myisland.app.core.Hub
import com.myisland.app.core.IslandEvent
import com.myisland.app.core.IslandModel
import com.myisland.app.core.Lyrics
import com.myisland.app.core.Sys
import com.myisland.app.data.Cfg
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

val LocalCfg = compositionLocalOf { Cfg() }
val LocalLive = compositionLocalOf { false }
val LocalModel = compositionLocalOf<IslandModel?> { null }

private val GREEN = Color(0xFF30D158)
private val RED = Color(0xFFFF453A)
private val PINK = Color(0xFFFF6A8A)
private val SUB = Color.White.copy(alpha = 0.62f)

// ------------------------------------------------------------------ dasar

@Composable
fun T(
    text: String, size: Float = 15f, color: Color = Color.White, weight: FontWeight? = null,
    maxLines: Int = 1, modifier: Modifier = Modifier, mono: Boolean = false, align: TextAlign? = null
) {
    val c = LocalCfg.current
    Text(
        text = text, color = color, fontSize = (size * c.textScale).sp, fontWeight = weight ?: c.fontWeight,
        maxLines = maxLines, overflow = TextOverflow.Ellipsis, letterSpacing = (-0.2).sp,
        style = TextStyle(fontFeatureSettings = if (mono) "tnum" else null),
        textAlign = align, modifier = modifier
    )
}

@Composable
fun Pill(text: String, filled: Boolean = false, danger: Boolean = false, accent: Boolean = false, onClick: () -> Unit) {
    val bg = when { filled -> Color.White; danger -> RED; accent -> GREEN; else -> Color.White.copy(alpha = 0.17f) }
    val fg = if (filled || accent) Color.Black else Color.White
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(bg)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) { T(text, 12.5f, fg, FontWeight.SemiBold) }
}

@Composable
fun AppIcon(ev: IslandEvent, size: Dp) {
    val bmp = remember(ev.appIcon) { ev.appIcon?.asImageBitmap() }
    if (bmp != null) Image(bmp, null, Modifier.size(size).clip(RoundedCornerShape(size * 0.28f)))
    else Box(Modifier.size(size).clip(CircleShape).background(Color(ev.accent)), contentAlignment = Alignment.Center) {
        T(ev.app.take(1).uppercase(), size.value * 0.5f)
    }
}

@Composable
fun Avatar(ev: IslandEvent, size: Dp) {
    val bmp = remember(ev.avatar) { ev.avatar?.asImageBitmap() }
    if (bmp != null) Image(bmp, null, Modifier.size(size).clip(CircleShape), contentScale = ContentScale.Crop)
    else {
        val hue = (abs(ev.title.hashCode()) % 360).toFloat()
        Box(
            Modifier.size(size).clip(CircleShape).background(Brush.linearGradient(listOf(Color.hsv(hue, 0.55f, 0.85f), Color.hsv((hue + 40f) % 360f, 0.7f, 0.55f)))),
            contentAlignment = Alignment.Center
        ) { T(ev.title.trim().take(1).uppercase().ifEmpty { "?" }, size.value * 0.4f) }
    }
}

@Composable
fun Lens() {
    Box(Modifier.size(12.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFF3A4A70), Color(0xFF0C1020), Color.Black))))
}

@Composable
fun Equalizer(color: Color, active: Boolean = true, h: Dp = 16.dp) {
    val style = LocalCfg.current.eqStyle
    if (style == "off") return
    val t = rememberInfiniteTransition(label = "eq")
    Row(Modifier.height(h), horizontalArrangement = Arrangement.spacedBy(2.5.dp), verticalAlignment = Alignment.Bottom) {
        for (i in 0 until 4) {
            val v by t.animateFloat(0.25f, 1f, infiniteRepeatable(tween(520 + i * 90, easing = LinearEasing), RepeatMode.Reverse), label = "b$i")
            if (style == "dots") Box(Modifier.size(4.dp).graphicsLayer { translationY = -(if (active) v else 0.2f) * 8.dp.toPx() }.clip(CircleShape).background(color))
            else Box(Modifier.width(3.dp).fillMaxHeight(if (active) v else 0.3f).clip(RoundedCornerShape(2.dp)).background(color))
        }
    }
}

@Composable
fun Cover(ev: IslandEvent, size: Dp, spin: Boolean) {
    val c = LocalCfg.current
    val shape = if (c.coverStyle == "square") RoundedCornerShape(size * 0.22f) else CircleShape
    val rot = if (spin && c.coverStyle == "disc" && ev.value == "playing") {
        val t = rememberInfiniteTransition(label = "disc")
        t.animateFloat(0f, 360f, infiniteRepeatable(tween(8000, easing = LinearEasing)), label = "r").value
    } else 0f
    val bmp = remember(ev.avatar) { ev.avatar?.asImageBitmap() }
    Box(
        Modifier.size(size).graphicsLayer { rotationZ = rot }.clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFFFFA25A), Color(0xFFFF4F8B), Color(0xFF9B5CFF))))
    ) {
        if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        if (c.coverStyle == "disc") Box(Modifier.align(Alignment.Center).size(size * 0.16f).clip(CircleShape).background(Color.Black.copy(alpha = 0.7f)))
    }
}

fun sysVisual(s: Sys): Pair<ImageVector, Color> = when (s) {
    Sys.CHARGING -> Icons.Rounded.Bolt to GREEN
    Sys.UNLOCK -> Icons.Rounded.LockOpen to Color.White
    Sys.WIFI_ON -> Icons.Rounded.Wifi to Color(0xFF4AA3FF)
    Sys.WIFI_OFF -> Icons.Rounded.WifiOff to SUB
    Sys.HOTSPOT_ON -> Icons.Rounded.WifiTethering to Color(0xFF4AA3FF)
    Sys.HOTSPOT_OFF -> Icons.Rounded.WifiTetheringOff to SUB
    Sys.DND_ON -> Icons.Rounded.DoNotDisturbOn to Color(0xFFD38BFF)
    Sys.DND_OFF -> Icons.Rounded.DoNotDisturbOff to SUB
    Sys.AIRPLANE_ON -> Icons.Rounded.AirplanemodeActive to Color(0xFFFF9F0A)
    Sys.AIRPLANE_OFF -> Icons.Rounded.AirplanemodeInactive to SUB
    Sys.BLUETOOTH_ON -> Icons.Rounded.Bluetooth to Color(0xFF4AA3FF)
    Sys.BLUETOOTH_OFF -> Icons.Rounded.BluetoothDisabled to SUB
    Sys.SILENT -> Icons.Rounded.NotificationsOff to RED
    Sys.VIBRATE -> Icons.Rounded.Vibration to Color(0xFFFF9F0A)
    Sys.RING -> Icons.Rounded.NotificationsActive to Color.White
    Sys.LOW_BATTERY -> Icons.Rounded.BatteryAlert to RED
}

/** Ikon peristiwa sistem dengan animasi muncul membal. */
@Composable
fun SysIcon(s: Sys, size: Dp) {
    val sc = remember { Animatable(0.4f) }
    LaunchedEffect(s) { sc.snapTo(0.4f); sc.animateTo(1f, spring(0.4f, 380f)) }
    val (vec, col) = sysVisual(s)
    val pulse = if (s == Sys.CHARGING || s == Sys.LOW_BATTERY) {
        rememberInfiniteTransition(label = "p").animateFloat(0.55f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "pa").value
    } else 1f
    Icon(vec, null, tint = col, modifier = Modifier.size(size).graphicsLayer { scaleX = sc.value; scaleY = sc.value; alpha = pulse })
}

fun typeIcon(c: Category): ImageVector = when (c) {
    Category.CALL -> Icons.Rounded.Call
    Category.CHAT -> Icons.Rounded.ChatBubble
    Category.MEDIA -> Icons.Rounded.MusicNote
    Category.ACTIVITY -> Icons.Rounded.Notifications
    Category.INFO -> Icons.Rounded.Info
    Category.SYSTEM -> Icons.Rounded.Bolt
}

// ------------------------------------------------------------------ kapsul

@Composable
private fun LeftMini(ev: IslandEvent) {
    val byType = LocalCfg.current.iconMode == "type"
    when {
        ev.cat == Category.CALL -> Icon(Icons.Rounded.Call, null, tint = GREEN, modifier = Modifier.size(18.dp))
        ev.cat == Category.MEDIA -> Cover(ev, 26.dp, true)
        ev.cat == Category.SYSTEM && ev.sys != null -> SysIcon(ev.sys, 20.dp)
        byType -> Icon(typeIcon(ev.cat), null, tint = Color.White, modifier = Modifier.size(18.dp))
        else -> AppIcon(ev, 26.dp)
    }
}

@Composable
private fun RightMini(ev: IslandEvent) {
    when (ev.cat) {
        Category.CALL -> Equalizer(GREEN)
        Category.MEDIA -> Equalizer(PINK, ev.value == "playing")
        Category.CHAT -> Avatar(ev, 24.dp)
        Category.SYSTEM -> if (ev.value.isNotEmpty()) T(ev.value, 13f)
        else -> T(ev.short, 13f)
    }
}

/** Kapsul tengah: ikon kiri, ruang kamera di tengah, nilai singkat kanan. */
@Composable
fun LongContent(ev: IslandEvent, showLens: Boolean, scale: Float) {
    Row(Modifier.fillMaxSize().padding(start = 5.dp, end = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { LeftMini(ev) }
        Box(Modifier.width((32f * scale).dp), contentAlignment = Alignment.Center) { if (showLens) Lens() }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { RightMini(ev) }
    }
}

/** Kapsul bulat (kiri dan kanan). */
@Composable
fun RoundContent(ev: IslandEvent) {
    val byType = LocalCfg.current.iconMode == "type"
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when {
            ev.cat == Category.CALL -> Box(Modifier.fillMaxSize().background(GREEN), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Call, null, tint = Color.Black, modifier = Modifier.size(18.dp))
            }
            ev.cat == Category.MEDIA -> Cover(ev, 28.dp, true)
            ev.cat == Category.SYSTEM && ev.sys != null -> SysIcon(ev.sys, 20.dp)
            ev.cat == Category.CHAT && !byType -> Avatar(ev, 28.dp)
            byType -> Icon(typeIcon(ev.cat), null, tint = Color.White, modifier = Modifier.size(18.dp))
            else -> AppIcon(ev, 24.dp)
        }
    }
}

@Composable
fun IdleContent(cfg: Cfg, showLens: Boolean) {
    val ctx = LocalContext.current
    val left by produceState("", cfg.idleWidget, cfg.idleText) {
        while (true) {
            value = when (cfg.idleWidget) {
                "battery" -> "Baterai"
                "text" -> cfg.idleText
                else -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            }
            delay(20000)
        }
    }
    val right by produceState("", cfg.idleWidget) {
        while (true) {
            value = if (cfg.idleWidget == "text") "" else batteryText(ctx)
            delay(30000)
        }
    }
    Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { T(left, 13f, mono = true) }
        Box(Modifier.width(32.dp), contentAlignment = Alignment.Center) { if (showLens) Lens() }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { T(right, 13f, SUB, mono = true) }
    }
}

private fun batteryText(ctx: Context): String = try {
    "${ctx.getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)}%"
} catch (e: Exception) { "" }

// ------------------------------------------------------------------ panel

@Composable
fun PanelContent(ev: IslandEvent) {
    val model = LocalModel.current
    Box(
        Modifier.fillMaxSize().pointerInput(ev.id) {
            var dx = 0f
            var dy = 0f
            val th = 64.dp.toPx()
            detectDragGestures(
                onDragStart = { dx = 0f; dy = 0f },
                onDragEnd = {
                    if (abs(dx) > abs(dy)) {
                        if (dx < -th) model?.dismiss(ev.id) else if (dx > th) model?.next()   // kiri = tutup notifikasi, kanan = notifikasi lain
                    } else if (dy < -th) model?.close()                                       // geser atas = tutup panel
                },
                onDrag = { change, d -> change.consume(); dx += d.x; dy += d.y }
            )
        }
    ) {
        when (ev.cat) {
            Category.CHAT -> ChatPanel(ev)
            Category.CALL -> CallPanel(ev)
            Category.MEDIA -> MediaPanel(ev)
            Category.SYSTEM -> SystemPanel(ev)
            else -> GenericPanel(ev)
        }
    }
}

private fun openApp(live: Boolean, ev: IslandEvent) { if (live) Hub.fire(ev.contentIntent) }

@Composable
private fun ChatPanel(ev: IslandEvent) {
    val live = LocalLive.current
    val ctx = LocalContext.current
    val model = LocalModel.current
    var muting by remember(ev.id) { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Row(
            Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { openApp(live, ev); model?.close() },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Avatar(ev, 44.dp)
            Column(Modifier.weight(1f)) {
                T(ev.title, 17f)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    AppIcon(ev, 14.dp)
                    T("${ev.app} · sekarang", 12.5f, SUB, FontWeight.Medium)
                }
            }
        }
        T(ev.text, 15f, Color.White.copy(alpha = 0.92f), FontWeight.Medium, maxLines = 2)
        if (muting) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("1 jam") { if (live) Hub.muteApp(ev.pkg, 3_600_000L); model?.dismiss(ev.id) }
                Pill("Hari ini") { if (live) Hub.muteApp(ev.pkg, Hub.msUntilMidnight()); model?.dismiss(ev.id) }
                Pill("Selamanya") { if (live) Hub.muteApp(ev.pkg, Long.MAX_VALUE); model?.dismiss(ev.id) }
                Pill("Batal") { muting = false }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("Balas", filled = true) {
                    if (live) {
                        if (ev.replyAction != null) {
                            ctx.startActivity(Intent(ctx, ReplyActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("id", ev.id))
                        } else Hub.fire(ev.contentIntent)
                        model?.close()
                    }
                }
                Pill("Tandai dibaca") { if (live) Hub.markRead(ev) else model?.dismiss(ev.id) }
                Pill("Bisukan") { muting = true }
            }
        }
    }
}

@Composable
private fun actionPills(ev: IslandEvent, max: Int) {
    val live = LocalLive.current
    if (ev.actions.isEmpty() && !live) {
        if (ev.cat == Category.CALL) {
            Pill("Tolak", danger = true) { }
            Pill("Terima", accent = true) { }
        }
        return
    }
    ev.actions.take(max).forEach { a ->
        val t = a.title.toString()
        val danger = listOf("tolak", "decline", "akhiri", "end", "hang", "reject").any { t.contains(it, true) }
        val ok = listOf("terima", "answer", "accept", "jawab").any { t.contains(it, true) }
        Pill(t, danger = danger, accent = ok) { Hub.fire(a.actionIntent) }
    }
}

@Composable
private fun CallPanel(ev: IslandEvent) {
    val elapsed by produceState("0:00", ev.id) {
        while (true) {
            val s = ((System.currentTimeMillis() - ev.time) / 1000).coerceAtLeast(0)
            value = "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
            delay(1000)
        }
    }
    Row(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (ev.avatar != null) Avatar(ev, 48.dp)
        else Box(Modifier.size(48.dp).clip(CircleShape).background(GREEN), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Call, null, tint = Color.Black, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f)) {
            T("${ev.app} · $elapsed", 12.5f, SUB, FontWeight.Medium, mono = true)
            T(ev.title, 17f)
        }
        actionPills(ev, 2)
    }
}

@Composable
private fun GenericPanel(ev: IslandEvent) {
    val live = LocalLive.current
    val model = LocalModel.current
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Row(
            Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { openApp(live, ev); model?.close() },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppIcon(ev, 40.dp)
            Column(Modifier.weight(1f)) {
                T("${ev.app}", 12.5f, SUB, FontWeight.Medium)
                T(ev.title, 17f)
            }
            if (ev.short.isNotEmpty()) T(ev.short, 20f, mono = true)
        }
        T(ev.text, 14f, Color.White.copy(alpha = 0.9f), FontWeight.Medium, maxLines = 2)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            actionPills(ev, 2)
            Pill("Buka", filled = true) { openApp(live, ev); model?.close() }
        }
    }
}

@Composable
private fun SystemPanel(ev: IslandEvent) {
    Row(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(52.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            if (ev.sys != null) SysIcon(ev.sys, 30.dp)
        }
        Column {
            T(ev.title, 17f)
            if (ev.value.isNotEmpty()) T(ev.value, 14f, SUB, FontWeight.Medium)
        }
    }
}

private fun mediaPos(ev: IslandEvent): Long {
    val ps = ev.media?.playbackState ?: return 38000L
    val speed = if (ps.state == android.media.session.PlaybackState.STATE_PLAYING) ps.playbackSpeed else 0f
    return (ps.position + (SystemClock.elapsedRealtime() - ps.lastPositionUpdateTime) * speed).toLong().coerceAtLeast(0)
}

private fun mediaDur(ev: IslandEvent): Long =
    ev.media?.metadata?.getLong(android.media.MediaMetadata.METADATA_KEY_DURATION) ?: 215000L

private fun fmtMs(ms: Long): String { val s = ms / 1000; return "${s / 60}:${(s % 60).toString().padStart(2, '0')}" }

@Composable
fun SeekBar(frac: Float, onSeek: (Float) -> Unit) {
    var drag by remember { mutableStateOf<Float?>(null) }
    val f = drag ?: frac
    Box(
        Modifier.fillMaxWidth().height(20.dp)
            .pointerInput(Unit) { detectTapGestures { o -> onSeek((o.x / size.width).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { o -> drag = (o.x / size.width).coerceIn(0f, 1f) },
                    onDragEnd = { drag?.let(onSeek); drag = null },
                    onDragCancel = { drag = null }
                ) { change, _ -> change.consume(); drag = (change.position.x / size.width).coerceIn(0f, 1f) }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.22f)))
        Box(Modifier.fillMaxWidth(f.coerceIn(0.001f, 1f)).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.92f)))
    }
}

@Composable
private fun MediaPanel(ev: IslandEvent) {
    val cfg = LocalCfg.current
    val live = LocalLive.current
    val ctl = ev.media?.transportControls
    var pos by remember { mutableLongStateOf(0L) }
    val dur = mediaDur(ev)
    LaunchedEffect(ev.id, ev.title) { while (true) { pos = mediaPos(ev); delay(400) } }
    LaunchedEffect(ev.title, ev.text, cfg.lyrics) { if (cfg.lyrics && live) Lyrics.load(ev.title, ev.text, dur) }
    val playing = ev.value == "playing" || (!live)
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Cover(ev, 56.dp, false)
            Column(Modifier.weight(1f)) {
                T(ev.title, 17f)
                T(ev.text.ifEmpty { ev.app }, 13.5f, SUB, FontWeight.Medium)
            }
            Equalizer(PINK, playing)
        }
        SeekBar(if (dur > 0) pos.toFloat() / dur else 0f) { f -> ctl?.seekTo((f * dur).toLong()) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            T(fmtMs(pos), 11.5f, SUB, FontWeight.Medium, mono = true)
            T("-" + fmtMs(max(dur - pos, 0L)), 11.5f, SUB, FontWeight.Medium, mono = true)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            CtlBtn(Icons.Rounded.SkipPrevious, 30.dp) { ctl?.skipToPrevious() }
            CtlBtn(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, 38.dp) { if (playing) ctl?.pause() else ctl?.play() }
            CtlBtn(Icons.Rounded.SkipNext, 30.dp) { ctl?.skipToNext() }
        }
        if (cfg.lyrics && Lyrics.has(ev)) {
            val lines = Lyrics.lines(ev)
            val idx = lines.indexOfLast { it.t <= pos }.coerceAtLeast(0)
            Column(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                T(lines.getOrNull(idx)?.s.orEmpty(), 15f, Color.White, maxLines = 1, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                T(lines.getOrNull(idx + 1)?.s.orEmpty(), 13f, SUB, FontWeight.Medium, maxLines = 1, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun CtlBtn(icon: ImageVector, size: Dp, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(size)) }
}
