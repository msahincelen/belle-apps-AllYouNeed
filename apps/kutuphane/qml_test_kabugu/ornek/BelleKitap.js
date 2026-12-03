var sahneler = ["ana", "okuyucu", "bul", "menu", "giris"];
var KITAPLAR = [
    { yol: "E:/Kitaplar/sabah_yuruyusu.epub", baslik: "Dedemle Sabah Yürüyüşü", yazar: "Ayla Deniz", kapak: "", boyut: 184320, tur: "epub", t: 1764000000 },
    { yol: "E:/Kitaplar/sefiller.epub", baslik: "Sefiller", yazar: "Victor Hugo", kapak: "", boyut: 1843200, tur: "epub", t: 1763000000 },
    { yol: "E:/Kitaplar/pride.epub", baslik: "Pride and Prejudice", yazar: "Jane Austen", kapak: "", boyut: 754000, tur: "epub", t: 1762500000 },
    { yol: "E:/Kitaplar/suc_ve_ceza.epub", baslik: "Suç ve Ceza", yazar: "Fyodor Dostoyevski", kapak: "", boyut: 954000, tur: "epub", t: 1762000000 },
    { yol: "E:/Kitaplar/notlar.txt", baslik: "Okuma notlarım", yazar: "", kapak: "", boyut: 12000, tur: "txt", t: 1761000000 }
];
// Ornek metin (bu test icin yazildi)
var METIN = "Sabah erkenden yola çıktık. Kasabanın dar sokakları henüz uyanmamıştı; yalnızca fırının önünde birkaç kişi sıcak ekmek bekliyordu. Dedem elindeki bastonla yolu gösteriyor, her köşede bana eski bir hikâye anlatıyordu.\n\n"
    + "Çeşmenin başına vardığımızda durdu. Buranın suyu bir zamanlar bütün mahalleye yeterdi, dedi. Şimdi ise taşların arasından ince bir su akıyor, güvercinler kenarında dinleniyordu.\n\n"
    + "Yokuşu çıkarken güneş tepelerin ardından yükseldi. Denizin üstündeki sis yavaş yavaş dağıldı ve uzakta, adaların silueti belirdi. Dedem gülümsedi: İşte, dedi, bunu görmek için bu kadar erken kalktık.\n\n"
    + "O günden sonra her sabah aynı yolu yürüdük. Bazen hiç konuşmadan, bazen de saatlerce sohbet ederek. Yıllar geçti; o yokuşu şimdi tek başıma çıkıyorum ama her adımda onun sesini duyuyorum.";
function islev(n, u, a) {
    if (n !== "kt") return undefined;
    if (u === "kutuphane") return KITAPLAR;
    if (u === "ac") return { ok: true, baslik: "Dedemle Sabah Yürüyüşü", yazar: "Ayla Deniz", bolumSayisi: 6, icindekiler: [{ baslik: "Birinci Bölüm", bolum: 0 }, { baslik: "İkinci Bölüm", bolum: 1 }] };
    if (u === "bolum") return [METIN];
    if (u === "bolumBasligi") return "Birinci Bölüm";
    if (u === "dosyaVar") return false;
    if (u === "veriKlasoru" || u === "kitapKlasoru") return "E:/Kitaplar";
    return undefined;
}
function sahne(app, ad) {
    if (ad === "okuyucu") { var o = bul(app, "acGercek"); o.visible = true; o.acGercek("E:/Kitaplar/sabah_yuruyusu.epub"); o.konumlan(); }
    if (ad === "bul") { var b = bul(app, "testAra"); b.visible = true; }
    if (ad === "menu") bul(app, "genel").genel();
    if (ad === "giris") bul(app, "label2").open({ title: "Yer imi", label1: "Ad", label2: "Not", text1: "Çeşme sahnesi" }, function () {});
}
