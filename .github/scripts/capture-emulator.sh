#!/usr/bin/env bash
set -euo pipefail

mkdir -p captured-screenshots

APK="$(ls app/build/outputs/apk/standard/debug/*x86_64*.apk | head -n 1)"
if [[ -z "$APK" || ! -f "$APK" ]]; then
  echo "ERROR: x86_64 debug APK not found!" >&2
  ls -la app/build/outputs/apk/standard/debug/ >&2 || true
  exit 1
fi

echo "Installing $APK ..."
adb install -r -g "$APK"

PKG="app.aryan447.mpvium.debug"
adb shell appops set "$PKG" MANAGE_EXTERNAL_STORAGE allow || true

# Suppress system overlays & switch to Dark Mode for Aura AMOLED showcase
echo "Configuring emulator (dark mode, no immersive cling, no ANR popup) ..."
adb shell cmd uimode night yes || true
adb shell settings put secure immersive_mode_confirmations confirmed || true
adb shell settings put global anr_show_background 0 || true
adb shell settings put global hide_error_dialogs 1 || true

MEDIA_DIR="/sdcard/Movies/BlenderOpenMovies"
adb shell mkdir -p "$MEDIA_DIR"
for f in /tmp/sample-media/*.mp4; do
  name="$(basename "$f")"
  echo "Pushing $name ..."
  adb push "$f" "$MEDIA_DIR/$name" >/dev/null
  adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE \
    -d "file://$MEDIA_DIR/$name" >/dev/null
done

# Launch real app
echo "Launching $PKG ..."
adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null
sleep 8

# Skip onboarding directly (top-right 'Skip' on Pixel 7 1080x2400)
echo "Skipping onboarding ..."
adb shell input tap 920 190
sleep 2
# Fallback: dump UI and tap Skip if still visible
if adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; then
  skip_bounds="$(adb shell cat /sdcard/ui.xml | tr '>' '\n' | grep -i 'Skip' | grep -o 'bounds="\[[0-9]*,[0-9]*\]\[[0-9]*,[0-9]*\]"' | head -n 1 || true)"
  if [[ -n "$skip_bounds" ]]; then
    read -r x1 y1 x2 y2 <<< "$(echo "$skip_bounds" | tr -cd '0-9 ' | tr -s ' ')"
    adb shell input tap "$(( (x1 + x2) / 2 ))" "$(( (y1 + y2) / 2 ))"
    sleep 2
  fi
fi

# Allow time for MediaStore scan + online metadata/logo fetch
echo "Waiting for Home screen and metadata ..."
sleep 20
adb exec-out screencap -p > captured-screenshots/mpvium-dark-default-home.png

# Open real PlayerActivity directly with Big Buck Bunny
echo "Opening PlayerActivity with Big Buck Bunny ..."
adb shell am start -W -a android.intent.action.VIEW \
  -n "$PKG/app.aryan447.mpvium.ui.player.PlayerActivity" \
  -d "file://$MEDIA_DIR/Big.Buck.Bunny.2008.mp4" \
  -t "video/mp4"
sleep 5
# Pause playback so the frame stays on Big Buck Bunny, then reveal controls
adb shell input keyevent 127 || true
sleep 1
adb shell input tap 1200 540
sleep 0.6
adb exec-out screencap -p > captured-screenshots/mpvium-player.png

ls -lh captured-screenshots/
