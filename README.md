# OP Remote — OnePlus TV IR + Wi-Fi Remote Control

A clean, modern Android TV remote control app built with Jetpack Compose & Material 3 for **OnePlus TV Y1S** (`0x40BF` 38 kHz NEC IR + Android TV Remote Protocol v2 over Wi-Fi).

## Screenshots

| Home Remote (Light Glass) | Home Remote (Dark Glass) | App Settings (Theme & Style) | About, OTA & Logs |
| :---: | :---: | :---: | :---: |
| ![Home Remote](screenshots/01_home_remote.jpg) | ![Dark Glass](screenshots/02_dark_glass.jpg) | ![App Settings](screenshots/03_app_settings.jpg) | ![About & OTA](screenshots/04_about_ota.jpg) |

| Trackpad (Light Glass) | Trackpad (Dark Glass) | Live OTA Download |
| :---: | :---: | :---: |
| ![Trackpad Light](screenshots/06_trackpad_light.jpg) | ![Trackpad Dark](screenshots/07_trackpad_dark.jpg) | ![OTA Download](screenshots/05_ota_download.jpg) |

## Features

- **Dual IR + Wi-Fi Control**: Instantaneous `0x40BF` NEC IR blaster (`ConsumerIrManager`) plus TLS-paired Android TV Remote v2 over Wi-Fi with automatic mDNS discovery and auto-reconnect.
- **QR & PIN Pairing**: Scan the TV's QR code with CameraX + ML Kit or enter the 6-character pairing PIN directly.
- **Real-Time Volume Sync**: `1–100` volume slider and Mute toggle synced directly with the TV's `RemoteSetVolumeLevel` updates.
- **D-Pad & Wide Trackpad**: Switch seamlessly between the circular D-Pad (`Up`, `Down`, `Left`, `Right`, `OK`) and a wide swipe Trackpad (`Swipe • Tap OK`), plus `Back` and `Home`.
- **Search & Type (IME)**: Open your phone's native keyboard to type directly into Android TV / SmartTube search bars via `RemoteImeBatchEdit`.
- **Light & Dark Theme**: One-tap Sun/Moon toggle in the header, persisted across launches.
- **Home Screen Widget**: Resizable 4×2 widget (`Power`, `Mute`, `Vol-`, `Vol+`, `Back`, `Home`, and `D-Pad`) for instant IR control from your phone's home screen.
- **In-App OTA Updates & Diagnostic Logs**: Check GitHub Releases and install updates directly via `PackageInstaller`, plus view/copy live `[WIFI]` / `[IR]` / `[OTA]` logs.

## Download & Building

Download the latest compiled APK from [**GitHub Releases**](https://github.com/sauravultra98/OP-Remote/releases/latest).

Push to `main` to trigger the GitHub Actions workflow (`.github/workflows/build.yml`), which builds `OP-Remote-v1.0.<run>.apk` and publishes it to **GitHub Releases** and **Actions Artifacts**.
