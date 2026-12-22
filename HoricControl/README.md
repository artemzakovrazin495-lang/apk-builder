# Horic Control PRO

Standalone Android dashboard for quick access to Android settings panels and a basic KernelSU root availability check.

## Build
Run the **Build Horic Control APK** workflow from the Actions tab. Download the `Horic-Control-PRO-APK` artifact.

## Current scope
- Checks whether `su -c id` returns UID 0 (grant the request in KernelSU when prompted).
- Shows LSPosed integration status as an informational note.
- Opens Android's native Internet, Bluetooth, volume, brightness and Settings panels.

This first build does not modify HyperOS SystemUI and is not an LSPosed module. A real Quick Settings replacement requires a separately developed and device/OS-version-tested LSPosed module.
