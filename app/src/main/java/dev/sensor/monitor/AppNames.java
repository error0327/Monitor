package dev.sensor.monitor;

import android.content.Context;
import android.content.pm.PackageManager;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class AppNames {
    private static final Map<String, String> labels = new ConcurrentHashMap<>();
    static String label(Context context, AppOpsParser.Client client) {
        return labels.computeIfAbsent(client.uid() + "/" + client.packageName(), unused -> {
            String label = client.packageName();
            try {
                var info = context.getPackageManager().getApplicationInfo(client.packageName(), PackageManager.ApplicationInfoFlags.of(0));
                label = context.getPackageManager().getApplicationLabel(info).toString();
            } catch (PackageManager.NameNotFoundException ignored) { /* Package name remains a truthful fallback. */ }
            int profile = profile(client.uid());
            if (profile != android.os.Process.myUid() / 100000) {
                label += context.getString(R.string.profile_suffix, profile);
            }
            return label;
        });
    }

    private static int profile(String uid) {
        try {
            if (uid.startsWith("u") && uid.contains("a")) return Integer.parseInt(uid.substring(1, uid.indexOf('a')));
            return Integer.parseInt(uid) / 100000;
        } catch (NumberFormatException ignored) { return 0; }
    }
}
