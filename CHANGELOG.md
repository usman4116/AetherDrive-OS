# 0.5.0 · 2 January 2027

- Brand-first setup, personal greeting on launch and wake, optional charging trigger, custom local logos and Garage preview.
- Expanded Lahore streets and local place search, pin destinations, route overview, alternative selection and automatic following on movement.
- Same mobile application ID as 0.4. The earlier os.aether package remains separate.

# 0.4.0 Mobile diagnostic alpha

- Added portrait and landscape navigation, eight gauge themes, location diagnostics, a standalone Bluetooth OBD page and phone shortcuts. Browsing before a trip works without a speed sensor.
- Bundled a larger offline Lahore road map with pan, zoom and recenter. Added local music queue controls, Android Auto settings and connection guidance. Removed CarPlay from the interface.
- Uses a separate app ID and debug certificate. This preserves the earlier installation and its data. No automatic migration.

# 0.3.0 diagnostic alpha

- Added phone media browsing, persistent opt-in audio selection, manufacturer shortcuts and a connection checklist.
- Added optional single-session receiver recovery, per-reading OBD timeout, adapter retry and thermal frame limiting.
- Added restricted GLB geometry, local service dates, offline English guidance and remaining time at current speed.
- Added Android playback instrumentation, UI coverage, test dependency caching and checksum checks.

# 0.2.1 diagnostic alpha

- Skip unchanged dashboard text to let Android accessibility and UI automation settle after startup. Remove stale XML before emulator assertions.

# 0.2.0 diagnostic alpha

- Added experimental authenticated USB and Bluetooth-assisted Wi-Fi projection, optional microphone input, media rendering and touch forwarding.
- Precomputed bundled road data and delivered route callbacks through the main handler even when the map is detached.
- Added per-driver night mode, app pinning, portable profile backups, local playback volume and 15-second seeking.
- Added Android 8.1 and 15 JVM UI tests, receiver tests, emulator checks and source export under AGPL v3.

# 0.1.0 diagnostic alpha
Initial local Android project. Adds dashboard, profile and vehicle setup, local player, launcher, experimental foreground GPS and optional OBD inputs, generic 3D renderer, packaged Lahore streets, Java test cases, Gradle tasks and bench instructions.
