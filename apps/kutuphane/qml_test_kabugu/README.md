# QML test kabuğu (telefonsuz arayüz testi)

Uygulamanın QML arayüzünü, telefona SIS kurmadan, sanal makinedeki (win7) masaüstü **qmlviewer** ile açmaya yarar. Qt Simulator gerekmez, CODA gerekmez.

İlk kez 2026-11-09'da BelleVideo için yazıldı. Bulduğu hatalar:
- Ayarlar'daki nesnelerde `on:` anahtarı (QML'de ayrılmış kelime, sayfa hiç açılmıyordu)
- Başlıkta genişlik döngüsü (başlık yazısı görünmüyordu)
- Seçenek menüsünde ilk satırın yukarı kayması
- Seçili satır vurgusunun görünmemesi

## Nasıl çalışır

Telefon uygulamaları C++ nesnelerini QML'e verir (BelleVideo'da `lib`, `keys`, `sys`) ve kendi QML türlerini kaydeder (`NativeVideo`). Masaüstü qmlviewer'da bunlar yoktur. Kabuk iki yolla bunları taklit eder:

1. **`Harness.qml`**
   - `lib`, `keys`, `sys` adlı `QtObject`'ler tanımlar. İçlerinde aynı adlı özellikler, sinyaller ve örnek veri döndüren fonksiyonlar vardır.
   - Ardından gerçek `main.qml`'i bir `Loader` ile yükler.
   - QML'de üst bileşendeki id'ler yüklenen dosyanın içinden görünür. Bu yüzden `main.qml` içindeki `lib.videos()` gibi çağrılar taklitlere gider.
2. **Taklit modüller (`-I` ile verilir)**
   - `BelleVideo/` klasöründe `NativeVideo` var: yerel video penceresinin yerine gri bir dikdörtgen.
   - `QtMultimediaKit/` klasöründe `Audio` var: sesin yerine çalmayan bir taklit.
   - `import BelleVideo 1.0` ve `import QtMultimediaKit 1.1` satırları bunlara çözülür.

## Kullanım (VM)

1. Uygulama klasörünü `D:\WM\paylasim\<Uygulama>` altına kopyala. Bu klasörü de `D:\WM\paylasim\qmltest` olarak koy (VM'de `Z:\qmltest` olur).
2. VM'de `calistir_vm.bat` dosyasını çalıştır. Betik uygulamayı `C:\BelleVideo`'ya kopyalar ve şu komutu çalıştırır:

   ```
   C:\QtSDK\Desktop\Qt\4.7.4\mingw\bin\qmlviewer.exe -I Z:\qmltest Z:\qmltest\Harness.qml
   ```

   Telefondaki QML 1.1 ile aynı sürüm olduğu için masaüstü Qt **4.7.4** seçildi. VM'de 4.8.1 ve Simulator qmlviewer'ları da var.
3. Hataları görmek için qmlviewer menüsünden **Debugging > Show Warnings**'i aç.
   - Sözdizimi hataları, `ReferenceError`'lar ve "Binding loop" uyarıları burada görünür.
   - `lib.log()` taklidi her satırı `LOG ...` olarak buraya yazar.
4. Arayüzü klavyeyle gez (yön tuşları, Enter, Boşluk), telefondaki gibi.

## Başka uygulamada kullanmak

- `Harness.qml` içindeki `Loader` satırında `source` yolunu değiştir. Şu an `file:///C:/BelleVideo/qml/main.qml` yazıyor.
- Taklit nesneleri o uygulamanın C++ nesnelerine göre yeniden yaz. Örnekler:
  - WhatsBelle: `device`, `notify`, `keys`
  - BelleTube: `tube`, `volumeKeys`, `sys`
- Kural: QML'in çağırdığı her fonksiyon ve okuduğu her özellik taklitte bulunmalı.
- **Dikkat:** bir özellik ekleyince QML onun `xxxChanged` sinyalini kendisi üretir. Aynı adlı sinyali ayrıca yazarsan "duplicate signal" hatası alırsın. `scanning` özelliği ile `scanningChanged` sinyali bu yüzden çakışmıştı.
- Uygulama kendi QML türü kaydediyorsa (`qmlRegisterType`), o modül için `qmldir` dosyası ve taklit bir `.qml` ekle.

## Otomatik ekran testi (`uret.py` + `ekran_test.py`)

Aralık 2026'da dokunmatik Belle telefonlar (360×640 / 640×360) için eklendi. Taklitleri elle yazmak gerekmez:

- `python uret.py <Uygulama>` — `main.cpp`'deki `setContextProperty` adlarını bulur. QML/JS'te `ad.uye(` diye
  çağrılan her üyeyi işlev, `ad.uye` diye okunanı özellik yapar ve her boyut × sahne için bir `.qml` yazar.
  Varsayılan boyutlar 360x640, 640x360 ve 640x480; `QTEST_BOYUT=360x640,640x360` ile seçilebilir.
- `ornek/<Uygulama>.js` — örnek veri ve sahneler: `var sahneler = [...]`, `function sahne(app, ad)`,
  `function islev(nesne, uye, args)` ve `function ozellik(nesne, uye)` (undefined dönerse varsayılan kullanılır).
  Sahnenin yayacağı sinyaller `// EK <nesne>: <qml satırı>` biçiminde eklenir.
- `python ekran_test.py <Uygulama>` — VM'de `izle.bat` çalışırken her sahneyi açar, VirtualBox ile ekran görüntüsü
  alır ve qmlviewer penceresini kırpar. Bir sahne hata verirse görüntüde kırmızı "SAHNE HATASI" yazısı çıkar.
- `Audio.X` / `Video.X` enum'ları kopyada sayılarla değiştirilir.
- Bu kabuk qmlviewer 4.8.1 kullanır: 4.7.4, qsTr yazılarındaki Türkçe harfleri bozuyor (QtQuick 1.1 aynı).
- Yollar (`D:\WM\paylasim`, VM adı `win7`, `Z:` paylaşımı) geliştiricinin kurulumuna göredir;
  başka bir makinede `uret.py` içindeki `HEDEF` ve `ekran_test.py` içindeki VM adı değiştirilmelidir.

## Sınırlar

- Gerçek oynatma, ağ, dosya sistemi, ses tuşları ve Symbian'a özgü davranışlar test edilmez. Bunlar için telefon gerekir.
- Elle yazılan `Harness.qml`'de `Audio.Loaded` gibi enum değerleri tanımsızdır, o satırlar sessizce çalışmaz
  (otomatik testte `uret.py` bunları sayıya çevirir).
- VM'de bazen fare girişi takılıyor (tıklamalar konuğa gitmiyor). Klavye çalışır:
  - VM ekranının gri kenarına tıkla.
  - Gerekirse Ctrl+Alt+Del için sağ Ctrl + Delete'e bas, sonra Esc.
  - Başlat menüsü için Ctrl+Esc'e bas, `Z:\betik.bat` yazıp Enter'a bas.
