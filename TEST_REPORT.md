# Mobile verification · 0.5 · 2 January 2027

See docs/test-results/v0.5 and GitHub Actions artifacts. The expanded road database contains 202,786 nodes, 258,703 segments and 3,138 named streets. The additional index has 6,199 place entries. All 20 sampled routes connect, including the sampled destinations in both binary and text formats. Tests separately check the previously isolated street, route bounds, a second route, movement towards Emporium Mall, GPS expiry and startup behavior. Emulator checks use simulated positions. No on-road or physical ignition test is represented.

# Mobile verification · 0.4 · 1 January 2027

See docs/test-results/v0.4 for local builds and test logs. The Android emulator workflow stores UI screenshots, hierarchy dumps, launch timing and media instrumentation results as artifacts. The API 30 emulator starts with location disabled and permissions granted. Simulated location, framework playback and app navigation do not establish real satellite reception, a Bluetooth link or Android Auto projection.

The expanded graph has 52,083 segments and 3,138 named streets. 17 of 20 sampled destinations were reachable, with the same results for both formats. The route tests cover a connected Canal Bank Road example and an isolated component. Real roads and restrictions remain unverified.

## Historical results

# Diagnostic verification · 0.3 · 31 December 2026

## Reproducible software tests

Run scripts/build test from the root. The tests use Java assertions with synthetic inputs, separate from APK sources. They read the actual packaged region and all three external body presets. No recorded driving trace or hardware is represented. The original files directly under docs/test-results refer to 0.1. See the v0.3 subdirectory for historical logs.

| Area | Outcome | Scope |
|---|---|---|
| Motion | Passed JVM | Startup, low-speed drift, acceleration, deceleration, stop, resume, estimated trip end, lost and poor fixes, future timestamp, implausible jump and distance fallback |
| Direction | Passed JVM | Missing orientation stays unknown, aligned U-turn avoids reverse, three strong opposing readings permit an estimate |
| OBD | Passed JVM | Valid speed preferred, invalid input ignored, GPS-only and stale fallback, strict RPM and temperature response decoding |
| Offline data | Passed JVM | Directed fixture, unreachable destination, turn cue, corrupt digest, malformed coordinates and edges, bounded reads |
| Lahore package | Passed JVM | 19,165 vertices, 24,231 segments and 351 named streets. All 20 routes from vertex zero to the last 20 vertices were connected. This does not measure accuracy or coverage. |
| Presets | Passed JVM | Three imported shape payloads validated, NaN rejected |
| Receiver | 28 JUnit checks passed | AAP and wireless framing, service declarations, H.264 parameter sets and screen geometry. No phone or vehicle is simulated by these checks. |
| Dashboard | 28 Robolectric checks passed | Fourteen tests each on API 27 and 35. Covers setup, themes, speed locks, route drawing and GPS loss, missing credentials, visible failure, idle refresh and portable profile safeguards. Also tests media service access, factory shortcut defaults, GLB validation, OBD freshness, service dates, guidance thresholds and retry gates. Android graphics are simulated. |

## Emulator notes

The earlier 0.1 build displayed a dashboard on an API 27 x86 software emulator. During the 0.2 attempt without KVM, Android services repeatedly timed out before installation could be verified. The hosted API 30 job uses hardware acceleration and captures the setup and dashboard screens, memory data and crash log. See the run for the commit being evaluated. No physical panel was available.

## Device checklist

Use a passenger or a stationary test bench. Record an independent reference and actual observed output per scenario in docs/test-results/device.csv. The item numbers refer to section 31 of the product brief. No physical tests have been marked passed.

1. **1–6 and 12–14** Start stationary. Confirm fresh zero, launch, accelerate, slow, wait at a signal, resume, stop in a long queue and end the trip. Compare timing and recorded distance. Restart during an active trip and verify the lock persists. Record extended-stop false positives.
2. **7, 8 and 29** Compare known forward, reverse and U-turn movements on a closed course with a calibrated fixed panel. Disable heading and verify unknown. Never use the output as a reversing aid.
3. **9–11, 25 and 30** Remove GPS reception, disable location and revoke permission. Confirm loss clears speed within the expiry plus polling interval, retains trips and locks controls. Check recovery and stationary drift with no OBD.
4. **15–17** Bench-test a paired adapter. Compare speed with a reference. Remove power, send malformed test responses on a simulator, and verify timeout, fallback and GPS-only behavior.
5. **18–19** Follow CONNECTIVITY.md with authorized hardware. Verify USB and wireless independently. Test expired credentials, refusal, timeout, audio loss and reconnect. CarPlay remains unavailable.
6. **20–24** Disconnect all networks and use an AOSP device. Verify onboarding, palettes, navigation, local audio focus and low-memory recovery. Check landscape reversal and application recreation. Theme switching is restricted while moving.
7. **26–28** On a test build omit the map asset and check that GPS remains available. Import a valid package, change origin and verify recalculation against the graph. Try corrupt, oversized and invalid body inputs and check the existing selection remains.
8. Verify storage deletion and original launcher restoration before setting a default. Inspect CPU, memory, temperature and startup using HARDWARE_COMPATIBILITY.md. Test projection and phone audio separately with approved equipment.

## Build checks

Run scripts/build assembleDebug, scripts/build assembleRelease and scripts/ui as described in BUILD_INSTRUCTIONS.md. The debug signing identity is development-only and may differ between machines. Target Android 8 or later. No production qualification is claimed.

## Android 11 instrumentation

On a disposable API 30 emulator, run scripts/device-test after assembling debug, then scripts/smoke. A separate test APK creates a short silent WAV, binds the phone media service using the application's own identity, browses one item and checks playback state changes for media ID, pause, resume, stop and search. It issues a seek command and restores the prior playlist. The intermediate [hosted run](https://github.com/usman4116/AetherDrive-OS/actions/runs/52908540895) passed. This does not test a real Google host, sound quality, Bluetooth, Wi-Fi projection or USB accessory negotiation. Check the latest Actions run for the exact revision.
