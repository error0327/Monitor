# Device validation — 2026-11-17

Device: OnePlus CPH2747 / OP611FL1, Android 17, API 37. Main app: dev.sensor.monitor, version 0.1.

## Access investigation

The actual device reports WATCH_APPOPS as signature/privileged. DUMP and usage-statistics access can be granted through USB. Initial grants were rejected by OxygenOS until the user enabled the relevant developer setting. A standalone installed-app probe then successfully read camera activity diagnostics.

DUMP alone was insufficient: the AppOps service explicitly reported missing PACKAGE_USAGE_STATS. Granting that permission plus allowing GET_USAGE_STATS resolved the denial. GET_APP_OPS_STATS was experimentally revoked and the same query continued working; it was removed from the main manifest.

## Automated verification

- 8 parser tests pass: past access is not current use, multiple attributions, concurrent apps/profiles, operation filtering, location operations, denial, unsupported format and orphaned running records.
- 4 state tests pass: stop transitions, recently observed expiry, failure versus idle with last-successful time, restart and per-app deduplication.
- Main app debug build passes. Android lint has zero errors; the sole remaining warning reports a newer Gradle wrapper release, intentionally leaving the verified toolchain pinned.

14 physical-device assertions passed in the final instrumented run:

1. Foreground service starts and all three diagnostic categories are readable.
2. Ongoing notification contains all three category actions.
3. Actual GPS/high-power location access is attributed to the temporary fixture while Monitor's activity is in the background.
4. Actual camera streaming is attributed to the fixture.
5. Actual microphone recording operation is attributed to the fixture.
6. All fixture clients leave the active lists after the fixture stops.
7. Stopped fixture clients appear separately as recently observed.
8–10. Each notification PendingIntent opens its respective location, camera or microphone screen.
11. The Stop control stops the service.
12. Stopping removes the notification.
13. The Start control returns after stopping.
14. Restart resumes successful diagnostic sampling.

The fixture opened a camera stream and discarded frames immediately without reading pixels; it started AudioRecord without reading or saving audio, and discarded location callbacks. No files containing sensor data were created. Both the fixture and instrumentation APK were uninstalled after testing.

An earlier harness run failed because opening a camera device without starting a stream does not sustain the camera operation. Another harness failure clicked Start before the UI's refresh had replaced Stop. Both harness errors were corrected and the complete run then passed. During review, service cancellation was also guarded against publishing an obsolete snapshot after a rapid stop/restart.

## Final manual checks

The production APK was started from its real Start button after test-app removal. Its service reported all three categories available and advancing timestamps with no active clients at the sampled moment. The dashboard and expanded OxygenOS notification were visually inspected. All three rows rendered, and action labels were subsequently shortened to GPS / Camera / Mic to avoid truncation.

Local evidence is in ignored `outputs/device/`: final successful checks, service snapshots and screenshots. Screenshots are not committed because the notification shade can contain unrelated personal notifications.

## Remaining limits

No long-duration battery measurement, deep-sleep run, physical multi-app concurrency test, permission-revocation device test, reboot-persistence test or other-device test was performed. Sampling does not guarantee detection of brief access. Camera/microphone silence and proxy attribution edge cases remain unverified. See README for user-facing behavior and limitations.

## Repeating device checks

Version 0.2 follow-up: added a dedicated 48dp collapsed layout with three single-line rows labeled GPS:, Camera:, and Mic:. Build and lint pass; installed on the same phone and visually confirmed all three rows visible while collapsed. Monitoring continued successfully. No sensor logic changed.

Build the main APK, its instrumentation APK and `:sensor-fixture:assembleDebug`; install all three. Grant the main diagnostic setup described in README and notification permission. Grant CAMERA, RECORD_AUDIO, ACCESS_COARSE_LOCATION and ACCESS_FINE_LOCATION to dev.sensor.monitor.fixture. Then run:

```powershell
adb shell am instrument -w dev.sensor.monitor.test/dev.sensor.monitor.MonitorChecks
```

The test needs an unlocked, idle phone and briefly brings its own screens to the foreground. It ends the instrumented process. Uninstall dev.sensor.monitor.fixture and dev.sensor.monitor.test afterward, reopen Monitor and start it again.
