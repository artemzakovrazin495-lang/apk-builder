# Bootloader Unlocker PRO

Standalone Android helper app for device information and safe Xiaomi bootloader preparation.

## Build
GitHub Actions workflow: **Build Bootloader Unlocker PRO**.
Run it manually from Actions, then download the `BootloaderUnlocker-PRO-APK` artifact.

## Important limitations
- This app does not unlock the bootloader or bypass Xiaomi account/server authorization.
- Android apps cannot reliably read bootloader lock state on every device/firmware. The LOCKED status shown on the first screen is the status reported by the user.
- Xiaomi's official unlock process may require account authorization and may erase user data. No data-preservation guarantee is made.

## Shizuku integration
- Detects whether the Shizuku binder is running.
- Requests the normal Shizuku app permission and displays the grant state.
- Does not execute bootloader, fastboot, flashing, or security-bypass commands. Shizuku permission is not Xiaomi bootloader authorization.
