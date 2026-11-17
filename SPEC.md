# Monitor — Android sensor activity monitor

## Objective
Build a personal Android app for the connected OnePlus CPH2747 running Android 17 (API 37). While enabled, an ongoing notification shows which apps currently use location, camera, and microphone. Each of the three sections opens the corresponding live list. Multiple simultaneous apps must be supported. A foreground screen also shows monitoring status and a stop control.

## Proposed access method
Use a foreground service and diagnostic access granted through USB debugging. The verified implementation uses android.permission.DUMP and android.permission.PACKAGE_USAGE_STATS with GET_USAGE_STATS allowed. android.permission.WATCH_APPOPS is signature/privileged and cannot be assumed grantable. Use bounded polling of app-operation diagnostics. Shizuku is not required.

Installed-app access was verified before building out the complete interface. If access is denied later, show unavailable rather than idle.

## Behavior and success criteria
- Start monitoring explicitly from the app and show an ongoing foreground-service notification.
- Expanded notification contains GPS / location, Camera, and Microphone rows with app names; taps open the selected category.
- Query approximately every two seconds while monitoring. This is sampled monitoring: very brief accesses may be missed. Do not claim complete event capture.
- Active, recently accessed, idle, and unavailable are distinct states. Historical timestamps or granted permissions are not evidence of current use.
- Treat GPS / location as location access, including network/fused providers. A location request is not necessarily active satellite GPS use.
- Track distinct user IDs, packages, operations, and attribution entries so one stopped attribution does not clear a still-active one. Show package names when labels are unavailable and flag ambiguous identities.
- Show all observed simultaneous clients. Failed queries or lost permission must display unavailable rather than an empty list.
- Notification and app show a last-successful-update time. Suppress unnecessary notification refreshes.
- Stop cancels polling and the notification. Do not promise an unremovable notification or survival after force-stop.
- Keep information on the device. No internet, location, camera, or microphone capture permissions. No coordinate, image, or audio collection.
- First version starts manually after a reboot; no automatic boot startup.

## Technology and structure
Native Android application, Java, Android platform views and notification APIs. Avoid unnecessary dependencies. Target API 37 if the installed toolchain supports it. Use a foreground-service type appropriate for monitoring; verify current requirements rather than mislabeling it as camera, microphone, or location capture.

- app/src/main/java/: activity, service, diagnostic reader, parser and sensor state.
- app/src/main/res/: layouts, strings and icons.
- app/src/test/: parser and state regression tests using sanitized fixtures.
- docs/: setup and device validation results.
- outputs/: local build and validation artifacts, excluded from version control.

## Commands planned after project setup
- Build: .\gradlew.bat :app:assembleDebug
- Test: .\gradlew.bat :app:testDebugUnitTest
- Checks: .\gradlew.bat :app:lintDebug
- Install: adb install -r app\build\outputs\apk\debug\app-debug.apk
- Setup: adb shell pm grant dev.sensor.monitor android.permission.DUMP
- Setup: adb shell pm grant dev.sensor.monitor android.permission.PACKAGE_USAGE_STATS
- Setup: adb shell cmd appops set dev.sensor.monitor GET_USAGE_STATS allow

## Code conventions
Small named methods and explicit immutable state. For example, `SensorState.unavailable(reason)` must remain distinct from `SensorState.idle(updatedAt)`. Close subprocess streams, enforce timeouts and bounded output, and cancel work when monitoring stops.

## Validation
Write failing parser/state tests before implementation for active versus historical records, multiple attributions, concurrent clients, separate profiles, malformed diagnostics, and permission failures. Build and lint. On the connected phone, verify diagnostic access from the installed app, notification interactions, background updates, and start/stop behavior. Exercise camera, microphone and location separately, then concurrently where possible, and confirm both start and stop transitions. Record untested cases, polling limitations and battery observations explicitly.

## Boundaries and open items
Always preserve device settings and existing apps, request only needed access, and report unavailable data honestly. Never root, unlock, change other apps' sensor permissions, upload device diagnostics, or infer use from the foreground app. No application or device settings have been changed during feasibility checks.

The user approved implementation on 2026-11-17. Installed-app access and background sensor detection were subsequently verified on the connected phone. The actual access required is DUMP plus PACKAGE_USAGE_STATS (and GET_USAGE_STATS app-op allow); GET_APP_OPS_STATS was tested, found unnecessary, revoked and removed. See docs/DEVICE-VALIDATION.md for evidence and remaining limits.
