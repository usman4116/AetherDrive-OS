# AETHERDRIVE OS
## Universal Intelligent Automotive Infotainment Platform

**Developer:** AetherSync Technology  
**Project name:** AetherDrive OS  
**Repository:** AetherDrive-OS  
**Platform:** Native Android  
**Distribution:** Standalone Android APK  
**Development model:** Open source  
**Architecture:** Local-only, offline-first  
**Mandatory recurring service cost:** Zero

---

# 1. PROJECT MISSION

Act as a senior Android developer, automotive software engineer, embedded systems engineer, automotive HMI designer, 3D graphics engineer, navigation engineer, software architect and quality assurance engineer.

Develop a complete, functional, premium Android automotive infotainment application named AetherDrive OS.

The application must transform ordinary aftermarket Android car infotainment panels and Android tablets into modern, intelligent automotive infotainment systems inspired by Tesla's premium touchscreen experience.

It must not require users to replace their existing Android operating system or purchase a new infotainment system.

Users should be able to install a standard APK, select their name, select their actual vehicle, choose a theme, grant location permissions and immediately begin using the personalized infotainment system.

The application must combine:

- Tesla-inspired premium automotive interface.
- Personalized interactive 3D vehicle visualization.
- Real-time GPS-based driving visualization.
- Automatic parked, driving, temporary stop and estimated reverse modes.
- Live GPS speedometer.
- Offline maps.
- Offline route calculation.
- Offline turn-by-turn navigation.
- Wired Android Auto.
- Wireless Android Auto.
- Wired Apple CarPlay where authorized and supported.
- Wireless Apple CarPlay where authorized and supported.
- Optional OBD-II integration.
- Multiple premium themes.
- Local multimedia center.
- Android application launcher.
- Driver profiles.
- Vehicle profiles.
- Trip tracking.
- Vehicle maintenance records.
- Intelligent hardware adaptation.

This must be a real functional application, not a conceptual dashboard, web application, UI demonstration or simulated infotainment system.

---

# 2. NON-NEGOTIABLE REQUIREMENTS

The application must be:

1. Native Android.
2. Locally executed.
3. Offline-first.
4. Open source.
5. Installable through an APK.
6. Independent of mandatory cloud services.
7. Independent of mandatory paid APIs.
8. Independent of mandatory user accounts.
9. GPS-first.
10. OBD-II optional.
11. Compatible with ordinary Android infotainment panels wherever technically possible.
12. Optimized for low-end hardware.
13. Landscape-first.
14. Responsive across multiple screen resolutions.
15. Secure and privacy-focused.
16. Modular and maintainable.
17. Fully documented.
18. Reproducibly buildable.

Do not require root access for standard functionality.

Do not require a companion mobile application for native Android Auto or CarPlay where genuine supported receiver integration is possible.

Do not implement fake connectivity, fake sensor readings or fake navigation.

Do not bypass proprietary authentication systems.

Do not claim unsupported hardware compatibility.

---

# 3. ZERO EXTERNAL SERVICE ARCHITECTURE

All core application functionality must run locally on the Android infotainment device.

Do not require:

- Firebase.
- Supabase.
- AWS.
- Azure.
- Google Cloud.
- External databases.
- Remote authentication servers.
- Google Maps paid APIs.
- External routing APIs.
- AI APIs.
- Cloud-based rendering.
- Subscription verification servers.
- Mandatory Google Play Services.
- Remote configuration services.
- Advertising services.
- Analytics services.
- Mandatory internet connectivity.

Use local storage for all user information.

Internet access may optionally be used to obtain application updates, legally accessible map packages or vehicle assets, but the application must not depend on those services during normal operation.

Allow offline packages to be imported manually through USB storage or local files.

The application must continue functioning even if every external server becomes unavailable.

GitHub may be used for development and distribution but must not be a runtime dependency.

---

# 4. OPEN-SOURCE RESEARCH AND FOUNDATION

Before implementation, inspect, evaluate and qualify relevant open-source projects.

Candidate repositories include:

### Smartphone projection

- Open Headunit  
  https://github.com/andreknieriem/open-headunit

- Uniplay  
  https://github.com/Sienz16/uniplay

- LIVI  
  https://github.com/f-io/LIVI

### 3D rendering

- SceneView  
  https://github.com/SceneView/sceneview-android

- Google Filament  
  https://github.com/google/filament

### Mapping

- MapLibre Native  
  https://github.com/maplibre/maplibre-native

- OpenStreetMap  
  https://www.openstreetmap.org/

### Offline routing

- BRouter  
  https://github.com/abrensch/brouter

- Valhalla  
  https://github.com/valhalla/valhalla

- OSRM  
  https://github.com/Project-OSRM/osrm-backend

### Vehicle assets

- Khronos glTF Sample Assets  
  https://github.com/KhronosGroup/glTF-Sample-Assets

- Blender  
  https://www.blender.org/

- Sketchfab  
  https://sketchfab.com/

- OpenGameArt  
  https://opengameart.org/

- Poly Pizza  
  https://poly.pizza/

Treat these repositories as candidates, not automatically verified dependencies.

For each candidate:

- Verify repository availability.
- Inspect the latest source code.
- Record the exact commit.
- Verify licensing.
- Inspect dependencies.
- Evaluate maintenance status.
- Evaluate Android compatibility.
- Evaluate ARM32 and ARM64 compatibility.
- Evaluate hardware requirements.
- Evaluate memory usage.
- Inspect actual implemented functionality.
- Compile the project where practical.
- Execute available tests.
- Identify security risks.
- Identify unsupported features.
- Determine integration complexity.

Prefer Open Headunit as the projection foundation only if it passes technical and licensing qualification.

Prefer SceneView or Filament for 3D rendering.

Prefer MapLibre Native for map rendering.

Select an offline routing engine that genuinely runs on Android without requiring a remote server.

Do not unnecessarily rewrite mature open-source implementations.

Create a documented dependency comparison and justify all major architectural selections.

Preserve required licenses, copyright notices and attribution.

Use an appropriate project license compatible with all integrated components, including AGPL-3.0 if required by the selected foundation.

---

# 5. TECHNOLOGY STACK

Prefer:

- Kotlin.
- Java where required.
- Jetpack Compose or optimized native Android views.
- Material 3 as a foundation for a custom automotive design system.
- Android SDK.
- Android NDK.
- Gradle.
- Coroutines.
- Kotlin Flow.
- Room.
- SQLite.
- DataStore.
- Android LocationManager.
- Android SensorManager.
- GNSS services.
- Android USB Host API.
- Bluetooth APIs.
- Wi-Fi APIs.
- MediaCodec.
- AudioTrack.
- AudioRecord.
- Android MediaSession.
- SceneView or Filament.
- GLB and glTF.
- MapLibre Native.
- Qualified on-device routing engine.
- C++ or Rust where required by native dependencies.

Avoid unnecessary frameworks and excessive dependencies.

Do not use Electron, React Native, WebView-based dashboards or a browser-based interface as the primary application.

---

# 6. MODULAR APPLICATION ARCHITECTURE

Organize the application into maintainable modules.

Suggested structure:

```text
AetherDrive-OS/
├── app/
├── core/
│   ├── common/
│   ├── database/
│   ├── permissions/
│   ├── security/
│   └── hardware/
├── dashboard/
├── onboarding/
├── profiles/
├── vehicles/
├── renderer3d/
├── motion-engine/
├── gps-engine/
├── navigation/
├── offline-routing/
├── offline-maps/
├── connectivity/
│   ├── android-auto/
│   ├── apple-carplay/
│   ├── bluetooth/
│   ├── usb/
│   └── wifi/
├── obd/
├── multimedia/
├── launcher/
├── themes/
├── trips/
├── maintenance/
├── diagnostics/
├── settings/
├── assets/
├── tests/
├── scripts/
└── docs/
```

Adapt this structure to the selected upstream architecture where appropriate.

Maintain clear interfaces between modules.

Separate presentation logic, domain logic, data storage, hardware integration and connectivity protocols.

Use dependency injection where beneficial without introducing unnecessary complexity.

---

# 7. FIRST-TIME USER ONBOARDING

Create a premium animated onboarding experience.

Display:

**Welcome to AetherDrive**

**Your car. Your experience.**

### Stage 1: Driver profile

Ask for:

- Driver name.
- Optional profile picture.
- Preferred language.
- Preferred measurement units.

No account registration.

### Stage 2: Vehicle selection

Allow the user to select:

- Manufacturer.
- Model.
- Manufacturing year.
- Generation.
- Variant.
- Body type.
- Exterior colour.
- Available wheel design.

Include searchable vehicle selection.

### Stage 3: Interactive 3D preview

Display the selected vehicle as an actual 3D model.

Allow:

- 360-degree rotation.
- Zoom.
- Paint customization.
- Available wheel customization.
- Lighting customization.
- Default viewing angle selection.

### Stage 4: Theme selection

Display live previews of all available themes.

### Stage 5: Connectivity setup

Allow optional configuration of:

- Android Auto.
- Apple CarPlay.
- Bluetooth.
- Wi-Fi.
- OBD-II.

Users must be able to skip this stage.

### Stage 6: Offline maps

Allow the user to:

- Select their country.
- Import a regional map package.
- Import routing data.
- Import offline search data.
- Skip map installation and continue using other functionality.

Initially prioritize Pakistan.

### Stage 7: Hardware optimization

Automatically detect:

- Android version.
- Available RAM.
- CPU architecture.
- GPU capabilities.
- Screen resolution.
- GPS availability.
- Motion sensor availability.
- USB host availability.
- Bluetooth availability.
- Wi-Fi availability.
- Hardware video decoding.

Recommend an appropriate graphics and performance mode.

Store all onboarding information locally.

---

# 8. TESLA-INSPIRED PREMIUM INTERFACE

The application must feel like a premium automotive operating interface rather than a conventional Android mobile application.

Create an original AetherDrive design inspired by Tesla's clean, functional automotive HMI.

Do not copy Tesla's proprietary graphics, branding, software or protected assets.

## Visual reference sources

Official references:

- https://www.tesla.com/model3
- https://www.tesla.com/modely
- https://www.tesla.com/ownersmanual/model3/en_us/

Additional visual references:

- https://www.google.com/search?tbm=isch&q=Tesla+Model+3+parked+infotainment+3D+car+dashboard
- https://www.google.com/search?tbm=isch&q=Tesla+driving+visualization+navigation+screen
- https://www.google.com/search?tbm=isch&q=Tesla+infotainment+light+mode
- https://www.google.com/search?tbm=isch&q=Tesla+infotainment+dark+mode
- https://www.google.com/search?tbm=isch&q=Tesla+reverse+camera+parking+visualization
- https://www.google.com/search?tbm=isch&q=premium+automotive+HMI+3D+vehicle+navigation
- https://www.google.com/search?tbm=isch&q=premium+automotive+infotainment+sport+mode+dashboard

Inspect any reference images supplied with this task.

Store original design concepts and legally reusable reference assets inside:

`docs/design-references/`

Create original mockups for:

- Parked dashboard.
- Driving dashboard.
- Temporary stop dashboard.
- Reverse dashboard.
- Light theme.
- Dark theme.
- Sport theme.
- Navigation.
- Android Auto.
- Apple CarPlay.
- Vehicle customization.
- Settings.

Use these mockups as implementation references.

## Design requirements

- Landscape-first interface.
- Edge-to-edge layout.
- Large automotive touch targets.
- Premium typography.
- Minimal visual clutter.
- Smooth animations.
- Consistent spacing.
- Responsive layouts.
- High readability.
- Reduced nighttime glare.
- Fast access to essential functions.
- Original iconography.
- Persistent application dock.

Avoid generic mobile application layouts and excessive stacked cards.

---

# 9. MAIN DASHBOARD

Use a responsive split-screen automotive layout.

## Top status bar

Display:

- Current time.
- Date.
- Driver profile.
- GPS status.
- Bluetooth status.
- Wi-Fi status.
- Connected phone status.
- Current data source.
- Quick settings.

## Left vehicle visualization panel

Display:

- Personalized greeting.
- Driver name.
- Selected vehicle.
- Real interactive 3D model.
- Vehicle colour.
- Current speed.
- Motion status.
- Available vehicle information.

Example:

Good evening, Usman.

Toyota Passo 2015

The vehicle must be the central visual identity of the application.

## Right intelligent workspace

Display one or more of:

- Live navigation map.
- Android Auto.
- Apple CarPlay.
- Music player.
- Phone controls.
- Trip information.
- Vehicle diagnostics.
- Application shortcuts.

## Bottom persistent dock

Include:

- Home.
- Navigation.
- Android Auto.
- Apple CarPlay.
- Music.
- Phone.
- Vehicle.
- Applications.
- Settings.

Allow dock customization.

## Layout modes

Support:

- Vehicle and map.
- Vehicle and music.
- Map and music.
- Full-screen navigation.
- Full-screen Android Auto.
- Full-screen Apple CarPlay.
- Full-screen vehicle visualization while parked.

Support split-screen projection only where the underlying protocol permits it.

---

# 10. COMPLETE MULTI-THEME ENGINE

Implement a centralized theme system affecting the entire application.

Include eight premium themes.

## Theme 1: Minimal Light

- White and soft grey.
- Clean typography.
- Blue accents.
- Bright 3D vehicle environment.
- Minimal Tesla-inspired presentation.

## Theme 2: Midnight Dark

- Deep black and graphite.
- Soft white typography.
- Subtle blue accents.
- Reduced nighttime glare.
- Dark vehicle environment.

## Theme 3: Performance Sport

- Black and carbon-fibre-inspired surfaces.
- Red accents.
- Performance-oriented typography.
- Sport gauges.
- Dynamic vehicle presentation.

## Theme 4: Executive Luxury

- Charcoal.
- Champagne and gold accents.
- Elegant typography.
- Premium lighting.

## Theme 5: Cyber Futuristic

- Dark technical interface.
- Cyan accents.
- Futuristic instrumentation.
- Digital vehicle environment.

## Theme 6: Classic Automotive

- Traditional automotive gauges.
- Analog-inspired instrumentation.
- Simple navigation.
- High readability.

## Theme 7: AMOLED

- True black backgrounds.
- High contrast.
- Reduced decorative effects.

## Theme 8: Custom

Allow users to customize:

- Accent colours.
- Background.
- Typography presets.
- Icons.
- Dashboard layout.
- Widget visibility.
- Vehicle lighting.
- Application dock.

Support automatic theme switching based on:

- Time.
- Locally calculated sunrise and sunset.
- Manual schedules.
- Supported headlight information.
- Driver preferences.

Theme switching must not interrupt navigation, music or phone projection.

---

# 11. REAL 3D VEHICLE ENGINE

Implement genuine hardware-accelerated 3D rendering.

Do not substitute a static image for interactive 3D functionality except in explicitly identified Lite Mode.

Support:

- GLB.
- glTF.
- Physically based rendering.
- Realistic vehicle paint.
- Metallic materials.
- Reflections.
- Transparent windows.
- Shadows.
- Environment lighting.
- Wheel geometry.
- Camera controls.
- Model rotation.
- Zoom.
- Level-of-detail optimization.
- Material customization.

Store installed assets locally.

Create a vehicle asset manifest containing:

- Manufacturer.
- Model.
- Generation.
- Supported years.
- Variant.
- Author.
- Source.
- License.
- Attribution.
- File size.
- Polygon count.
- Available materials.
- Wheel geometry.
- Asset checksum.

Allow importing vehicle packages from USB or local storage.

Validate imported files before loading them.

## Initial vehicle priorities

Include or work toward supporting:

- Toyota Passo.
- Toyota Corolla.
- Toyota Yaris.
- Toyota Prius.
- Toyota Aqua.
- Toyota Fortuner.
- Toyota Land Cruiser.
- Honda Civic.
- Honda City.
- Honda Vezel.
- Suzuki Alto.
- Suzuki Cultus.
- Suzuki Swift.
- Suzuki Wagon R.
- Kia Sportage.
- Hyundai Tucson.
- Hyundai Sonata.
- Hyundai Elantra.
- International vehicle manufacturers.

Only claim exact vehicle support when an accurate, legally reusable asset exists.

If an exact vehicle model is unavailable, display an explicitly identified generic body-type representation.

Do not falsely label generic models as exact replicas.

---

# 12. GPS-FIRST VEHICLE INTELLIGENCE

This is one of the most important requirements.

The application must not require OBD-II to detect speed or movement.

Use the Android infotainment system's built-in GPS/GNSS receiver as the default vehicle motion data source.

Use:

- Android LocationManager.
- GNSS location services.
- GPS speed.
- Speed accuracy.
- Latitude.
- Longitude.
- GPS bearing.
- Bearing accuracy.
- Location accuracy.
- Location timestamps.
- Position history.
- Travel distance.
- Available accelerometer.
- Available gyroscope.
- Available orientation sensors.

Google Play Services must not be mandatory.

The application must operate on compatible generic Android panels without Google Mobile Services.

GPS tracking must remain functional without internet connectivity.

The navigation map must consume location information from the GPS engine.

Do not calculate vehicle speed from map pixels or map animations.

---

# 13. AUTOMATIC GPS AND OBD DATA SOURCE SELECTION

Create a centralized VehicleDataManager.

Implement three modes.

## Automatic Mode — Default

When no OBD adapter is connected:

- Use GPS speed.
- Use GPS position.
- Detect movement.
- Estimate motion state.
- Animate the 3D vehicle.
- Update navigation.
- Track trips.

When a compatible OBD adapter connects and provides valid readings:

- Prefer supported vehicle-reported speed.
- Continue using GPS for geographic position.
- Use genuine transmission information where available.
- Display additional vehicle sensor information.

When OBD disconnects:

- Automatically fall back to GPS.
- Continue navigation.
- Continue trip tracking.
- Continue driving visualization.
- Do not restart the application.

Reject stale or invalid sensor readings.

## GPS-Only Mode

Disable OBD integration completely.

All core vehicle motion functionality must continue working.

## OBD-Enhanced Mode

Enable optional compatible OBD-II connectivity.

Provide graceful fallback when data is unavailable.

Maintain separate source and confidence metadata for every sensor value.

---

# 14. GPS SPEED CALCULATION AND SENSOR FUSION

Use Android's reported location speed when reliable.

If direct speed is unavailable, calculate estimated speed using geographic distance between consecutive reliable location samples divided by elapsed time.

Use the Haversine formula or equivalent geodesic calculation.

Convert meters per second into kilometers per hour using:

Speed in km/h = Speed in m/s × 3.6

Implement:

- Accuracy validation.
- Timestamp validation.
- Outlier rejection.
- Moving averages.
- Adaptive filtering.
- Kalman filtering where beneficial.
- Stationary drift filtering.
- Confidence scoring.
- Hysteresis.
- Signal-loss detection.
- Sensor fusion.
- Adaptive location update frequency.

Avoid artificial movement when the vehicle is stationary.

Do not continue displaying stale speed as a current measurement.

Use available motion sensors only as supplementary inputs.

---

# 15. INTELLIGENT VEHICLE MOTION STATE MACHINE

Create a centralized VehicleMotionEngine.

Maintain independent values for:

- Actual transmission gear.
- Estimated movement state.
- Vehicle speed.
- Physical vehicle heading.
- Movement bearing.
- Movement direction.
- Detection confidence.
- Trip status.
- Parking status.
- Sensor source.
- Sensor accuracy.
- Last valid sensor timestamp.

Implement these operating states:

- INITIALIZING
- ESTIMATED_PARKED
- MOVING_FORWARD
- TEMPORARILY_STOPPED
- ESTIMATED_REVERSING
- MOVING_DIRECTION_UNKNOWN
- TRIP_ENDED
- UNKNOWN

## Parked Mode

When the application starts and reliable observations indicate that the vehicle is stationary:

- Display the parked-style dashboard.
- Show the personalized 3D vehicle.
- Keep the wheels stationary.
- Display available location information.
- Allow parked-only customization where parking is sufficiently established.

Use an estimated parked label unless actual parking or transmission data is available.

## Driving Mode

When reliable movement is detected:

- Automatically activate the driving dashboard.
- Display live speed.
- Animate the wheels.
- Animate the road.
- Update the map.
- Update travel direction.
- Start or resume trip tracking.
- Enable driving-friendly controls.

No manual button should be necessary.

## Temporary Stop Mode

When the vehicle stops during an active journey:

- Display zero speed when reliably measured.
- Stop wheel animation.
- Stop road animation.
- Keep navigation active.
- Preserve trip statistics.
- Display temporary stop status.
- Automatically resume driving when movement resumes.

Examples include traffic lights and traffic congestion.

Do not terminate the journey immediately.

Do not falsely claim that the transmission is in neutral.

## Reverse Mode

Investigate reverse movement estimation using:

- Historical forward travel direction.
- Current GPS movement bearing.
- Previous reliable vehicle orientation.
- Available device orientation.
- Available accelerometer and gyroscope data.
- Low-speed movement patterns.
- Confidence scoring.

When sufficiently reliable evidence indicates backward movement:

- Activate estimated reverse visualization.
- Animate wheels backward.
- Display reverse status.
- Update the map appropriately.
- Display supported reverse camera functionality if genuinely available.

Do not classify U-turns as reverse movement.

Do not assume that GPS movement bearing equals physical vehicle orientation.

GPS alone cannot reliably determine reverse gear or backward motion in every situation.

When evidence is insufficient, display unknown direction.

Prioritize genuine reverse signals when available through optional supported hardware.

## Trip Ended Mode

Use stationary duration, trip history and available ignition or parking information to estimate journey completion.

Automatically restore the parked-style dashboard after a likely completed trip.

Allow configurable thresholds.

## Actual transmission position

Only display actual P, R, N or D as confirmed transmission positions when genuine supported vehicle data is available.

For GPS-only operation, use descriptive motion states.

Never misrepresent estimated motion as actual transmission gear.

---

# 16. REAL-TIME TESLA-INSPIRED DRIVING VISUALIZATION

The personalized 3D vehicle must respond dynamically to genuine movement.

Implement:

- Speed-proportional wheel rotation.
- Forward wheel animation.
- Backward wheel animation when reliably determined.
- Smooth acceleration.
- Smooth deceleration.
- Moving road textures.
- Illustrative animated lane markings.
- Vehicle orientation.
- Dynamic camera angles.
- Real-time map synchronization.
- Day and night lighting.
- Stationary vehicle animation state.
- Smooth driving mode transitions.

Calculate realistic wheel rotation using vehicle speed and wheel radius where available.

Interpolate rendering between GPS updates for smooth animation.

When the vehicle stops, the wheels and road animation must stop.

When movement resumes, animations must resume automatically.

Where genuine hardware data is available, optionally visualize:

- Steering angle.
- Brake lights.
- Headlights.
- Indicators.
- Door status.
- Hood status.
- Trunk status.

Do not invent these values.

Do not display fake nearby cars, pedestrians, obstacles or detected lanes as genuine observations.

This is a motion-aware infotainment visualization, not an autonomous driving perception system.

---

# 17. COMPLETELY OFFLINE MAPS AND NAVIGATION

Use MapLibre Native and legally obtained OpenStreetMap data.

Implement a genuinely local navigation architecture.

The application must not require external map or routing servers during normal operation.

Support:

- Locally stored vector maps.
- Local map rendering.
- Offline map packages.
- Offline destination search.
- Offline address indexing.
- On-device route calculation.
- Turn-by-turn navigation.
- Offline rerouting.
- Alternative routes where supported.
- Current road name.
- Distance remaining.
- Estimated arrival time.
- Saved destinations.
- Home and work addresses.
- Navigation history.
- Local map matching.
- GPS position tracking.
- Heading-up mode.
- North-up mode.
- 2D maps.
- 3D perspective maps.
- Speed-dependent map zoom.
- Smooth map following.
- Automatic day and night map styling.
- Local voice navigation where supported.

Research and qualify an Android-compatible offline routing engine.

Do not assume a server-oriented routing engine can run efficiently on low-end Android hardware.

Do not use public Nominatim, OSRM, Valhalla or OpenStreetMap tile servers as mandatory dependencies.

Allow importing country and regional map packages through:

- USB.
- Local files.
- Optional manually downloaded packages.

Initially prioritize Pakistan.

Provide reproducible map package generation tools.

Respect OpenStreetMap attribution and data licensing.

Do not scrape Google Maps.

Do not claim live traffic availability without a legitimate source.

Offline navigation must remain functional without internet connectivity.

GPS movement detection must remain functional even when no map package is installed.

---

# 18. GPS SIGNAL-LOSS HANDLING

Handle:

- Tunnels.
- Underground parking.
- Weak satellite reception.
- Urban GPS reflection.
- Location permission changes.
- GPS disabled.
- GPS receiver unavailable.
- Invalid location timestamps.

When GPS becomes unreliable:

- Indicate reduced accuracy.
- Reject unreliable readings.
- Use available supplementary sensors conservatively.
- Mark estimated information clearly.
- Avoid inventing movement.
- Avoid indefinite stale speed display.
- Restore normal operation when reliable GPS returns.

Do not confuse GPS signal loss with vehicle parking.

---

# 19. WIRED AND WIRELESS ANDROID AUTO

Implement a genuine Android Auto receiver using the best qualified open-source foundation.

## Wired Android Auto

Support:

- USB detection.
- Supported accessory negotiation.
- Automatic connection.
- Hardware video decoding.
- Touch input forwarding.
- Audio playback.
- Microphone forwarding.
- Navigation.
- Media controls.
- Supported calls.
- Voice assistant.
- Automatic reconnection.

## Wireless Android Auto

Support:

- Bluetooth discovery.
- Device pairing.
- Supported Wi-Fi negotiation.
- Secure local connection.
- Low-latency projection.
- Connection monitoring.
- Automatic reconnection.
- Connection recovery.

Avoid requiring developer mode for ordinary users wherever technically possible.

Test multiple Android phone manufacturers and Android versions.

Do not claim wireless compatibility solely because the application compiles.

Investigate current protocol limitations and legitimate supported alternatives.

Do not bypass proprietary authentication or platform security restrictions.

---

# 20. WIRED AND WIRELESS APPLE CARPLAY

Investigate genuine Apple CarPlay receiver integration.

Support where technically and legally authorized:

- Wired CarPlay.
- Wireless CarPlay.
- Original CarPlay projection.
- Touch input.
- Audio.
- Navigation.
- Siri.
- Calls.
- Media controls.
- Automatic reconnection.

Investigate:

- Compatible authentication hardware.
- Authorized USB adapters.
- Existing supported head-unit hardware.
- Official Apple licensing requirements.

Do not bypass Apple authentication.

Do not use leaked certificates or unauthorized authentication components.

If genuine CarPlay requires additional compatible hardware, implement a modular authorized adapter integration.

Clearly identify unsupported configurations.

Do not allow CarPlay limitations to block development of the rest of AetherDrive.

Mark CarPlay experimental until verified with genuine compatible iPhones and hardware.

---

# 21. OPTIONAL OBD-II VEHICLE INTELLIGENCE

OBD-II must be completely optional.

Support compatible:

- Bluetooth adapters.
- BLE adapters.
- Wi-Fi adapters.
- USB adapters.

Where supported, display genuine readings for:

- Vehicle speed.
- Engine RPM.
- Coolant temperature.
- Engine load.
- Battery voltage.
- Fuel level.
- Fuel consumption.
- Intake temperature.
- Diagnostic trouble codes.
- Supported transmission information.

Implement:

- Vehicle health dashboard.
- Sensor diagnostics.
- Trip statistics.
- Maintenance reminders.
- Service history.
- Oil change records.
- Fuel expense records.

Use read-only diagnostics by default.

Do not alter ECU settings.

Do not transmit vehicle control commands.

Do not interfere with safety-critical vehicle systems.

Do not assume standard OBD-II provides transmission gear, door status or other manufacturer-specific information.

Display unavailable values honestly.

---

# 22. MULTIMEDIA CENTER

Build a premium native automotive media player.

Support:

- Local audio files.
- USB storage music.
- Local playlists.
- Album artwork.
- Shuffle.
- Repeat.
- Playback progress.
- Volume controls.
- Bluetooth media controls where supported.
- Android MediaSession.
- Audio focus management.
- Supported external music applications.

Allow legitimate integration with installed applications through Android intents.

Do not bypass subscriptions or DRM.

Video playback, if implemented, must be restricted to appropriately verified parked-use conditions.

---

# 23. DRIVER AND VEHICLE PROFILES

Support multiple local driver profiles and multiple vehicles.

Store independently:

- Driver name.
- Profile picture.
- Selected vehicle.
- Vehicle colour.
- Wheel configuration.
- Preferred theme.
- Dashboard arrangement.
- Favourite destinations.
- Connected devices.
- Application shortcuts.
- Media preferences.
- Measurement units.
- Trip history.
- Maintenance history.

Allow profile switching while parked.

No mandatory login or registration.

All information must remain local.

---

# 24. ANDROID LAUNCHER INTEGRATION

Allow AetherDrive to optionally become the default Android home launcher.

Implement:

- Installed application drawer.
- Application search.
- Favourite applications.
- Custom shortcuts.
- Home button integration.
- Supported startup behavior.
- Automatic launch where Android permits.
- Easy return to the original launcher.
- Safe recovery if AetherDrive fails.

Do not disable the manufacturer's original infotainment applications.

Do not interfere with essential hardware controls.

Do not require root access for standard functionality.

---

# 25. HARDWARE COMPATIBILITY

Target common aftermarket Android infotainment panels.

Investigate:

- Android 8 and newer where dependencies permit.
- ARM32.
- ARM64.
- 1 GB RAM.
- 2 GB RAM.
- 4 GB RAM.
- 6 GB RAM and above.
- 7-inch screens.
- 9-inch screens.
- 10-inch screens.
- 12-inch screens.
- Ultra-wide screens.
- Multiple resolutions.

Evaluate common platforms:

- Allwinner.
- Rockchip.
- MediaTek.
- Qualcomm.
- UIS7862-based units.
- TS10-style units.
- Other commonly available Android head units.

Create a hardware abstraction layer.

Where documented manufacturer interfaces are available, optionally support:

- Steering-wheel controls.
- Hardware volume buttons.
- Reverse camera.
- Reverse trigger.
- Parking brake.
- Ignition information.
- Supported CAN bus data.

Do not claim universal compatibility.

Record tested device configurations.

Disable unsupported functionality gracefully.

---

# 26. PERFORMANCE MODES

Implement three graphics modes.

## Lite Mode

Target low-end Android panels.

- Static vehicle preview or optimized low-poly 3D.
- Minimal animations.
- Simplified lighting.
- Reduced texture resolution.
- Minimal background processes.
- Prioritized navigation and projection.

## Balanced Mode

- Interactive optimized 3D.
- Moderate animations.
- Adaptive resolution.
- Efficient background services.

## Ultra Mode

- High-quality 3D.
- Realistic reflections.
- Advanced lighting.
- Smooth animations.
- Higher-resolution assets.

Automatically recommend a suitable mode.

Implement:

- Memory profiling.
- GPU profiling.
- Texture compression.
- Model caching.
- Lazy loading.
- Adaptive rendering.
- Hardware video decoding.
- Thermal monitoring where supported.
- Automatic graphics quality reduction.
- Resource cleanup.
- Background process optimization.

Suspend unnecessary 3D rendering during demanding phone projection sessions.

Prioritize navigation, audio and connectivity over decorative graphics.

Set measurable performance targets and record actual results.

---

# 27. AUTOMOTIVE SAFETY AND USER EXPERIENCE

Implement:

- Large touch targets.
- High-contrast typography.
- Minimal interaction steps.
- Essential controls within easy reach.
- Nighttime glare reduction.
- Driving-friendly layouts.
- Hands-free functionality where supported.

Restrict distracting functions while moving.

Do not permit:

- Complex theme customization while driving.
- Interactive 3D customization while driving.
- Video browsing while driving.
- Complex configuration while driving.

A temporary stop at a traffic signal must not automatically unlock parked-only functionality.

When parking status is uncertain, use conservative restrictions.

Never interfere with manufacturer safety systems or existing reverse camera behavior.

The application is an infotainment system, not a vehicle control system.

---

# 28. SECURITY AND PRIVACY

Implement:

- Secure local device pairing.
- Minimum necessary permissions.
- Secure local credential storage.
- Input validation.
- Safe asset importing.
- Map package validation.
- File checksum verification.
- Dependency vulnerability scanning.
- Secure application update verification.
- Local data deletion.
- Optional diagnostic export.

Do not collect personal information without consent.

Do not transmit location history or vehicle information externally.

Do not include tracking or advertising SDKs.

Do not embed secret credentials in source code.

Restrict local network services to required functionality.

Validate all untrusted data received through USB, Bluetooth, Wi-Fi and imported files.

---

# 29. LOCAL DATA STORAGE

Use Room, SQLite, DataStore and local files.

Store:

- Driver profiles.
- Vehicle database.
- Vehicle assets.
- Themes.
- Application preferences.
- Navigation history.
- Offline maps.
- Routing data.
- Search indexes.
- Trip records.
- Connected devices.
- Maintenance records.
- Supported OBD readings.

Provide:

- Local backup.
- Local restore.
- USB export.
- Local import.
- Database migration.
- Data deletion.
- Storage management.

No external database is permitted as a mandatory dependency.

---

# 30. SETTINGS AND DIAGNOSTICS

Create a complete settings system.

Include:

- Driver profiles.
- Vehicle selection.
- Vehicle customization.
- Themes.
- Dashboard layout.
- Performance mode.
- GPS settings.
- Automatic data source selection.
- GPS-only mode.
- OBD-enhanced mode.
- OBD connection.
- Android Auto settings.
- CarPlay settings.
- Bluetooth settings.
- Wi-Fi settings.
- Offline maps.
- Storage management.
- Units.
- Language.
- Trip settings.
- Privacy.
- Permissions.
- About.
- Open-source licenses.

Create a hardware diagnostics screen showing:

- Android version.
- CPU architecture.
- RAM.
- GPU.
- Screen resolution.
- GPS availability.
- GPS accuracy.
- Current speed source.
- Sensor availability.
- Movement confidence.
- USB capabilities.
- Bluetooth capabilities.
- Wi-Fi capabilities.
- Hardware decoding support.
- Connection logs.
- Rendering performance.

Allow exporting diagnostic reports locally.

---

# 31. TESTING AND QUALIFICATION

Create comprehensive automated and physical testing plans.

Implement:

- Unit tests.
- Integration tests.
- Android instrumentation tests.
- UI tests.
- Database tests.
- GPS filtering tests.
- Motion state machine tests.
- Offline routing tests.
- Asset validation tests.
- Theme tests.
- Security tests.
- Memory tests.
- Performance tests.
- Connection recovery tests.

## Mandatory driving scenarios

Test:

1. Application starts while parked.
2. Vehicle begins moving.
3. Vehicle accelerates.
4. Vehicle decelerates.
5. Vehicle stops at a traffic light.
6. Vehicle resumes movement.
7. Vehicle reverses.
8. Vehicle performs a U-turn.
9. Vehicle enters a tunnel.
10. GPS signal becomes unreliable.
11. GPS drifts while stationary.
12. Vehicle remains stationary during congestion.
13. Journey ends.
14. Application restarts during a journey.
15. OBD connects while operating.
16. OBD disconnects.
17. OBD provides invalid readings.
18. Android Auto connects.
19. Wireless projection disconnects.
20. Theme changes during navigation.
21. Low-memory conditions occur.
22. Device orientation changes.
23. No internet connection exists.
24. No Google Play Services exists.
25. No OBD adapter is connected.
26. No offline map package is installed.
27. Offline route recalculation is required.
28. An imported vehicle asset is invalid.
29. Reverse direction cannot be confidently determined.
30. Vehicle movement state becomes unknown.

Use recorded GPS traces and clearly marked simulation data for automated testing.

Keep simulation functionality separate from production data.

## Offline qualification

Disable internet access and verify:

- Startup.
- Onboarding.
- Vehicle selection.
- 3D rendering.
- Themes.
- GPS speed.
- Driving visualization.
- Offline map rendering.
- Offline search.
- Offline route calculation.
- Trip tracking.
- Local music.
- Supported local phone projection.
- Optional OBD integration.

## Hardware qualification

Test on real Android panels and smartphones when hardware is available.

Record:

- Device model.
- Android version.
- RAM.
- CPU.
- GPU.
- Application version.
- Tested features.
- Failures.
- Limitations.
- Logs.

Never fabricate test results.

Classify each feature as:

- Implemented and hardware verified.
- Implemented and software tested.
- Experimental.
- Blocked by hardware.
- Blocked by licensing.
- Not implemented.

---

# 32. DEVELOPMENT ROADMAP

Execute development in the following phases.

## Phase 0: Repository audit and environment

- Inspect open-source candidates.
- Verify licenses.
- Establish local development environment.
- Build candidate foundations.
- Select architecture.
- Document technical decisions.
- Create repository structure.

## Phase 1: Core Android foundation

- Build native Android application.
- Implement modular architecture.
- Implement local database.
- Implement permissions.
- Implement hardware diagnostics.
- Produce initial APK.

## Phase 2: Premium automotive interface

- Build original automotive design system.
- Implement onboarding.
- Implement dashboard.
- Implement application dock.
- Implement driver profiles.
- Implement all eight themes.
- Implement responsive layouts.

## Phase 3: Vehicle visualization

- Integrate 3D rendering.
- Build vehicle database.
- Obtain legally reusable assets.
- Implement vehicle customization.
- Implement asset importing.
- Optimize rendering.

## Phase 4: GPS vehicle intelligence

- Implement GPS engine.
- Implement speed calculation.
- Implement filtering.
- Implement sensor fusion.
- Implement movement state machine.
- Implement trip tracking.
- Integrate live 3D animation.
- Implement automatic dashboard transitions.

## Phase 5: Offline navigation

- Integrate MapLibre.
- Implement offline map packages.
- Implement offline search.
- Integrate qualified local routing.
- Implement turn-by-turn navigation.
- Implement offline rerouting.
- Synchronize map and vehicle visualization.

## Phase 6: Android Auto

- Integrate wired Android Auto.
- Integrate wireless Android Auto.
- Implement audio and touch forwarding.
- Implement reconnection.
- Perform real-device qualification.

## Phase 7: Apple CarPlay

- Investigate authorized integration.
- Implement supported connection methods.
- Integrate authorized adapters where required.
- Test genuine iPhone connectivity.
- Document limitations.

## Phase 8: Multimedia and launcher

- Implement local media player.
- Implement Bluetooth media controls.
- Implement Android application launcher.
- Implement shortcuts.
- Implement startup behavior.

## Phase 9: Optional vehicle integration

- Implement OBD-II.
- Implement automatic GPS fallback.
- Implement diagnostics.
- Implement maintenance records.
- Implement supported hardware integrations.

## Phase 10: Optimization

- Implement performance modes.
- Optimize RAM.
- Optimize GPU.
- Optimize startup.
- Optimize projection.
- Optimize navigation.
- Optimize battery and thermal behavior.

## Phase 11: Security and qualification

- Execute security tests.
- Execute offline tests.
- Execute hardware tests.
- Correct defects.
- Document genuine results.

## Phase 12: Release

- Generate installable APK.
- Generate release build.
- Prepare signing instructions.
- Prepare vehicle packages.
- Prepare offline map packages.
- Prepare installation guide.
- Publish source code.
- Prepare GitHub release.

---

# 33. GITHUB REPOSITORY REQUIREMENTS

Create or use the repository:

`AetherDrive-OS`

Maintain:

- README.md
- AGENTS.md
- LICENSE
- THIRD_PARTY_NOTICES.md
- CONTRIBUTING.md
- SECURITY.md
- CHANGELOG.md
- ROADMAP.md
- ARCHITECTURE.md
- BUILD_INSTRUCTIONS.md
- HARDWARE_COMPATIBILITY.md
- TEST_REPORT.md
- VEHICLE_ASSETS.md
- OFFLINE_MAPS.md
- GPS_ENGINE.md
- CONNECTIVITY.md
- KNOWN_LIMITATIONS.md
- docs/PRODUCT_SPEC.md
- docs/design-references/
- docs/screenshots/
- docs/test-results/

Store this complete specification in:

`docs/PRODUCT_SPEC.md`

Store concise development-agent instructions in:

`AGENTS.md`

Maintain an implementation checklist with evidence for completed functionality.

Use meaningful commits.

Create GitHub Actions workflows for:

- Android compilation.
- Unit tests.
- Static analysis.
- Dependency checks.
- APK artifact generation.

Never commit signing keys, passwords or private credentials.

Do not overwrite unrelated existing repository work.

---

# 34. LOCAL DEVELOPMENT AND REPRODUCIBLE BUILDS

The complete application must be buildable locally using:

- Android Studio.
- Android SDK.
- Android NDK where required.
- Gradle.
- Java development kit.
- Open-source dependencies.

Provide:

- Gradle wrapper.
- Pinned dependency versions.
- Dependency verification.
- Build configuration.
- Debug build instructions.
- Release build instructions.
- Signing instructions.
- Local test instructions.
- Asset preparation scripts.
- Map package generation scripts.

Support offline compilation after required development dependencies have been obtained, wherever practical.

Do not require a remote development server.

GitHub Actions may supplement local builds but must not be mandatory.

---

# 35. FINAL DELIVERABLES

Deliver:

1. Complete native Android source code.
2. Standalone installable APK.
3. Debug build.
4. Release build configuration.
5. Original premium automotive dashboard.
6. Eight complete themes.
7. Personalized 3D vehicle visualization.
8. Legally reusable vehicle asset library.
9. Local vehicle asset import system.
10. GPS-based speed engine.
11. Intelligent vehicle motion engine.
12. Automatic driving visualization.
13. Automatic parked-style dashboard.
14. Temporary stop detection.
15. Qualified reverse movement estimation.
16. Offline map rendering.
17. Offline destination search.
18. Offline route calculation.
19. Offline turn-by-turn navigation.
20. Offline map package import.
21. Wired Android Auto.
22. Wireless Android Auto.
23. Authorized CarPlay integration where feasible.
24. Optional OBD-II integration.
25. Local multimedia center.
26. Android launcher integration.
27. Driver and vehicle profiles.
28. Local trip tracking.
29. Maintenance records.
30. Hardware diagnostics.
31. Performance modes.
32. Complete documentation.
33. Open-source license documentation.
34. Genuine test reports.
35. Compatibility matrix.
36. Application screenshots.
37. Local build instructions.
38. GitHub repository.
39. Known limitations report.
40. Future improvement roadmap.

---

# 36. DEVELOPMENT AGENT EXECUTION RULES

Do not stop after producing a plan.

Do not stop after creating mockups.

Do not stop after creating an empty Android project.

Begin by auditing the open-source foundations and establishing a verified buildable project.

Then implement the complete application systematically.

For each phase:

1. Inspect existing code.
2. Identify requirements.
3. Identify dependencies.
4. Implement functionality.
5. Compile.
6. Execute relevant tests.
7. Analyze failures.
8. Identify root causes.
9. Correct defects.
10. Retest.
11. Document genuine results.
12. Commit verified changes.

Continue independently wherever possible.

Do not repeatedly ask for ordinary implementation decisions.

Request user input only when essential hardware access, credentials, legal authorization or irreversible decisions are required.

If a feature is blocked:

- Identify the root cause.
- Investigate legitimate alternatives.
- Implement a modular fallback where possible.
- Document the blocker.
- Continue developing independent functionality.

Do not fabricate successful builds, tests, hardware connections or sensor data.

Do not label a feature production-ready without appropriate qualification.

If physical hardware is unavailable, complete all possible software implementation and automated testing, then provide a diagnostic APK and a precise real-device verification checklist.

Prioritize:

1. Genuine functionality.
2. Local-only operation.
3. Stability.
4. Automotive safety.
5. GPS-first intelligence.
6. Premium visual quality.
7. Performance.
8. Open-source compliance.
9. Maintainability.

---

# 37. FINAL ACCEPTANCE CRITERIA

The final application should allow a user to:

1. Install the APK on a compatible Android car panel.
2. Launch AetherDrive.
3. Enter their name.
4. Select their vehicle.
5. Customize its colour.
6. Select a premium theme.
7. Grant GPS permissions.
8. View their personalized 3D vehicle.
9. Start driving without an OBD adapter.
10. Automatically see the driving dashboard.
11. See genuine live GPS speed.
12. See animated vehicle wheels and road movement.
13. See the map update in real time.
14. Stop at a traffic light and automatically enter temporary stop mode.
15. Resume driving automatically.
16. View estimated reverse visualization when reliably detected.
17. Use offline navigation with installed map packages.
18. Connect supported Android phones through USB or wireless projection.
19. Connect supported iPhones through authorized CarPlay configurations.
20. Play local music.
21. Optionally connect OBD-II.
22. Automatically fall back to GPS when OBD disconnects.
23. Switch between premium themes.
24. Use the application without mandatory internet access.
25. Use the application without an account or subscription.

The finished product must feel like an original, premium, intelligent automotive infotainment system.

AetherDrive OS must not be dependent on cloud infrastructure, paid APIs or mandatory external services.

Begin development now. Execute all feasible phases, maintain verified progress and produce a functional installable Android application.