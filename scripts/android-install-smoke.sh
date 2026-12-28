#!/usr/bin/env bash
set -euo pipefail

APK=${1:?APK path required}
export ANDROID_USER_HOME="$HOME/.android"
export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"
SDK_CMD=$(find "$ANDROID_HOME/cmdline-tools" -type f -name sdkmanager | sort -V | tail -1)
test -x "$SDK_CMD"
export PATH="$(dirname "$SDK_CMD"):$ANDROID_HOME/platform-tools:$PATH"
sdkmanager "platform-tools" "emulator" "system-images;android-35;google_apis;x86_64"
mkdir -p "$ANDROID_AVD_HOME"
echo no | avdmanager create avd --force --name tokens-qa --package "system-images;android-35;google_apis;x86_64" --device pixel_5 --path "$ANDROID_AVD_HOME/tokens-qa.avd"
"$ANDROID_HOME/emulator/emulator" -list-avds | grep -Fx tokens-qa
test -f "$ANDROID_AVD_HOME/tokens-qa.ini"
sudo chmod 666 /dev/kvm
"$ANDROID_HOME/emulator/emulator" -avd tokens-qa -no-snapshot -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect > /tmp/emulator.log 2>&1 &
EMU_PID=$!
trap 'adb exec-out screencap -p > /tmp/game-of-tokens-install-smoke.png 2>/dev/null || true; kill "$EMU_PID" 2>/dev/null || true' EXIT
timeout 300 bash -c 'until adb devices | grep -q "emulator-.*device$"; do sleep 3; done' || { cat /tmp/emulator.log; exit 1; }
kill -0 "$EMU_PID"
timeout 300 bash -c 'until [[ "$(adb shell getprop sys.boot_completed | tr -d "\r")" == "1" ]]; do sleep 3; done'
adb shell input keyevent 82

# Verify both app IDs can coexist and smoke test the exact new release APK.
curl -fsSL --retry 3 https://github.com/anubhab-codes/context-window/releases/download/v1.2.0/game-of-tokens-v1.2.0.apk -o /tmp/tokens-old.apk
adb install /tmp/tokens-old.apk
adb install "$APK"
adb shell pm path com.eigenbytes.contextwindow
adb shell pm path com.eigenbytes.gameoftokens
adb shell am start -W -n com.eigenbytes.gameoftokens/com.eigenbytes.contextwindow.MainActivity
sleep 2
adb shell pidof com.eigenbytes.gameoftokens

python3 - <<'PY'
import re, subprocess, time, xml.etree.ElementTree as ET
def adb(*args):
    return subprocess.check_output(['adb', *args], text=True)
def xml():
    adb('shell','rm','-f','/sdcard/window.xml')
    adb('shell','uiautomator','dump','/sdcard/window.xml')
    return ET.fromstring(adb('shell','cat','/sdcard/window.xml'))
def match(fragment, action=False):
    for attempt in range(11):
        try:
            root=xml()
        except (subprocess.CalledProcessError, ET.ParseError):
            time.sleep(0.7)
            continue
        for node in root.iter('node'):
            title=' '.join([node.get('text',''),node.get('content-desc','')])
            if fragment.lower() in title.lower():
                if action:
                    nums=list(map(int,re.findall(r'\d+',node.get('bounds',''))))
                    if len(nums)==4:
                        x1,y1,x2,y2=nums
                        adb('shell','input','tap',str((x1+x2)//2),str((y1+y2)//2))
                        time.sleep(0.4)
                print('Verified:',fragment)
                return
        if attempt in (1,3,5,7,9) and action:
            size=adb('shell','wm','size')
            w,h=map(int,re.findall(r'(\d+)x(\d+)',size)[-1])
            adb('shell','input','swipe',str(w//2),str(int(h*.82)),str(w//2),str(int(h*.22)),'450')
        time.sleep(0.7)
    raise AssertionError('Missing UI text: '+fragment)
def tap(text):
    match(text,True)
match('GAME OF TOKENS')
tap('First prompt')
tap('Skip lesson')
tap('Assemble the pipeline')
tap('Run & explore the simulation')
match('System prompt')
tap('Next step')
match('Context')
match('1,200')
tap('Next step')
match('Window check')
tap('Next step')
match('Answer')
tap('Next step')
match('Budget check')
tap('Next step')
match('Quality check')
tap('See your verdict')
# Result ledger displays each charged token and the actual total.
match('SIMULATED TOKEN LEDGER')
tap('Next level')
match('A growing knowledge base')
tap('Skip lesson')
tap('Assemble the pipeline')
tap('Run & explore the simulation')
match('Projected run only')
tap('Skip to result')
tap('Rebuild the pipeline')
match('Retrieval')
# Switch is the single primary control on this level.
root=xml()
switches=[n for n in root.iter('node') if n.get('checkable')=='true' and n.get('checked')=='false']
assert switches, 'Retrieval toggle missing'
x1,y1,x2,y2=map(int,re.findall(r'\d+',switches[0].get('bounds','')))
adb('shell','input','tap',str((x1+x2)//2),str((y1+y2)//2))
tap('Run & explore the simulation')
tap('Next step')
match('Retrieval')
match('Docs selected')
print('Fresh install, coexistence, level 1 walkthrough and level 2 retrieval verified.')
PY
adb exec-out screencap -p > /tmp/game-of-tokens-install-smoke.png
