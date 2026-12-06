# OP Remote — OnePlus TV IR Remote Control

A clean, modern Android IR remote control app built with Jetpack Compose & Material 3 for OnePlus TVs using devices with a built-in IR blaster (`ConsumerIrManager`).

## Screenshots

| Home Remote | Full Keyboard | More Controls | TV IR Profiles |
| :---: | :---: | :---: | :---: |
| ![Home Remote](screenshots/01_home_remote.jpg) | ![Full Keyboard](screenshots/02_full_keyboard.jpg) | ![More Controls](screenshots/03_more_controls.jpg) | ![TV IR Profiles](screenshots/04_tv_profiles.jpg) |

## Features

- **Clean, Uncluttered Homepage**: Soft sky-blue & white card UI with only essential controls on the main screen.
- **Power On / Off**: Elevated center power button.
- **Sleep Mode**: Dedicated Sleep / Standby toggle card.
- **Mute / Unmute & Volume**: Quick Mute toggle pill with Volume `-` / `+` stepper.
- **Channel & D-Pad Navigation**: Channel `CH -` / `CH +` card, circular D-Pad (`Up`, `Down`, `Left`, `Right`, `OK`), `Back`, and `Home`.
- **Full Keyboard**: Tap the Keyboard button in the bottom bar to open a full interactive QWERTY + symbol keyboard to type directly.
- **More Controls**: Tap the Grid button or `•••` to access Numpad (`0–9`), Media Playback (`Play/Pause`, `Rewind`, `Fast Forward`, `Stop`), `Input/Source`, `Menu`, `Settings`, and Color Keys.
- **Multiple OnePlus TV IR Profiles**: Switch between `OnePlus Y1 / U1`, `OnePlus Q1 / Skyworth`, `OnePlus Y1S / Edge`, and `Android TV Universal` (38 kHz NEC).

## Download & Building

Download the latest compiled APK from [**GitHub Releases**](https://github.com/sauravultra98/OP-Remote/releases/latest).

Push to `main` to trigger the GitHub Actions workflow (`.github/workflows/build.yml`), which builds `OP-Remote-v1.0.0.apk` and publishes it to **GitHub Releases** and **Actions Artifacts**.
