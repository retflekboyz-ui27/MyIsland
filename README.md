# MyIsland

Dynamic island untuk Android: kapsul solid sejajar status bar, panel liquid glass di bawahnya.
Proyek Android lengkap (Kotlin, Jetpack Compose). Bisa langsung dibangun menjadi APK lewat GitHub Actions.

## Cara membangun APK dari HP (GitHub Actions)
1. Buat repo GitHub, lalu dari Termux:
   unzip MyIsland-project.zip -d MyIsland && cd MyIsland
   git init && git branch -M main
   git add . && git commit -m "MyIsland"
   git remote add origin https://github.com/USERNAME/REPO.git
   git push -u origin main
   (password = personal access token GitHub dengan izin repo dan workflow)
2. Buka tab Actions > "Build APK dan Release". Setelah selesai, APK ada di tab Releases (dan di artefak).
3. Pasang APK, lalu buka MyIsland dan berikan akses: akses notifikasi dan layanan aksesibilitas.
   Android 13+: Info aplikasi > titik tiga > "Izinkan pengaturan terbatas" dulu.
   Infinix XOS: aktifkan Autostart dan kunci aplikasi di recent apps.

Catatan: tanpa keystore, tiap build ditandatangani kunci berbeda, jadi update harus uninstall dulu.
Untuk tanda tangan tetap, simpan KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD di Secrets repo.

## Struktur kode (app/src/main/java/com/myisland/app)
- MyIslandApp.kt, MainActivity.kt, ReplyActivity.kt
- data/Cfg.kt            semua pengaturan (DataStore) + preset Default/iOS/One UI
- core/IslandModel.kt    slot kiri/tengah/kanan, panel, urutan, tukar posisi saat ditutup
- core/Layout.kt         geometri kapsul dan panel (1 panjang + 1 bulat, lebar panel)
- core/NotifParser.kt    notifikasi -> event (chat, panggilan, aktivitas), filter notifikasi sistem
- core/MediaTracker.kt   sesi media (YouTube dll) lewat sesi aktif + token MediaStyle
- core/SystemEvents.kt   charging, kunci layar, Wi-Fi, hotspot, DND, mode pesawat, Bluetooth, senyap
- core/Lyrics.kt         lirik bersinkron (opsional, LRCLIB, mati secara bawaan)
- service/IslandAccessibilityService.kt   jendela overlay (kecil) + penangkap ketukan di bawah status bar
- service/IslandNotificationListener.kt, BootReceiver.kt (watchdog)
- ui/IslandCanvas.kt     pegas, morph, efek cair (goo), squash and stretch, kaca panel
- ui/IslandContent.kt    isi kapsul dan panel (chat, panggilan, musik, aktivitas, sistem), gestur
- ui/SettingsApp.kt      aplikasi pengaturan liquid glass: Preview, Kustom, Pengaturan
- ui/Sim.kt              simulasi (hanya di dalam aplikasi)

## Belum ada / terbatas
- Shader refraksi AGSL belum ada; kaca memakai tint, refleksi gradien, dan blur jendela (Android 12+).
- Blur jendela berbentuk persegi panjang, sudut panel bisa terlihat sedikit.
- Font memakai font sistem (Medium/Bold/Black). Untuk Inter, taruh file di res/font lalu ganti FontFamily di IslandContent.T().
- Android tidak mengizinkan menyembunyikan heads-up notifikasi aplikasi lain; notifikasi bawaan tetap ada di bayangan.
- Panel yang terbuka menutupi sebagian area status bar di bagian tengah (zona mati kecil).
- Kode ini ditulis tanpa dikompilasi. Jika build pertama gagal, kirim log Actions untuk diperbaiki.
