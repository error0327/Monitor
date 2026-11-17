package dev.sensor.monitor;

enum Sensor {
    LOCATION(R.string.location, R.drawable.ic_location, 0xff8ab4ff,
            new String[]{"FINE_LOCATION", "COARSE_LOCATION", "MONITOR_HIGH_POWER_LOCATION"}),
    CAMERA(R.string.camera, R.drawable.ic_camera, 0xff84ddbf, new String[]{"CAMERA"}),
    MICROPHONE(R.string.microphone, R.drawable.ic_mic, 0xffffcd86, new String[]{"RECORD_AUDIO"});

    final int title, icon, color;
    final String[] operations;
    Sensor(int title, int icon, int color, String[] operations) {
        this.title = title; this.icon = icon; this.color = color; this.operations = operations;
    }
}
