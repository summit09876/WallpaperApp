# LuminaWall v2 — Multi-Source 4K/8K Wallpaper Studio (Android)

Native Android wallpaper app built with **Kotlin 2.3**, **Jetpack Compose (BOM 2026.12.00)**, **Material 3**, **Coil 3**, **WorkManager**, and **Android 16 (API 36)** with Wide Color Gamut / HDR support.

## New in v2
- **Download in ANY Custom Resolution**: Enter any exact `Width × Height` (from `200×200` up to `8192×8192` 8K), swap portrait/landscape in one tap, pick **JPG 96%** or **Lossless PNG**, choose **Fill (Center Crop)** or **Fit (Full Image)**, and batch-export alongside 9 device presets.
- **6 Free & Famous High-End Wallpaper Sources**:
  - **Instant Free (No Key Required)**: **Wallhaven** (4K/5K/8K), **Reddit HD Communities** (`r/Amoledbackgrounds`, `r/EarthPorn`, `r/wallpapers`, `r/spaceporn`, `r/Cyberpunk`, `r/ArchitecturePorn`, `r/carporn`, `r/Moescape`, `r/MinimalWallpaper`, `r/CityPorn`), **Microsoft Bing 4K UHD**, and **Windows Spotlight**.
  - **Optional Free Key Sources**: **Unsplash** (9M+ pro photos) & **Pixabay** — paste your free key inside the **Sites** sheet to unlock immediately.
- **Filter by Website**: Tap any site chip (`All Sites`, `Wallhaven`, `Reddit HD`, `Bing UHD`, `Spotlight`, `Unsplash`, `Pixabay`) directly on the Discover screen.

## Build Your `.apk` Automatically via GitHub Actions
1. Unzip `LuminaWall-Android-App-v2.zip` and push all files (including `.github/workflows/build-apk.yml`) to your GitHub repo `main` branch.
2. Open the **Actions** tab and wait ~2–3 minutes for **Build LuminaWall APK** to turn green.
3. Download **LuminaWall-v2-APK** from **Artifacts**, extract `app-debug.apk`, and install on your Android phone.
