package com.myisland.app.ui

import android.graphics.ColorMatrixColorFilter
import android.graphics.Shader
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.myisland.app.core.Blob
import com.myisland.app.core.IslandEvent
import com.myisland.app.core.IslandModel
import com.myisland.app.core.PAD_Y
import com.myisland.app.core.Role
import com.myisland.app.core.layout
import com.myisland.app.data.Cfg
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class BlobAnim(startX: Float, startY: Float) {
    val x = Animatable(startX)
    val y = Animatable(startY)
    val w = Animatable(2f)
    val h = Animatable(2f)
    val solid = Animatable(1f)
    val alpha = Animatable(0f)
    val moving: Boolean get() = x.isRunning || y.isRunning || w.isRunning || h.isRunning
}

private val gooCache = HashMap<Int, RenderEffect>()

/** Efek cair: blur lalu ambang alpha, sehingga bentuk yang berdekatan menyatu seperti tetesan. */
@RequiresApi(31)
private fun gooEffect(radius: Float): RenderEffect = gooCache.getOrPut(radius.roundToInt().coerceAtLeast(1)) {
    val r = radius.coerceAtLeast(1f)
    val blur = android.graphics.RenderEffect.createBlurEffect(r, r, Shader.TileMode.DECAL)
    val cm = android.graphics.ColorMatrix(
        floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 20f, -2550f
        )
    )
    val thr = android.graphics.RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(cm))
    android.graphics.RenderEffect.createChainEffect(thr, blur).asComposeRenderEffect()
}

fun shapeRadius(role: Role, w: Float, h: Float, c: Cfg, dp: Float): Float {
    val half = min(w, h) / 2f
    return when (role) {
        Role.ROUND -> half
        Role.PANEL -> min(half, c.pnlRadius * dp)
        else -> min(half, c.capH * c.capScale * dp * c.capRadius / 100f)
    }
}

@Composable
fun rememberReduceMotion(cfg: Cfg): Boolean {
    val ctx = LocalContext.current
    return remember(cfg.reduceMotion) {
        cfg.reduceMotion && Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

private fun squash(a: BlobAnim, sq: Float): Pair<Float, Float> {
    val sx = (1f + (a.w.velocity * 0.00006f - a.h.velocity * 0.00003f) * sq).coerceIn(0.88f, 1.12f)
    val sy = (1f + (a.h.velocity * 0.00006f - a.w.velocity * 0.00003f) * sq).coerceIn(0.88f, 1.12f)
    return sx to sy
}

/**
 * Menggambar seluruh island (kapsul, panel, transisi cair). Dipakai oleh island asli
 * (live = true, model asli) dan oleh preview/simulasi di aplikasi (live = false, model terpisah).
 */
@Composable
fun IslandCanvas(
    model: IslandModel, cfg: Cfg, screenW: Float, sbH: Float,
    showLens: Boolean, live: Boolean, modifier: Modifier = Modifier
) {
    val dp = LocalDensity.current.density
    val lay = model.layout(cfg, screenW, sbH)
    val anims = remember { List(3) { BlobAnim(-1f, 17f) } }
    val reduce = rememberReduceMotion(cfg)

    // ukuran jendela: gabungan keadaan lama dan baru selama transisi, lalu mengecil agar tidak menghalangi sentuhan
    var win by remember { mutableStateOf(lay.winW to lay.winH) }
    LaunchedEffect(lay.geoKey) {
        win = max(win.first, lay.winW) to max(win.second, lay.winH)
        delay(900)
        win = lay.winW to lay.winH
    }

    LaunchedEffect(lay.geoKey, cfg.springKey, reduce) {
        lay.blobs.forEachIndexed { i, b ->
            val a = anims[i]
            val panel = b.role == Role.PANEL
            val damp = if (reduce) 1f else (if (panel) cfg.pnlDamp else cfg.capDamp).coerceIn(0.2f, 1f)
            val k = if (reduce) 1500f else (if (panel) cfg.pnlStiff else cfg.capStiff).coerceIn(80f, 1500f)
            launch { a.x.animateTo(b.x, spring(damp, k)) }
            launch { a.y.animateTo(b.y, spring(damp, k)) }
            launch { a.w.animateTo(b.w, spring(damp, k * 0.8f)) }
            launch { a.h.animateTo(b.h, spring(damp, k * 0.55f)) }
        }
    }

    val liq = max(cfg.capLiquid, cfg.pnlLiquid)
    CompositionLocalProvider(LocalCfg provides cfg, LocalLive provides live, LocalModel provides model) {
        Box(modifier.size(win.first.dp, win.second.dp)) {
            // lapisan bentuk (efek cair hanya aktif saat bergerak, supaya saat diam bentuknya bulat sempurna)
            Box(
                Modifier.fillMaxSize()
                    .graphicsLayer {
                        renderEffect = if (Build.VERSION.SDK_INT >= 31 && !reduce && liq > 0.05f && anims.any { it.moving }) gooEffect(8f * dp * liq) else null
                    }
                    .drawBehind {
                        val cx = size.width / 2f
                        lay.blobs.forEachIndexed { i, b ->
                            val a = anims[i]
                            val w = max(a.w.value, 1f) * dp
                            val h = max(a.h.value, 1f) * dp
                            if (b.role == Role.NONE && w < 5f * dp && h < 5f * dp) return@forEachIndexed
                            val r = shapeRadius(b.role, w, h, cfg, dp)
                            val base = if (b.role == Role.PANEL) cfg.glassTint else cfg.capColor
                            val alpha = if (b.role == Role.PANEL && cfg.glassOn) a.solid.value else 1f
                            val left = cx + a.x.value * dp
                            val top = (PAD_Y + a.y.value) * dp
                            val (sx, sy) = squash(a, if (b.role == Role.PANEL) cfg.pnlSquash else cfg.capSquash)
                            withTransform({ scale(sx, sy, Offset(left + w / 2f, top)) }) {
                                drawRoundRect(base.copy(alpha = alpha), Offset(left, top), Size(w, h), CornerRadius(r, r))
                            }
                        }
                    }
            )
            lay.blobs.forEachIndexed { i, b ->
                key(i) { BlobContent(b, anims[i], cfg, dp, win.first * dp / 2f, showLens, model) }
            }
        }
    }
}

@Composable
private fun BlobContent(b: Blob, a: BlobAnim, cfg: Cfg, dp: Float, cxPx: Float, showLens: Boolean, model: IslandModel) {
    var shownRole by remember { mutableStateOf(Role.NONE) }
    var shownId by remember { mutableStateOf<String?>(null) }
    var lastEv by remember { mutableStateOf<IslandEvent?>(null) }

    // isi memudar saat bentuk berganti, lalu muncul lagi
    LaunchedEffect(b.role, b.ev?.id) {
        if (b.role == shownRole && b.ev?.id == shownId) return@LaunchedEffect
        a.alpha.animateTo(0f, tween(90))
        delay(50)
        shownRole = b.role; shownId = b.ev?.id; lastEv = b.ev
        if (b.role != Role.NONE) a.alpha.animateTo(1f, tween(200))
    }
    // panel: hitam solid saat bergerak, lalu berubah menjadi kaca saat diam
    LaunchedEffect(b.role, cfg.glassOn) {
        if (b.role == Role.PANEL && cfg.glassOn) { delay(480); a.solid.animateTo(0f, tween(260)) } else a.solid.snapTo(1f)
    }
    val ev = if (b.ev?.id == shownId) b.ev else lastEv

    Box(
        Modifier
            .offset { IntOffset((cxPx + a.x.value * dp).roundToInt(), ((PAD_Y + a.y.value) * dp).roundToInt()) }
            .layout { m, _ ->
                val w = (a.w.value * dp).roundToInt().coerceAtLeast(1)
                val h = (a.h.value * dp).roundToInt().coerceAtLeast(1)
                val p = m.measure(Constraints.fixed(w, h))
                layout(w, h) { p.placeRelative(0, 0) }
            }
            // ketuk kapsul = buka panel notifikasi tersebut (panel sendiri ditangani gestur di PanelContent)
            .pointerInput(b.role, ev?.id) {
                if (b.role != Role.PANEL) detectTapGestures { ev?.let { model.openEvent(it.id) } }
            }
            .graphicsLayer {
                val r = shapeRadius(shownRole, size.width, size.height, cfg, dp)
                shape = RoundedCornerShape(CornerSize(r))
                clip = true
                val (sx, sy) = squash(a, if (b.role == Role.PANEL) cfg.pnlSquash else cfg.capSquash)
                scaleX = sx
                scaleY = sy
                transformOrigin = TransformOrigin(0.5f, 0f)
            }
    ) {
        Box(Modifier.wrapContentSize(Alignment.TopCenter, unbounded = true)) {
            Box(Modifier.size(b.w.dp, b.h.dp)) {
                if (shownRole == Role.PANEL && cfg.glassOn) GlassFill(cfg, a)
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = a.alpha.value }) {
                    when (shownRole) {
                        Role.IDLE -> IdleContent(cfg, showLens)
                        Role.LENS -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { if (showLens) Lens() }
                        Role.ROUND -> if (ev != null) RoundContent(ev)
                        Role.LONG -> if (ev != null) LongContent(ev, showLens, cfg.capScale)
                        Role.PANEL -> if (ev != null) PanelContent(ev)
                        else -> {}
                    }
                }
            }
        }
    }
}

/** Panel liquid glass: tint transparan, kilau refleksi, dan tepi bercahaya. Blur latar diatur lewat jendela (Android 12+). */
@Composable
private fun GlassFill(c: Cfg, a: BlobAnim) {
    val refl = (c.glassReflect * 2f).coerceIn(0f, 2f)
    val bord = (c.glassBorder * 2f).coerceIn(0f, 2f)
    Box(
        Modifier.fillMaxSize()
            .graphicsLayer { alpha = 1f - a.solid.value }
            .background(Brush.linearGradient(listOf(c.glassTint.copy(alpha = c.glassAlpha), c.glassTint.copy(alpha = c.glassAlpha * 0.82f))))
            .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.20f * refl), Color.Transparent, Color.White.copy(alpha = 0.06f * refl))))
            .border(
                1.dp,
                Brush.linearGradient(listOf(Color.White.copy(alpha = (0.5f * bord).coerceAtMost(1f)), Color.White.copy(alpha = 0.04f), Color.White.copy(alpha = (0.25f * bord).coerceAtMost(1f)))),
                RoundedCornerShape(c.pnlRadius.dp)
            )
    )
}
