var sahneler = ["gelen", "mesaj", "yaz", "menu", "klasorler", "hesap"];
// Ornek veri: kisiler ve adresler uydurma (example.com/.org/.net RFC 2606 ayrilmis alanlari)
// EK mail: signal yanit(int id, bool ok, variant veri, string hata)
var ISTEKLER = [];
var SAYAC = 0;
var SAAT = 3600000;
function simdi() { return new Date().getTime(); }
function islev(n, u, a) {
    if (n !== "mail") return undefined;
    if (u === "istek") { SAYAC++; ISTEKLER.push({ id: SAYAC, tur: a[0], p: a[1] }); return SAYAC; }
    if (u === "hesap") return { user: "deniz.aksoy@example.com", name: "Deniz Aksoy", preset: "gmail", imap: "imap.gmail.com", imapPort: 993, smtp: "smtp.gmail.com", smtpPort: 465 };
    return undefined;
}
function ozellik(n, u) {
    if (n !== "mail") return undefined;
    if (u === "hesapVar") return true;
    if (u === "kullanici") return "deniz.aksoy@example.com";
    if (u === "okunmamis") return 3;
    if (u === "kontrolDakika") return 5;
    if (u === "busy") return false;
    if (u === "downloadDir") return "E:/Downloads";
    return undefined;
}
function postalar() {
    var t = simdi();
    return [
        { uid: 11, from: "Elif Yıldız", fromAddr: "elif@example.org", subject: "Cumartesi kahvaltısı", snippet: "Saat 10'da sahildeki yerde buluşalım mı? Masayı ayırttım, haber ver.", ts: t - 0.4 * SAAT, unread: true, starred: false, att: false },
        { uid: 10, from: "Kütüphane Bildirimleri", fromAddr: "bildirim@example.net", subject: "Ödünç süreniz 3 gün sonra doluyor", snippet: "Suç ve Ceza (F. Dostoyevski) adlı kitabın iade tarihi yaklaşıyor.", ts: t - 2 * SAAT, unread: true, starred: false, att: false },
        { uid: 9, from: "Mert Kaya", fromAddr: "mert@example.com", subject: "Gezi fotoğrafları", snippet: "Kapadokya'dan seçtiklerimi ekte gönderiyorum, en sevdiğim balonlu olan.", ts: t - 5 * SAAT, unread: true, starred: true, att: true },
        { uid: 8, from: "Selin Demir", fromAddr: "selin@example.org", subject: "Toplantı notları", snippet: "Dünkü toplantının özetini paylaşıyorum; yapılacaklar listesi en altta.", ts: t - 27 * SAAT, unread: false, starred: false, att: true },
        { uid: 7, from: "Barış Öztürk", fromAddr: "baris@example.net", subject: "Re: Telefon önerisi", snippet: "Klavyeli olanı al bence, mesajlaşırken çok rahat ediyorsun.", ts: t - 50 * SAAT, unread: false, starred: false, att: false },
        { uid: 6, from: "Ece Arslan", fromAddr: "ece@example.com", subject: "Doğum günü sürprizi", snippet: "Pazar akşamı için herkesle konuştum, pastayı ben alıyorum.", ts: t - 80 * SAAT, unread: false, starred: true, att: false },
        { uid: 5, from: "Apartman Yönetimi", fromAddr: "yonetim@example.org", subject: "Su kesintisi duyurusu", snippet: "Perşembe 09.00-13.00 arasında bakım nedeniyle su verilemeyecektir.", ts: t - 130 * SAAT, unread: false, starred: false, att: false }
    ];
}
function mesaj() {
    return { subject: "Cumartesi kahvaltısı", from: "Elif Yıldız", fromAddr: "elif@example.org", starred: false,
             toAd: ["Deniz Aksoy"], toAdr: ["deniz.aksoy@example.com"], ccAd: ["Mert Kaya"], ccAdr: ["mert@example.com"], ts: simdi() - 0.4 * SAAT,
             html: "", text: "Merhaba Deniz,\n\nCumartesi saat 10'da sahildeki yerde buluşalım mı? Pencere kenarındaki masayı ayırttım.\n\nMert de gelecek, belki Ece de katılır. Dönüşte biraz yürürüz, hava güzel olacakmış.\n\nHaber ver,\nElif", att: [] };
}
function klasorler() {
    return { items: [{ k: "INBOX", ad: "Gelen kutusu", ozel: "inbox" }, { k: "[Gmail]/Gönderilmiş Postalar", ad: "Gönderilen", ozel: "sent" }, { k: "[Gmail]/Taslaklar", ad: "Taslaklar", ozel: "drafts" },
                     { k: "[Gmail]/Tüm Postalar", ad: "Tüm postalar", ozel: "all" }, { k: "[Gmail]/Spam", ad: "Spam", ozel: "spam" }, { k: "[Gmail]/Çöp Kutusu", ad: "Çöp kutusu", ozel: "trash" },
                     { k: "Faturalar", ad: "Faturalar", ozel: "" }, { k: "İş", ad: "İş", ozel: "" }, { k: "Seyahat", ad: "Seyahat", ozel: "" }] };
}
function yanitla() {
    var l = ISTEKLER;
    ISTEKLER = [];
    for (var i = 0; i < l.length; i++) {
        var r = l[i];
        if (r.tur === "liste") mail.yanit(r.id, true, { items: postalar(), more: false, total: 248 }, "");
        else if (r.tur === "mesaj") mail.yanit(r.id, true, mesaj(), "");
        else if (r.tur === "klasorler") mail.yanit(r.id, true, klasorler(), "");
    }
}
function sahne(app, ad) {
    yanitla();
    if (ad === "mesaj") { app.openIndex(0); yanitla(); }
    if (ad === "yaz") { var c = bul(app, "focusEditor"); c.open("new", "", 0); }
    if (ad === "menu") app.menuOpen = true;
    if (ad === "klasorler") { bul(app, "secIndex").ac(); yanitla(); }
    if (ad === "hesap") bul(app, "saglayici").ac();
}
