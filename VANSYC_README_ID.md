# VANSYC Music App (Leovan studio)

Dikembangkan oleh **Mhmmd Sofandi** (`Leovan studio | 14yo Indonesia, Jawa Barat | #FREEPALESTINE`) berbasis source code open-source **Metrolist (GPL-3.0)**. Seluruh hak cipta, lisensi GPL-3.0 (`LICENSE`), dan atribusi kontributor asli tetap dipertahankan.

## Dukungan Android 10+ (API 29+)
- `minSdk = 24` (mendukung penuh **Android 10, 11, 12, 13, 14, 15, 16+**, sekaligus kompatibel ke belakang).
- **Liquid Glass Fallback Otomatis**: Di Android 10 & 11 (API < 31) atau HP RAM rendah, efek kaca otomatis memakai gradasi kaca ringan tanpa blur berat agar tetap mulus 60 FPS dan tidak lag/crash.
- **Vansyc Posterr (Segmentasi On-Device)**: Menggunakan Google ML Kit Subject Segmentation (`minSdk 21+`, berjalan lokal di HP), EXIF rotasi otomatis, Photo Picker kompatibel Android 10+, dan simpan ke galeri lewat Scoped Storage `MediaStore` (`Pictures/VANSYC`, natif sejak Android 10).
- **Vansyc Capsule**: Menggunakan Media3 Notification & Lockscreen di semua Android 10+, Promoted Live Pill otomatis di Android 16+ (API 36+), dan izin overlay opsional (`SYSTEM_ALERT_WINDOW`) untuk pil mengambang di luar aplikasi.

## Cara Build APK di PC / Android Studio / GitHub Actions
1. Pastikan terpasang **JDK 25 (>= 25.0.5.1)**, **Android SDK 37**, dan **NDK 30.0.16248370** (sesuai konfigurasi `build.gradle.kts` proyek induk).
2. Buka folder proyek di Android Studio atau jalankan perintah di terminal:
   ```bash
   ./gradlew :androidApp:assembleDebug
   ```
3. File APK akan muncul di:
   `androidApp/build/outputs/apk/debug/`

## Music Player Island Universal (Semua HP & Android 10+)
- Implementasi memakai `WindowManager` natif (`TYPE_APPLICATION_OVERLAY` + `LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES`) di `VansycIslandOverlayController.kt`, sehingga berjalan ringan (<2 MB RAM) di **Samsung, Xiaomi/Redmi/Poco (MIUI/HyperOS), Oppo/Realme (ColorOS), Vivo/iQOO, Infinix/Tecno, Pixel, hingga AOSP** pada Android 10–16+.
- Tidak memakai `ComposeView` di dalam overlay service agar terhindar dari crash `ViewTreeLifecycleOwner` di HP tertentu.
- Buka tombol **Vansyc Island** di layar Home untuk mengaktifkan izin overlay 1-klik, menggeser posisi agar pas dengan kamera depan (punch-hole/poni), dan menekan **Tes Island**.
