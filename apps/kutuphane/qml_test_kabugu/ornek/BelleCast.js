var sahneler = ["radyo", "calarmenu", "podcast", "bolumler", "haber", "makale", "ayar"];
// Ornek veri: podcast ve haber kaynaklari bu test icin uydurulmus adlardir (gercek yayinlara icerik yakistirilmasin)
var DK = 60000;
function simdi() { return new Date().getTime(); }
function haberler() {
    var t = simdi();
    return [
        { baslik: "Kıyı kesiminde hafta sonu sağanak bekleniyor", link: "h1", zaman: t - 12 * DK, ozet: "Meteoroloji uzmanları cumartesi öğleden sonra kıyı ilçelerinde kuvvetli yağış ve rüzgâr beklendiğini açıkladı. Sürücülerin dikkatli olması istendi.", resim: "", kaynak: "Gündem Postası", kaynakUrl: "k1" },
        { baslik: "Şehir kütüphanesi gece 23.00'e kadar açık kalacak", link: "h2", zaman: t - 41 * DK, ozet: "Sınav dönemi boyunca merkez kütüphanenin çalışma salonları hafta içi gece yarısına kadar hizmet verecek.", resim: "", kaynak: "Gündem Postası", kaynakUrl: "k1" },
        { baslik: "Eski telefonlar için açık kaynak uygulamalar yeniden ilgi görüyor", link: "h3", zaman: t - 95 * DK, ozet: "Meraklılar, on yıllık cihazları güncel servislerle konuşturmak için yeni araçlar geliştiriyor.", resim: "", kaynak: "Teknoloji Günlüğü", kaynakUrl: "k2" },
        { baslik: "Göçmen kuşlar bu yıl iki hafta erken döndü", link: "h4", zaman: t - 180 * DK, ozet: "Kuş gözlemcileri, ılık geçen kışın göç takvimini öne çektiğini düşünüyor.", resim: "", kaynak: "Bilim Bülteni", kaynakUrl: "k3" },
        { baslik: "Yerel takım deplasmandan bir puanla döndü", link: "h5", zaman: t - 26 * 60 * DK, ozet: "Son dakikada gelen golle maç berabere bitti.", resim: "", kaynak: "Spor Hattı", kaynakUrl: "k4" },
        { baslik: "Pil ömrünü uzatmanın beş basit yolu", link: "h6", zaman: t - 30 * 60 * DK, ozet: "Ekran parlaklığından arka plan eşitlemeye kadar küçük ayarlar büyük fark yaratıyor.", resim: "", kaynak: "Teknoloji Günlüğü", kaynakUrl: "k2" }
    ];
}
var MAKALE = "Meteoroloji uzmanları cumartesi öğleden sonra kıyı ilçelerinde kuvvetli yağış ve rüzgâr beklendiğini açıkladı.\n\n"
    + "Yağışın akşam saatlerinde etkisini artırması, pazar sabahı ise yerini parçalı bulutlu havaya bırakması bekleniyor. Uzmanlar, alçak kesimlerde kısa süreli su baskınlarına karşı uyardı.\n\n"
    + "Belediye ekipleri yağmur suyu kanallarını önceden temizlemeye başladı. Sürücülerin dikkatli olması ve gereksiz yolculuklardan kaçınması istendi.";
function islev(n, u, a) {
    if (n !== "yayin") return undefined;
    if (u === "metinOku" && a[0] === "haberler.json") return JSON.stringify(haberler());
    if (u === "kayitlar") return [];
    if (u === "veriKlasoru") return "E:/Data/BelleCast";
    return undefined;
}
function podcastKur(app) {
    var t = simdi();
    app.yurut("DELETE FROM podcast"); app.yurut("DELETE FROM bolum");
    var p = [["f1", "Bilim Sohbetleri", "Deniz Aksoy", 2], ["f2", "Kod ve Kahve", "Ece ile Mert", 1], ["f3", "Tarih Defteri", "Selin Kaya", 0], ["f4", "Yavaş Şehir", "Barış Demir", 0]];
    for (var i = 0; i < p.length; i++) app.yurut("INSERT INTO podcast(feed, ad, yazar, resim, sonGorulen, yeni) VALUES(?, ?, ?, '', ?, ?)", [p[i][0], p[i][1], p[i][2], t, p[i][3]]);
    var b = [["Kara deliklerin sesi duyulur mu?", 2, 2850, 0, 0], ["Mikroplar olmasaydı ne yerdik?", 9, 3120, 1260000, 0], ["Yıldız tozundan geldik", 16, 2640, 0, 1], ["Okyanusun en derin noktası", 23, 3300, 0, 1], ["Uykunun bilimi", 30, 2980, 0, 1]];
    for (var j = 0; j < b.length; j++) app.yurut("INSERT INTO bolum(guid, feed, baslik, url, zaman, sure, poz, dinlendi, yerel) VALUES(?, 'f1', ?, 'http://ornek/b.mp3', ?, ?, ?, ?, '')", ["g" + j, b[j][0], t - b[j][1] * 24 * 60 * DK, b[j][2], b[j][3], b[j][4]]);
}
function radyoCal(app) {
    var r = bul(app, "kayitliMi");
    app.cal({ tur: "radyo", ad: "TRT Radyo 3", url: "https://rd-trtradyo3.medya.trt.com.tr/master_128.m3u8", uuid: "" }, r.kanallar());
    app.calanBaslik = "Erik Satie - Gymnopédie No. 1";
}
function sahne(app, ad) {
    if (ad === "radyo") { app.selectTab(0); radyoCal(app); }
    if (ad === "calarmenu") { app.selectTab(0); radyoCal(app); app.calarMenu(); }
    if (ad === "podcast" || ad === "bolumler") {
        podcastKur(app);
        var p = bul(app, "aboneliklerYukle");
        app.selectTab(1); p.kipSec("abonelik");
        if (ad === "bolumler") { p.ac("f1", "Bilim Sohbetleri", ""); p.yukleniyor = false; }
    }
    if (ad === "haber" || ad === "makale") {
        var h = bul(app, "kaynaklariOku");
        app.yurut("DELETE FROM kaynak");
        var kk = [["k1", "Gündem Postası"], ["k2", "Teknoloji Günlüğü"], ["k3", "Bilim Bülteni"], ["k4", "Spor Hattı"]];
        for (var i = 0; i < kk.length; i++) app.yurut("INSERT INTO kaynak(url, ad, acik, sira) VALUES(?, ?, 1, ?)", [kk[i][0], kk[i][1], i]);
        h.kaynaklariOku();
        app.selectTab(2);
        h.yukleniyor = false;
        if (ad === "makale") { h.ac(0); var m = bul(app, "haberAc"); m.metin = MAKALE; m.tamMetin = true; m.getiriliyor = false; }
    }
    if (ad === "ayar") app.selectTab(3);
}
