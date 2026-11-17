package dev.sensor.monitor;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView result = new TextView(this);
        result.setText("Checking sensor diagnostic access…");
        result.setPadding(30, 120, 30, 30);
        setContentView(result);
        new Thread(() -> {
            String status;
            try (DiagnosticReader reader = new DiagnosticReader()) {
                status = "Diagnostic access works. Active camera clients: " + reader.read("CAMERA").size();
            } catch (Exception error) {
                status = "Diagnostic access unavailable: " + error.getMessage();
            }
            String message = status;
            android.util.Log.i("MonitorProbe", message);
            runOnUiThread(() -> result.setText(message));
        }).start();
    }
}
