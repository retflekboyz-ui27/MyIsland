package com.example.service.slot

import com.example.core.model.ExpandedCapsuleBehavior
import com.example.core.model.IslandNotification
import com.example.core.model.IslandSettings
import com.example.core.model.IslandSlotState
import com.example.core.model.MediaPlaybackState
import com.example.core.model.NotificationCategory
import com.example.core.model.SlotKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VisibleCapsuleRow(
  val longSlot: SlotKey?,
  val leftRoundSlot: SlotKey?,
  val rightRoundSlot: SlotKey?,
)

class SlotManager {

  private val _slotState = MutableStateFlow(IslandSlotState())
  val slotState: StateFlow<IslandSlotState> = _slotState.asStateFlow()

  private var settings: IslandSettings = IslandSettings()
  private var activeItems: LinkedHashMap<String, IslandNotification> = linkedMapOf()
  private var currentMedia: MediaPlaybackState? = null
  private var history: MutableList<IslandNotification> = mutableListOf()

  private var leftKey: String? = null
  private var centerKey: String? = null
  private var rightKey: String? = null
  private var expandedSlot: SlotKey? = null
  private var expandedWasMedia: Boolean = false

  fun updateSettings(newSettings: IslandSettings) {
    settings = newSettings
    rebalanceSlots()
  }

  fun onNotificationPosted(item: IslandNotification) {
    if (item.isMuted ||
      item.category in settings.disabledCategories ||
      item.packageName in settings.disabledPackages
    ) {
      return
    }
    activeItems[item.key] = item
    recordHistory(item)
    rebalanceSlots(newItemKey = item.key)
  }

  fun onNotificationRemoved(key: String) {
    val removed = activeItems.remove(key) ?: return
    if (leftKey == key) leftKey = null
    if (centerKey == key) centerKey = null
    if (rightKey == key) rightKey = null

    val expandedItem = _slotState.value.expandedItem
    if (expandedItem?.key == removed.key) {
      expandedSlot = null
    }
    rebalanceSlots()
  }

  fun onMediaUpdated(media: MediaPlaybackState?) {
    currentMedia = media
    if (media == null && expandedWasMedia) {
      expandedSlot = null
      expandedWasMedia = false
    }
    rebalanceSlots()
  }

  fun openSlot(slot: SlotKey) {
    val state = _slotState.value
    if (state.itemAt(slot) == null && state.mediaSlotKey != slot) return
    expandedSlot = slot
    expandedWasMedia = (state.mediaSlotKey == slot)
    emitState()
  }

  /**
   * Closes the expanded panel and applies the PRD rotation rule:
   * the newly opened notification moves to CENTER, and what was in CENTER moves to the vacated slot.
   */
  fun closeExpanded() {
    val open = expandedSlot ?: return
    if (open != SlotKey.CENTER) {
      swapSlots(open, SlotKey.CENTER)
    }
    expandedSlot = null
    expandedWasMedia = false
    emitState()
  }

  fun clearAll() {
    activeItems.clear()
    leftKey = null
    centerKey = null
    rightKey = null
    expandedSlot = null
    expandedWasMedia = false
    emitState()
  }

  private fun swapSlots(a: SlotKey, b: SlotKey) {
    if (a == b) return
    val keyA = keyAt(a)
    val keyB = keyAt(b)
    setKeyAt(a, keyB)
    setKeyAt(b, keyA)
  }

  private fun recordHistory(item: IslandNotification) {
    history.removeAll { it.key == item.key }
    history.add(0, item)
    if (history.size > 25) {
      history = history.take(25).toMutableList()
    }
  }

  private fun rebalanceSlots(newItemKey: String? = null) {
    // Clean stale keys
    if (leftKey != null && leftKey != MEDIA_SYNTHETIC_KEY && leftKey !in activeItems) leftKey = null
    if (centerKey != null && centerKey != MEDIA_SYNTHETIC_KEY && centerKey !in activeItems) centerKey = null
    if (rightKey != null && rightKey != MEDIA_SYNTHETIC_KEY && rightKey !in activeItems) rightKey = null

    val mediaAvailable = currentMedia != null && settings.musicEnabled
    if (!mediaAvailable) {
      if (leftKey == MEDIA_SYNTHETIC_KEY) leftKey = null
      if (centerKey == MEDIA_SYNTHETIC_KEY) centerKey = null
      if (rightKey == MEDIA_SYNTHETIC_KEY) rightKey = null
    }

    // Build candidate pool ordered by PRD priority rules:
    // 1) Ongoing/incoming calls (or music if musicPriorityOverCalls)
    // 2) Active media
    // 3) Priority packages
    // 4) Arrival order (most recent first if newly posted)
    val candidates = buildList {
      val calls = activeItems.values.filter { it.category == NotificationCategory.CALL }
      val others = activeItems.values.filter { it.category != NotificationCategory.CALL }
      val priorityOthers = others.filter { it.packageName in settings.priorityPackages }
      val regularOthers = others.filter { it.packageName !in settings.priorityPackages }

      if (settings.prioritizeCallsAndMedia) {
        if (settings.musicPriorityOverCalls) {
          if (mediaAvailable) add(MEDIA_SYNTHETIC_KEY)
          calls.forEach { add(it.key) }
        } else {
          calls.forEach { add(it.key) }
          if (mediaAvailable) add(MEDIA_SYNTHETIC_KEY)
        }
      }
      priorityOthers.reversed().forEach { add(it.key) }
      regularOthers.reversed().forEach { add(it.key) }
      if (!settings.prioritizeCallsAndMedia && mediaAvailable) {
        add(MEDIA_SYNTHETIC_KEY)
      }
    }.distinct()

    // Ensure high-priority item (Call or Media) takes CENTER if available
    val topCenterCandidate =
      candidates.firstOrNull { key ->
        key == MEDIA_SYNTHETIC_KEY || activeItems[key]?.category == NotificationCategory.CALL
      }

    if (topCenterCandidate != null && centerKey != topCenterCandidate) {
      val prevCenter = centerKey
      // Remove topCenterCandidate from side slot if present
      if (leftKey == topCenterCandidate) leftKey = null
      if (rightKey == topCenterCandidate) rightKey = null
      centerKey = topCenterCandidate
      if (prevCenter != null && prevCenter in candidates) {
        if (rightKey == null) rightKey = prevCenter else if (leftKey == null) leftKey = prevCenter
      }
    }

    // If a new item just arrived and isn't placed yet, assign it
    if (newItemKey != null && newItemKey in candidates &&
      leftKey != newItemKey && centerKey != newItemKey && rightKey != newItemKey
    ) {
      when {
        centerKey == null -> centerKey = newItemKey
        rightKey == null -> rightKey = newItemKey
        leftKey == null -> leftKey = newItemKey
        else -> {
          // Replace non-priority side slot
          if (leftKey != MEDIA_SYNTHETIC_KEY && activeItems[leftKey]?.category != NotificationCategory.CALL) {
            leftKey = newItemKey
          } else if (rightKey != MEDIA_SYNTHETIC_KEY && activeItems[rightKey]?.category != NotificationCategory.CALL) {
            rightKey = newItemKey
          }
        }
      }
    }

    // Fill any empty slots from remaining candidates
    val remaining = candidates.filter { it != leftKey && it != centerKey && it != rightKey }
    for (k in remaining) {
      when {
        centerKey == null -> centerKey = k
        leftKey == null -> leftKey = k
        rightKey == null -> rightKey = k
      }
    }

    emitState()
  }

  private fun keyAt(slot: SlotKey): String? =
    when (slot) {
      SlotKey.LEFT -> leftKey
      SlotKey.CENTER -> centerKey
      SlotKey.RIGHT -> rightKey
    }

  private fun setKeyAt(slot: SlotKey, key: String?) {
    when (slot) {
      SlotKey.LEFT -> leftKey = key
      SlotKey.CENTER -> centerKey = key
      SlotKey.RIGHT -> rightKey = key
    }
  }

  private fun emitState() {
    val media = currentMedia
    val mediaSlot =
      when {
        media == null -> null
        centerKey == MEDIA_SYNTHETIC_KEY -> SlotKey.CENTER
        leftKey == MEDIA_SYNTHETIC_KEY -> SlotKey.LEFT
        rightKey == MEDIA_SYNTHETIC_KEY -> SlotKey.RIGHT
        else -> null
      }

    fun resolve(key: String?): IslandNotification? {
      if (key == null) return null
      if (key == MEDIA_SYNTHETIC_KEY && media != null) {
        return IslandNotification(
          key = MEDIA_SYNTHETIC_KEY,
          packageName = media.packageName,
          appName = media.appName,
          category = NotificationCategory.MEDIA,
          title = media.title,
          text = media.artist,
          shortValue = if (media.isPlaying) "Playing" else "Paused",
          accentColorArgb = media.dominantColorArgb,
          appIconBitmap = media.appIcon,
          avatarBitmap = media.albumArt,
          isSimulation = media.isSimulation,
        )
      }
      return activeItems[key]
    }

    _slotState.value =
      IslandSlotState(
        left = resolve(leftKey),
        center = resolve(centerKey),
        right = resolve(rightKey),
        expandedSlot = expandedSlot,
        activeMedia = media,
        mediaSlotKey = mediaSlot,
        historyItems = history.toList(),
      )
  }

  companion object {
    const val MEDIA_SYNTHETIC_KEY = "__active_media_session__"

    fun computeVisibleRow(
      state: IslandSlotState,
      behavior: ExpandedCapsuleBehavior,
    ): VisibleCapsuleRow {
      val hasLeft = state.left != null
      val hasCenter = state.center != null
      val hasRight = state.right != null
      val open = state.expandedSlot

      if (open == null) {
        return VisibleCapsuleRow(
          longSlot = SlotKey.CENTER,
          leftRoundSlot = if (hasLeft) SlotKey.LEFT else null,
          rightRoundSlot = if (hasRight) SlotKey.RIGHT else null,
        )
      }

      if (behavior == ExpandedCapsuleBehavior.HIDE_ALL) {
        return VisibleCapsuleRow(longSlot = null, leftRoundSlot = null, rightRoundSlot = null)
      }

      // KEEP_ONE_LONG_ONE_ROUND (matches HTML layoutRow(sl, openKey))
      return if (open != SlotKey.CENTER) {
        VisibleCapsuleRow(
          longSlot = if (hasCenter) SlotKey.CENTER else null,
          leftRoundSlot = if (open == SlotKey.RIGHT && hasLeft) SlotKey.LEFT else null,
          rightRoundSlot = if (open == SlotKey.LEFT && hasRight) SlotKey.RIGHT else null,
        )
      } else {
        val promoted = if (hasLeft) SlotKey.LEFT else if (hasRight) SlotKey.RIGHT else null
        VisibleCapsuleRow(
          longSlot = promoted,
          leftRoundSlot = null,
          rightRoundSlot = if (promoted == SlotKey.LEFT && hasRight) SlotKey.RIGHT else null,
        )
      }
    }
  }
}
