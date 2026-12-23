# Bluetooth++17

A maintained Android 17-era build of TeamJCD's **Bluetooth++** device-class editor.

This fork preserves the original application package (com.github.teamjcd.bpp) and the original Class of Device (CoD) editor. It does **not** replace Android's Bluetooth stack and does **not** install BlueZ command-line utilities.

## What it does

- Reads the local Bluetooth adapter's Class of Device (CoD).
- Lets the user select or define a CoD value.
- Applies the selected value through Android's Bluetooth framework.
- Stores the initial/default CoD and user-defined entries in the app database.

The app uses the hidden Android framework methods BluetoothAdapter.getBluetoothClass() and BluetoothAdapter.setBluetoothClass(). These methods require privileged Bluetooth access and may be unavailable or blocked by a particular ROM/vendor Bluetooth service. A successful APK build does not prove that the ROM accepts CoD changes.

## Device and build configuration

- Target device for testing: OnePlus Ace 5 (CPH2691), Android 17 / API 37.
- Minimum SDK: 27 (Android 8.1).
- Compile SDK: 37.
- Target SDK: 27, deliberately retained because the app calls hidden framework APIs. Raising targetSdk without validating hidden-API behavior can break the original feature.
- Android Gradle Plugin: 9.5.0.
- Gradle: 9.6.0.
- Java: 17.
- Current stable AndroidX / Material dependencies are declared in app/build.gradle.

Hidden Bluetooth CoD methods are resolved at runtime by a small reflection bridge. This avoids compiling against a stale copy of Android framework classes. It does not add or replace framework classes inside the APK. The running phone supplies its own Android framework implementation. Access can still be denied by hidden-API enforcement or by the vendor Bluetooth service.

## Android permissions

The APK declares:

- BLUETOOTH and BLUETOOTH_ADMIN for legacy Android compatibility.
- BLUETOOTH_CONNECT and requests it at runtime on Android 12+.
- BLUETOOTH_PRIVILEGED, allowlisted through the systemless privileged-app permission XML.

The module installs the APK under /system/priv-app/BluetoothPlusPlus/ and the permission allowlist under /system/etc/permissions/. Android must recognize the app as a privileged system app for the CoD setter to work. A ROM may impose additional signature, hidden-API, SELinux, or vendor-service restrictions; this project does not bypass those restrictions.

## Magisk and KernelSU module

The release ZIP contains a standard systemless module layout:

- module.prop
- system/priv-app/BluetoothPlusPlus/BluetoothPlusPlus.apk
- system/etc/permissions/privapp-permissions-com.github.teamjcd.bpp.xml

Install the ZIP from the Magisk app or KernelSU manager, then reboot. KernelSU requires a compatible metamodule to mount changes under /system; install and enable one supported by your KernelSU-Next build before installing this module. This module is not intended for custom-recovery installation.

No boot image, kernel, Bluetooth HAL, vendor Bluetooth service, or Android Bluetooth stack files are modified.

## Building

The GitHub Actions workflow builds:

- BluetoothPlusPlus17-v17.0.0.apk
- BluetoothPlusPlus17-v17.0.0-Magisk-KernelSU.zip
- SHA256SUMS.txt

The workflow compiles against API 37 with JDK 17 and Gradle 9.6.0, verifies the APK signature, and checks the module ZIP contents. It does not have access to a CPH2691 device, so runtime CoD changes still need to be tested on-device.

## Signing-key warning

This fork currently retains the upstream signing key file and credentials already present in the original repository so the APK keeps the original package signature and can update an existing TeamJCD-signed installation. Because that key material is committed in the source repository, it must be considered **publicly exposed**. Do not treat the APK signature as a secure publisher identity. Rotating to a private key requires a new signing identity; Android will not install that APK as an update over the old signed package.

## Attribution

Based on [TeamJCD/BluetoothPlusPlus](https://github.com/TeamJCD/BluetoothPlusPlus). Original application concept and implementation by TeamJCD. This fork focuses on build modernization, current Android permission handling, and systemless module packaging.
