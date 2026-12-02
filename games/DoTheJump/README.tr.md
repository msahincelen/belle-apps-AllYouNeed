# DoTheJump

> 🇬🇧 English: [README.md](README.md)

Nokia E6 için yazılmış, Java ME (MIDP 2.0 / CLDC 1.1) dikey zıplama oyunu.
Karakter **Pıtı**'yı platformdan platforma zıplatıp olabildiğince yükseğe çıkarırsın.
Tüm grafikler, karakterler ve sesler bu proje için kodla üretildi.

## Telefona kurulum

1. `DoTheJump.jar` dosyasını ([Releases](https://github.com/msahincelen/belle-apps-AllYouNeed/releases) sayfasından, https://msahincelen.xyz adresinden ya da kendin derlediysen `dist/` klasöründen), isteğe bağlı olarak `DoTheJump.jad` ile birlikte telefona kopyala (USB, Bluetooth ya da hafıza kartı).
2. Telefonda **Dosya yöneticisi**'nden `DoTheJump.jar` dosyasını aç ve kurulumu onayla.
3. Oyun menüde **DoTheJump** adıyla görünür.

## Kontroller

| Eylem | Tuş | Dokunmatik |
|---|---|---|
| Sola / sağa | Yön tuşu sol/sağ, `A` / `D`, `4` / `6` | Parmağını ekranda tut (Takip modu); NORMAL ekranda yan paneldeki büyük oklar da çalışır |
| Duraklat | Sağ seçim tuşu, sol seçim tuşu, `P`, silme tuşu | Sağ üstteki ⏸ düğmesi |
| Menüde gezinme | Yön tuşu yukarı/aşağı, `W` / `S` | Düğmeye dokun |
| Seç | Orta tuş, Enter, sol seçim tuşu | Düğmeye dokunup bırak |
| Geri | Sağ seçim tuşu, silme tuşu | **GERİ** düğmesi |

Ayarlar ekranındaki **DOKUNMATİK** seçeneği iki mod sunar:
**TAKİP** (Pıtı parmağının olduğu yöne gider) ve **BÖLGE** (oyun alanının sol ya da sağ yarısına dokun).

## Oyun içeriği

- **Zorluk:** Kolay / Normal / Zor. Zorluk; platform aralıklarını, kayan, inip çıkan, tek kullanımlık ve kırık platformların oranını, kayan platform hızını, güçlendirme sıklığını ve düşmanların ne zaman, ne sıklıkta çıktığını değiştirir. Her zorlukta oyun yükseldikçe kademeli olarak zorlaşır.
- **Platformlar:** sağlam, kayan, inip çıkan, bulut (bir kez kullanılır), kırık (üstüne basılmaz).
- **Güçlendirmeler:** yay, trambolin, roket, kalkan; havada toplanan yıldızlar +25 puan.
- **Düşmanlar:** Pofuk ve Vızvız. Tepesine zıplarsan ezersin (+150); yandan ya da alttan çarparsan düşersin. Yay ya da trambolinle fırlarken çarptığın düşman ölür (+100), sen ölmezsin. Roket ya da kalkan varken çarptığın düşman da ölür (+50).
- **Gökyüzü:** yükseldikçe gündüz → gün batımı → alacakaranlık → gece → uzay.
- **Rekorlar:** her zorluk için ilk 5 skor ve yükseklik telefonda saklanır; oyunda en yüksek noktan kesikli **REKOR** çizgisiyle gösterilir.
- **Müzik:** kodla üretilen, döngüde çalan kısık bir MIDI parçası (La minör, 126 vuruş/dk): uzun tutulan yaylılar, sıcak pad ve kesintisiz synth bas; vurmalı ya da tiz çalgı yok. Telefonun MIDI çalıcısı efektlerle karıştırır.
- **Ayarlar:** ses (MÜZİKLİ / EFEKT / KAPALI), titreşim, dokunmatik modu, eğim (ivmeölçer) kontrolü, ekran, dil, rekorları silme.
- **Ekran:** dört seçenek var.
  - **NORMAL:** dar oyun alanı, yanlarda büyük yön tuşlarının olduğu paneller.
  - **GENİŞ:** tüm ekran oyun alanı, yan paneller yok. Alan boş görünmesin diye ek platformlar çıkar.
  - **YATAY (SOLA)** / **YATAY (SAĞA):** telefonu sola (saat yönünün tersine) ya da sağa (saat yönünde) çevirirsin; menüler dahil tüm oyun dik (480×640) görünür, yan paneller yoktur. Yön tuşları ve dokunmatik, telefonun çevrildiği yöne göre çevrilir: oyuncuya göre sol tuşa basmak Pıtı'yı sola götürür. Seçim tuşu etiketleri tuşların yeni konumuna yazılır. Görüntü her karede bütün olarak döndürülmez; her parça (resim, şekil, yazı) ekrana doğrudan döndürülmüş çizilir, yazılar bir kez resme çevrilip önbellekten kullanılır. Eğim kontrolü de cihazın uzun eksenini kullanır.
  - Panelsiz seçeneklerde skor ve güç çubukları üst köşede gösterilir.
- **Hız:** Yazılar bir kez saydam resme çevrilip önbellekten çizilir (konturlu yazı eskiden 6 çizimdi, şimdi tek resim), bu da kare hızını artırır.
- **Dil:** Türkçe / English. İlk açılışta telefonun dili Türkçe değilse İngilizce seçilir; sonra ayarlardan değiştirilebilir.
- **Ses:** sesler ayrı bir iş parçacığında çalınır. Tüm sesler tek bir WAV'da, başta uzun bir sessizlikten sonra aralıklarla durur. Oyun ön plandayken tek bir oynatıcı hiç durmadan çalar ve boştayken sessizlik bölümünde bekler. Bir ses istenince o sesin başına atlanır, ses bitince sessizliğe dönülür. Çalma hiç kesilmediği için hoparlör yükselticisi kapanıp açılmaz (pıtırtı olmaz), oynatıcılar ses aygıtı için yarışmadığından sesler kaybolmaz. Uygulama arka plana geçince ya da ses kapatılınca çalma durur. Telefon çalarken atlamayı desteklemezse her ses için başa sar / başlat / durdur yöntemine, o da olmazsa ses başına ayrı oynatıcıya geçilir.

> **Eğim kontrolü** JSR-256 ivmeölçer arayüzünü kullanır ve varsayılan olarak kapalıdır. Masaüstü emülatöründe ivmeölçer olmadığı için gerçek telefonda denenmedi; yön ters gelirse ayarlardan **TERS** seçilebilir.

## Derleme

Gerekli araçlar depoda yoktur; `araclar/` klasörüne koyun: JDK 8 (`araclar/jdk8*`), `cldcapi11-2.0.4.jar`, `midpapi20-2.0.4.jar`, `proguard-base-6.2.2.jar`, `microemulator-2.0.4.jar` (hepsi Maven Central'da). Git Bash ile:

```
bash derle.sh   # grafikleri üretir, derler, ön doğrular, dist/DoTheJump.jar + .jad yazar
bash test.sh    # bot ile oynanabilirlik testi + ses mantığı testi + emülatörde arayüz testi (görüntüler: test-ciktisi/)
```

## Klasörler

- `src/gokzip/` — oyun kaynak kodu (`Oyun` tuval ve menüler, `Dunya` fizik/üretim/çizim, `Ses` ses sentezi, `Ayar` kayıtlar, `Egim` ivmeölçer, `Metin` Türkçe/İngilizce metinler, `Ciz` döndürmeli çizim katmanı)
- `araclar/sestest/` — ses mantığı testi (`SesTest`, sahte MMAPI oynatıcısı)
- `araclar/src/` — grafik üretici (`AssetGen`), emülatör test sürücüsü (`TestSurucu`), bot testi (`gokzip/BotTest`)
- `res/` — üretilen PNG grafikler
- `dist/` — telefona kurulacak dosyalar
