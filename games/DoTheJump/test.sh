#!/usr/bin/env bash
# Testler: 1) ekransiz bot ile oynanabilirlik  2) MicroEmulator'da arayuz senaryosu
# Ekran goruntuleri test-ciktisi/ altina yazilir. Once derle.sh calistirilmis olmali.
set -euo pipefail
cd "$(dirname "$0")"
A=araclar
JDK=$(ls -d $A/jdk8* | head -1)/bin
ME=$A/microemulator-2.0.4.jar
mkdir -p build/test build/bot && rm -rf test-ciktisi
echo "== Bot testi (platform uretimi ve zorluk egrisi)"
"$JDK/javac" -nowarn -encoding UTF-8 -cp "build/sinif;$ME" -d build/bot $A/src/gokzip/BotTest.java
"$JDK/java" -cp "build/bot;build/sinif;$ME" gokzip.BotTest ${BOT_TEKRAR:-30}
echo "== Ses mantigi testi (sahte oynatici ile)"
rm -rf build/sestest && mkdir -p build/sestest
"$JDK/javac" -nowarn -encoding UTF-8 -d build/sestest $(find $A/sestest -name '*.java') src/gokzip/Ses.java src/gokzip/Muzik.java
"$JDK/java" -cp build/sestest gokzip.SesTest | grep -E "stop sayisi|muzik:|ses duzeyleri|HATA|SES TESTI"
echo "== Arayuz testi (MicroEmulator, 640x480)"
"$JDK/javac" -nowarn -encoding UTF-8 -cp "$ME" -d build/test $A/src/TestSurucu.java
"$JDK/java" -cp "build/test;$ME;dist/DoTheJump.jar;$A/e6cihaz" TestSurucu test-ciktisi > build/emulator.log 2>&1 || { cat build/emulator.log | grep -E "^(ok|HATA|TEST)"; exit 1; }
grep -E "^(ok|HATA|TEST)" build/emulator.log
if grep -qi "exception" build/emulator.log; then echo "UYARI: emulator gunlugunde istisna var (build/emulator.log)"; fi
