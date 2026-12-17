package com.myisland.app.core

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.myisland.app.data.Cfg
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Sumber kebenaran tunggal untuk isi island: daftar event, tiga slot (kiri, tengah, kanan),
 * dan notifikasi yang sedang dibuka sebagai panel. Island asli dan simulasi di aplikasi
 * memakai kelas ini dengan instance TERPISAH, sehingga simulasi tidak pernah masuk ke island asli.
 */
class IslandModel(
    private val scope: CoroutineScope,
    private val autoExpire: Boolean = true,
    private val cfg: () -> Cfg
) {
    var events by mutableStateOf(listOf<IslandEvent>()); private set
    var slotL by mutableStateOf<String?>(null); private set
    var slotC by mutableStateOf<String?>(null); private set
    var slotR by mutableStateOf<String?>(null); private set
    var openId by mutableStateOf<String?>(null); private set

    // indeks "bentuk" (blob) untuk tiap slot; ikut berpindah saat posisi ditukar
    var posL by mutableIntStateOf(0); private set
    var posC by mutableIntStateOf(1); private set
    var posR by mutableIntStateOf(2); private set

    private val dismissedSig = HashMap<String, Int>()
    private val expireJobs = HashMap<String, Job>()
    private var closeJob: Job? = null

    fun slot(k: Char): String? = when (k) { 'L' -> slotL; 'C' -> slotC; else -> slotR }
    private fun setSlot(k: Char, v: String?) { when (k) { 'L' -> slotL = v; 'C' -> slotC = v; else -> slotR = v } }
    fun pos(k: Char): Int = when (k) { 'L' -> posL; 'C' -> posC; else -> posR }
    private fun setPos(k: Char, v: Int) { when (k) { 'L' -> posL = v; 'C' -> posC = v; else -> posR = v } }
    fun event(id: String?): IslandEvent? = if (id == null) null else events.firstOrNull { it.id == id }
    fun eventAt(k: Char): IslandEvent? = event(slot(k))
    fun keyOf(id: String?): Char? = when {
        id == null -> null
        id == slotL -> 'L'
        id == slotC -> 'C'
        id == slotR -> 'R'
        else -> null
    }

    fun post(e: IslandEvent) {
        if (e.sig != 0 && dismissedSig[e.id] == e.sig) return
        dismissedSig.remove(e.id)
        val exists = events.any { it.id == e.id }
        events = if (exists) events.map { if (it.id == e.id) e.copy(time = it.time) else it } else events + e
        if (keyOf(e.id) == null) place(e)
        scheduleExpire(e)
    }

    private fun place(e: IslandEvent) {
        val c = eventAt('C')
        // panggilan dan media diprioritaskan di tengah
        if (e.priority >= 2 && (c == null || c.priority < e.priority)) {
            val old = slotC
            slotC = e.id
            if (old != null) {
                val f = listOf('L', 'R').firstOrNull { slot(it) == null }
                if (f != null) setSlot(f, old)
            }
            return
        }
        val free = listOf('C', 'L', 'R').firstOrNull { slot(it) == null }
        if (free != null) { setSlot(free, e.id); return }
        val victim = listOf('L', 'R', 'C').mapNotNull { k -> eventAt(k)?.let { k to it } }
            .minWithOrNull(compareBy<Pair<Char, IslandEvent>>({ it.second.priority }, { it.second.time }))
        if (victim != null && e.priority >= victim.second.priority && victim.second.id != openId) {
            setSlot(victim.first, e.id)
        }
    }

    fun remove(id: String) {
        expireJobs.remove(id)?.cancel()
        if (events.none { it.id == id }) return
        events = events.filterNot { it.id == id }
        for (k in "LCR") if (slot(k) == id) setSlot(k, null)
        if (openId == id) { openId = null; closeJob?.cancel() }
        refill()
    }

    fun dismiss(id: String) {
        event(id)?.let { if (it.sig != 0) dismissedSig[id] = it.sig }
        remove(id)
    }

    fun clear() {
        expireJobs.values.forEach { it.cancel() }; expireJobs.clear()
        closeJob?.cancel()
        events = emptyList(); slotL = null; slotC = null; slotR = null; openId = null
    }

    private fun refill() {
        val inSlots = listOfNotNull(slotL, slotC, slotR).toSet()
        val rest = events.filter { it.id !in inSlots }
            .sortedWith(compareByDescending<IslandEvent> { it.priority }.thenByDescending { it.time })
        var i = 0
        for (k in listOf('C', 'L', 'R')) {
            if (slot(k) == null && i < rest.size) { setSlot(k, rest[i].id); i++ }
        }
    }

    // ---- panel ----
    fun openKey(k: Char) { slot(k)?.let { openEvent(it) } }

    fun openEvent(id: String) {
        if (events.none { it.id == id }) return
        openId = id
        closeJob?.cancel()
        val sec = cfg().autoCloseSec
        if (sec > 0) closeJob = scope.launch { delay(sec * 1000L); if (openId == id) close() }
    }

    /** Menutup panel. Notifikasi yang tadi dibuka pindah ke tengah. */
    fun close() {
        val id = openId ?: return
        closeJob?.cancel()
        val k = keyOf(id)
        if (k != null && k != 'C') swapWithC(k)
        openId = null
    }

    private fun swapWithC(k: Char) {
        val a = slot(k); val c = slotC
        setSlot(k, c); slotC = a
        val pa = pos(k); setPos(k, posC); posC = pa
    }

    /** Beralih ke notifikasi berikutnya saat panel terbuka. */
    fun next() {
        val ids = listOfNotNull(slotL, slotC, slotR)
        if (ids.size < 2) return
        val i = ids.indexOf(openId)
        openEvent(ids[(i + 1) % ids.size])
    }

    private fun scheduleExpire(e: IslandEvent) {
        expireJobs.remove(e.id)?.cancel()
        if (e.persistent || !autoExpire && e.cat != Category.SYSTEM) return
        val ms = if (e.cat == Category.SYSTEM) 2600L else cfg().expireSec * 1000L
        if (ms <= 0) return
        expireJobs[e.id] = scope.launch {
            delay(ms)
            while (openId == e.id) delay(500)
            if (e.cat == Category.SYSTEM) remove(e.id) else dismiss(e.id)
        }
    }
}
