# LuminaWall v3 — Modern 4K/8K Wallpaper Studio (Android)

Native Android wallpaper studio built with **Kotlin 2.3**, **Jetpack Compose (BOM 2026.02.01)**, **Material 3**, **Coil 3.4**, **WorkManager**, and **Android 16 (API 36)** with Wide Color Gamut / HDR support.

## What's New in v3.0
- **Modern OLED Editorial UI**: True-black layered surfaces, subtle ambient glow tinted to the current spotlight wallpaper, animated shimmer skeleton cards, clean icon-backed category rail, and a refined 4-tab floating glass navigation bar (`Discover`, `Collections`, `Auto`, `Vault`).
- **Fixed Categorization & Zero Fake Fallbacks**:
  - Switched Wallhaven queries to OR-based category tags (`amoled|oled`, `nature|landscape|mountain`, `cyberpunk|synthwave|neon`, etc.) with automatic ratio/keyword relaxation retries.
  - Restricted Bing UHD & Spotlight editorial feeds strictly to scenic categories so niche feeds (`AMOLED`, `Cars`, `Anime`, `Space`, `Cyberpunk`) stay pure.
  - Decoded HTML entities (`&amp;`) in Reddit HD preview URLs and removed mismatched generic `picsum.photos` fallbacks.
- **No More Repeating Wallpapers**:
  - Real infinite-scroll pagination across Wallhaven, Reddit cursor (`after`), Bing UHD (8 global markets × 2 offsets), Spotlight (`n=30`), Unsplash, and Pixabay.
  - Persistent rolling anti-repeat seen-ID memory (last 350 wallpapers) with a one-tap reset in Auto Studio.
  - Pull-to-refresh and a dedicated **Fresh** button plus race-condition cancellation when switching categories quickly.
- **Live Search, Sort, Ratio & Color Palette Filters**:
  - Search any keyword across sources with quick suggestion pills.
  - Tune feeds by **Trending / Top Rated / Latest / Surprise**, **Screen Ratio**, **Dominant Color**, and **Source**.
- **Photographic Collections**: Live-fetched cover previews for all 12 collections plus a **Browse by Color Palette** strip.
- **Immersive Swipeable Preview Studio**:
  - Instant progressive loading (cached thumbnail → full-resolution master with retry chip).
  - **Swipe left/right** across the feed, **single-tap** to hide UI, and **double-tap / pinch-to-zoom**.
  - **3-mode preview**: Clean artwork, realistic Android **Lock Screen**, and **Home Screen** app-icon grid.
  - **Non-destructive live adjustments** (**OLED Dim**, **Frosted Blur**, **Saturation**) baked directly into applied and downloaded bitmaps.
  - Tap-to-copy hex color palette, original source link, native Share sheet, and custom `Width × Height` export (`200–8192 px`, JPG 96% / Lossless PNG, Fill / Fit).
- **Vault (Saved + History)**: Track both favorited wallpapers and every applied, auto-rotated, or saved wallpaper.
- **Auto Studio**: Adds **Only While Charging** rule, saved exact device resolution for background Worker runs, and a recently-applied thumbnail strip.

## Direct APK Download
Download the latest install-ready **`LuminaWall-v3.0.0.apk`** directly from the [GitHub Releases](https://github.com/summit09876/WallpaperApp/releases) page (built automatically via GitHub Actions on every push to `main`).
