#!/usr/bin/env bash
# DoTheJump derleme betiği: varlıkları üretir, Java ME için derler,
# ProGuard ile ön doğrular (preverify) ve dist/ altına JAR + JAD yazar.
set -euo pipefail
cd "$(dirname "$0")"

A=araclar
JDK=$(ls -d $A/jdk8* | head -1)/bin
CLDC=$A/cldcapi11-2.0.4.jar
MIDP=$A/midpapi20-2.0.4.jar
SEP=";"   # Windows sınıf yolu ayırıcısı
[ "$(uname -s | cut -c1-5)" = "Linux" ] && SEP=":"
SURUM=1.1.0

rm -rf build dist && mkdir -p build/arac build/stub build/sinif build/dogrulanmis dist

echo "== 1/5 Grafikler uretiliyor"
"$JDK/javac" -nowarn -encoding UTF-8 -d build/arac $A/src/AssetGen.java
"$JDK/java" -Djava.awt.headless=true -cp build/arac AssetGen res

echo "== 2/5 JSR-256 ve JSR-135 taslaklari derleniyor"
"$JDK/javac" -nowarn -source 1.3 -target 1.3 -bootclasspath "$CLDC$SEP$MIDP" -d build/stub \
    $(find $A/jsr256-stub $A/mmapi-stub -name '*.java') 2>&1 | grep -v "^warning\|^Note\|bootstrap\|^1 warning" || true

echo "== 3/5 Oyun derleniyor (CLDC 1.1 / MIDP 2.0)"
"$JDK/javac" -encoding UTF-8 -source 1.3 -target 1.3 -g:none \
    -bootclasspath "$CLDC$SEP$MIDP" -classpath build/stub -d build/sinif \
    $(find src -name '*.java') 2>&1 | grep -v "^warning: \[options\]\|^1 warning\|^3 warnings" || true
ls build/sinif/gokzip/GokZip.class >/dev/null

echo "== 4/5 On dogrulama (ProGuard -microedition)"
"$JDK/java" -jar $A/proguard-base-6.2.2.jar \
    -injars build/sinif -outjars build/dogrulanmis \
    -libraryjars "$CLDC" -libraryjars "$MIDP" -libraryjars build/stub \
    -microedition -dontshrink -dontoptimize -dontobfuscate -dontnote -ignorewarnings \
    -keep 'public class * extends javax.microedition.midlet.MIDlet' > build/proguard.log

echo "== 5/5 JAR ve JAD yaziliyor"
cat > build/MANIFEST.MF <<EOF
Manifest-Version: 1.0
MIDlet-Name: DoTheJump
MIDlet-Vendor: DoTheJump
MIDlet-Version: $SURUM
MIDlet-1: DoTheJump, /ikon.png, gokzip.GokZip
MIDlet-Icon: /ikon.png
MIDlet-Description: Jump to the sky! Vertical platform game with key and touch controls.
MicroEdition-Profile: MIDP-2.0
MicroEdition-Configuration: CLDC-1.1
Nokia-MIDlet-On-Screen-Keypad: no
Nokia-MIDlet-App-Orientation: landscape
EOF
mkdir -p build/res
cp res/*.png build/res/
"$JDK/jar" cfm dist/DoTheJump.jar build/MANIFEST.MF -C build/dogrulanmis . -C build/res .
BOYUT=$(stat -c %s dist/DoTheJump.jar 2>/dev/null || wc -c < dist/DoTheJump.jar)
grep -v "^Manifest-Version" build/MANIFEST.MF > dist/DoTheJump.jad
printf 'MIDlet-Jar-URL: DoTheJump.jar\nMIDlet-Jar-Size: %s\n' "$BOYUT" >> dist/DoTheJump.jad
echo "Tamam: dist/DoTheJump.jar ($BOYUT bayt) ve dist/DoTheJump.jad"
