# Diagnostic verification · 31 December 2026

## Reproducible software tests

Run scripts/build test from the root. The tests use Java assertions with synthetic inputs, separate from APK sources. They read the actual packaged region and all three external body presets. No recorded driving trace or hardware is represented. See docs/test-results for build output.

| Area | Outcome | Scope |
|---|---|---|
| Motion | Passed JVM | Startup, low-speed drift, acceleration, deceleration, stop, resume, estimated trip end, lost and poor fixes, future timestamp, implausible jump and distance fallback |
| Direction | Passed JVM | Missing orientation stays unknown, aligned U-turn avoids reverse, three strong opposing readings permit an estimate |
| OBD | Passed JVM | Valid speed preferred, invalid input ignored, GPS-only and stale fallback, strict RPM and temperature response decoding |
| Offline data | Passed JVM | Directed fixture, unreachable destination, turn cue, corrupt digest, malformed coordinates and edges, bounded reads |
| Lahore package | Passed JVM | 19,165 vertices, 24,231 segments and 351 named streets. All 20 routes from vertex zero to the last 20 vertices were connected. This does not measure accuracy or coverage. |
| Presets | Passed JVM | Three imported shape payloads validated, NaN rejected |
| Android UI and GL | Experimental | See emulator notes. No physical panel verified. |

## Emulator notes

AOSP API 27 x86 with software CPU emulation and SwiftShader, 1280×720, 200 dpi. The first build with the bundled region installed with adb install -r -g. Android launched os.aether/.Dash and showed the welcome dialog, dock and generic 3D hatchback. Android System UI and system process timeouts interrupted testing. The emulator had no KVM and boot took about 480 seconds. Screenshots are diagnostic observations. This run does not qualify UI responsiveness, onboarding completion or real sensors. A later rebuild adds an icon, region loading text, batched road drawing and additional input checks. Run scripts/smoke only on an unlocked dedicated emulator.

## Device checklist

Use a passenger or a stationary test bench. Record an independent reference and actual observed output per scenario in docs/test-results/device.csv. The item numbers refer to section 31 of the product brief. No physical tests have been marked passed.

1. **1–6 and 12–14** Start stationary. Confirm fresh zero, launch, accelerate, slow, wait at a signal, resume, stop in a long queue and end the trip. Compare timing and recorded distance. Restart during an active trip and verify the lock persists. Record extended-stop false positives.
2. **7, 8 and 29** Compare known forward, reverse and U-turn movements on a closed course with a calibrated fixed panel. Disable heading and verify unknown. Never use the output as a reversing aid.
3. **9–11, 25 and 30** Remove GPS reception, disable location and revoke permission. Confirm loss clears speed within the expiry plus polling interval, retains trips and locks controls. Check recovery and stationary drift with no OBD.
4. **15–17** Bench-test a paired adapter. Compare speed with a reference. Remove power, send malformed test responses on a simulator, and verify timeout, fallback and GPS-only behavior.
5. **18–19** External handoff only. Confirm safe failure with no receiver installed. Integrated wired and wireless sessions and authorized CarPlay remain unimplemented.
6. **20–24** Disconnect all networks and use an AOSP device. Verify onboarding, palettes, navigation, local audio focus and low-memory recovery. Check landscape reversal and application recreation. Theme switching is restricted while moving.
7. **26–28** On a test build omit the map asset and check that GPS remains available. Import a valid package, change origin and verify recalculation against the graph. Try corrupt, oversized and invalid body inputs and check the existing selection remains.
8. Verify storage deletion and original launcher restoration before setting a default. Inspect CPU, memory, temperature and startup using HARDWARE_COMPATIBILITY.md. Test projection and phone audio separately with approved equipment.

## Build checks
The local Gradle 8.9 distribution ran assembleDebug and assembleRelease offline on JDK 21. Both produced aligned APK files and both executed the JVM checks. Android apksigner verified v2 and v3 signatures for the diagnostic package. The unsigned release manifest has debugging disabled. Both archives passed zip integrity checks and their packaged map matched the tested file byte for byte. Neither manifest requests Internet access.

The initial emulator launch log recorded 52.738 s to display the activity. This misses the startup target on that software emulator. It cannot predict ARM performance. The actual unedited screen captures include both the system timeout and the startup screen after it cleared. No full UI, device, dependency vulnerability or end-to-end GPS qualification is implied.
