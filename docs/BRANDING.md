# Sensor Shield icon

On 2026-11-18 the user selected option 1, Sensor Shield, from four generated icon concepts.

The selected original is preserved without raster edits in `app/src/main/res/drawable-nodpi/sensor_shield.png` (1254 × 1254 pixels). This is the full-color launcher artwork. `launcher_foreground.xml` scales it within an adaptive icon's foreground; the navy background fills beyond it for different launcher masks. `ic_launcher.xml` also supplies a monochrome themed-icon version. The notification's small icon is a matching single-color shield/aperture vector, as Android notification icons require an alpha silhouette.

The original concept was generated with the built-in image generation tool using this prompt:

> A premium Android app icon concept for Monitor, a privacy utility that identifies apps using GPS, camera and microphone. Single bold mint-teal shield silhouette with a simple circular camera-like sensor aperture cut into its center, plus a tiny vivid blue live-status dot at the upper right of the aperture. Dark midnight navy rounded-square tile. Sophisticated flat vector-like geometry, restrained soft dimensional highlights, strong silhouette, generous safe area for Android adaptive icon cropping, readable at 48px. Straight-on square icon, centered, fills most of the canvas. No words, letters, numbers, exclamation marks, mockup phone, border or extraneous elements.

Version 0.3 changes the icon only. A clean build and lint passed. The update was installed on the connected OnePlus, the full-color icon was visually confirmed in Android App info, and monitoring was restarted with successful readings for all three categories. The themed monochrome rendition is supplied but was not separately enabled and visually tested on the device.
