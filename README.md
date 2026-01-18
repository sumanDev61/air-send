# AirSend (ContactTap)

AirSend is an Android app inspired by iOS NameDrop that shares contacts (vCard) between nearby Android devices using Google’s Nearby Connections API. It targets compatibility with OnePlus (OxygenOS) and Motorola (My UX) devices on Android 6.0+.

## Tech Stack
- Kotlin, Coroutines/Flow
- Jetpack Compose (Material 3, dynamic color)
- Architecture: MVVM
- Dependency Injection: Hilt
- Google Play services Nearby Connections

## Features
- Advertise and discover nearby devices
- Request and accept connections
- Send/receive contacts as vCard (Bytes payload)
- Quick Share fallback using a vCard file shared via FileProvider
- Adaptive layouts for foldables/tablets via WindowSizeClass

## Setup
1. Android Studio Jellyfish+ and AGP 8.10+
2. Ensure Google Play services is available and updated on test devices.
3. Dependencies are declared in `app/build.gradle.kts` (Nearby, Hilt, Compose, Coroutines).
4. Hilt: add an `@HiltAndroidApp` `Application` class and register it in `AndroidManifest.xml`.
5. Permissions: `BLUETOOTH*`, `ACCESS_FINE_LOCATION` (<= Android 11), and `INTERNET` are declared in `AndroidManifest.xml`.
6. FileProvider for Quick Share is configured in `AndroidManifest.xml` and `res/xml/filepaths.xml`.

## Building & Running
- Run on devices with Bluetooth and Google Play services.
- Min SDK 23, target SDK 35.

## Google Play services (Nearby Connections)
- Make sure devices are signed into Google accounts with Play services updated.
- Enable Bluetooth and Location (required for discovery on older Android versions).

## Manual Test Plan
- Share contact between OnePlus and Motorola:
  - Device A taps “Share My Contact” and Device B discovers it.
  - Accept the connection on one device; send a vCard.
  - Verify contact details (FN/EMAIL/TEL) appear on receiver.
- Quick Share fallback:
  - Tap “Share via Quick Share”; select target app/nearby device; ensure vCard attachment is detected.
- Offline/No Bluetooth:
  - Disable Bluetooth or go offline; ensure graceful errors and snackbar messages.
- Background/Stop:
  - Navigate away; advertising/discovery should stop; connections close on destroy.
