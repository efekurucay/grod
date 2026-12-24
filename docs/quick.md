# Grod Quick

Quick is a separate Android app (`dev.grod.quick`, Android 8 or later). It leaves the default launcher and [Grod rules](rules.md) alone. It does not read the rules or use Grod's accessibility service. It needs no network access.

## Install and start

Run these commands from the repository root with one authorized Android device connected.

```sh
cd android
./gradlew :quick:testDebugUnitTest :quick:lintDebug :quick:assembleDebug
adb install -r quick/build/outputs/apk/debug/quick-debug.apk
```

Open Grod Quick, tap **İzin ayarlarını aç**, allow display over other apps for Grod Quick, return and tap **Kenar çizgisini aç**. The foreground service displays an orange handle on the right edge. Reopen Quick to stop it or start it after a reboot. Android can hide overlays in protected windows.

## Use

- On the Grod home screen, swipe down with two or three fingers to open search while the edge service is running. Each finger must travel at least 64 dp, primarily downwards. The launcher sends a package-specific broadcast protected by a signature permission. The edge handle works independently of the launcher.
- Tap the handle to open the centered panel. Search is at the top, with app and clipboard tabs below the results. Typing switches the app grid to a list. Enter launches the highlighted first match. Search ignores case and accent marks. Prefix matches rank first, then launch count within Quick, then name. Empty search shows up to eight apps. The service loads labels and icons on a worker thread at startup and on package changes. Typing filters memory only.
- Drag left, hold over an icon and release to launch it. Drag up along the edge for **Pano**. Tap outside or use × to dismiss.
- Enable **Pano sekmesinde son metni kaydet** in Quick to record the current text when the clipboard panel has focus. Android 10 restricts background clipboard reads. Copies replaced before opening the panel are missed. No keyboard replacement is required.
- Tap a saved item to copy it. Hold to pin, unpin or delete. Turning capture off preserves saved entries. **Tüm geçmişi sil** clears all saved entries including pins and leaves the system clipboard alone.

History holds at most 50 unique texts, pinned first. Blank text, non-text clips, text over 4096 UTF-16 units and clips marked sensitive are skipped. Unmarked secrets can be saved. History and usage counts are stored in app-private preferences without additional encryption. Capture defaults to off. The panel blocks screenshots.

## Optional P30 Pro gesture

For the VOG-L09 on Android 10, run `android/quick/gesture/start.sh` on the Mac with the phone connected over USB. This builds the native helper with the Android NDK, checks the gesture logic and starts it as the ADB shell user. Disconnecting USB does not require a network connection. Restart it after reboot or if EMUI ends the process. Quick’s edge service must also be running.

Swipe down with three fingers in portrait. The helper compares the three vertical positions in sorted order across protocol A frames, requiring 192 pixels of downward travel within 800 ms. It cannot consume the gesture. The foreground app can scroll too, and protected windows can hide overlays. Huawei’s upward gesture is untouched.

The helper waits on a blocking read of the P30 Pro touchscreen, including while Quick is closed. It ignores key events and horizontal coordinates and writes no touch data to storage or the network. Only a matching gesture sends a package-specific broadcast with no coordinates. The receiver requires the sender to hold Android's DUMP permission, and ignores requests while locked or already open. Quick itself receives no additional permission.

Stopping the edge service does not stop the independent helper. Run `adb -d shell killall grod-swipe` to stop it. To remove the stopped executable, run `adb -d shell rm /data/local/tmp/grod-swipe`.

## Device checks

1. Tap the handle without touching the input. Verify that the software keyboard appears. On an emulator with soft input enabled, check that `adb shell dumpsys input_method` reports `mInputShown=true` before sending text. Search for an app outside the eight and launch with Enter.
2. Drag to a different app and verify the foreground activity. Reopen the grid and check its ordering.
3. Copy test text with capture off and verify that history stays empty. Enable capture, open Pano, pin the entry, restart Quick and check the pin.
4. Delete the entry and reopen Pano without copying. It should stay deleted. Copy the same text again and check that it returns. Clear history and verify that no pins remain.
