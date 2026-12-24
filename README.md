# AOD Keeper

Runs this phone's own debug command that keeps the system Always-On Display on all day
(OnePlus/ColorOS):

```
dumpsys activity service com.android.systemui/.keyguard.KeyguardService debug keep_aod_on 1
```

It connects to the phone's own Wireless debugging (127.0.0.1), so no PC is needed after setup.
The command resets on every reboot, so run the fix once after each boot.

## Build
Push this folder to a GitHub repo (branch `main`). The "Build APK" workflow produces
`aod-keeper-debug` under Actions > latest run > Artifacts. Unzip and install `app-debug.apk`.
(Local build: `gradle :app:assembleDebug` with JDK 17 and the Android SDK.)

## Setup (once)
1. Settings > About phone > Build number x7, then Developer options > Wireless debugging ON (Wi-Fi required).
2. Tap "Pair device with pairing code". Keep that dialog visible (split screen or floating window),
   open AOD Keeper, enter the dialog's port and 6-digit code, tap Pair.
3. Optional, fully automatic mode (app switches Wireless debugging on by itself). From your PC:
   `.\adb shell pm grant app.siddu.aodkeeper android.permission.WRITE_SECURE_SETTINGS`
4. Add the "AOD fix" tile: swipe down fully > edit tiles > drag "AOD fix" in.

## After every reboot
Swipe down, tap "AOD fix" (or open the app, tap "Run AOD fix").
If auto-discovery fails, enter the port shown as "IP address & Port" on the Wireless debugging screen.

## Revert
Reboot, or run the command above with `0` instead of `1`.

## Notes
- Debug build, unaudited ADB library. The app only talks to 127.0.0.1 and has no analytics.
- Untested on a real device. If the build or connection fails, send the error text.
