package dev.sensor.monitor;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.List;

public class ActivityTrackerTest {
    private final AppOpsParser.Client client = new AppOpsParser.Client("u0a42", "example.app", "CAMERA");
    @Test public void stopMovesClientToRecentlyObservedAndExpires() {
        ActivityTracker tracker = new ActivityTracker();
        tracker.success(List.of(client), 1000);
        assertEquals(1, tracker.reading().active().size());
        tracker.success(List.of(), 3000);
        assertTrue(tracker.reading().active().isEmpty());
        assertEquals(1, tracker.reading().recent().size());
        tracker.success(List.of(), 65001);
        assertTrue(tracker.reading().recent().isEmpty());
    }
    @Test public void failureShowsUnavailableAndPreservesLastSuccessfulTime() {
        ActivityTracker tracker = new ActivityTracker();
        tracker.success(List.of(client), 1000);
        tracker.failure("Access unavailable");
        assertEquals("Access unavailable", tracker.reading().error());
        assertEquals(1000, tracker.reading().updatedAt());
        assertTrue(tracker.reading().active().isEmpty());
        assertTrue(tracker.reading().recent().isEmpty());
    }
    @Test public void restartingClientLeavesRecentList() {
        ActivityTracker tracker = new ActivityTracker();
        tracker.success(List.of(client), 1000);
        tracker.success(List.of(), 3000);
        tracker.success(List.of(client), 5000);
        assertTrue(tracker.reading().recent().isEmpty());
    }
    @Test public void multipleOperationsForSameAppAppearOnce() {
        ActivityTracker tracker = new ActivityTracker();
        tracker.success(List.of(client, new AppOpsParser.Client("u0a42", "example.app", "FINE_LOCATION")), 1000);
        assertEquals(1, tracker.reading().active().size());
    }
}
