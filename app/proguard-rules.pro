# Layanan sistem dideklarasikan di manifest sehingga otomatis dipertahankan.
-keep class * extends android.service.notification.NotificationListenerService { *; }
-keep class * extends android.accessibilityservice.AccessibilityService { *; }
