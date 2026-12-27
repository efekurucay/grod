## What's new

- **Two planned breaks a day (Android).** **Plan a break** on the scroll pause screen gives 2 breaks a day, each 1 to 10 minutes.
- **Clearer notification numbers.** `grod phone` statistics and the weekly review leave out two background entries that repeat all day: Android's "Choose input method" and WhatsApp's "Checking for new messages".
- **Garanti BBVA notifications arrive at once** with the default rules.

## Install

**Grod Quick** (Android 8+)

1. Install `grod-quick-0.1.0.apk`, grant permission to display over other apps, then tap **Kenar çizgisini aç**.
2. Tap the right edge handle to search or drag to an app. Swipe up on the handle for clipboard history. Recording is off by default. If enabled, opening the clipboard tab saves the current text locally, including unmarked secrets.
3. The three-finger shortcut outside the launcher requires the optional [P30 Pro ADB helper](https://github.com/efekurucay/grod/blob/v0.11.0/docs/quick.md#optional-p30-pro-gesture). It is separate from the APK and needs restarting after reboot.

A debug-signed Quick installation cannot update in place to this release. Uninstalling clears Quick’s local history and settings.

**Grod** (Android 8+)
1. Download `grod-<version>.apk` below and open it on the phone. Allow installing from your browser or file manager when asked.
2. Open grod and follow the checklist at the top: turn on the grod accessibility service, then notification access, Do Not Disturb access and usage access.
   - On Android 13 and newer, the accessibility switch is greyed out for sideloaded apps at first. Go to Settings → Apps → grod → ⋮ → **Allow restricted settings**, then try again.
3. Optional: in the app, set a rules URL (for example the raw link to your own `grod.rules.json`) so rule changes reach the phone without a cable.

**Browser** (Chrome, Comet, Arc, Brave, Edge)
1. Download `grod-extension-<version>.zip` and unzip it.
2. Open `chrome://extensions`, turn on Developer mode, click **Load unpacked** and pick the unzipped folder.

**macOS menu bar app, CLI and the AI-agent workflow:** clone the repository and follow the README.

Both APKs are signed with the Grod release key.
