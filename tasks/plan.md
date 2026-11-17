# Implementation plan

The user approved the specification and USB-granted access approach on 2026-11-17.

1. Create a minimal native project and parser regression tests. Prove DUMP access from the installed app before investing in the complete interface.
2. Implement bounded diagnostic sampling, truthful active/idle/unavailable states, and a foreground service with an ongoing notification.
3. Add three tappable notification sections and a readable live dashboard with start/stop and setup instructions.
4. Build, test and lint; install and grant only required access. Verify background polling and real sensor start/stop transitions on the connected OnePlus. Document limits and deliver the APK.

Dependencies: diagnostic access → parsed state → service → notification/dashboard → device validation.

No rooting, Shizuku installation, changes to other apps' permissions, or automatic reboot startup.
