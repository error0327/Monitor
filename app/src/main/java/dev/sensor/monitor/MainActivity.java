package dev.sensor.monitor;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.DateFormat;
import java.util.EnumMap;

public class MainActivity extends Activity {
    private static final int BACKGROUND = 0xff0c131b, SURFACE = 0xff17222d, TEXT = 0xffeef4f8, MUTED = 0xffacbac9;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final EnumMap<Sensor, LinearLayout> bodies = new EnumMap<>(Sensor.class);
    private final EnumMap<Sensor, TextView> times = new EnumMap<>(Sensor.class);
    private final EnumMap<Sensor, String> fingerprints = new EnumMap<>(Sensor.class);
    private Button toggle;
    private TextView status;
    private Sensor selected;
    private boolean pendingStart;
    private final Runnable refresh = new Runnable() {
        @Override public void run() { update(); handler.postDelayed(this, 1000); }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        readSelection(getIntent());
        build();
    }
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        readSelection(intent);
        build();
    }
    private void readSelection(Intent intent) {
        selected = null;
        try { if (intent.hasExtra("sensor")) selected = Sensor.valueOf(intent.getStringExtra("sensor")); }
        catch (IllegalArgumentException ignored) { /* Unknown category opens all sensors. */ }
    }

    private void build() {
        bodies.clear(); times.clear(); fingerprints.clear();
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BACKGROUND);
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            var bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        LinearLayout root = column();
        root.setPadding(dp(24), dp(24), dp(24), dp(30));
        scroll.addView(root);
        setContentView(scroll);
        TextView eyebrow = text(getString(R.string.eyebrow), 12, 0xff84ddbf);
        eyebrow.setLetterSpacing(.16f);
        root.addView(eyebrow);
        TextView title = text(getString(selected == null ? R.string.headline : selected.title), 36, TEXT);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setAccessibilityHeading(true);
        add(root, title, 14);
        add(root, text(getString(R.string.intro), 15, MUTED), 12);
        status = text("", 14, MUTED);
        status.setPadding(dp(14), dp(12), dp(14), dp(12));
        status.setBackground(shape(0xff1a2c2c, 12, 0xff294640));
        add(root, status, 24);
        toggle = button(getString(R.string.start));
        toggle.setOnClickListener(view -> {
            if (MonitorService.running) { stopService(new Intent(this, MonitorService.class)); update(); }
            else startMonitor();
        });
        add(root, toggle, 12);
        if (selected != null) {
            Button all = button(getString(R.string.all_sensors));
            all.setBackgroundTintList(android.content.res.ColorStateList.valueOf(SURFACE));
            all.setTextColor(TEXT);
            all.setOnClickListener(view -> { selected = null; build(); });
            add(root, all, 8);
        }
        for (Sensor sensor : Sensor.values()) {
            if (selected != null && selected != sensor) continue;
            LinearLayout card = column();
            card.setPadding(dp(18), dp(18), dp(18), dp(18));
            card.setBackground(shape(SURFACE, 20, 0xff293a49));
            LinearLayout heading = new LinearLayout(this);
            heading.setGravity(Gravity.CENTER_VERTICAL);
            ImageView icon = new ImageView(this);
            icon.setImageResource(sensor.icon); icon.setColorFilter(sensor.color);
            icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            heading.addView(icon, new LinearLayout.LayoutParams(dp(24), dp(24)));
            TextView label = text(getString(sensor.title), 20, TEXT);
            label.setPadding(dp(12), 0, 0, 0); label.setAccessibilityHeading(true);
            heading.addView(label);
            card.addView(heading);
            LinearLayout body = column();
            add(card, body, 18); bodies.put(sensor, body);
            TextView time = text("", 12, MUTED);
            add(card, time, 12); times.put(sensor, time);
            add(root, card, 16);
        }
        add(root, text(getString(R.string.category_hint), 13, MUTED), 18);
        TextView privateTitle = text(getString(R.string.local_note), 16, TEXT);
        privateTitle.setAccessibilityHeading(true);
        add(root, privateTitle, 26);
        add(root, text(getString(R.string.local_detail), 13, MUTED), 8);
        add(root, text(getString(R.string.sampling_note), 13, MUTED), 10);
        Button setup = button(getString(R.string.setup));
        setup.setBackgroundTintList(android.content.res.ColorStateList.valueOf(SURFACE));
        setup.setTextColor(MUTED);
        setup.setOnClickListener(view -> showSetup());
        add(root, setup, 18);
        update();
    }

    private boolean hasAccess() {
        return checkSelfPermission(Manifest.permission.DUMP) == PackageManager.PERMISSION_GRANTED
                && checkSelfPermission("android.permission.PACKAGE_USAGE_STATS") == PackageManager.PERMISSION_GRANTED;
    }
    private void startMonitor() {
        if (!hasAccess()) { showSetup(); return; }
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            pendingStart = true;
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
            return;
        }
        NotificationManager manager = getSystemService(NotificationManager.class);
        var channel = manager.getNotificationChannel("sensor_activity");
        if (!manager.areNotificationsEnabled() || (channel != null && channel.getImportance() == NotificationManager.IMPORTANCE_NONE)) {
            new AlertDialog.Builder(this).setMessage(R.string.notification_needed)
                    .setPositiveButton(R.string.notification_settings, (dialog, which) -> startActivity(
                            new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())))
                    .setNegativeButton(R.string.close, null).show();
            return;
        }
        try { startForegroundService(new Intent(this, MonitorService.class)); }
        catch (RuntimeException error) { Toast.makeText(this, R.string.service_failed, Toast.LENGTH_LONG).show(); }
        handler.postDelayed(this::update, 300);
    }
    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grants) {
        super.onRequestPermissionsResult(requestCode, permissions, grants);
        if (requestCode == 1 && pendingStart) {
            pendingStart = false;
            if (grants.length > 0 && grants[0] == PackageManager.PERMISSION_GRANTED) startMonitor();
        }
    }
    private void showSetup() {
        new AlertDialog.Builder(this).setTitle(R.string.setup_title)
                .setMessage(getString(R.string.setup_detail) + "\n\n" + getString(R.string.setup_command) + "\n\n" + getString(R.string.sampling_note))
                .setPositiveButton(R.string.close, null).show();
    }

    private void update() {
        if (status == null) return;
        boolean running = MonitorService.running;
        boolean unavailable = running && MonitorService.readings.values().stream().anyMatch(reading -> reading.error() != null);
        status.setText(running ? unavailable ? R.string.unavailable : R.string.monitoring : R.string.stopped);
        status.setTextColor(unavailable ? 0xffffcd86 : 0xff84ddbf);
        toggle.setText(running ? R.string.stop : R.string.start);
        for (Sensor sensor : bodies.keySet()) {
            ActivityTracker.Reading reading = MonitorService.readings.get(sensor);
            String key = running + ":" + (reading == null ? "" : reading.active() + ":" + reading.recent() + ":" + reading.error());
            if (!key.equals(fingerprints.get(sensor))) {
                LinearLayout body = bodies.get(sensor);
                body.removeAllViews();
                if (!running) body.addView(text(getString(R.string.paused), 15, MUTED));
                else if (reading == null) body.addView(text(getString(R.string.waiting), 15, MUTED));
                else if (reading.error() != null) {
                    body.addView(text(getString(R.string.unavailable), 16, 0xffffcd86));
                    add(body, text(reading.error(), 13, MUTED), 6);
                } else {
                    body.addView(text(reading.active().isEmpty() ? getString(R.string.idle) : getResources().getQuantityString(R.plurals.active_count, reading.active().size(), reading.active().size()), 15, sensor.color));
                    for (var client : reading.active()) addClient(body, client, null);
                    if (!reading.recent().isEmpty()) {
                        TextView recent = text(getString(R.string.recent), 10, MUTED);
                        recent.setLetterSpacing(.08f); add(body, recent, 20);
                        for (var past : reading.recent()) addClient(body, past.client(), getString(R.string.last_seen, time(past.lastSeenAt())));
                    }
                }
                fingerprints.put(sensor, key);
            }
            TextView updated = times.get(sensor);
            updated.setText(!running || reading == null || reading.updatedAt() == 0 ? ""
                    : getString(reading.error() == null ? R.string.updated : R.string.last_success, time(reading.updatedAt())));
            updated.setVisibility(updated.length() == 0 ? View.GONE : View.VISIBLE);
        }
    }
    private void addClient(LinearLayout body, AppOpsParser.Client client, String detail) {
        add(body, text(AppNames.label(this, client), 17, TEXT), 12);
        TextView pkg = text(client.packageName(), 12, MUTED); pkg.setTextIsSelectable(true);
        add(body, pkg, 3);
        if (detail != null) add(body, text(detail, 12, MUTED), 3);
    }
    private String time(long millis) { return DateFormat.getTimeInstance(DateFormat.MEDIUM).format(millis); }
    private LinearLayout column() { LinearLayout view = new LinearLayout(this); view.setOrientation(LinearLayout.VERTICAL); return view; }
    private TextView text(String value, int sp, int color) {
        TextView view = new TextView(this); view.setText(value); view.setTextSize(sp); view.setTextColor(color);
        view.setFontFeatureSettings("kern"); view.setLineSpacing(dp(2), 1f); return view;
    }
    private Button button(String value) {
        Button button = new Button(this); button.setText(value); button.setAllCaps(false); button.setTextSize(15);
        button.setMinHeight(dp(52)); button.setTextColor(BACKGROUND);
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff84ddbf));
        return button;
    }
    private GradientDrawable shape(int color, int radius, int border) {
        GradientDrawable drawable = new GradientDrawable(); drawable.setColor(color); drawable.setCornerRadius(dp(radius)); drawable.setStroke(dp(1), border); return drawable;
    }
    private void add(LinearLayout parent, View child, int top) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2); params.topMargin = dp(top); parent.addView(child, params);
    }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    @Override protected void onResume() { super.onResume(); handler.removeCallbacks(refresh); handler.post(refresh); }
    @Override protected void onPause() { handler.removeCallbacks(refresh); super.onPause(); }
    @Override protected void onDestroy() { handler.removeCallbacksAndMessages(null); super.onDestroy(); }
}
