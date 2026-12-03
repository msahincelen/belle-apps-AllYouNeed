var sahneler = ["cevir", "sonuc", "dilsec", "sozluk", "gecmis", "ayar"];
// EK cv: signal yanit(string id, int kod, string govde, string hata)
var ISTEKLER = [];
function islev(n, u, a) {
    if (n !== "cv") return undefined;
    if (u === "istek") { ISTEKLER.push(a[0]); return 1; }
    if (u === "dosyaVar") return false;
    return undefined;
}
var GOOGLE = JSON.stringify({ sentences: [{ trans: "Good morning! The weather is lovely today, shall we go for a walk by the sea?" }], src: "tr" });
var TDK = JSON.stringify([{ madde: "kitap", anlamlarListe: [
    { anlam: "Ciltli veya ciltsiz olarak bir araya getirilmiş, basılı veya yazılı kâğıt yaprakların bütünü", ozelliklerListe: [{ tam_adi: "isim" }], orneklerListe: [{ ornek: "Her akşam yatmadan önce biraz kitap okurum." }] },
    { anlam: "Herhangi bir konuda yazılmış eser", ozelliklerListe: [{ tam_adi: "isim" }], orneklerListe: [] },
    { anlam: "Kutsal kitap", ozelliklerListe: [{ tam_adi: "din b." }], orneklerListe: [] }],
    atasozu: [{ madde: "kitabına uydurmak" }, { madde: "kitap kurdu" }] }]);
var WIKI = JSON.stringify({ tr: [{ language: "Turkish", partOfSpeech: "Noun", definitions: [
    { definition: "book", parsedExamples: [{ example: "Bu kitabı çok sevdim. — I loved this book." }] },
    { definition: "scripture, holy book" }] }] });
function yanitla(govdeler) {
    for (var i = 0; i < ISTEKLER.length; i++) {
        var kod = ISTEKLER[i].split(":")[1];
        if (govdeler[kod] !== undefined) cv.yanit(ISTEKLER[i], 200, govdeler[kod], "");
    }
    ISTEKLER = [];
}
function sahne(app, ad) {
    var c = bul(app, "dilleriVer");
    var metin = "Günaydın! Bugün hava çok güzel, deniz kenarında yürüyüşe çıkalım mı?";
    if (ad === "cevir") { app.selectTab(0); c.metinVer(metin); }
    if (ad === "sonuc") { app.selectTab(0); c.metinVer(metin); c.cevir(); yanitla({ google: GOOGLE }); }
    if (ad === "dilsec") { app.selectTab(0); c.dilSec(true); }
    if (ad === "sozluk") { app.selectTab(1); var s = bul(app, "llmAcik"); s.ara("kitap"); yanitla({ tdk: TDK, wiktionary: WIKI }); }
    if (ad === "gecmis") {
        app.gecmiseYaz("kitap", "book", "tr", "en", "TDK Sözlük", true);
        app.gecmiseYaz("Where is the nearest train station?", "En yakın tren istasyonu nerede?", "en", "tr", "Google Çeviri", false);
        app.gecmiseYaz(metin, "Good morning! The weather is lovely today, shall we go for a walk by the sea?", "tr", "en", "Google Çeviri", false);
        app.selectTab(2);
    }
    if (ad === "ayar") app.selectTab(3);
}
