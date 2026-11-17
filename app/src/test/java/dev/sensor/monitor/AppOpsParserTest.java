package dev.sensor.monitor;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.List;

public class AppOpsParserTest {
    private static String dump(String body) { return "AppOps Service state:\nAppOps Uid Op State\n" + body; }

    @Test public void historicalAccessAndPermissionAreNotActive() {
        assertTrue(AppOpsParser.parse(dump("  Uid u0a42:\n    Package example.camera:\n      CAMERA (allow):\n        null=[\n          Access: [top-s] 2026-11-17 12:00:00.000 duration=+2s\n        ]\n")).isEmpty());
    }

    @Test public void runningAttributionSurvivesOtherStoppedAttributions() {
        List<AppOpsParser.Client> clients = AppOpsParser.parse(dump("  Uid u0a42:\n    Package example.camera:\n      CAMERA (allow):\n        first=[\n          Running start at: +3s\n        ]\n        second=[\n          Access: [top-s] 2026-11-17 12:00:00.000 duration=+2s\n        ]\n"));
        assertEquals(List.of(new AppOpsParser.Client("u0a42", "example.camera", "CAMERA")), clients);
    }

    @Test public void preservesMultipleAppsAndProfilesAndDeduplicatesAttributions() {
        String body = "  Uid u0a42:\n    Package example.one:\n      RECORD_AUDIO (allow):\n        a=[\n          Running start at: +3s\n        ]\n        b=[\n          Running start at: +2s\n        ]\n  Uid u10a42:\n    Package example.one:\n      RECORD_AUDIO (allow):\n        null=[\n          Running start at: +1s\n        ]\n  Uid u0a43:\n    Package example.two:\n      CAMERA (allow):\n        null=[\n          Running start at: +4s\n        ]\n";
        assertEquals(3, AppOpsParser.parse(dump(body)).size());
    }

    @Test public void ignoresOtherOpsAndHistoricalSection() {
        String body = "  Uid u0a42:\n    Package example.app:\n      VIBRATE (allow):\n        Running start at: +1s\nHistory: mode=enabled\n  Uid u0a43:\n    Package example.old:\n      CAMERA (allow):\n        Running start at: +2s\n";
        assertTrue(AppOpsParser.parse(dump(body)).isEmpty());
    }

    @Test public void supportsLocationMonitoringAndFineLocation() {
        for (String operation : List.of("FINE_LOCATION", "COARSE_LOCATION", "MONITOR_LOCATION", "MONITOR_HIGH_POWER_LOCATION")) {
            assertEquals(operation, AppOpsParser.parse(dump("  Uid 1000:\n    Package android:\n      " + operation + " (allow):\n        Running start at: +1s\n")).get(0).operation());
        }
    }

    @Test public void permissionDenialIsNotIdle() { assertInvalid("Permission Denial: can't dump appops"); }
    @Test public void unknownFormatIsNotIdle() { assertInvalid("Some new unexpected format"); }
    @Test public void orphanRunningRecordIsRejected() { assertInvalid(dump("  Running start at: +1s\n")); }
    private void assertInvalid(String text) {
        assertThrows(IllegalArgumentException.class, () -> AppOpsParser.parse(text));
    }
}
