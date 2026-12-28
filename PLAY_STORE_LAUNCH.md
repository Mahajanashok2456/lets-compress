# Let's Compress — Play Store Launch & Monetization Guide

## 1. Play Store ASO Listing (Copy & Paste)

- **App Title (30 chars max):** `Let's Compress: Photo & PDF KB`
- **Short Description (80 chars max):** `Offline photo & PDF compressor in KB/MB. Crop, clean signatures & strip EXIF.`
- **Category:** Tools / Productivity

### Long Description
> Need to shrink a photo or PDF to an exact KB or MB limit without uploading private files to random websites?
>
> **Let's Compress** compresses unlimited photos and PDFs—all processed directly on your phone.
>
> **Key Features:**
> - **Unlimited Photos & PDFs in Exact KB or MB:** Pick any custom target (20 KB, 50 KB, 200 KB, 1 MB, 2 MB, or custom) for free.
> - **Drag-to-Crop & Aspect Presets:** Freely drag crop handles on every selected photo or choose presets like Passport, 1:1, 4:3, and 16:9.
> - **Clean Paper Background:** Removes gray shadows from paper signatures & documents.
> - **Hide Private Info + Auto EXIF Removal:** Cover sensitive details and strip GPS/camera metadata automatically.
> - **Images to PDF & PDF Compression:** Merge multiple photos into an A4 PDF or shrink existing PDFs offline.

---

## 2. Before Uploading to Google Play Console

1. **Release Signing & App Bundle (`.aab`):**
   - Generate or point to your release upload `.jks` keystore in Android Studio (`Build -> Generate Signed Bundle / APK`) or configure a `signingConfigs` `release` block before uploading `app/build/outputs/bundle/release/app-release.aab`.
   - Update `PLAY_LICENSE_KEY` and `RELEASE_CERT_SHA256` in `gradle.properties` for strict release purchase signature & certificate verification.
2. **Verify AdMob IDs in `app/build.gradle.kts`:**
   - `debug` builds use Google's official Test App ID and Test Ad Unit IDs.
   - `release` builds use your live AdMob App ID (`ca-app-pub-9258915549707323~3457740999`) and Banner Unit ID (`ca-app-pub-9258915549707323/6105277600`).
3. **Configure "Buy Developer a Coffee" Products in Play Console:**
   - Upload your first signed `.aab` to **Testing -> Internal testing** so Play Console unlocks **Monetize -> Products -> In-app products**.
   - Create and activate these In-App Product IDs (matching `ProEntitlement.kt`):
     - `coffee_small_49` (`₹49` — Espresso)
     - `coffee_medium_99` (`₹99` — Cappuccino)
     - `formready_pro_lifetime_199` (`₹199` — Dev Mug)
4. **Play Console Declarations (Required Before Production):**
   - **Privacy Policy URL:** Host a clear privacy policy stating that photos/PDFs stay 100% offline on-device while AdMob & Google Play Billing handle ads/purchases.
   - **Advertising ID & Data Safety:** Declare **`Yes` for Advertising ID** (merged by `play-services-ads`) and declare AdMob device/app-activity collection accurately.
   - **App Access / Closed Testing:** Complete the 12-tester 14-day closed testing requirement if using a personal developer account.
