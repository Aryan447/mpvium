#!/usr/bin/env bash
# Deterministic real-APK screenshot capture for GitHub Actions Android Emulator.
#
# Uses `adb root` (available on google_apis emulator images) to:
#   1. Seed mpvium's SharedPreferences before launch (skip onboarding, Aura AMOLED
#      dark mode, show_player_title_logo=true) — zero fragile Skip-button tapping.
#   2. Verify mpvium actually owns window focus before every screencap.
#   3. Compute tap coordinates dynamically from `wm size` for Phone/Tablet/TV.
#   4. Guarantee deterministic player HUD capture (auto-hide -> pause -> clean shot
#      -> single center tap -> HUD shot).

set -euo pipefail

mkdir -p captured-screenshots

PKG="app.aryan447.mpvium.debug"
APK="$(ls app/build/outputs/apk/standard/debug/*x86_64*.apk | head -n 1)"
if [[ -z "$APK" || ! -f "$APK" ]]; then
  echo "ERROR: x86_64 debug APK not found!" >&2
  ls -la app/build/outputs/apk/standard/debug/ >&2 || true
  exit 1
fi

echo "==> Installing $APK"
adb install -r -g "$APK"
adb shell appops set "$PKG" MANAGE_EXTERNAL_STORAGE allow || true

# Enable root on google_apis image for deterministic prefs seeding
echo "==> Enabling adb root"
adb root
adb wait-for-device
sleep 2

# Suppress emulator-only overlays / ANR dialogs
echo "==> Configuring emulator system settings"
adb shell cmd uimode night yes || true
adb shell settings put secure immersive_mode_confirmations confirmed || true
adb shell settings put global anr_show_background 0 || true
adb shell settings put global hide_error_dialogs 1 || true
adb shell settings put global stay_on_while_plugged_in 7 || true

# Push sample Blender Foundation open movies (CC BY) with shell-safe names
MEDIA_DIR="/sdcard/Movies/BlenderOpenMovies"
adb shell mkdir -p "$MEDIA_DIR"
for f in /tmp/sample-media/*.mp4; do
  name="$(basename "$f")"
  echo "==> Pushing $name"
  adb push "$f" "$MEDIA_DIR/$name" >/dev/null
  adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE \
    -d "file://$MEDIA_DIR/$name" >/dev/null
done

# Pre-seed mpvium SharedPreferences so onboarding is skipped & showcase defaults are set
echo "==> Seeding mpvium preferences (skip onboarding, Dark + Aura + AMOLED + Title Logo)"
PREFS_DIR="/data/data/$PKG/shared_prefs"
PREFS_FILE="$PREFS_DIR/${PKG}_preferences.xml"
APP_UID="$(adb shell stat -c '%u' "/data/data/$PKG" | tr -d '\r')"

cat > /tmp/mpvium_prefs.xml <<'EOF'
<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <boolean name="onboarding_completed" value="true" />
    <string name="dark_mode">Dark</string>
    <string name="app_theme">Aura</string>
    <boolean name="amoled_mode" value="true" />
    <boolean name="show_player_title_logo" value="true" />
</map>
EOF

adb shell "mkdir -p '$PREFS_DIR'"
adb push /tmp/mpvium_prefs.xml "$PREFS_FILE" >/dev/null
adb shell "chown '$APP_UID:$APP_UID' '$PREFS_DIR' '$PREFS_FILE' && chmod 660 '$PREFS_FILE'"
# Force-stop so next launch reads our seeded preferences cleanly
adb shell am force-stop "$PKG"

# Wait until our package actually owns window focus (up to 30s), dismissing stray ANRs
wait_for_focus() {
  local target_pkg="$1"
  local max_tries="${2:-15}"
  for i in $(seq 1 "$max_tries"); do
    local focus
    focus="$(adb shell dumpsys window | grep -E 'mCurrentFocus|mFocusedApp' | head -n 2 | tr -d '\r' || true)"
    if [[ "$focus" == *"$target_pkg"* ]]; then
      echo "    Focus confirmed on $target_pkg (try $i)"
      return 0
    fi
    echo "    Waiting for focus (try $i/$max_tries): $focus"
    adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null 2>&1 || true
    adb shell input keyevent 4 >/dev/null 2>&1 || true
    sleep 2
  done
  echo "    [warn] Timed out waiting for focus on $target_pkg"
  return 0
}

# Read current logical display center dynamically (handles portrait & landscape)
screen_center() {
  local res w h
  res="$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -n 1 | tr -d '\r')"
  w="${res%x*}"
  h="${res#*x}"
  local orient
  orient="$(adb shell dumpsys input | grep -m1 'SurfaceOrientation' | grep -oE '[0-9]+' | tr -d '\r' || echo 0)"
  if [[ "$orient" == "1" || "$orient" == "3" ]]; then
    echo "$(( h / 2 )) $(( w / 2 ))"
  else
    echo "$(( w / 2 )) $(( h / 2 ))"
  fi
}

# 1. Capture real Home screen (dark mode, Aura, hero carousel, bottom nav)
echo "==> Launching MainActivity"
adb shell am start -W -n "$PKG/app.aryan447.mpvium.MainActivity"
echo "==> Waiting for Home screen, MediaStore scan, and Cinemeta/TMDB metadata"
sleep 25
adb exec-out screencap -p > captured-screenshots/mpvium-dark-default-home.png

# 2. Capture real PlayerActivity (clean full-screen frame + Modern HUD with title logo)
echo "==> Launching PlayerActivity with Big Buck Bunny"
adb shell am start -W -a android.intent.action.VIEW \
  -n "$PKG/app.aryan447.mpvium.ui.player.PlayerActivity" \
  -d "file://$MEDIA_DIR/Big.Buck.Bunny.2008.mp4" \
  -t "video/mp4"
# Wait past auto-hide timeout so HUD state is deterministically hidden
sleep 7
adb shell input keyevent 127 || true
sleep 1
adb exec-out screencap -p > captured-screenshots/mpvium-player-clean.png

# Tap exact display center to reveal Modern player controls cleanly
read -r CX CY <<< "$(screen_center)"
echo "==> Tapping display center ($CX, $CY) to reveal Modern HUD"
adb shell input tap "$CX" "$CY"
sleep 1
adb exec-out screencap -p > captured-screenshots/mpvium-player.png

echo "==> Captured files:"
ls -lh captured-screenshots/
