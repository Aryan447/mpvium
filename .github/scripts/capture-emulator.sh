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
sleep 12
adb exec-out screencap -p > captured-screenshots/mpvium-dark-default-home.png

# Open real player via ACTION_VIEW with Big Buck Bunny
echo "Opening player with Big Buck Bunny ..."
adb shell am start -a android.intent.action.VIEW \
  -d "file://$MEDIA_DIR/Big.Buck.Bunny.2008.mp4" \
  -t "video/mp4" \
  -p "$PKG"
sleep 6
# Tap center of screen to reveal Modern player controls
adb shell input tap 540 1200
sleep 1
adb exec-out screencap -p > captured-screenshots/mpvium-player.png

ls -lh captured-screenshots/
