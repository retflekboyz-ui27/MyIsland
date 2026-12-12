package com.example.service.notification

import android.app.Notification
import com.example.core.model.NotificationCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationParserTest {

  @Test
  fun `excludes android systemui and own package strictly`() {
    val own = "com.aistudio.dynamicmotion.kxmzqr"
    val excluded = setOf("android", "com.android.systemui")

    assertTrue(NotificationParser.isExcludedSystemPackage("android", own, excluded))
    assertTrue(NotificationParser.isExcludedSystemPackage("com.android.systemui", own, excluded))
    assertTrue(NotificationParser.isExcludedSystemPackage(own, own, excluded))
    assertFalse(NotificationParser.isExcludedSystemPackage("com.whatsapp", own, excluded))
  }

  @Test
  fun `classifies call chat media and info notifications accurately`() {
    assertEquals(
      NotificationCategory.CALL,
      NotificationParser.classifyCategory(
        packageName = "com.discord",
        androidCategory = Notification.CATEGORY_CALL,
        isMediaSession = false,
        hasRemoteInput = false,
        hasMessagingStyle = false,
        title = "Voice Call",
        text = "Ongoing",
      ),
    )

    assertEquals(
      NotificationCategory.CHAT,
      NotificationParser.classifyCategory(
        packageName = "com.whatsapp",
        androidCategory = Notification.CATEGORY_MESSAGE,
        isMediaSession = false,
        hasRemoteInput = true,
        hasMessagingStyle = true,
        title = "Rina",
        text = "Halo",
      ),
    )

    assertEquals(
      NotificationCategory.MEDIA,
      NotificationParser.classifyCategory(
        packageName = "com.spotify.music",
        androidCategory = Notification.CATEGORY_TRANSPORT,
        isMediaSession = true,
        hasRemoteInput = false,
        hasMessagingStyle = false,
        title = "Glow",
        text = "Echo",
      ),
    )
  }

  @Test
  fun `generates clean two letter initials`() {
    assertEquals("TC", NotificationParser.makeInitials("Tania Castillo"))
    assertEquals("MA", NotificationParser.makeInitials("Mama"))
    assertEquals("?", NotificationParser.makeInitials("   "))
  }
}
