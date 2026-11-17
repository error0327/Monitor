package dev.sensor.monitor.fixture;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.params.SessionConfiguration;
import android.hardware.camera2.params.OutputConfiguration;
import android.graphics.ImageFormat;
import android.media.ImageReader;
import java.util.List;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.widget.TextView;

/** Temporary device test: opens sensors but does not save frames, audio or coordinates. */
public class SensorActivity extends Activity {
    private CameraDevice camera;
    private ImageReader frames;
    private AudioRecord audio;
    private LocationManager locations;
    private final LocationListener listener = location -> {};
    private TextView status;
    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        status = new TextView(this);
        status.setPadding(40, 170, 40, 40); status.setTextSize(22);
        status.setText("Monitor sensor test\n\nTemporary camera, microphone and GPS access.\nNo images, audio files or coordinates are saved.\n");
        setContentView(status);
    }
    @Override protected void onResume() {
        super.onResume();
        try {
            CameraManager cameras = getSystemService(CameraManager.class);
            cameras.openCamera(cameras.getCameraIdList()[0], new CameraDevice.StateCallback() {
                @Override public void onOpened(CameraDevice device) {
                    camera = device;
                    try {
                        frames = ImageReader.newInstance(640, 480, ImageFormat.YUV_420_888, 2);
                        frames.setOnImageAvailableListener(source -> {
                            try (var image = source.acquireLatestImage()) { /* Discard immediately, without reading pixel data. */ }
                        }, new Handler(Looper.getMainLooper()));
                        device.createCaptureSession(new SessionConfiguration(SessionConfiguration.SESSION_REGULAR,
                                List.of(new OutputConfiguration(frames.getSurface())), getMainExecutor(), new CameraCaptureSession.StateCallback() {
                            @Override public void onConfigured(CameraCaptureSession session) {
                                try {
                                    var request = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
                                    request.addTarget(frames.getSurface());
                                    session.setRepeatingRequest(request.build(), null, new Handler(Looper.getMainLooper()));
                                    status.append("\nCamera streaming (frames discarded)");
                                } catch (Exception error) { status.append("\nCamera request error: " + error.getClass().getSimpleName()); }
                            }
                            @Override public void onConfigureFailed(CameraCaptureSession session) { status.append("\nCamera session failed"); }
                        }));
                    } catch (Exception error) { status.append("\nCamera setup error: " + error.getClass().getSimpleName()); }
                }
                @Override public void onDisconnected(CameraDevice device) { device.close(); }
                @Override public void onError(CameraDevice device, int error) { device.close(); status.append("\nCamera error " + error); }
            }, new Handler(Looper.getMainLooper()));
            int buffer = AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
            audio = new AudioRecord(MediaRecorder.AudioSource.MIC, 16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, buffer * 2);
            audio.startRecording();
            status.append("\nMicrophone open (no audio read or saved)");
            locations = getSystemService(LocationManager.class);
            locations.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, listener);
            status.append("\nGPS requested (coordinates discarded)");
        } catch (Exception error) { status.append("\nTest setup error: " + error.getClass().getSimpleName()); }
    }
    @Override protected void onPause() {
        if (camera != null) { camera.close(); camera = null; }
        if (frames != null) { frames.close(); frames = null; }
        if (audio != null) { audio.stop(); audio.release(); audio = null; }
        if (locations != null) locations.removeUpdates(listener);
        super.onPause();
    }
}
