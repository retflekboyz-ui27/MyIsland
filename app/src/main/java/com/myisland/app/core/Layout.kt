package com.myisland.app.core

import com.myisland.app.data.Cfg
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class Role { NONE, IDLE, LENS, ROUND, LONG, PANEL }

/** Satu bentuk di island. x dihitung dari tengah (kiri = negatif), y dari atas kapsul, semua dalam dp. */
data class Blob(val role: Role, val key: Char, val ev: IslandEvent?, val x: Float, val y: Float, val w: Float, val h: Float)

data class Lay(val blobs: List<Blob>, val winW: Float, val winH: Float) {
    val geoKey: Int get() = blobs.map { listOf(it.role.ordinal.toFloat(), it.x, it.y, it.w, it.h) }.hashCode()
}

const val PAD_X = 14f
const val PAD_Y = 12f

fun capWidth(ev: IslandEvent): Float = max(118f, 2f * max(34f, ev.rightW + 6f) + 44f)

fun idleWidth(c: Cfg): Float = when (c.idleWidget) {
    "battery" -> 150f
    "text" -> min(260f, 56f + c.idleText.length * 14f)
    else -> 150f
}

fun panelHeight(ev: IslandEvent, c: Cfg): Float = when (ev.cat) {
    Category.CHAT -> 172f
    Category.CALL -> 100f
    Category.MEDIA -> if (c.lyrics && Lyrics.has(ev)) 276f else 200f
    Category.SYSTEM -> 92f
    else -> 132f
}

/** Posisi baris kapsul. Tengah selalu 1 panjang; sisanya paling banyak 1 bulat saat satu panel dibuka. */
private fun IslandModel.row(open: Char?): Triple<Char?, Char?, Char?> {
    fun has(k: Char) = slot(k) != null
    if (open == null) return Triple('C', if (has('L')) 'L' else null, if (has('R')) 'R' else null)
    if (open != 'C') return Triple('C', if (open == 'R' && has('L')) 'L' else null, if (open == 'L' && has('R')) 'R' else null)
    val p: Char? = if (has('L')) 'L' else if (has('R')) 'R' else null
    return Triple(p, null, if (p == 'L' && has('R')) 'R' else null)
}

fun IslandModel.layout(c: Cfg, screenW: Float, sbH: Float): Lay {
    val s = c.capScale
    val capH = c.capH * s
    val gap = c.capGap * s
    val maxW = screenW - 20f
    val out = arrayOfNulls<Blob>(3)
    fun put(k: Char, role: Role, x: Float, y: Float, w: Float, h: Float) {
        out[pos(k)] = Blob(role, k, eventAt(k), x, y, w, h)
    }
    var hx = -1f
    var hy = capH / 2f - 1f
    val open = keyOf(openId)
    var rowSpec: Triple<Char?, Char?, Char?>? = null

    if (events.isEmpty()) {
        if (c.idleMode == "widget") {
            val iw = idleWidth(c) * s
            put('C', Role.IDLE, -iw / 2f, 0f, iw, capH)
        }
    } else {
        val ev = if (open != null) eventAt(open) else null
        if (open != null && ev != null) {
            val pw = min(screenW * c.pnlWPct / 100f, c.pnlMaxW)
            val ph = panelHeight(ev, c)
            val py = (sbH + c.pnlGap + c.pnlY) - ((sbH - capH) / 2f + c.capY)
            val px = c.pnlX - c.capX - pw / 2f
            put(open, Role.PANEL, px, py, pw, ph)
            hx = px + pw / 2f - 1f
            hy = py + ph / 2f - 1f
            if (c.keepRow) rowSpec = row(open)
        } else {
            rowSpec = row(null)
        }
    }

    val spec = rowSpec
    if (spec != null) {
        val longKey = spec.first
        val roundL = spec.second
        val roundR = spec.third
        var cw = 66f * s
        if (longKey != null) {
            val lev = eventAt(longKey)
            cw = if (lev != null) min(capWidth(lev) * s, maxW - 2f * (capH + gap)) else 66f * s
            put(longKey, if (lev != null) Role.LONG else Role.LENS, -cw / 2f, 0f, cw, capH)
        }
        if (roundL != null) put(roundL, Role.ROUND, -cw / 2f - gap - capH, 0f, capH, capH)
        if (roundR != null) put(roundR, Role.ROUND, cw / 2f + gap, 0f, capH, capH)
    }

    for (k in "LCR") if (out[pos(k)] == null) out[pos(k)] = Blob(Role.NONE, k, null, hx, hy, 2f, 2f)

    var half = 20f
    var bottom = capH
    val list = out.map { it!! }
    for (b in list) if (b.role != Role.NONE) {
        half = max(half, max(abs(b.x), abs(b.x + b.w)))
        bottom = max(bottom, b.y + b.h)
    }
    return Lay(list, 2f * (half + PAD_X), bottom + 2f * PAD_Y)
}
