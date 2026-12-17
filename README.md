# X6870 Snap60 — experimental LSPosed source

This is a **source project**, not an installable ZIP/APK. It is a deliberately small proof-of-concept hook for Snapchat only.

## What it does
- Hooks `CameraCharacteristics.get(CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)` and adds a synthetic `[60,60]` range to what Snapchat sees.
- Hooks `CaptureRequest.Builder.set(CONTROL_AE_TARGET_FPS_RANGE, ...)` and rewrites an explicit `[30,30]` request to `[60,60]`.
- It does not modify other apps.

## Important limitation
Your earlier camera metadata showed standard Camera2 AE FPS ranges capped at 30, while MediaTek vendor metadata separately advertised an H-FPS path. This hook does **not** activate that proprietary H-FPS path. A synthetic Camera2 range does not create hardware support; the camera HAL may reject the request, silently fall back to 30, or cause Snapchat's camera preview/recording to fail.

Therefore this is an experimental starting point, not a working 60 FPS fix. Do not install it on your main setup expecting success. First build and review it, and keep a way to disable the LSPosed module / boot into a recoverable state.

## Build
Open this folder in Android Studio with Android Gradle Plugin 8.7.3 and a compatible JDK (17). Build the `app` debug APK. Install the APK, enable it in LSPosed, and scope it to `com.snapchat.android` only. Reboot or force-stop Snapchat after enabling.

## Verify / rollback
Check LSPosed logs for `X6870-Snap60`. If Snapchat camera crashes, preview goes black, or recording fails, disable this module in LSPosed and force-stop Snapchat. Do not leave it enabled if it destabilizes the camera.

## Next engineering step
A real device-specific implementation would need to discover and use the MediaTek vendor request key for `hfpsMode` (and possibly the matching supported stream/session configuration). This project does not claim to know the correct vendor key type/value or supported request combination.
