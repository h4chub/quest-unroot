#!/bin/bash
# Needs: aapt, dalvik-exchange, zipalign, apksigner, libandroid-23-java, a JDK.
# KEYSTORE and KEYPASS must be set. Keep the keystore out of the repo.
set -euo pipefail
cd "$(dirname "$0")"
SDK=/usr/lib/android-sdk/platforms/android-23/android.jar
mkdir -p build/gen build/cls
aapt package -f -m -J build/gen -M AndroidManifest.xml -S res -A assets -I $SDK -F build/u.apk
javac -nowarn -source 8 -target 8 -bootclasspath $SDK -d build/cls build/gen/app/questunroot/R.java src/app/questunroot/*.java
dalvik-exchange --dex --min-sdk-version=26 --output=build/classes.dex build/cls
(cd build && aapt add u.apk classes.dex >/dev/null)
zipalign -f -p 4 build/u.apk build/a.apk
apksigner sign --ks "$KEYSTORE" --ks-pass env:KEYPASS --out build/QuestUnroot.apk build/a.apk
apksigner verify -v build/QuestUnroot.apk
