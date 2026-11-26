# Monitor for Android

<p align="center">
  <img src="app/src/main/res/drawable-nodpi/sensor_shield.png" width="144" alt="Monitor’s mint shield app icon">
</p>

Monitor shows which apps Android currently reports as using location, the camera, or the microphone. Check all three in one ongoing notification while you use another app, or tap a category to open its live dashboard.

## Use case

You’ve switched away from a navigation app and want to see whether it’s still using location. Start Monitor, run your navigation app, then switch to the home screen and pull down the notification shade. Check **GPS** for the app’s name. After you end navigation, give Monitor a few seconds to refresh. If it observed the location session and Android reports that it ended, the app moves from active to **Recently observed** for about a minute.

The same workflow works for checking camera or microphone activity after leaving a camera app, voice recorder, or call.

## Screenshots

**Ongoing notification**

<img src="docs/images/notification.png" width="600" alt="Collapsed Monitor notification with GPS, Camera and Mic rows and the last check time">

**Live dashboard**

<img src="docs/images/dashboard.png" width="320" alt="Monitor dashboard with background monitoring status, a Stop monitoring button and sensor activity cards">

These captures show the idle state on a OnePlus. Open the expanded notification and tap **GPS**, **Camera**, or **Mic** to jump to that category.

## Setup

Monitor is an experimental sideloaded app. It can be installed on Android 14 or later. Sensor detection was verified on a OnePlus CPH2747 running Android 17. Setup needs [Android platform-tools](https://developer.android.com/tools/releases/platform-tools) and a one-time USB debugging session. Root and Shizuku are unnecessary.

1. Download `Monitor-0.3.apk` from [GitHub Releases](https://github.com/error0327/Monitor/releases/latest), or build a debug APK using the instructions below. Android requires a clean install when switching from an earlier debug-signed build to the GitHub release.
2. Enable USB debugging, approve the computer on your phone, and use `adb devices` to find the device serial. Use the following commands to identify the numeric user ID of the personal profile from the reported user types.

   ```text
   adb -s SERIAL shell pm list users
   adb -s SERIAL shell dumpsys user
   ```

3. Replace `SERIAL` and `PERSONAL_USER_ID` with your verified values and `PATH_TO_APK` with the downloaded or built APK path. Before updating an existing installation, check each managed profile with `adb -s SERIAL shell pm list packages --user PROFILE_ID dev.sensor.monitor`. If a managed profile has Monitor, use a different test device for the update, since Android shares app code across profiles.

   ```text
   adb -s SERIAL install --user PERSONAL_USER_ID -r PATH_TO_APK
   adb -s SERIAL shell pm grant --user PERSONAL_USER_ID dev.sensor.monitor android.permission.DUMP
   adb -s SERIAL shell pm grant --user PERSONAL_USER_ID dev.sensor.monitor android.permission.PACKAGE_USAGE_STATS
   adb -s SERIAL shell cmd appops set --user PERSONAL_USER_ID dev.sensor.monitor GET_USAGE_STATS allow
   ```

4. Verify the package with `adb -s SERIAL shell pm list packages --user PERSONAL_USER_ID dev.sensor.monitor`. In the personal profile, open Monitor, allow notifications, and tap **Start monitoring**. Check that the dashboard’s update time advances. You can now disconnect USB.

OxygenOS initially blocked the diagnostic grants on the tested phone. It allowed them after enabling the phone-wide developer option **Disable permission monitoring**. Menu labels can vary by build. Monitor itself leaves that setting under your control.

## Privacy and limits

- Monitor reads Android activity metadata locally. It has no network, camera, microphone, or location capture permission and keeps no saved usage history. The recent list is kept in memory.
- Checks run about every 2–3 seconds while awake. Short activity can finish between samples. The update time shows how fresh the data is, and a failed check appears as unavailable.
- The GPS row includes Android location activity such as fused and coarse location. It excludes passive-only registrations.
- App names reflect Android’s attribution. Call audio, muted capture, proxy chains and profile labels can vary. Physical testing covered each category with a test app. Battery impact, deep sleep, reboot persistence and other devices remain unverified.
- Use **Stop monitoring** in the app to end the session. After a phone restart, open Monitor and start it manually.

## Build and verify

Install JDK 17 or later and Android SDK platform 37.0 with build tools. Point `sdk.dir` in your local `local.properties` to the SDK, or configure the Android SDK environment. In `gradle.properties`, adjust the `org.gradle.java.home` entry for your JDK or remove the entry and set `JAVA_HOME`.

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

On macOS or Linux, run the same tasks with `sh ./gradlew`. The APK lands at `app/build/outputs/apk/debug/app-debug.apk`. The [device validation notes](docs/DEVICE-VALIDATION.md) describe the OnePlus checks and separate test fixture.

## Read more

[Monitor on Hi-Tech Arena](https://hit-arena.blogspot.com/2026/11/monitor-for-android-shows-which-apps.html)
