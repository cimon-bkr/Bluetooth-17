# Bluetooth++17 v17.0.0

## Build and dependency updates
- Updated the build to Android Gradle Plugin 9.5.0, Gradle 9.6.0 and Java 17.
- Updated compile SDK to Android API 37.
- Updated AppCompat, Activity, Core, Annotation, Preference, ConstraintLayout and Material Components dependencies.
- Kept the original application ID and versioned the fork as 17.0.0.

## Android compatibility
- Added the Android 12+ BLUETOOTH_CONNECT permission declaration and runtime request.
- Added explicit exported state for the launcher activity and content provider.
- Used AndroidX receiver registration with an explicit not-exported flag.
- Added graceful handling for missing adapters, denied permissions and Bluetooth service failures.
- Kept targetSdk 27 intentionally because the original CoD editor calls hidden Bluetooth framework methods; this avoids an untested target-SDK migration that could disable the core feature.

## Systemless module
- Renamed the module to bluetoothplusplus17.
- Reduced the privileged permission allowlist to BLUETOOTH_PRIVILEGED, the permission needed by the CoD setter.
- Packaged the APK under system/priv-app and the allowlist under system/etc/permissions.
- Removed the old recovery-style installer stub; the ZIP uses the Magisk/KernelSU manager module layout.
- No kernel, boot image, vendor Bluetooth stack or HAL changes.

## Known limitations
- The CoD API is hidden and vendor/framework dependent. Build success does not prove runtime support on every ROM.
- KernelSU needs a compatible system overlay metamodule for this module's /system files.
- The inherited upstream signing key is present in public source and is not a secure publisher identity.
- No BlueZ tools are included.
