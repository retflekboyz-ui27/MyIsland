package com.example.service.slot

import com.example.core.model.ExpandedCapsuleBehavior
import com.example.core.model.IslandNotification
import com.example.core.model.IslandSettings
import com.example.core.model.MediaPlaybackState
import com.example.core.model.NotificationCategory
import com.example.core.model.SlotKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SlotManagerTest {

  private fun item(
    key: String,
    pkg: String = "com.example.other",
    cat: NotificationCategory = NotificationCategory.CHAT,
    muted: Boolean = false,
  ) =
    IslandNotification(
      key = key,
      packageName = pkg,
      appName = pkg,
      category = cat,
      title = key,
      text = "body",
      isMuted = muted,
    )

  @Test
  fun `calls and media take center slot first`() {
    val manager = SlotManager()
    manager.onNotificationPosted(item("chat_1", cat = NotificationCategory.CHAT))
    assertEquals("chat_1", manager.slotState.value.center?.key)

    manager.onNotificationPosted(item("call_1", cat = NotificationCategory.CALL))
    assertEquals("call_1", manager.slotState.value.center?.key)
    assertEquals("chat_1", manager.slotState.value.right?.key)
  }

  @Test
  fun `closing side panel swaps opened item into center and previous center into side`() {
    val manager = SlotManager()
    manager.onNotificationPosted(item("center_init", cat = NotificationCategory.CHAT))
    manager.onNotificationPosted(item("right_item", cat = NotificationCategory.INFO))

    // Ensure right_item is on RIGHT
    val stateBefore = manager.slotState.value
    val targetSlot =
      if (stateBefore.right?.key == "right_item") SlotKey.RIGHT else SlotKey.LEFT
    val expectedPrevCenter = stateBefore.center?.key

    manager.openSlot(targetSlot)
    assertEquals(targetSlot, manager.slotState.value.expandedSlot)

    manager.closeExpanded()
    val stateAfter = manager.slotState.value
    assertNull(stateAfter.expandedSlot)
    assertEquals("right_item", stateAfter.center?.key)
    assertEquals(expectedPrevCenter, stateAfter.itemAt(targetSlot)?.key)
  }

  @Test
  fun `computeVisibleRow respects hide all vs keep one long one round`() {
    val manager = SlotManager()
    manager.onNotificationPosted(item("c1", cat = NotificationCategory.CALL))
    manager.onNotificationPosted(item("l1", cat = NotificationCategory.CHAT))
    manager.onNotificationPosted(item("r1", cat = NotificationCategory.INFO))

    manager.openSlot(SlotKey.LEFT)
    val s = manager.slotState.value

    val hidden = SlotManager.computeVisibleRow(s, ExpandedCapsuleBehavior.HIDE_ALL)
    assertNull(hidden.longSlot)
    assertNull(hidden.leftRoundSlot)
    assertNull(hidden.rightRoundSlot)

    val keepTwo = SlotManager.computeVisibleRow(s, ExpandedCapsuleBehavior.KEEP_ONE_LONG_ONE_ROUND)
    assertEquals(SlotKey.CENTER, keepTwo.longSlot)
    assertEquals(SlotKey.RIGHT, keepTwo.rightRoundSlot)
    assertNull(keepTwo.leftRoundSlot)
  }

  @Test
  fun `muted and disabled category notifications are ignored`() {
    val manager = SlotManager()
    manager.updateSettings(
      IslandSettings(disabledCategories = setOf(NotificationCategory.INFO))
    )
    manager.onNotificationPosted(item("info_blocked", cat = NotificationCategory.INFO))
    manager.onNotificationPosted(item("chat_muted", cat = NotificationCategory.CHAT, muted = true))

    assertNull(manager.slotState.value.center)
    assertNull(manager.slotState.value.left)
    assertNull(manager.slotState.value.right)
  }

  @Test
  fun `active media populates slot and clears when stopped`() {
    val manager = SlotManager()
    val media =
      MediaPlaybackState(
        packageName = "com.spotify.music",
        title = "Glow",
        artist = "Echo",
        isPlaying = true,
      )
    manager.onMediaUpdated(media)
    assertEquals(SlotKey.CENTER, manager.slotState.value.mediaSlotKey)
    assertEquals("Glow", manager.slotState.value.center?.title)

    manager.onMediaUpdated(null)
    assertNull(manager.slotState.value.mediaSlotKey)
    assertNull(manager.slotState.value.center)
  }

  @Test
  fun `switchToNextSlot cycles across occupied slots and dismissSlot removes expanded item`() {
    val manager = SlotManager()
    manager.onNotificationPosted(item("center_call", cat = NotificationCategory.CALL))
    manager.onNotificationPosted(item("right_chat", cat = NotificationCategory.CHAT))
    manager.onNotificationPosted(item("left_info", cat = NotificationCategory.INFO))

    manager.openSlot(SlotKey.CENTER)
    assertEquals(SlotKey.CENTER, manager.slotState.value.expandedSlot)

    val switched = manager.switchToNextSlot()
    assertEquals(true, switched)
    assertEquals(SlotKey.RIGHT, manager.slotState.value.expandedSlot)

    manager.dismissSlot(SlotKey.RIGHT)
    assertNull(manager.slotState.value.expandedSlot)
    // After dismissing active right item, center still exists and old right_chat is gone
    assertEquals("center_call", manager.slotState.value.center?.key)
    assertEquals(false, listOfNotNull(manager.slotState.value.left?.key, manager.slotState.value.center?.key, manager.slotState.value.right?.key).contains("right_chat"))
  }

  @Test
  fun `lyrics parser extracts synced LRC lines and tracks active line`() {
    val lrc =
      """
      [00:10.00]First line
      [00:25.50]Second line
      [00:40.00]Third line
      """.trimIndent()
    val parsed = com.example.core.model.LyricsParser.parse(lrc)
    assertEquals(3, parsed.size)
    assertEquals(10_000L, parsed[0].timeMs)
    assertEquals("Second line", parsed[1].text)

    val media =
      MediaPlaybackState(
        title = "Song",
        lyricsText = lrc,
        lyricsLines = parsed,
      )
    assertEquals(true, media.hasLyrics)
    assertEquals(1, media.activeLyricIndex(28_000L))
    assertEquals(2, media.activeLyricIndex(45_000L))
  }

  @Test
  fun `default settings use hidden idle mode, bold font, and apply style modes cleanly`() {
    val def = IslandSettings()
    assertEquals(com.example.core.model.IdleMode.HIDDEN, def.idleMode)
    assertEquals(com.example.core.model.IslandFontWeight.BOLD, def.islandFontWeight)
    assertEquals(true, def.idleModeHidden)

    val ios = IslandSettings.applyStyleMode(def, com.example.core.model.IslandStyleMode.IOS)
    assertEquals(com.example.core.model.IslandStyleMode.IOS, ios.islandStyleMode)
    assertEquals(com.example.core.model.LiquidMorphStyle.LIQUID_SQUEEZY, ios.capsuleMorphStyle)

    val oneUi = IslandSettings.applyStyleMode(def, com.example.core.model.IslandStyleMode.ONE_UI)
    assertEquals(com.example.core.model.IslandStyleMode.ONE_UI, oneUi.islandStyleMode)
    assertEquals(com.example.core.model.IslandFontFamily.INTER, oneUi.islandFontFamily)
  }

  @Test
  fun `system event triggers auto-expand, closes cleanly, and clears on dismiss`() {
    val manager = SlotManager()
    val event =
      com.example.core.model.SystemIslandEvent(
        id = "sys_charge_1",
        type = com.example.core.model.SystemEventType.CHARGING,
        title = "Mengisi Daya",
        subtitle = "Pengisian Cepat",
        badgeText = "85%",
        progressPercent = 85,
      )

    manager.onSystemEvent(event, autoExpand = true)
    assertEquals("sys_charge_1", manager.slotState.value.systemEvent?.id)
    assertEquals(true, manager.slotState.value.isSystemEventExpanded)
    assertEquals(true, manager.slotState.value.hasAnySlot)

    manager.closeExpanded()
    assertEquals(false, manager.slotState.value.isSystemEventExpanded)
    assertEquals("sys_charge_1", manager.slotState.value.systemEvent?.id)

    manager.openSystemEvent()
    assertEquals(true, manager.slotState.value.isSystemEventExpanded)

    manager.dismissSystemEvent()
    assertNull(manager.slotState.value.systemEvent)
    assertEquals(false, manager.slotState.value.isSystemEventExpanded)
    assertEquals(false, manager.slotState.value.hasAnySlot)
  }
}
