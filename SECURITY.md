# Security and privacy

Report defects privately to maintainers with sanitized reproduction steps. Do not upload private GPS tracks, adapter addresses, phone pairing information or signing material. The development APK is debuggable. Use a spare bench device without sensitive data.

Only location and Bluetooth access are requested. Audio and imports use the system document picker. External apps opened by the user have their own policies. File lengths, counts, ranges and embedded SHA-256 are checked. A checksum detects corruption but cannot establish a trustworthy publisher. Accept only known local sources. Validation is not a security audit. Maps are bounded in memory but repeated large imports can strain small heaps. APK updates should be signed with the same release key and verified by Android. There is no in-app updater.

Clear app storage in Android settings for local deletion, including journals and imported maps. Original USB files are unaffected. Disable paired devices separately in Android settings. Local profiles share one app sandbox. No analytics, Internet permission, cloud backup or location history database.
