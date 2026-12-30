#!/usr/bin/env bash
# Emulator smoke test, run by CI on a booted emulator: installs the debug APK, fires confetti (layered rounds, a
# preset, one confetti on its own), taps through every group of controls, adds a confetti, exports (Kotlin and
# JSON), saves, opens Saved, Settings incl. the light theme and About, and saves a screenshot of each, a screen
# recording, the UI tree where a tap missed, and the logs. Exits non-zero only if the app crashed. Keep the tap
# labels in step with the UI text.
#
#   tools/emulator-smoke.sh <debug.apk> <version> [output dir]
set -uo pipefail

APK=$1
VERSION=$2
OUT=${3:-emulator-output}
PKG=io.github.stephenjoy98.confettilab
mkdir -p "$OUT"
NOTES="$OUT/steps.txt"
: > "$NOTES"

note() {
    echo "$*" | tee -a "$NOTES"
    # Keep the crash log from the first thing that goes missing (the app may have crashed), in case the job
    # runs out of time before the end.
    case "$*" in MISSING*) [ -s "$OUT/crash.txt" ] || adb logcat -d -b crash > "$OUT/crash.txt" 2>/dev/null ;; esac
}

shot() {
    sleep "${2:-3}"
    adb exec-out screencap -p > "$OUT/$1.png" && note "screenshot $1"
}

# The emulator itself sometimes shows "… isn't responding" (often the launcher); tap Wait so it doesn't block.
dismiss_system_dialogs() {
    adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1
    if adb shell cat /sdcard/ui.xml | grep -q "isn't responding\|keeps stopping"; then
        local xy
        xy=$(adb shell cat /sdcard/ui.xml | python3 -I -c "
import re, sys
for m in re.finditer(r'text=\"(Wait|Close app|OK)\"[^>]*bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]', sys.stdin.read()):
    x1, y1, x2, y2 = map(int, m.groups()[1:])
    print((x1 + x2) // 2, (y1 + y2) // 2)
    break
")
        if [ -n "$xy" ]; then
            # shellcheck disable=SC2086
            adb shell input tap $xy
            note "dismissed a system 'not responding' dialog"
            sleep 2
        fi
    fi
}

# Taps the centre of the first on-screen element whose text (mode text) or content description (mode desc)
# is exactly $2. Saves the UI tree and notes it if there's no such element.
# A slow emulator can still be drawing (or showing the launcher) at the first look, so it looks again for ~15 s.
tap() {
    local mode=$1 label=$2 xy="" try
    for try in 1 2 3 4 5 6; do
    dismiss_system_dialogs
    # A failed dump would leave the previous tree behind; start from none.
    adb shell rm -f /sdcard/ui.xml
    adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1
    adb pull /sdcard/ui.xml "$OUT/.ui.xml" > /dev/null 2>&1
    xy=$(python3 -I - "$OUT/.ui.xml" "$mode" "$label" <<'PY'
import re, sys, xml.etree.ElementTree as ET
path, mode, label = sys.argv[1:4]
attr = "text" if mode == "text" else "content-desc"
try:
    root = ET.parse(path).getroot()
except Exception:
    sys.exit(0)
for node in root.iter("node"):
    if node.get(attr) == label:
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.get("bounds", "")))
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
PY
)
    [ -n "$xy" ] && break
    sleep 2
    done
    if [ -n "$xy" ]; then
        # shellcheck disable=SC2086
        adb shell input tap $xy
        note "tapped $mode \"$label\" at $xy"
    else
        local name
        name="missing-$(echo "$label" | tr -c 'A-Za-z0-9' '-')"
        cp "$OUT/.ui.xml" "$OUT/$name.xml" 2>/dev/null
        note "MISSING $mode \"$label\" (UI tree saved as $name.xml)"
    fi
}

back() { adb shell input keyevent KEYCODE_BACK; sleep "${1:-2}"; }

# Prints "x y" for the centre of the first element whose text is exactly $1 (nothing if there's none).
centre_of() {
    adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1
    adb pull /sdcard/ui.xml "$OUT/.ui.xml" > /dev/null 2>&1
    python3 -I - "$OUT/.ui.xml" "$1" <<'PY'
import re, sys, xml.etree.ElementTree as ET
try:
    root = ET.parse(sys.argv[1]).getroot()
except Exception:
    sys.exit(0)
for node in root.iter("node"):
    if node.get("text") == sys.argv[2]:
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.get("bounds", "")))
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
PY
}

# Centre of the first element whose text starts with $1 (mode "prefix"), or whose content-desc is it (mode "desc") or starts with it (mode "descprefix").
centre_match() {
    adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1
    adb pull /sdcard/ui.xml "$OUT/.ui.xml" > /dev/null 2>&1
    python3 -I - "$OUT/.ui.xml" "$1" "$2" <<'PY'
import re, sys, xml.etree.ElementTree as ET
try:
    root = ET.parse(sys.argv[1]).getroot()
except Exception:
    sys.exit(0)
mode, want = sys.argv[2], sys.argv[3]
for node in root.iter("node"):
    if mode == "prefix": ok = (node.get("text") or "").startswith(want)
    elif mode == "descprefix": ok = (node.get("content-desc") or "").startswith(want)
    else: ok = node.get("content-desc") == want
    if ok:
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.get("bounds", "")))
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
PY
}

# Like tap, but scrolls down (up to 5 times) until the element is on screen.
tap_scrolling() {
    local mode=$1 label=$2 attr
    [ "$mode" = text ] && attr=text || attr=content-desc
    for _ in 1 2 3 4 5; do
        adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1
        if adb shell cat /sdcard/ui.xml | grep -q "$attr=\"$label\""; then
            # Right at the bottom edge, what comes after it is still off screen: bring it up a little first.
            local y
            if [ "$mode" = text ]; then read -r _ y <<< "$(centre_of "$label")"; else read -r _ y <<< "$(centre_match desc "$label")"; fi
            if [ -n "${y:-}" ] && [ "$y" -gt 1800 ]; then adb shell input swipe 540 1600 540 900 900; sleep 1.5; fi
            tap "$mode" "$label"
            return
        fi
        # A slow swipe doesn't fling, so the list has stopped when the next tap lands (a tap on a moving list only
        # stops it).
        adb shell input swipe 540 1700 540 700 900
        sleep 1.5
    done
    tap "$mode" "$label"
}

note "Confetti Lab $VERSION on $(adb shell getprop ro.build.version.release | tr -d '\r') (API $(adb shell getprop ro.build.version.sdk | tr -d '\r'))"

# -g grants the runtime permissions it asks for (notifications).
adb install -r -g "$APK" | tee -a "$NOTES"

# The haptics engine says what it plays, as an emulator can't be felt.
adb shell setprop log.tag.Haptics VERBOSE
adb logcat -G 16M
adb logcat -c
adb shell screenrecord --time-limit 170 --bit-rate 3000000 /sdcard/run.mp4 &
REC=$!

adb shell am start -W -n "$PKG/.ui.MainActivity" | tee -a "$NOTES"
# Wait (up to a minute) until the editor is really on screen before the first screenshot.
for _ in $(seq 1 20); do
    dismiss_system_dialogs
    adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1
    adb shell cat /sdcard/ui.xml | grep -q 'text="Fire all"' && break
    sleep 3
done
# Live fires the design as it opens: catch the confetti mid-air.
shot 01-editor-live 1

# Fire three times quickly: each round lands on top of the ones still falling (nothing restarts).
tap text "Fire all"
sleep 0.4
tap text "Fire all"
sleep 0.4
tap text "Fire all"
shot 02-layered-rounds 0.5

# Like confettijs.org: tap the preview and the design bursts from that spot, on top of what is still falling.
read -r px py <<< "$(centre_match desc 'Preview')"
if [ -n "${px:-}" ]; then
    adb shell input tap $((px - 280)) $((py - 120)); sleep 0.3
    adb shell input tap $((px + 280)) $((py - 60)); sleep 0.3
    adb shell input tap "$px" "$py"
    note "tapped the preview three times"
else
    note "MISSING the preview"
fi
shot 02b-tap-to-fire 0.6

# Full screen: tap anywhere, every tap adds more.
tap desc "Full screen"
sleep 1.5
for xy in "260 700" "820 1000" "540 1400" "300 1700" "780 500"; do adb shell input tap $xy; sleep 0.25; done
shot 02c-full-screen 0.5
back

# A preset from the dropdown, then fire just the chosen confetti.
tap text "Choose…"
shot 03-presets-dropdown 1
read -r fx fy <<< "$(centre_match prefix 'Fireworks')"
if [ -n "${fx:-}" ]; then adb shell input tap "$fx" "$fy"; note "picked Fireworks"; else note "MISSING the Fireworks preset"; fi
shot 04-fireworks 2
tap text "Just this one"
shot 05-just-this-one 1

# The controls, top to bottom.
tap_scrolling text "Where it starts"
shot 06-where-it-starts 2
tap_scrolling text "Line"
shot 07-line-origin 2
# Drag a slider to its end, slowly: ticks on the way and a knock there. (Not one at the bottom of the screen, where a swipe
# sideways belongs to Android.)
read -r sx sy <<< "$(centre_match desc 'From, across')"
if [ -n "${sx:-}" ]; then adb shell input swipe "$sx" "$sy" $((sx + 520)) "$sy" 1500; note "dragged the slider"; else note "MISSING the From, across slider"; fi
shot 07b-slider-dragged 1
tap_scrolling text "Direction and speed"
shot 08-dials 2
read -r sx sy <<< "$(centre_match desc 'Direction')"
if [ -n "${sx:-}" ]; then adb shell input swipe $((sx + 120)) "$sy" $((sx - 40)) $((sy + 110)) 1200; note "turned the dial"; else note "MISSING the Direction dial"; fi
tap_scrolling text "How many and how long"
tap_scrolling text "Stream"
shot 09-amount 2
tap_scrolling text "Pieces"
tap_scrolling text "Strips"
shot 10-pieces 2
tap_scrolling text "Palette"
shot 11-palette-dropdown 1
tap text "Rainbow"
shot 12-colours 2
tap_scrolling desc "Add a colour"
shot 13-colour-dialog 2
tap text "Done"
tap_scrolling text "Spin"
shot 14-spin 2

# Several confettis together: back to the top of the controls, add one, then fire them all.
# (x = 20 is the margin beside the cards: a dial or slider under the finger takes the drag, and the page stays put.)
# How far eight swipes go varies, so they're repeated until the first control shows.
to_top() {
    local i
    for i in 1 2 3 4 5; do
        for _ in 1 2 3 4 5 6 7 8; do adb shell input swipe 20 1300 20 2200 200; done
        sleep 2
        [ -n "$(centre_of "Start from a preset")" ] && return
    done
    note "MISSING the top of the controls"
}
to_top
shot 14b-back-at-the-top 1
tap_scrolling text "Add"
shot 15-two-confettis 2
tap text "Fire all"
shot 16-all-together 1

# Export: Kotlin, then JSON.
tap desc "Export"
shot 17-export-kotlin 3
tap text "JSON"
shot 18-export-json 2
back

# Save, then the Saved page.
to_top
tap_scrolling text "Save"
shot 18b-save-dialog 1
tap text "Save"
sleep 1
tap desc "Saved designs"
shot 19-saved 3
back

# Settings, the light theme, About.
tap desc "Settings"
shot 20-settings 3
tap text "Look and feel"
shot 20b-look 2
tap text "Light"
shot 21-look-light 2
back
shot 21b-settings-light 2
back
shot 22-editor-light 3
tap desc "Settings"
tap text "Look and feel"
tap text "Dark"
sleep 1
back
tap_scrolling text "About Confetti Lab"
shot 23-about 4
adb shell input swipe 540 1700 540 400 300
shot 24-about-bottom 3
back
back

# 1.8.0 (2026-12-29): Localization, and the same date format in a real second app: MedicRx's newest beta. What each app offers the
# others is read from its provider. The first dates seen are in What's new, further down.
MEDICRX=io.github.stephenjoy98.medicrx
# offers <package>: the date format that app has, as the other apps read it.
offers() { adb shell content query --uri "content://$1.shared" 2>&1 | tr -d '\r' | sed -n 's/.*key=date_format, value=\(.*\), at=.*/\1/p'; }
same() { local got; got=$(offers "$1"); [ "$got" = "$2" ] && note "ok: $3 has \"$got\"" || note "MISSING \"$2\" in $3, which has \"$got\""; }
SECOND=$(curl -sf --retry 2 -m 20 "https://api.github.com/repos/stephenjoy98/medic-rx/releases?per_page=1" | python3 -I -c "
import json, sys
print(next((a['browser_download_url'] for r in json.load(sys.stdin) for a in r['assets'] if a['name'].endswith('-debug.apk')), ''))" 2> /dev/null)
if [ -n "$SECOND" ] && curl -sfL --retry 2 -m 90 -o /tmp/second.apk "$SECOND" && adb install -r -g /tmp/second.apk > /dev/null 2>&1; then note "second app: ${SECOND##*/}"
else SECOND=""; note "MISSING the second app, so sharing wasn't tested"; fi
adb shell am force-stop "$PKG"; sleep 1
adb shell am start -W -n "$PKG/.ui.MainActivity" > /dev/null
sleep 3
tap desc "Settings"
shot 25-settings-localization 2
tap text "Localization"
shot 26-localization 2
tap text "Date format"
shot 27-date-formats 2
tap text "31 Jan, 2028"
shot 28-date-chosen 2
same "$PKG" "dd MMM, yyyy" "Confetti Lab"
if [ -n "$SECOND" ]; then
    adb shell monkey -p "$MEDICRX" -c android.intent.category.LAUNCHER 1 > /dev/null 2>&1
    sleep 8
    same "$MEDICRX" "dd MMM, yyyy" "MedicRx, after choosing in Confetti Lab"
    # Confetti Lab first: with MedicRx gone it would come to the front, ask MedicRx, and so start it before its file has changed.
    adb shell am force-stop "$PKG"; adb shell am force-stop "$MEDICRX"; sleep 1
    # Chosen in MedicRx a minute from now, so it's newer.
    adb shell "run-as $MEDICRX sed -i -e 's|name=\"date_format\">[^<]*<|name=\"date_format\">MMM dd, yyyy<|' -e 's|name=\"date_format_at\" value=\"[0-9]*\"|name=\"date_format_at\" value=\"$(($(date +%s) + 60))000\"|' shared_prefs/medicrx.xml"
    adb shell am start -W -n "$PKG/.ui.MainActivity" > /dev/null
    sleep 5
    same "$PKG" "MMM dd, yyyy" "Confetti Lab, after choosing in MedicRx"
    tap desc "Settings"
    tap text "Localization"
    shot 29-date-from-medicrx 2
    adb uninstall "$MEDICRX" > /dev/null
fi

# 1.x (2026-12-22): the winter switch, then What's new after an update (short, then all the notes). Pretends the
# last version seen was 1.0.0 and opens the app again.
adb shell am force-stop "$PKG"; sleep 1
adb shell am start -W -n "$PKG/.ui.MainActivity" > /dev/null
sleep 3
shot 90-home-dock 2
tap desc "Settings"
tap text "Look and feel"
tap_scrolling text "Winter"
shot 91-winter-switched 2
tap_scrolling text "Winter"
shot 92-winter-back 2
adb shell am force-stop "$PKG"; sleep 1
adb shell "run-as $PKG sed -i 's|name=\"last_seen_version\">[^<]*<|name=\"last_seen_version\">1.0.0<|' shared_prefs/confettilab.xml"
adb shell am start -W -n "$PKG/.ui.MainActivity" > /dev/null
shot 93-whats-new-short 6
adb shell rm -f /sdcard/ui.xml; adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1
note "dates in What's new: $(adb shell cat /sdcard/ui.xml | grep -o 'text="[^"]*20[0-9][0-9][^"]*"' | head -3 | tr '\n' ' ')"
tap text "All the notes"
shot 94-whats-new-all 3
tap text "Got it"
shot 95-after-whats-new 2

# 1.7.0 (2026-12-29): Picture frames, app-common's picture picker in its three shapes. Each frame is dragged off centre sideways first.
# What came out is said under it, with its size. Then a photo that is stored lying down: it has to stand up, the arrow pointing up.
result() {
    adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1
    note "came out: $(adb shell cat /sdcard/ui.xml | grep -o 'text="[^"]* pixels"' || echo "MISSING")"
}
# try_frame <label> <expected size> <name>
try_frame() {
    local x y
    tap text "$1"
    sleep 2
    read -r x y <<< "$(centre_of "Cancel")"
    [ -n "${y:-}" ] || { note "MISSING the frame sheet ($1)"; return; }
    shot "$3-centred" 1
    adb shell input swipe 540 $((y - 480)) 680 $((y - 400)) 1200
    shot "$3-dragged" 1
    tap text "Use it"
    sleep 2
    result
    adb shell cat /sdcard/ui.xml | grep -q "text=\"$1 · $2 pixels\"" || note "MISSING the result \"$1 · $2 pixels\""
    shot "$3-result" 1
}
adb push tools/smoke-photo.jpg /sdcard/Pictures/smoke-photo.jpg > /dev/null
adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Pictures/smoke-photo.jpg > /dev/null
tap desc "Settings"
shot 80-settings-frames-new 2
tap text "Picture frames"
shot 81-frames 2
try_frame Square "1080 x 1080" 82-square
try_frame Circle "1080 x 1080" 83-circle
try_frame Rectangle "1080 x 810" 84-rectangle
tap text "Picture"
shot 85-photo-picker 5
read -r ph pv <<< "$(centre_match descprefix 'Photo taken')"
if [ -n "${ph:-}" ]; then adb shell input tap "$ph" "$pv"; note "picked the photo"; else cp "$OUT/.ui.xml" "$OUT/missing-photo.xml"; note "MISSING the photo in the picker"; fi
sleep 3
# 600 x 800, smaller than the frame's result may be: it isn't enlarged.
try_frame Square "600 x 600" 86-own
back
shot 87-settings-frames-tried 2

# 1.5.0 (2026-12-28): an update's notes in a box that scrolls. A made-up GitHub offers a newer version; dragging the notes
# has to move only them: the sheet stays, and so does the page's large title.
python3 -I tools/fake_releases.py 8091 > "$OUT/releases.txt" 2>&1 &
RELEASES=$!
adb shell setprop debug.confettilab.releases http://10.0.2.2:8091/releases
adb shell am force-stop "$PKG"; sleep 1
adb shell am start -W -n "$PKG/.ui.MainActivity" > /dev/null
shot 95a-update-sheet 6
drag_notes() {
    local xy
    adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1
    xy=$(adb shell cat /sdcard/ui.xml | python3 -I -c "
import re, sys
m = re.search(r'text=\"A made-up update[^>]*bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]', sys.stdin.read())
if m: print((int(m[1]) + int(m[3])) // 2, int(m[4]))
")
    [ -n "$xy" ] || { note "MISSING the update notes ($1)"; return; }
    # shellcheck disable=SC2086
    set -- $xy
    for _ in 1 2 3; do adb shell input swipe "$1" "$(($2 + 250))" "$1" "$(($2 - 50))" 400; done
}
drag_notes sheet
shot 95b-update-sheet-scrolled 2
# 1.7.1 (2026-12-29): the download is felt at every step, and its end too.
adb shell appops set "$PKG" REQUEST_INSTALL_PACKAGES allow
tap text "Update now"
shot 95b2-update-downloading 1
shot 95b3-update-refused 9
adb shell am force-stop "$PKG"; sleep 1
adb shell am start -W -n "$PKG/.ui.MainActivity" > /dev/null
sleep 6
tap text "Later"
sleep 1
tap desc "Settings"
tap text "Updates"
shot 95c-updates-page 3
drag_notes page
shot 95d-updates-page-scrolled 2
kill "$RELEASES" 2> /dev/null
adb shell setprop debug.confettilab.releases '""'

# 1.4.0 (2026-12-28): the winter snow, which only moves with Android's animations on. Upright it piles up, at 30 degrees
# it falls to the left, past 60 part slides off the cards and part falls, and upright again it starts over. snow.mp4 shows the tilting.
hold() { adb emu sensor set acceleration "$1" > /dev/null; }
adb shell settings put global animator_duration_scale 1
adb shell settings put system accelerometer_rotation 0
hold 0:9.8:0
adb shell am force-stop "$PKG"; sleep 1
adb shell am start -W -n "$PKG/.ui.MainActivity" > /dev/null
sleep 3
tap desc "Settings"
shot 96-snow-little 4
shot 97-snow-piled-up 60
adb shell screenrecord --time-limit 25 --bit-rate 6000000 /sdcard/snow.mp4 &
SNOW=$!
sleep 2
hold 4.9:8.49:0
shot 98-snow-tilted-30 5
hold 9.2:3.35:0
sleep 1
# Halfway through, over to the other side: what slides and what falls turns round.
hold -9.2:3.35:0
shot 98b-snow-turning 0.4
shot 99-snow-slid-off 6
hold 0:9.8:0
shot 99b-snow-upright-again 6
wait "$SNOW"
adb pull /sdcard/snow.mp4 "$OUT/snow.mp4" > /dev/null 2>&1 || note "no snow recording"

kill "$REC" 2> /dev/null
sleep 3
adb pull /sdcard/run.mp4 "$OUT/run.mp4" > /dev/null 2>&1 || note "no screen recording"

adb logcat -d > "$OUT/logcat.txt"
note "haptics played: $(grep -o 'Haptics *: .*' "$OUT/logcat.txt" | sed 's/.*: //' | tr -d '\r' | sort | uniq -c | awk '{printf "%s x%s, ", $2, $1}')"
for kind in BURST STEP EDGE DROP SELECT TAP SHEET progress READY REJECT; do grep -q "Haptics *: $kind" "$OUT/logcat.txt" || note "MISSING haptic $kind"; done
adb logcat -d -b crash > "$OUT/crash.txt"
rm -f "$OUT/.ui.xml"

if grep -q "Process: $PKG" "$OUT/crash.txt"; then
    note "CRASH: see crash.txt"
    exit 1
fi
if ! adb shell pidof "$PKG" > /dev/null; then
    note "The app isn't running at the end of the test"
    exit 1
fi
note "No crashes"
