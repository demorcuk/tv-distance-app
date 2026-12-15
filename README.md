# TV Distance App

An Android TV app that reads a distance value from an ESP32 over the local Wi-Fi network. It shows a prominent warning when the measured distance is below 60 cm.

## Features

- TV-friendly landscape display with large distance and warning text.
- ESP32 address can be entered with the TV remote and is saved on the device.
- Polls the ESP32 endpoint every 500 ms.
- Shows a connection state when the ESP32 is unavailable.

## ESP32 endpoint

The TV and ESP32 must be connected to the same local network. The app expects an HTTP endpoint that returns the distance in centimeters, either as a number (for example `45`) or in text containing a number. Enter the endpoint URL, including any required path, using the remote's center button.

Example: `http://192.168.1.50/distance`

The app does not configure the ESP32 or provide its firmware.

## Build

Requirements: JDK 17 and Android SDK Platform 35.

```sh
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Install on Android TV

Install the debug APK using Android Debug Bridge (ADB) or another permitted sideloading method. On Sony Android TV models, enabling Developer options and ADB debugging may be necessary. The TV and computer must be on the same network for network ADB.

## Rights and licensing

This project is not currently offered under an open-source license. All rights to the app's original project materials are reserved by the project owner; public visibility of this repository does not grant permission to reproduce, modify, redistribute, or sell those materials, except where applicable law or platform terms allow it. Third-party libraries and tools retain their own licenses and notices.

## Technical notes

- Application ID: `com.example.mesafeuyari`
- Minimum Android version: Android 5.0 (API 21)
- Target SDK: 35
