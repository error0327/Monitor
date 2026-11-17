package dev.sensor.monitor;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/** Reads only operation metadata. Never stores or logs raw device diagnostics. */
final class DiagnosticReader implements AutoCloseable {
    private static final java.util.regex.Pattern OPERATION = java.util.regex.Pattern.compile("[A-Z][A-Z_0-9]+ \\(.*");
    private final ScheduledExecutorService watchdog = Executors.newSingleThreadScheduledExecutor();
    private volatile Process process;
    private volatile boolean closed;

    List<AppOpsParser.Client> read(String operation) throws Exception {
        if (closed || Thread.currentThread().isInterrupted()) throw new InterruptedException();
        Process child = new ProcessBuilder("/system/bin/dumpsys", "-t", "3", "appops",
                "--op-data", "--no-restrictions", "--op", operation).redirectErrorStream(true).start();
        process = child;
        if (closed) { child.destroyForcibly(); throw new InterruptedException(); }
        ScheduledFuture<?> timeout = watchdog.schedule(child::destroyForcibly, 4, TimeUnit.SECONDS);
        StringBuilder relevant = new StringBuilder();
        int chars = 0;
        boolean reachedHistory = false;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(child.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                chars += line.length();
                if (chars > 8_000_000) throw new IllegalStateException("Activity report exceeded size limit");
                if (line.startsWith("History:")) { reachedHistory = true; break; }
                // Filter before parsing to avoid retaining histories and access timestamps.
                String trimmed = line.stripLeading();
                if (line.contains("AppOps Uid Op State") || trimmed.startsWith("Uid ")
                        || trimmed.startsWith("Package ") || trimmed.startsWith("Running start at:")
                        || OPERATION.matcher(trimmed).matches()
                        || line.contains("Permission Denial") || line.contains("SecurityException")) {
                    relevant.append(line).append('\n');
                }
            }
            if (!reachedHistory && (!child.waitFor(1, TimeUnit.SECONDS) || child.exitValue() != 0)) {
                throw new IllegalStateException("Activity report could not be read");
            }
            if (timeout.isDone()) throw new IllegalStateException("Activity report timed out");
            return AppOpsParser.parse(relevant.toString());
        } finally {
            timeout.cancel(false);
            child.destroyForcibly();
            process = null;
        }
    }

    @Override public void close() {
        closed = true;
        Process child = process;
        if (child != null) child.destroyForcibly();
        watchdog.shutdownNow();
    }
}
