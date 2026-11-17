# Monitor 0.2

Personal Android sensor activity monitor, built and installed on a OnePlus CPH2747 running Android 17. Shows active GPS/location, camera and microphone clients in an ongoing notification and live dashboard. The collapsed notification has three separate lines labeled GPS:, Camera: and Mic:, each followed by its current app names or status. Expand the notification, then tap a row or GPS / Camera / Mic to open that category. Stop monitoring from the app. Reopen and start manually after restarting the phone.

## Privacy and access

Monitor reads operating-system activity metadata only. It has no internet, camera, microphone or location capture permission. No raw diagnostics or usage history are saved. Recently observed apps remain in memory for one minute after they stop. Package names are shown when an app label cannot be resolved; secondary profile identities are marked separately.

Monitoring needs USB-granted diagnostic and usage-statistics access. Root and Shizuku are not required. On the tested OnePlus, the user first enabled the developer setting **Disable permission monitoring**, also called **Disable system optimization** on some builds, because OxygenOS initially blocked grants.

Install the APK, then run these from a computer with Android platform-tools:

```powershell
adb install -r Monitor-0.2.apk
adb shell pm grant dev.sensor.monitor android.permission.DUMP
adb shell pm grant dev.sensor.monitor android.permission.PACKAGE_USAGE_STATS
adb shell cmd appops set dev.sensor.monitor GET_USAGE_STATS allow
```

Open Monitor, allow notifications, and tap **Start monitoring**. USB can then be disconnected. Diagnostic grants are expected to persist, but persistence across reboot was not tested. Uninstalling removes them. The one-time developer option change is phone-wide; Monitor itself never changes it.

## Limits

- Sampled checks run about every 2–3 seconds while awake. Short activity can be missed. This is not a complete audit log.
- Android may delay execution in deep sleep or stop the service under system/OEM restrictions. No wake lock or battery exemption is requested. Check the displayed update time.
- Location includes fine/coarse/fused access and high-power location monitoring. Passive location registrations alone are excluded. Location access does not necessarily mean satellite GPS is running.
- A running operation is the platform's attribution of access. Microphone muting, capture silencing, phone calls, proxy chains and OEM components may have additional behavior not fully represented here.
- Profile labels are best effort. Concurrent identities and attributions are covered by unit tests; multiple different app packages using the same sensor simultaneously were not physically tested.
- Notifications remain under user and Android control; the app cannot guarantee that its notification is impossible to dismiss.
- Battery impact, long-term survival, deep sleep, reboot persistence and other phone models remain untested.
- Personal debug build for sideloading. No Play Store distribution is configured.

## Build and verify

Requires JDK 17 or later, Android SDK platform 37.0 and build tools. The checked-in Gradle wrapper uses Gradle 9.4.1 with Android Gradle Plugin 9.2.1. `gradle.properties` points to the local Android Studio JDK; adjust that path on another computer. Configure `sdk.dir` in ignored `local.properties`.

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

The main APK is at `app/build/outputs/apk/debug/app-debug.apk`. Device validation and the temporary test harness are described in [docs/DEVICE-VALIDATION.md](docs/DEVICE-VALIDATION.md). The fixture is a separate test-only module; its capture permissions are not present in Monitor.
