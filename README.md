# IR Blaster

An Android USB-host companion app for the ELKSMART Smart IR Blaster.

## Current build
Version 0.1.0 is the first Android project scaffold. It currently:
- Detects USB devices connected to the phone through OTG.
- Displays USB vendor/product IDs and interface counts.
- Requests Android USB permission for a detected device.
- Refreshes the device list when hardware is connected or disconnected.

## Important hardware note
USB detection does not prove that the ELKSMART device can transmit or learn IR through Android. The exact USB interface, endpoints, and command protocol must be identified and tested before adding transmit/learn support. The app deliberately does not send guessed commands.

## Build
Open this repository in Android Studio on a computer with Android SDK 35 and JDK 17, or run the GitHub Actions workflow to produce a debug APK. The workflow uploads the APK as an artifact after a successful build.

## Planned work
1. Confirm the ELKSMART USB descriptors and interface type.
2. Implement the correct USB transport for that hardware.
3. Add safe learning and transmission for supported consumer IR protocols.
4. Add remote profiles for TVs, air conditioners, and other household devices.

## Scope
For ordinary consumer electronics only. No vehicle-key cloning, rolling-code remote cloning, or access-control bypassing.
