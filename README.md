# Camiguin Market

A local-first marketplace for Camiguin, Philippines.

**Shop Local. Support Camiguin.**

Native Android app built with Kotlin, Jetpack Compose and Material 3, backed by
Appwrite, Cloudinary, Cloudflare R2, OneSignal and an optional Supabase cron
for cleanup history.

## Stack

| Layer | Choice |
|---|---|
| UI | Jetpack Compose, Material 3, Coil 3 |
| Auth + data | Appwrite (`sgp.cloud.appwrite.io`, project `6b0ac5eb00105ad0844a`) |
| Product photos | Cloudinary unsigned upload preset + transforms |
| Originals / video | Cloudflare R2 |
| Push | OneSignal, external ID = Appwrite user ID |
| Pickup map | OpenStreetMap (osmdroid) pins only |
| Cleanup cron | Appwrite Function + optional Supabase Edge Function |
| Build | AGP 9.1.0, Gradle 9.3.1, Kotlin 2.2.20, compileSdk/targetSdk 37, minSdk 29 |

## Features

- Splash + White Island hero banner and full-screen hero background
- Register, login, logout, email verification, password recovery
- Profile edit, buyer/seller/admin roles
- Home feed, categories, live search, sorting, two-column product grid
- Product details, photo gallery, cart, stock validation, PHP totals
- Checkout with cash or GCash reference + screenshot; manual verification only
- Buyer and seller order lists, status updates, payment approval
- Product-specific buyer/seller chat with polling, unread counts, seen state,
  message deletion and image attachments
- Seller dashboard: create/edit/delete listings, stock, price, expiry,
  up to 5 Cloudinary photos, pickup pin
- OpenStreetMap pickup pin picker and external Google Maps/Waze links
- OneSignal identity linked to Appwrite user
- Admin dashboard backed by a server-validated `admin-action` Function
- Cloudinary + R2 usage meters, near-capacity warnings
- Cleanup preview, 7-day grace/hold, protected order records, cleanup history
- GitHub Actions debug APK workflow

## Quick start

```bash
cp .env.example .env
# fill the seven public values and create a Cloudinary unsigned preset
./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
Full dashboard setup is in [docs/SETUP.md](docs/SETUP.md).

## Install the APK

1. Copy `app-debug.apk` to the phone (USB, Drive, or download the GitHub Actions
   artifact).
2. On Android 10+, allow **Install unknown apps** for the file manager/browser
   you use.
3. Open the APK and install. The package is `com.camiguinmarket.app`.

## Security

- No server secrets are compiled into the APK. `BuildConfig` only receives the
  public Appwrite endpoint/project, Cloudinary cloud name + unsigned preset,
  OneSignal App ID and optional R2 public base URL.
- Admin actions, notifications, cleanup and storage usage run in Appwrite
  Functions with the server API key.
- GCash payments are never auto-approved from a reference number or screenshot.
- `.env`, `local.properties`, keystores and secrets are gitignored.

## Honest status

The debug APK builds successfully in this workspace. The app was **not**
installed on a physical device or emulator, and the Appwrite tables, Functions,
Cloudinary preset, OneSignal app and R2 keys still need to be configured in
their dashboards. Features that depend on those services have therefore not
been runtime-tested. See [docs/SETUP.md](docs/SETUP.md).
