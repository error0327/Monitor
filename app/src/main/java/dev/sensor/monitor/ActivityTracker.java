package dev.sensor.monitor;

import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

final class ActivityTracker {
    record Recent(AppOpsParser.Client client, long lastSeenAt) {}
    record Reading(List<AppOpsParser.Client> active, List<Recent> recent, String error, long updatedAt) {}
    private Map<String, AppOpsParser.Client> previous = new LinkedHashMap<>();
    private final Map<String, Recent> recent = new LinkedHashMap<>();
    private Reading reading = new Reading(List.of(), List.of(), "Waiting for first update", 0);

    void success(List<AppOpsParser.Client> clients, long now) {
        Map<String, AppOpsParser.Client> current = new LinkedHashMap<>();
        for (AppOpsParser.Client client : clients) current.put(key(client), client);
        for (var entry : previous.entrySet()) {
            if (!current.containsKey(entry.getKey())) recent.put(entry.getKey(), new Recent(entry.getValue(), reading.updatedAt()));
        }
        recent.entrySet().removeIf(entry -> current.containsKey(entry.getKey()) || now - entry.getValue().lastSeenAt() > 60_000);
        previous = current;
        reading = new Reading(List.copyOf(current.values()), List.copyOf(recent.values()), null, now);
    }

    void failure(String message) {
        previous.clear();
        recent.clear();
        reading = new Reading(List.of(), List.of(), message, reading.updatedAt());
    }
    Reading reading() { return reading; }
    private String key(AppOpsParser.Client client) { return client.uid() + "/" + client.packageName(); }
}
