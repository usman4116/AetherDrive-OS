# Connection setup for a stationary test bench

## Android Auto

In Auto choose the built-in receiver. Both transports require an authorized identity provisioned in Android KeyChain and a trusted X.509 CA for phone authentication from your integration provider. Select them in that order. No credentials are bundled. Without them the receiver will not start projection. Even with them compatibility is unverified. The optional voice checkbox needs microphone permission. Leave it off unless testing voice.

* USB needs host mode and a data cable. Select only the intended phone. Approve USB access again if Android re-enumerates the device in accessory mode. Check video, touch, media, focus, detach and a fresh connection.
* Wireless needs a paired phone, Bluetooth and a local-only Wi-Fi hotspot. Grant nearby-device or location access as prompted. Choose the paired phone. The receiver uses RFCOMM for hotspot handoff and waits up to 60 seconds for a local TCP connection on port 5000. Some firmware hides the access point interface or blocks hotspot creation. A successful socket connection does not prove projection.
* Verify the first authenticated video frame, audio and touch separately. Leave the receiver to close a session. Reopen Auto to retry. Check microphone shutdown, USB detach, Wi-Fi loss and denial of credentials on every target.

The separate installed receiver option opens a compatible third-party app if detected. Its behavior and permissions are independent. CarPlay remains unavailable within AetherDrive. A licensed OEM app can be launched from Apps where installed.

## OBD

For a bench test, pair a known Bluetooth Classic ELM327 in Android. While stationary with a reliable speed signal, open Settings → Speed source → OBD enhanced, and choose the paired device. Secure RFCOMM uses the serial port UUID. The allowlist is 010D, 010C, 0105 for speed, RPM and coolant. Only single, headerless mode 01 replies are parsed. No writes to vehicle configuration, clearing codes, proprietary gear data, BLE, Wi-Fi or USB OBD. Adapters that require initialization or return CAN headers can fail. Select GPS only to disconnect. A stale speed falls back within 3.5 seconds plus the UI polling interval. RPM and temperature are diagnostic, with no independent freshness indicator. Never rely on this display as instrumentation.
