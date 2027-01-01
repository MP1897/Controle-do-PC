#!/usr/bin/env bash
# Ubuntu 24.04: apt install aapt apksigner zipalign dalvik-exchange android-sdk-platform-23 libjsch-java openjdk-17-jdk-headless
set -e
cd "$(dirname "$0")"
A=/usr/lib/android-sdk/platforms/android-23/android.jar; J=/usr/share/java/jsch.jar
rm -rf build; mkdir -p build/obj
aapt package -f -M AndroidManifest.xml -S res -I $A -F build/u.apk
javac -nowarn -source 7 -target 7 -encoding utf8 -bootclasspath $A -cp $J -d build/obj src/br/marciel/pccontrole/*.java
dalvik-exchange --dex --output=build/classes.dex build/obj $J
(cd build && aapt add u.apk classes.dex >/dev/null)
zipalign -f 4 build/u.apk build/al.apk
apksigner sign --ks controle-pc.jks --ks-pass pass:android123 --out build/controle-pc.apk build/al.apk
