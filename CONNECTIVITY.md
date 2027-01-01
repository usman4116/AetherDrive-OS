# Connection setup for a stationary test bench

## Android Auto through an existing receiver

The no-additional-purchase option assumes a compatible Android phone, supported region and an existing compatible car or receiver. Check the manufacturer's exact trim, firmware, USB data port and wireless support. Wireless requires a compatible phone with 5 GHz Wi-Fi. Pair in Bluetooth settings. For USB, connect with a data cable to the designated port. A charging-only port cannot carry projection.

On the panel, Auto → Choose car receiver shortcut lists exported system launcher activities. Choose only the app identified by the manufacturer. AetherDrive rechecks that component before launching it and supplies no credentials or personal data. It does not activate or license any factory app.

On the phone, select Auto → Choose music for Android Auto to explicitly share up to 80 locally selected audio documents with the media browser. The device-wide list is also accessible from Music. The host must be the installed system Android Auto package with the correct UID. The app also permits its own UID and package for local tests. No autoplay on connection. Media IDs, search, play, pause, skip, seek and stop are handled while bound. Document providers must offer persistent read grants. Select Remove shared playlist to revoke retained access. A phone install from an untrusted source may not be listed by Android Auto. Neither store approval nor Google compatibility has been obtained.

For a parked developer test of this sideloaded media app, see [Google’s Android Auto test instructions](https://developer.android.com/training/cars/testing). If missing from the launcher, check Android Auto → Customize launcher. Google documents an Android Auto developer setting for unknown sources for media testing. Enabling it broadens which installed apps can appear, so use a dedicated test phone and turn it off after testing. It cannot enable projection on incompatible hardware.

Google's [media integration](https://developer.android.com/training/cars/media/auto) documents phone services. The [Desktop Head Unit](https://developer.android.com/training/cars/testing/dhu) is a desktop test tool. Neither provides a public production receiver credential. Check [supported regions and devices](https://support.google.com/androidauto/answer/6348019) and [setup](https://support.google.com/androidauto/answer/6348029). Pakistan was absent from the region list checked on 31 December 2026. No paid subscription, cloud service or API key is used by AetherDrive.

## Experimental embedded Android Auto receiver

In Auto choose the built-in receiver. Both transports require an authorized identity provisioned in Android KeyChain and a trusted X.509 CA for phone authentication from your integration provider. Select them in that order. No credentials are bundled. Without them the receiver will not start projection. Even with them compatibility is unverified. The optional voice checkbox needs microphone permission. Leave it off unless testing voice.

* USB needs host mode and a data cable. Select only the intended phone. Approve USB access again if Android re-enumerates the device in accessory mode. Check video, touch, media, focus, detach and a fresh connection.
* Wireless needs a paired phone, Bluetooth and a local-only Wi-Fi hotspot. Grant nearby-device or location access as prompted. Choose the paired phone. The receiver uses RFCOMM for hotspot handoff and waits up to 60 seconds for a local TCP connection on port 5000. Some firmware hides the access point interface or blocks hotspot creation. A successful socket connection does not prove projection.
* Verify the first authenticated video frame, audio and touch separately. The optional recovery checkbox allows one in-session retry after an authenticated video stream is lost. It requires the same still-authorized USB accessory or paired Bluetooth device. The microphone resets to off. Unplugging USB, leaving the session or initial authentication failure requires manual restart. Check microphone shutdown, USB detach, Wi-Fi loss and denial of credentials on every target.

The separate installed receiver option opens a compatible third-party app if detected. Its behavior and permissions are independent. CarPlay remains unavailable within AetherDrive. A licensed OEM app can be launched from Apps where installed.

## OBD

For a bench test, pair a known Bluetooth Classic ELM327 in Android. While parked, open OBD → Connect a paired ELM327 and choose the paired device. Secure RFCOMM uses the serial port UUID. The allowlist is 010D, 010C, 0105 for speed, RPM and coolant. Only single, headerless mode 01 replies are parsed. No writes to vehicle configuration, clearing codes, proprietary gear data, BLE, Wi-Fi or USB OBD. Adapters that require initialization or return CAN headers can fail. Select Disconnect and use GPS only to disconnect. A stale speed falls back within 3.5 seconds plus the UI polling interval. RPM and temperature individually expire after 3.5 seconds. One reconnect to the selected bonded adapter is attempted after a previously valid speed stream disconnects. Changing source cancels pending recovery. Never rely on this display as instrumentation.
