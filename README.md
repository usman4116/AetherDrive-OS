# AetherDrive OS · 0.2.1 diagnostic alpha
AetherSync Technology · native Android · API 26+ target devices

This is an experimental, local infotainment application. It is intended for bench evaluation. Do not rely on the display for safe driving, route legality, parking decisions or vehicle control. It does not replace Android. Review KNOWN_LIMITATIONS.md before installing.

## First session

1. Use the signed debug APK on a spare landscape device. Leave the existing home app as default. See BUILD_INSTRUCTIONS.md.
2. Grant precise location for GPS. Enter a driver and vehicle, choose the closest generic body type and a palette, then confirm you are parked. If you dismiss setup, tap Home.
3. With reliable zero speed, allow 10 seconds for an estimated stationary state. Garage offers driver selection, body dimensions, paint, wheel presets and journal entries. An estimated stop during a trip stays locked.
4. Map opens the offline view. A small Lahore region is bundled. Use the header to find a named street. Guidance requires a GPS fix near the graph. See OFFLINE_MAPS.md.
5. Music opens the local document picker for one or more tracks. External apps launch through Apps. Read CONNECTIVITY.md before attempting Bluetooth or projection.

## What's new

Auto includes experimental USB and wireless receiver code. Both paths require an authorized receiver identity and the phone trust authority. Neither has been qualified with a phone. Read [connection setup](CONNECTIVITY.md) before testing. CarPlay requires separate authorized equipment.

Garage exports a private, unencrypted profile copy. Restore creates a separate driver and retains the original. The file includes the vehicle, appearance, units and journal. Trip state, destinations, paired devices, shortcuts and credentials stay out of the backup. Apps lets you pin launchers by driver. Music adds volume and 15-second seeking. Settings can switch to AMOLED between 19:00 and 06:00 local time.

## Evidence and scope

Run scripts/build test with a JDK and Python 3. For a full build follow [the build guide](BUILD_INSTRUCTIONS.md), including scripts/prepare. See TEST_REPORT.md, HARDWARE_COMPATIBILITY.md, SECURITY.md and ROADMAP.md for remaining checks. The user specification is preserved in docs/PRODUCT_SPEC.md. It describes the target product and is not a list of shipped features.

The combined application is AGPL v3. Original standalone Apache 2.0 components retain their notices. The included road database is © OpenStreetMap contributors, ODbL 1.0. See THIRD_PARTY_NOTICES.md.
