# -*- coding: utf-8 -*-
"""Telefonsuz ekran testi: bir uygulamanin QML arayuzunu VM'deki masaustu qmlviewer'da
farkli ekran boyutlarinda (E6 640x480, dokunmatik Belle 360x640 / 640x360) acar.

Kullanim (PC):  python uret.py BelleKitap [BelleMail ...]
  -> D:\\WM\\paylasim\\qtest\\<Uygulama>\\ altina Harness.qml + S_<boyut>_<sahne>.qml yazar,
     uygulamanin qml/ ve images/ klasorlerini kopyalar, VM icin calistir.bat yazar.

C++ nesneleri (main.cpp'deki setContextProperty adlari) icin taklitler kendiliginden uretilir:
QML/JS'te "ad.uye(" diye cagrilan her uye islev olur, "ad.uye" diye okunan her uye ozellik olur.
Islevler varsayilan olarak "" dondurur; ornek veri ve sahneler ornek/<Uygulama>.js dosyasindadir:
  function v(nesne, uye, args)  -> undefined donerse varsayilan ""
  var sahneler = ["ana", ...];  function sahne(app, ad) { ... }   (app = main.qml kok nesnesi)
"""
import io, os, re, shutil, sys

KAYNAK = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
BURASI = os.path.dirname(os.path.abspath(__file__))
HEDEF = r"D:\WM\paylasim\qtest"
BOYUTLAR = [(360, 640), (640, 360), (640, 480)]
if os.environ.get("QTEST_BOYUT"):   # ornek: QTEST_BOYUT=360x640,640x360
    BOYUTLAR = [tuple(int(v) for v in b.split("x")) for b in os.environ["QTEST_BOYUT"].split(",")]
AYRILMIS = set("""break case catch continue default delete do else finally for function if in instanceof new
return switch this throw try typeof var void while with true false null undefined length toString valueOf
objectName parent children data resources state states transitions""".split())


def oku(yol):
    with io.open(yol, encoding="utf-8-sig", errors="replace") as f:
        return f.read()


def baglam_adlari(uyg):
    adlar = []
    for dosya in os.listdir(os.path.join(KAYNAK, uyg)):
        if dosya.endswith(".cpp"):
            for m in re.finditer(r'setContextProperty\(\s*(?:QString::fromLatin1\(\s*)?"([A-Za-z_]\w*)"', oku(os.path.join(KAYNAK, uyg, dosya))):
                if m.group(1) not in adlar:
                    adlar.append(m.group(1))
    return adlar


def kaynak_metni(uyg):
    parcalar = []
    for kok, _, dosyalar in os.walk(os.path.join(KAYNAK, uyg)):
        if os.sep + "tools" in kok:
            continue
        for d in dosyalar:
            if d.endswith((".qml", ".js")):
                parcalar.append(oku(os.path.join(kok, d)))
    for d in ("dil", "depo"):
        k = os.path.join(KAYNAK, "kutuphane", d)
        for x in os.listdir(k):
            if x.endswith(".qml"):
                parcalar.append(oku(os.path.join(k, x)))
    return "\n".join(parcalar)


def taklit(ad, metin, ekler=()):
    """ekler: ornek dosyasindaki "// EK ad: <qml satiri>" satirlari (ornegin sahnenin yayacagi sinyaller)"""
    islevler, ozellikler = set(), set()
    for m in re.finditer(r'(?<![\w.])' + ad + r'\.([A-Za-z_]\w*)\s*(\()?', metin):
        uye = m.group(1)
        if uye in AYRILMIS or uye[0].isupper():
            continue
        (islevler if m.group(2) else ozellikler).add(uye)
    ozellikler -= islevler
    ek_adlar = set(re.findall(r'(?:signal|property \w+|function)\s+(\w+)', " ".join(ekler)))
    ozellikler -= ek_adlar
    islevler -= ek_adlar
    if not islevler and not ozellikler and not ekler:
        return None   # uyesi yok: duz deger (ornek "kisisel" bool) -> kabuga ozellik olarak eklenir
    satirlar = ["    QtObject {", "        id: " + ad] + ["        " + e for e in ekler]
    for o in sorted(ozellikler):
        satirlar.append('        property variant %s: O.o("%s", "%s")' % (o, ad, o))
    for i in sorted(islevler):
        satirlar.append('        function %s() { return O.f("%s", "%s", arguments); }' % (i, ad, i))
    satirlar.append("    }")
    return "\n".join(satirlar)


def uret(uyg):
    hedef = os.path.join(HEDEF, uyg)
    if os.path.isdir(hedef):
        shutil.rmtree(hedef)
    os.makedirs(hedef)
    for k in ("qml", "images"):
        if os.path.isdir(os.path.join(KAYNAK, uyg, k)):
            shutil.copytree(os.path.join(KAYNAK, uyg, k), os.path.join(hedef, k))
    # QML ile yazilan Audio taklidinde sabit (enum) olamaz: kopyadaki Audio.X'leri QtMultimediaKit degerlerine cevir
    SABIT = {"NoError": 0, "UnknownStatus": 0, "NoMedia": 1, "Loading": 2, "Loaded": 3, "Stalled": 4, "Buffering": 5,
             "Buffered": 6, "EndOfMedia": 7, "InvalidMedia": 8, "ResourceError": 1, "FormatError": 2, "NetworkError": 3,
             "AccessDenied": 4, "ServiceMissing": 5}
    for kok, _, dosyalar in os.walk(os.path.join(hedef, "qml")):
        for d in dosyalar:
            if d.endswith(".qml"):
                y = os.path.join(kok, d)
                m0 = oku(y)
                m1 = re.sub(r'\b(?:Audio|Video)\.([A-Z]\w*)', lambda m: str(SABIT[m.group(1)]) if m.group(1) in SABIT else m.group(0), m0)
                if m1 != m0:
                    with io.open(y, "w", encoding="utf-8") as f:
                        f.write(m1)
    # kutuphane bilesenleri (DilSatiri vb.) uygulamanin qml klasorune zaten kopyali; yoksa ekle
    for d, dosya in (("dil", "DilSatiri.qml"), ("depo", "DepoSatiri.qml")):
        if not os.path.exists(os.path.join(hedef, "qml", dosya)):
            shutil.copy(os.path.join(KAYNAK, "kutuphane", d, dosya), os.path.join(hedef, "qml", dosya))
    metin = kaynak_metni(uyg)
    adlar = baglam_adlari(uyg)
    ornek = os.path.join(BURASI, "ornek", uyg + ".js")
    ornek_metni = oku(ornek) if os.path.exists(ornek) else ""
    ortak = oku(os.path.join(BURASI, "ornek", "_ortak.js"))
    with io.open(os.path.join(hedef, "O.js"), "w", encoding="utf-8") as f:
        f.write(ortak + "\n// ---- " + uyg + " ----\n" + ornek_metni + "\n")
    sahneler = re.search(r'var\s+sahneler\s*=\s*\[([^\]]*)\]', ornek_metni)
    sahneler = re.findall(r'"([^"]+)"', sahneler.group(1)) if sahneler else ["ana"]
    ekler = {}
    for m in re.finditer(r'^//\s*EK\s+(\w+)\s*:\s*(.+)$', ornek_metni, re.M):
        ekler.setdefault(m.group(1), []).append(m.group(2).strip())
    taklitler, duzler = [], []
    for a in adlar:
        if a == "ekran":
            continue
        t = taklit(a, metin, ekler.get(a, ()))
        if t is None:   # ornek dosyasinda "var <ad> = deger;" varsa o, yoksa false
            deger = re.search(r'var\s+' + a + r'\s*=\s*([^;\n]+)', ornek_metni)
            duzler.append("    property variant %s: %s" % (a, deger.group(1) if deger else "false"))
        else:
            taklitler.append(t)
    taklitler = "\n".join(duzler + taklitler)
    harness = u'''import QtQuick 1.1
import "O.js" as O
// Uretildi: kutuphane/qml_test_kabugu/uret.py (%s)
Rectangle {
    id: kabuk
    width: 360; height: 640
    color: "black"
    property string sahne: "ana"
    QtObject {
        id: ekran
        property int genislik: kabuk.width
        property int yukseklik: kabuk.height
        property bool dar: genislik < 480
        property bool dikey: yukseklik > genislik
        property bool alcak: yukseklik < 420
        property bool klavyesiz: dar || alcak
        property real olcek: 1
        property bool test: false
        property string boyut: genislik + "x" + yukseklik
    }
%s
    Loader {
        id: yukle
        anchors.fill: parent
        focus: true
        source: "qml/main.qml"
        onLoaded: zaman.start()
    }
    Timer { id: zaman; interval: 1200; onTriggered: { try { O.sahne(yukle.item, kabuk.sahne); } catch (e) { hataYazi.text = "SAHNE HATASI: " + e; } } }
    // sahne kodu hata verirse ekranda gorunsun (goruntuye girer, gozden kacmaz)
    Text { id: hataYazi; z: 1000; width: parent.width; wrapMode: Text.Wrap; color: "red"; font.pixelSize: 16; font.bold: true; visible: text !== "" }
}
''' % (uyg, taklitler)
    with io.open(os.path.join(hedef, "Harness.qml"), "w", encoding="utf-8") as f:
        f.write(harness)
    for (w, h) in BOYUTLAR:
        for s in sahneler:
            with io.open(os.path.join(hedef, "S_%dx%d_%s.qml" % (w, h, s)), "w", encoding="utf-8") as f:
                f.write(u'import QtQuick 1.1\nHarness { width: %d; height: %d; sahne: "%s" }\n' % (w, h, s))
    # VM betigi: her sahneyi ac, hazir.txt yaz, PC ekran goruntusunu alip dosyayi silene kadar bekle
    bat = r'''@echo off
rem 4.7.4 qmlviewer qsTr yazilarinda Turkce harfleri (i, g, s) bozuyor; 4.8.1 dogru ciziyor (QtQuick 1.1 ayni)
set Q=C:\QtSDK\Desktop\Qt\4.8.1\mingw\bin\qmlviewer.exe
set PATH=C:\QtSDK\mingw\bin;C:\QtSDK\Desktop\Qt\4.8.1\mingw\bin;%PATH%
taskkill /f /im qmlviewer.exe >nul 2>&1
rmdir /S /Q C:\qtest\{U} 2>nul
xcopy /E /Y /I /Q Z:\qtest\{U} C:\qtest\{U} >nul
xcopy /E /Y /I /Q Z:\qtest\taklit C:\qtest\taklit >nul
echo taban> Z:\qtest\hazir.txt
:taban
ping -n 2 127.0.0.1 >nul
if exist Z:\qtest\hazir.txt goto taban
for %%f in (C:\qtest\{U}\S_*.qml) do call :sahne %%f %%~nf
echo BITTI> Z:\qtest\hazir.txt
goto :eof
:sahne
rem her sahne bos veritabaniyla (openDatabaseSync) baslasin
rmdir /S /Q "%LOCALAPPDATA%\Nokia\QtQmlViewer\QML\OfflineStorage" 2>nul
start "" %Q% -frameless -I C:\qtest\taklit %1
ping -n 5 127.0.0.1 >nul
echo %2> Z:\qtest\hazir.txt
:bekle
ping -n 2 127.0.0.1 >nul
if exist Z:\qtest\hazir.txt goto bekle
taskkill /f /im qmlviewer.exe >nul 2>&1
goto :eof
'''
    with io.open(os.path.join(HEDEF, "calistir_" + uyg + ".bat"), "w", encoding="ascii", newline="\r\n") as f:
        f.write(bat.replace("{U}", uyg))
    # calisan bir bat'in uzerine yazilirsa cmd bozulur: yalnizca degistiyse kopyala
    izle_hedef = os.path.join(HEDEF, "izle.bat")
    if not os.path.exists(izle_hedef) or oku(izle_hedef) != oku(os.path.join(BURASI, "izle.bat")):
        shutil.copy(os.path.join(BURASI, "izle.bat"), izle_hedef)
    taklit_hedef = os.path.join(HEDEF, "taklit")
    if os.path.isdir(taklit_hedef):
        shutil.rmtree(taklit_hedef)
    os.makedirs(taklit_hedef)
    shutil.copytree(os.path.join(BURASI, "QtMultimediaKit"), os.path.join(taklit_hedef, "QtMultimediaKit"))
    print("%s: %d nesne (%s), %d sahne x %d boyut" % (uyg, len(adlar), " ".join(adlar), len(sahneler), len(BOYUTLAR)))


if __name__ == "__main__":
    for u in sys.argv[1:]:
        uret(u)
