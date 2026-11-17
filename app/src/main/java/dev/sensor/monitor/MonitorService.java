package dev.sensor.monitor;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.os.IBinder;
import android.widget.RemoteViews;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

public class MonitorService extends Service {
    private static final String CHANNEL = "sensor_activity";
    private static final int NOTIFICATION_ID = 1;
    static volatile boolean running;
    static volatile Map<Sensor, ActivityTracker.Reading> readings = Map.of();
    private final EnumMap<Sensor, ActivityTracker> trackers = new EnumMap<>(Sensor.class);
    private final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor();
    private final DiagnosticReader reader = new DiagnosticReader();
    private String previousNotification = "";
    private long lastNotificationAt;
    private volatile boolean stopped;

    @Override public void onCreate() {
        super.onCreate();
        for (Sensor sensor : Sensor.values()) trackers.put(sensor, new ActivityTracker());
        publish();
        NotificationChannel channel = new NotificationChannel(CHANNEL, getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW);
        channel.setDescription(getString(R.string.channel_description));
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
        startForeground(NOTIFICATION_ID, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        running = true;
        worker.scheduleWithFixedDelay(this::sample, 0, 2, TimeUnit.SECONDS);
    }

    private void sample() {
        for (Sensor sensor : Sensor.values()) {
            if (stopped || Thread.currentThread().isInterrupted()) return;
            ActivityTracker tracker = trackers.get(sensor);
            try {
                if (checkSelfPermission(Manifest.permission.DUMP) != PackageManager.PERMISSION_GRANTED) {
                    throw new SecurityException(getString(R.string.permission_missing));
                }
                List<AppOpsParser.Client> clients = new ArrayList<>();
                for (String operation : sensor.operations) clients.addAll(reader.read(operation));
                tracker.success(clients, System.currentTimeMillis());
            } catch (Exception error) {
                tracker.failure(getString(error instanceof SecurityException ? R.string.permission_missing : R.string.query_failed));
            }
        }
        synchronized (this) {
            if (stopped) return;
            publish();
            String fingerprint = readings.toString().replaceAll("updatedAt=\\d+", "updatedAt=0");
            long now = System.currentTimeMillis();
            if (!fingerprint.equals(previousNotification) || now - lastNotificationAt >= 15_000) {
                getSystemService(NotificationManager.class).notify(NOTIFICATION_ID, notification());
                previousNotification = fingerprint;
                lastNotificationAt = now;
            }
        }
    }

    private void publish() {
        EnumMap<Sensor, ActivityTracker.Reading> snapshot = new EnumMap<>(Sensor.class);
        for (Sensor sensor : Sensor.values()) snapshot.put(sensor, trackers.get(sensor).reading());
        readings = Collections.unmodifiableMap(snapshot);
    }

    private Notification notification() {
        RemoteViews expanded = new RemoteViews(getPackageName(), R.layout.notification_expanded);
        RemoteViews collapsed = new RemoteViews(getPackageName(), R.layout.notification_collapsed);
        int[] rows = {R.id.location_row, R.id.camera_row, R.id.microphone_row};
        int[] apps = {R.id.location_apps, R.id.camera_apps, R.id.microphone_apps};
        int[] compact = {R.id.location_compact, R.id.camera_compact, R.id.microphone_compact};
        int[] compactLabels = {R.string.gps_short, R.string.camera, R.string.mic_short};
        StringBuilder summary = new StringBuilder();
        long updated = 0;
        for (Sensor sensor : Sensor.values()) {
            ActivityTracker.Reading reading = readings.get(sensor);
            String text = getString(R.string.waiting);
            if (reading != null) {
                updated = Math.max(updated, reading.updatedAt());
                text = reading.error() != null ? getString(R.string.notification_unknown)
                        : reading.active().isEmpty() ? getString(R.string.notification_idle)
                        : reading.active().stream().map(client -> AppNames.label(this, client)).collect(Collectors.joining(", "));
            }
            expanded.setTextViewText(apps[sensor.ordinal()], text);
            collapsed.setTextViewText(compact[sensor.ordinal()], getString(compactLabels[sensor.ordinal()]) + ": " + text);
            expanded.setOnClickPendingIntent(rows[sensor.ordinal()], open(sensor));
            if (summary.length() > 0) summary.append(" · ");
            summary.append(getString(sensor.title)).append(": ").append(text);
        }
        return new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_monitor).setContentTitle(getString(R.string.notification_title))
                .setContentText(summary.toString()).setContentIntent(open(null))
                .setStyle(new Notification.DecoratedCustomViewStyle())
                .setCustomContentView(collapsed).setCustomBigContentView(expanded)
                .setSubText(updated == 0 ? getString(R.string.waiting) : getString(R.string.updated, DateFormat.getTimeInstance(DateFormat.MEDIUM).format(updated)))
                .setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .addAction(new Notification.Action.Builder(null, getString(R.string.gps_short), open(Sensor.LOCATION)).build())
                .addAction(new Notification.Action.Builder(null, getString(R.string.camera), open(Sensor.CAMERA)).build())
                .addAction(new Notification.Action.Builder(null, getString(R.string.mic_short), open(Sensor.MICROPHONE)).build())
                .build();
    }

    private PendingIntent open(Sensor sensor) {
        Intent intent = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (sensor != null) intent.putExtra("sensor", sensor.name());
        return PendingIntent.getActivity(this, sensor == null ? 0 : sensor.ordinal() + 1, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) { return START_NOT_STICKY; }
    @Override public IBinder onBind(Intent intent) { return null; }
    @Override public void onDestroy() {
        synchronized (this) {
            stopped = true;
            running = false;
            readings = Map.of();
            stopForeground(STOP_FOREGROUND_REMOVE);
        }
        reader.close();
        worker.shutdownNow();
        super.onDestroy();
    }
    @Override protected void dump(FileDescriptor fd, PrintWriter out, String[] args) {
        out.println("Monitor running=" + running);
        for (var entry : readings.entrySet()) {
            out.println(entry.getKey() + " " + entry.getValue());
        }
    }
}
