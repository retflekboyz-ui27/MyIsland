package com.example.ui.preview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.IslandDisplayMode
import com.example.core.model.IslandNotification
import com.example.core.model.IslandSlotState
import com.example.core.model.MediaPlaybackState
import com.example.core.model.NotificationActionSpec
import com.example.core.model.NotificationCategory
import com.example.core.model.SlotKey
import com.example.core.model.SystemEventType
import com.example.core.model.SystemIslandEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SimPresetItem(
  val id: String,
  val label: String,
  val category: NotificationCategory,
  val accentArgb: Long,
  val notification: IslandNotification,
  val media: MediaPlaybackState? = null,
)

data class SimComboPreset(
  val id: String,
  val title: String,
  val leftId: String?,
  val centerId: String?,
  val rightId: String?,
)

data class SimulatorUiState(
  val mode: IslandDisplayMode = IslandDisplayMode.CAPSULE,
  val selectedSlot: SlotKey = SlotKey.CENTER,
  val selectedCategory: NotificationCategory = NotificationCategory.CHAT,
  val leftItemId: String? = "senter",
  val centerItemId: String? = "call_discord",
  val rightItemId: String? = "music_glow",
  val mutedSimIds: Set<String> = emptySet(),
  val mediaPlaying: Boolean = true,
  val mediaPosMs: Long = 80_000L,
  val autoPlay: Boolean = false,
  val slotState: IslandSlotState = IslandSlotState(),
  val systemEvent: SystemIslandEvent? = null,
  val isSystemEventExpanded: Boolean = false,
  val statusCaption: String = "",
)

/**
 * Strictly isolated simulation ViewModel. Never reads or mutates DynamicIslandEngine or the live overlay.
 */
class SimulatorViewModel : ViewModel() {

  val catalog: List<SimPresetItem> = buildCatalog()

  val combos: List<SimComboPreset> =
    listOf(
      SimComboPreset("c1", "Senter · Discord · Musik", "senter", "call_discord", "music_glow"),
      SimComboPreset("c2", "Timer · WhatsApp · Telegram", "timer", "call_wa", "chat_tg"),
      SimComboPreset("c3", "Ojek · Navigasi · SMS", "ojek", "navigasi", "chat_sms"),
      SimComboPreset("c4", "Kebugaran · Musik · Dompet", "kebugaran", "music_glow", "dompet"),
      SimComboPreset("c5", "Chat · Telepon · Chat", "chat_dc", "call_tg", "chat_wa"),
      SimComboPreset("c6", "Kalender · Skor · Kurir", "kalender", "skor", "kurir"),
    )

  private val catalogMap = catalog.associateBy { it.id }

  private val _uiState = MutableStateFlow(SimulatorUiState())
  val uiState: StateFlow<SimulatorUiState> = _uiState.asStateFlow()

  private var autoPlayJob: Job? = null
  private var simSysEventJob: Job? = null

  init {
    rebuildSlotState()
  }

  fun setMode(mode: IslandDisplayMode) {
    stopAutoPlay()
    applyMode(mode)
  }

  private fun applyMode(mode: IslandDisplayMode) {
    _uiState.update { cur ->
      var nextSel = cur.selectedSlot
      var leftId = cur.leftItemId
      var centerId = cur.centerItemId
      var rightId = cur.rightItemId
      var resolvedMode = mode

      if (resolvedMode == IslandDisplayMode.EXPANDED) {
        if (idAt(cur, nextSel) == null) {
          nextSel =
            listOf(SlotKey.CENTER, SlotKey.LEFT, SlotKey.RIGHT)
              .firstOrNull { idAt(cur, it) != null } ?: SlotKey.CENTER
          if (idAt(cur, nextSel) == null) resolvedMode = IslandDisplayMode.CAPSULE
        }
      } else if (cur.mode == IslandDisplayMode.EXPANDED && resolvedMode != IslandDisplayMode.EXPANDED) {
        // Apply PRD swap rule: opened item moves to CENTER, previous CENTER moves to vacated slot
        if (nextSel != SlotKey.CENTER && idAt(cur, nextSel) != null) {
          val prevCenter = centerId
          centerId = idAt(cur, nextSel)
          if (nextSel == SlotKey.LEFT) leftId = prevCenter else rightId = prevCenter
          nextSel = SlotKey.CENTER
        }
      }

      cur.copy(
        mode = resolvedMode,
        selectedSlot = nextSel,
        leftItemId = leftId,
        centerItemId = centerId,
        rightItemId = rightId,
      )
    }
    rebuildSlotState()
  }

  fun selectSlot(slot: SlotKey) {
    stopAutoPlay()
    _uiState.update { it.copy(selectedSlot = slot) }
    if (_uiState.value.mode == IslandDisplayMode.EXPANDED) {
      applyMode(IslandDisplayMode.EXPANDED)
    } else {
      rebuildSlotState()
    }
  }

  fun selectCategory(category: NotificationCategory) {
    _uiState.update { it.copy(selectedCategory = category) }
  }

  fun assignItemToSelectedSlot(itemId: String?) {
    stopAutoPlay()
    _uiState.update { cur ->
      val nextMode =
        if (cur.mode == IslandDisplayMode.IDLE && itemId != null) IslandDisplayMode.CAPSULE
        else cur.mode
      when (cur.selectedSlot) {
        SlotKey.LEFT -> cur.copy(leftItemId = itemId, mode = nextMode)
        SlotKey.CENTER -> cur.copy(centerItemId = itemId, mode = nextMode)
        SlotKey.RIGHT -> cur.copy(rightItemId = itemId, mode = nextMode)
      }
    }
    rebuildSlotState()
  }

  fun applyCombo(combo: SimComboPreset) {
    stopAutoPlay()
    _uiState.update {
      it.copy(
        leftItemId = combo.leftId,
        centerItemId = combo.centerId,
        rightItemId = combo.rightId,
        selectedSlot = SlotKey.CENTER,
        mode = IslandDisplayMode.CAPSULE,
      )
    }
    rebuildSlotState()
  }

  fun openSlotFromIsland(slot: SlotKey) {
    stopAutoPlay()
    _uiState.update { it.copy(selectedSlot = slot) }
    applyMode(IslandDisplayMode.EXPANDED)
  }

  fun openIdleWidgetFromIsland() {
    stopAutoPlay()
    _uiState.update { cur ->
      cur.copy(
        slotState = cur.slotState.copy(isIdleWidgetExpanded = !cur.slotState.isIdleWidgetExpanded)
      )
    }
  }

  fun switchNextSlotFromIsland() {
    stopAutoPlay()
    _uiState.update { cur ->
      val occupied =
        listOf(SlotKey.CENTER, SlotKey.RIGHT, SlotKey.LEFT).filter { idAt(cur, it) != null }
      if (occupied.size <= 1) return@update cur
      val idx = occupied.indexOf(cur.selectedSlot)
      val nextSlot = occupied[(idx + 1) % occupied.size]
      cur.copy(selectedSlot = nextSlot)
    }
    rebuildSlotState()
  }

  fun closeExpandedFromIsland() {
    stopAutoPlay()
    if (_uiState.value.slotState.isIdleWidgetExpanded) {
      _uiState.update { cur ->
        cur.copy(slotState = cur.slotState.copy(isIdleWidgetExpanded = false))
      }
      return
    }
    applyMode(IslandDisplayMode.CAPSULE)
  }

  fun dismissSlot(slot: SlotKey) {
    stopAutoPlay()
    _uiState.update { cur ->
      when (slot) {
        SlotKey.LEFT -> cur.copy(leftItemId = null)
        SlotKey.CENTER -> cur.copy(centerItemId = null)
        SlotKey.RIGHT -> cur.copy(rightItemId = null)
      }
    }
    applyMode(IslandDisplayMode.CAPSULE)
  }

  fun toggleMuteForSlot(slot: SlotKey) {
    stopAutoPlay()
    val id = idAt(_uiState.value, slot) ?: return
    _uiState.update { cur ->
      val nextMuted =
        if (id in cur.mutedSimIds) cur.mutedSimIds - id else cur.mutedSimIds + id
      cur.copy(mutedSimIds = nextMuted)
    }
    rebuildSlotState()
  }

  fun toggleSimPlayPause() {
    _uiState.update { it.copy(mediaPlaying = !it.mediaPlaying) }
    rebuildSlotState()
  }

  fun seekSimMedia(posMs: Long) {
    _uiState.update { it.copy(mediaPosMs = posMs) }
    rebuildSlotState()
  }

  fun triggerSystemEvent(type: SystemEventType, autoExpand: Boolean = true, durationSeconds: Int = 3) {
    stopAutoPlay()
    val sample =
      when (type) {
        SystemEventType.CHARGING ->
          SystemIslandEvent(
            id = "sim_charge_${System.currentTimeMillis()}",
            type = SystemEventType.CHARGING,
            title = "Mengisi Daya",
            subtitle = "Pengisian Cepat 45W",
            badgeText = "85%",
            isActiveState = true,
            accentColorArgb = 0xFF30D158L,
            progressPercent = 85,
          )
        SystemEventType.UNLOCK ->
          SystemIslandEvent(
            id = "sim_unlock_${System.currentTimeMillis()}",
            type = SystemEventType.UNLOCK,
            title = "Layar Terbuka",
            subtitle = "Keamanan perangkat terverifikasi",
            badgeText = "Terbuka",
            isActiveState = true,
            accentColorArgb = 0xFF30D158L,
          )
        SystemEventType.WIFI ->
          SystemIslandEvent(
            id = "sim_wifi_${System.currentTimeMillis()}",
            type = SystemEventType.WIFI,
            title = "Wi-Fi",
            subtitle = "Jaringan nirkabel aktif",
            badgeText = "Aktif",
            isActiveState = true,
            accentColorArgb = 0xFF0A84FFL,
          )
        SystemEventType.HOTSPOT ->
          SystemIslandEvent(
            id = "sim_hotspot_${System.currentTimeMillis()}",
            type = SystemEventType.HOTSPOT,
            title = "Hotspot Pribadi",
            subtitle = "Berbagi koneksi aktif",
            badgeText = "Aktif",
            isActiveState = true,
            accentColorArgb = 0xFF30D158L,
          )
        SystemEventType.DND ->
          SystemIslandEvent(
            id = "sim_dnd_${System.currentTimeMillis()}",
            type = SystemEventType.DND,
            title = "Jangan Ganggu",
            subtitle = "Notifikasi hening aktif",
            badgeText = "Aktif",
            isActiveState = true,
            accentColorArgb = 0xFF8E7CFFL,
          )
        SystemEventType.AIRPLANE ->
          SystemIslandEvent(
            id = "sim_airplane_${System.currentTimeMillis()}",
            type = SystemEventType.AIRPLANE,
            title = "Mode Pesawat",
            subtitle = "Semua koneksi radio nonaktif",
            badgeText = "Aktif",
            isActiveState = true,
            accentColorArgb = 0xFFFF9F0AL,
          )
        SystemEventType.RINGER ->
          SystemIslandEvent(
            id = "sim_ringer_${System.currentTimeMillis()}",
            type = SystemEventType.RINGER,
            title = "Mode Dering",
            subtitle = "Semua nada dering dibisukan",
            badgeText = "Senyap",
            isActiveState = true,
            accentColorArgb = 0xFFFF453AL,
          )
      }
    _uiState.update {
      it.copy(
        systemEvent = sample,
        isSystemEventExpanded = autoExpand,
        mode = if (it.mode == IslandDisplayMode.EXPANDED) IslandDisplayMode.CAPSULE else it.mode,
      )
    }
    rebuildSlotState()
    simSysEventJob?.cancel()
    simSysEventJob =
      viewModelScope.launch {
        delay(durationSeconds.coerceIn(2, 8) * 1000L)
        dismissSystemEventFromIsland()
      }
  }

  fun openSystemEventFromIsland() {
    if (_uiState.value.systemEvent == null) return
    _uiState.update { it.copy(isSystemEventExpanded = true) }
    rebuildSlotState()
  }

  fun dismissSystemEventFromIsland() {
    simSysEventJob?.cancel()
    _uiState.update { it.copy(systemEvent = null, isSystemEventExpanded = false) }
    rebuildSlotState()
  }

  fun toggleAutoPlay(enabled: Boolean) {
    if (!enabled) {
      stopAutoPlay()
      return
    }
    _uiState.update { it.copy(autoPlay = true) }
    autoPlayJob?.cancel()
    autoPlayJob =
      viewModelScope.launch {
        var comboIdx = 0
        while (true) {
          val c = combos[comboIdx % combos.size]
          _uiState.update {
            it.copy(
              leftItemId = c.leftId,
              centerItemId = c.centerId,
              rightItemId = c.rightId,
              selectedSlot = SlotKey.CENTER,
              mode = IslandDisplayMode.CAPSULE,
            )
          }
          rebuildSlotState()
          delay(2_000L)

          _uiState.update { it.copy(selectedSlot = SlotKey.LEFT) }
          applyMode(IslandDisplayMode.EXPANDED)
          delay(2_400L)

          applyMode(IslandDisplayMode.CAPSULE)
          delay(700L)

          _uiState.update { it.copy(selectedSlot = SlotKey.RIGHT) }
          applyMode(IslandDisplayMode.EXPANDED)
          delay(2_400L)

          applyMode(IslandDisplayMode.CAPSULE)
          delay(700L)

          applyMode(IslandDisplayMode.IDLE)
          delay(900L)
          comboIdx++
        }
      }
  }

  private fun stopAutoPlay() {
    autoPlayJob?.cancel()
    autoPlayJob = null
    if (_uiState.value.autoPlay) {
      _uiState.update { it.copy(autoPlay = false) }
    }
  }

  private fun idAt(s: SimulatorUiState, slot: SlotKey): String? =
    when (slot) {
      SlotKey.LEFT -> s.leftItemId
      SlotKey.CENTER -> s.centerItemId
      SlotKey.RIGHT -> s.rightItemId
    }

  private fun rebuildSlotState() {
    _uiState.update { cur ->
      fun resolve(id: String?): IslandNotification? {
        val base = id?.let { catalogMap[it]?.notification } ?: return null
        return base.copy(isMuted = id in cur.mutedSimIds)
      }

      val isIdle = cur.mode == IslandDisplayMode.IDLE
      val left = if (isIdle) null else resolve(cur.leftItemId)
      val center = if (isIdle) null else resolve(cur.centerItemId)
      val right = if (isIdle) null else resolve(cur.rightItemId)

      val mediaSlot =
        when {
          isIdle -> null
          cur.centerItemId == "music_glow" -> SlotKey.CENTER
          cur.leftItemId == "music_glow" -> SlotKey.LEFT
          cur.rightItemId == "music_glow" -> SlotKey.RIGHT
          else -> null
        }

      val mediaObj =
        mediaSlot?.let {
          catalogMap["music_glow"]?.media?.copy(
            isPlaying = cur.mediaPlaying,
            positionMs = cur.mediaPosMs,
          )
        }

      val expandedSlot =
        if (cur.mode == IslandDisplayMode.EXPANDED) cur.selectedSlot else null

      val caption =
        when {
          cur.systemEvent != null -> "${cur.systemEvent.title} · ${cur.systemEvent.badgeText}"
          cur.mode == IslandDisplayMode.IDLE -> "Idle"
          cur.mode == IslandDisplayMode.EXPANDED ->
            "${resolve(idAt(cur, cur.selectedSlot))?.title ?: "-"} · Panel"
          else ->
            "${left?.appName ?: "—"} · ${center?.appName ?: "—"} · ${right?.appName ?: "—"}"
        }

      cur.copy(
        slotState =
          IslandSlotState(
            left = left,
            center = center,
            right = right,
            expandedSlot = expandedSlot,
            systemEvent = cur.systemEvent,
            isSystemEventExpanded = cur.isSystemEventExpanded,
            activeMedia = mediaObj,
            mediaSlotKey = mediaSlot,
          ),
        statusCaption = caption,
      )
    }
  }

  private fun buildCatalog(): List<SimPresetItem> {
    fun sim(
      id: String,
      label: String,
      appName: String,
      cat: NotificationCategory,
      title: String,
      text: String,
      shortVal: String,
      initials: String,
      accent: Long,
      ongoingCall: Boolean = false,
      incomingCall: Boolean = false,
      progress: Int? = null,
      extraActions: List<NotificationActionSpec> = emptyList(),
    ) =
      SimPresetItem(
        id = id,
        label = label,
        category = cat,
        accentArgb = accent,
        notification =
          IslandNotification(
            key = "sim_$id",
            packageName = "sim.$id",
            appName = appName,
            category = cat,
            title = title,
            text = text,
            shortValue = shortVal,
            initials = initials,
            accentColorArgb = accent,
            isOngoingCall = ongoingCall,
            isIncomingCall = incomingCall,
            isSimulation = true,
            progressPercent = progress,
            extraActions = extraActions,
          ),
      )

    return listOf(
      // PANGGILAN
      sim("call_in", "Panggilan masuk", "Telepon", NotificationCategory.CALL, "Tania Castillo", "Seluler", "0:07", "TC", 0xFF30D158L, incomingCall = true, callActionsSim = true),
      sim("call_discord", "Panggilan Discord", "Discord", NotificationCategory.CALL, "Tim Roblox", "Obrolan suara", "0:42", "TR", 0xFF7B86FFL, ongoingCall = true),
      sim("call_wa", "Panggilan WhatsApp", "WhatsApp", NotificationCategory.CALL, "Mama", "Panggilan WhatsApp", "1:15", "MA", 0xFF25D366L, ongoingCall = true),
      sim("call_tg", "Panggilan Telegram", "Telegram", NotificationCategory.CALL, "Sinta", "Panggilan suara", "0:28", "SN", 0xFF29A9EBL, ongoingCall = true),

      // CHAT
      sim("chat_wa", "WhatsApp", "WhatsApp", NotificationCategory.CHAT, "Rina Safitri", "Udah sampai? Aku udah di depan ya, tadi macet banget di jalan.", "", "RS", 0xFF25D366L),
      sim("chat_tg", "Telegram", "Telegram", NotificationCategory.CHAT, "Dev Roblox ID", "Update terbaru map udah aku push, coba cek bagian lobby dulu.", "", "DR", 0xFF29A9EBL),
      sim("chat_dc", "Discord", "Discord", NotificationCategory.CHAT, "Bagas", "Jadi push rank malam ini? Yang lain udah masuk voice.", "", "BG", 0xFF7B86FFL),
      sim("chat_sms", "SMS", "Pesan", NotificationCategory.CHAT, "+62 812-3456", "Kode verifikasi kamu 482913. Jangan bagikan kode ini.", "", "#", 0xFF0A84FFL),
      sim("chat_ig", "Instagram", "Instagram", NotificationCategory.CHAT, "nadya.mp3", "Membalas ceritamu: Lagunya enak banget, judulnya apa?", "", "NM", 0xFFFF5FA2L),
      sim("chat_mail", "Email", "Email", NotificationCategory.CHAT, "Tim Dukungan", "Pesanan #2041 sudah dikirim. Estimasi tiba besok 14.00.", "", "TD", 0xFFEA4335L),

      // MUSIK
      SimPresetItem(
        id = "music_glow",
        label = "Musik",
        category = NotificationCategory.MEDIA,
        accentArgb = 0xFFFF6A8AL,
        notification =
          IslandNotification(
            key = "__active_media_session__",
            packageName = "sim.music",
            appName = "Musik",
            category = NotificationCategory.MEDIA,
            title = "Glow",
            text = "Echo",
            shortValue = "Playing",
            initials = "GL",
            accentColorArgb = 0xFFFF6A8AL,
            isSimulation = true,
          ),
        media =
          run {
            val sampleLrc =
              """
              [01:12.00]City lights are fading in the rain
              [01:17.50]Neon shadows dancing on the glass
              [01:20.00]Every echo pulls me back to you
              [01:26.00]Floating weightless through the midnight blue
              [01:32.00]Hold the rhythm till the morning comes
              """.trimIndent()
            com.example.core.model.MediaPlaybackState(
              id = "sim_media",
              packageName = "sim.music",
              appName = "Musik",
              title = "Glow",
              artist = "Echo",
              dominantColorArgb = 0xFFFF6A8AL,
              secondaryColorArgb = 0xFF9B5CFFL,
              isPlaying = true,
              positionMs = 80_000L,
              durationMs = 215_000L,
              outputDeviceName = "Buds Pro",
              lyricsText = sampleLrc,
              lyricsLines = com.example.core.model.LyricsParser.parse(sampleLrc),
              isSimulation = true,
            )
          },
      ),

      // AKTIVITAS
      sim("timer", "Timer", "Jam", NotificationCategory.ACTIVITY, "Timer", "Sisa waktu berjalan", "0:21", "TM", 0xFFFF9F0AL, extraActions = listOf(NotificationActionSpec("Jeda"), NotificationActionSpec("Batal"))),
      sim("navigasi", "Navigasi", "Maps", NotificationCategory.ACTIVITY, "900 ft · Page St", "Belok kanan dalam 900 kaki · Tiba 14.32", "900 ft", "NV", 0xFF30D158L),
      sim("ojek", "Ojek / Taksi", "Gojek", NotificationCategory.ACTIVITY, "Driver tiba 3 menit", "Budi · B 1234 XY · Avanza putih", "3 mnt", "GJ", 0xFF30D158L, progress = 62),
      sim("skor", "Skor Langsung", "Live Score", NotificationCategory.ACTIVITY, "Rafi vs Dion", "Set 2 · 1 — Pertandingan langsung", "30:30", "LS", 0xFFFFD60AL),
      sim("kebugaran", "Kebugaran", "Health", NotificationCategory.ACTIVITY, "27 hari beruntun", "4.235 langkah · 1,7 L air", "76%", "KB", 0xFFFF453AL, progress = 76),
      sim("senter", "Senter", "Senter", NotificationCategory.ACTIVITY, "Senter Menyala", "Aktif selama 3 menit", "On", "SN", 0xFFFFD60AL, progress = 70),
      sim("alarm", "Alarm", "Alarm", NotificationCategory.ACTIVITY, "Bangun pagi", "Alarm berbunyi pukul 06.30", "06.30", "AL", 0xFFFF9F0AL, extraActions = listOf(NotificationActionSpec("Tunda 10 mnt"), NotificationActionSpec("Matikan"))),

      // INFO
      sim("dompet", "Dompet Digital", "Dompet", NotificationCategory.INFO, "Warung Kopi Senja", "Pengeluaran bulan ini Rp 1.240.000", "48 rb", "DP", 0xFF6355F5L),
      sim("kalender", "Kalender", "Kalender", NotificationCategory.INFO, "Rapat desain", "10 menit lagi · Ruang 3", "10 mnt", "KL", 0xFFFF453AL),
      sim("kurir", "Paket Kurir", "Kurir", NotificationCategory.INFO, "Paket kamu tiba", "Kurir Andi · di depan rumah", "Tiba", "PK", 0xFFFFD60AL),
      sim("cuaca", "Indeks UV", "Cuaca", NotificationCategory.INFO, "UV 12 Tinggi", "Suhu saat ini 32°C · Cerah", "UV 12", "UV", 0xFFFFD60AL),
    )
  }

  private fun sim(
    id: String,
    label: String,
    appName: String,
    cat: NotificationCategory,
    title: String,
    text: String,
    shortVal: String,
    initials: String,
    accent: Long,
    ongoingCall: Boolean = false,
    incomingCall: Boolean = false,
    callActionsSim: Boolean = false,
  ): SimPresetItem =
    SimPresetItem(
      id = id,
      label = label,
      category = cat,
      accentArgb = accent,
      notification =
        IslandNotification(
          key = "sim_$id",
          packageName = "sim.$id",
          appName = appName,
          category = cat,
          title = title,
          text = text,
          shortValue = shortVal,
          initials = initials,
          accentColorArgb = accent,
          isOngoingCall = ongoingCall,
          isIncomingCall = incomingCall,
          isSimulation = true,
          callAcceptAction = if (callActionsSim) NotificationActionSpec("Terima", isCallAccept = true) else null,
          callRejectAction = if (callActionsSim) NotificationActionSpec("Tolak", isCallReject = true) else null,
        ),
    )
}
