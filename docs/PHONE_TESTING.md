# Phone Testing Without Android Studio (Wireless Debugging)

Test `health ++` directly on your physical Android phone over Wi-Fi using **Android Wireless Debugging (`adb`)** — no Android Studio, no emulator, no QR server, and no git push required.

Debug builds use `applicationIdSuffix = ".debug"`, so they install **side-by-side** with your Obtainium release app (`health ++`).

## 1. One-Time Pairing
On your Android phone:
1. Open **Settings → Developer options → Wireless debugging** and turn it **ON**.
2. Tap **Pair device with pairing code**.
3. Run:
   ```bash
   ./scripts/phone_preview.sh pair
   ```
4. Enter the **Pairing IP:port**, **6-digit code**, and then the **Connect IP:port** shown on the main Wireless debugging screen.

## 2. Build, Install & Auto-Launch
```bash
./scripts/phone_preview.sh
```
- Builds `app/build/outputs/apk/debug/app-debug.apk` (capped at `-Xmx2048m`, no R8 minification).
- Installs side-by-side and launches `io.github.dasavarambharadwaj.healthplusplus.debug` directly on your phone.

## Useful Commands

| Command | What it does |
| --- | --- |
| `./scripts/phone_preview.sh` | Build debug APK, install, and launch over Wireless Debugging |
| `./scripts/phone_preview.sh --no-build` | Install and launch the last built `app-debug.apk` |
| `./scripts/phone_preview.sh --no-daemon` | Avoid leaving a Gradle daemon running in RAM after building |
| `./scripts/phone_preview.sh connect <ip:port>` | Reconnect `adb` after your phone sleeps on Wi-Fi |
| `./scripts/phone_preview.sh status` | Show local JDK/Gradle/SDK paths, `adb devices`, and APK info |

## Lightweight Local Toolchain (No Android Studio)

Auto-detected user-local paths (no `sudo` required):
- JDK 17: `~/.local/jdk-17`
- Gradle 9.6.0: `~/.local/gradle-9.6.0`
- Android SDK CLI: `~/Android/Sdk` (`platform-tools`, `cmdline-tools;latest`, `platforms;android-36`, `platforms;android-37.0`, `platforms;android-37.1`, `build-tools;36.0.0`)
