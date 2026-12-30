# Build and install

Use a Linux shell with Bash, zip, JDK 21 (tested with Corretto 21), Android SDK Platform 35 and Build Tools 35.0.0. Set ANDROID_HOME to the SDK and put the JDK on PATH. On Ubuntu with Android Studio, use its SDK Manager, open the project root and run the following in Terminal. This project uses custom Gradle Exec tasks and the SDK command line, not Android Gradle Plugin run configurations. No NDK or remote app dependency is required.

    scripts/build test
    scripts/build assembleDebug
    scripts/build assembleRelease

Alternatively, use Gradle 8.9 with the checked-in wrapper. The first run needs Gradle downloaded. Distribution SHA-256 is pinned. After caching, use offline mode.

    ./gradlew test assembleDebug assembleRelease
    ./gradlew --offline assembleDebug

Debug uses a conventional local debug key created in ~/.android. Its test password is public. Never ship that key. Debug output is build/assembleDebug/AetherDrive-debug.apk. Install on a spare Android device with developer options and USB debugging enabled, or copy the signed file via USB and open it in the device file manager.

    adb install -r build/assembleDebug/AetherDrive-debug.apk
    adb shell am start -n os.aether/.Dash

A different signing key cannot update an existing installation. Preserve local records before uninstalling. Avoid selecting Always as Home during testing. Use Android Settings → Apps → Default apps → Home to restore the original launcher.

## Release signing

The aligned file build/assembleRelease/unsigned.apk has debugging disabled. Use a private production key on a trusted machine. For a new project only, generate one outside this repository. Back it up securely and never put passwords on the command line.

    keytool -genkeypair -keystore "$HOME/aether-release.jks" -alias aether -keyalg RSA -keysize 3072 -validity 10000
    BT="$ANDROID_HOME/build-tools/35.0.0"
    "$BT/apksigner" sign --ks "$HOME/aether-release.jks" --out AetherDrive-release.apk build/assembleRelease/unsigned.apk
    "$BT/apksigner" verify --verbose --print-certs AetherDrive-release.apk

Build commands reproduce the workflow. ZIP timestamps and signatures can differ. Hardware testing remains mandatory before release.
