package dev.sensor.monitor;

import android.app.Activity;
import android.app.Instrumentation;
import android.app.NotificationManager;
import android.content.Intent;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import java.io.FileInputStream;
import java.util.function.BooleanSupplier;

public class MonitorChecks extends Instrumentation {
    private final StringBuilder results = new StringBuilder();
    @Override public void onCreate(Bundle arguments) { super.onCreate(arguments); start(); }
    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            Activity activity = startActivitySync(new Intent(getTargetContext(), MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            runOnMainSync(() -> {
                if (!MonitorService.running) findButton(activity.getWindow().getDecorView(), getTargetContext().getString(R.string.start)).performClick();
            });
            await(() -> MonitorService.running && MonitorService.readings.size() == 3
                    && MonitorService.readings.values().stream().allMatch(reading -> reading.error() == null), 25000, "Foreground monitoring and all three diagnostic queries");
            var notifications = getTargetContext().getSystemService(NotificationManager.class).getActiveNotifications();
            check(notifications.length == 1 && notifications[0].getNotification().actions.length == 3, "Ongoing notification has three category actions");
            shell("am start -n dev.sensor.monitor.fixture/.SensorActivity");
            for (Sensor sensor : Sensor.values()) {
                await(() -> hasFixture(sensor), 18000, sensor + " detects actual fixture sensor use with Monitor in background");
            }
            shell("am force-stop dev.sensor.monitor.fixture");
            await(() -> MonitorService.readings.values().stream().allMatch(reading -> reading.error() == null
                    && reading.active().stream().noneMatch(client -> client.packageName().equals("dev.sensor.monitor.fixture"))), 18000, "All fixture clients clear after sensor use stops");
            check(MonitorService.readings.values().stream().allMatch(reading -> reading.recent().stream().anyMatch(past -> past.client().packageName().equals("dev.sensor.monitor.fixture"))), "Stopped clients appear separately under recently observed");
            for (Sensor sensor : Sensor.values()) {
                var currentNotification = getTargetContext().getSystemService(NotificationManager.class).getActiveNotifications()[0].getNotification();
                currentNotification.actions[sensor.ordinal()].actionIntent.send();
                await(() -> sensor.name().equals(activity.getIntent().getStringExtra("sensor")), 5000, "Notification action opens " + sensor);
            }
            runOnMainSync(() -> findButton(activity.getWindow().getDecorView(), getTargetContext().getString(R.string.stop)).performClick());
            await(() -> !MonitorService.running, 5000, "Stop control stops background monitoring");
            check(getTargetContext().getSystemService(NotificationManager.class).getActiveNotifications().length == 0, "Stopping removes ongoing notification");
            await(() -> buttonExists(activity, getTargetContext().getString(R.string.start)), 5000, "Start control returns after stopping");
            runOnMainSync(() -> findButton(activity.getWindow().getDecorView(), getTargetContext().getString(R.string.start)).performClick());
            await(() -> MonitorService.running && MonitorService.readings.values().stream().allMatch(reading -> reading.error() == null), 25000, "Restart resumes monitoring");
            result.putString("stream", "\n" + results);
            finish(Activity.RESULT_OK, result);
        } catch (Throwable error) {
            result.putString("stream", "\n" + results + "FAIL: " + error + "\n");
            finish(Activity.RESULT_CANCELED, result);
        }
    }
    private boolean hasFixture(Sensor sensor) {
        var reading = MonitorService.readings.get(sensor);
        return reading != null && reading.error() == null && reading.active().stream().anyMatch(client -> client.packageName().equals("dev.sensor.monitor.fixture"));
    }
    private void await(BooleanSupplier predicate, long timeout, String message) throws Exception {
        long end = android.os.SystemClock.elapsedRealtime() + timeout;
        while (!predicate.getAsBoolean() && android.os.SystemClock.elapsedRealtime() < end) Thread.sleep(300);
        check(predicate.getAsBoolean(), message);
    }
    private void check(boolean success, String message) {
        if (!success) throw new AssertionError(message);
        results.append("PASS: ").append(message).append('\n');
        Bundle update = new Bundle(); update.putString("stream", "PASS: " + message + "\n"); sendStatus(0, update);
    }
    private Button findButton(View view, String label) {
        if (view instanceof Button button && button.getText().toString().equals(label)) return button;
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                Button found = findButton(group.getChildAt(i), label);
                if (found != null) return found;
            }
        }
        return null;
    }
    private boolean buttonExists(Activity activity, String label) {
        boolean[] found = {false};
        runOnMainSync(() -> found[0] = findButton(activity.getWindow().getDecorView(), label) != null);
        return found[0];
    }
    private void shell(String command) throws Exception {
        try (ParcelFileDescriptor descriptor = getUiAutomation().executeShellCommand(command);
             FileInputStream input = new FileInputStream(descriptor.getFileDescriptor())) {
            input.transferTo(java.io.OutputStream.nullOutputStream());
        }
    }
}
