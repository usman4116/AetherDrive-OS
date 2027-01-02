# AetherDrive Mobile · 0.5.0 diagnostic alpha
AetherSync Technology · native Android · API 26+ target devices

This is an experimental, local infotainment application. It is intended for bench evaluation. Do not rely on the display for safe driving, route legality, parking decisions or vehicle control. It does not replace Android. Review KNOWN_LIMITATIONS.md before installing.

## First session

1. Use the signed debug APK in portrait or landscape on a spare device. Leave the existing home app as default. See BUILD_INSTRUCTIONS.md.
2. Select the car brand first. Tap the welcome screen to skip it. Grant precise location for GPS. Enter a driver and vehicle, choose the closest generic body type and a palette, then confirm you are parked. If you dismiss setup, open Garage → Driver & vehicle. This build updates 0.4 in place. Garage → Car brand changes the greeting. Choose Startup logo to use a local image instead of the default badge or text. The greeting plays on launch or when Home wakes outside a trip. An optional charging-power greeting works with ignition-switched power while Home is open. Android does not report ignition here, and the app does not start itself at boot.
3. Tap AETHER to switch dashboard styles. GPS and OBD are optional for browsing before a trip. GPS shows permissions, signal details and retry controls. OBD has its own pairing guide. Garage offers driver selection, body dimensions, paint, wheel presets and journal entries. An estimated stop during a trip stays locked.
4. Map opens the offline view. A simplified Lahore road network is bundled. While parked, tap Search streets → Find street or place, or hold a point on the map. Route fits the path on screen. Center follows your position. Swap selects a second route when available. Guidance requires a GPS fix near the graph. See OFFLINE_MAPS.md.
5. Music → Open audio playlist opens the local document picker for one or more tracks. External apps launch through Apps. Read CONNECTIVITY.md before attempting Bluetooth or projection.

## Using Android Auto

* **On a phone**, choose Auto → Choose music for Android Auto while safely parked and select local tracks. A compatible system Android Auto host can browse this playlist over the connection the car provides. The dashboard itself is local to this APK. Google may limit discovery of sideloaded apps.
* **On a head unit**, choose Auto → Check hardware. If your manufacturer provides a licensed receiver, choose its system app with the factory shortcut picker. The manufacturer handles wired and wireless projection.
* **Experimental receiver** requires a provisioned identity and a trusted phone CA. It has no end-to-end hardware qualification. Read [connection setup](CONNECTIVITY.md) before testing.

## Additional features

Garage supports restricted GLB imports, a dated service reminder and local profile copies. Settings offers optional offline English voice cues and night mode. Travel time extrapolates current speed without traffic. OBD measurements expire individually. On Android 10+ the renderer can lower its frame rate in response to thermal pressure.

## Evidence and scope

Run scripts/build test with a JDK and Python 3. For a full build follow [the build guide](BUILD_INSTRUCTIONS.md), including scripts/prepare. See TEST_REPORT.md, HARDWARE_COMPATIBILITY.md, SECURITY.md and ROADMAP.md for remaining checks. The user specification is preserved in docs/PRODUCT_SPEC.md. It describes the target product and is not a list of shipped features.

The combined application is AGPL v3. Original standalone Apache 2.0 components retain their notices. The included road database is © OpenStreetMap contributors, ODbL 1.0. See THIRD_PARTY_NOTICES.md.
