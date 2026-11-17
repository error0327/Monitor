package dev.sensor.monitor;

import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class AppOpsParser {
    record Client(String uid, String packageName, String operation) {}
    private static final Pattern UID = Pattern.compile("^\\s*Uid ([^:]+):\\s*$");
    private static final Pattern PACKAGE = Pattern.compile("^\\s*Package ([A-Za-z0-9_.]+):\\s*$");
    private static final Pattern OP = Pattern.compile("^\\s*([A-Z][A-Z_0-9]+) \\(.*");
    private static final Set<String> SENSORS = Set.of("CAMERA", "RECORD_AUDIO", "FINE_LOCATION",
            "COARSE_LOCATION", "MONITOR_LOCATION", "MONITOR_HIGH_POWER_LOCATION");

    static List<Client> parse(String text) {
        if (!text.contains("AppOps Uid Op State") || text.contains("Permission Denial")
                || text.contains("SecurityException")) {
            throw new IllegalArgumentException("Activity records unavailable or format unsupported");
        }
        String uid = null, packageName = null, operation = null;
        Set<Client> clients = new LinkedHashSet<>();
        for (String line : text.split("\\R")) {
            if (line.startsWith("History:") || line.startsWith("Historical App Ops")) break;
            Matcher match = UID.matcher(line);
            if (match.matches()) {
                uid = match.group(1);
                packageName = null;
                operation = null;
                continue;
            }
            match = PACKAGE.matcher(line);
            if (match.matches()) {
                packageName = match.group(1);
                operation = null;
                continue;
            }
            match = OP.matcher(line);
            if (match.matches()) operation = match.group(1);
            if (line.stripLeading().startsWith("Running start at:")) {
                if (uid == null || packageName == null || operation == null) {
                    throw new IllegalArgumentException("Incomplete activity record");
                }
                if (SENSORS.contains(operation)) clients.add(new Client(uid, packageName, operation));
            }
        }
        return new ArrayList<>(clients);
    }
}
