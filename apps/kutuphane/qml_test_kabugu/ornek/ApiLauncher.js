var sahneler = ["sohbet", "gecmis", "ayar"];
// Ornek sohbet: bu test icin yazildi (gercek bir model yaniti degil)
var SORU = "Nokia E6'da pil ömrünü uzatmak için ne yapabilirim?";
var YANIT = "Birkaç basit ayar fark yaratır:\n\n"
    + "1. **Ekran parlaklığı**: Otomatik yerine %40 civarı yeterli.\n"
    + "2. **Wi-Fi taraması**: Ağ ararken pil harcar; kullanmadığında kapat.\n"
    + "3. **Arka plan eşitleme**: E-posta denetimini 15 dakikaya çek.\n"
    + "4. **3G yerine 2G**: Yalnızca arama ve SMS kullanıyorsan *Ağ modu* ayarından GSM seç.\n\n"
    + "Bunlarla günlük kullanımda pil genellikle bir buçuk-iki gün dayanır.";
function sohbetler(app) {
    var c = bul(app, "openConv");
    var p = c.parent.children, l = {};
    for (var i = 0; i < p.length; i++) if (p[i].provider !== undefined) l[p[i].provider] = p[i];
    return l;
}
function sahne(app, ad) {
    var v = sohbetler(app);
    if (ad === "sohbet") {
        var id = app.newConv("claude", "Pil ömrü", app.modelFor("claude"));
        app.addMsg(id, "user", SORU, "", 0, "");
        app.addMsg(id, "assistant", YANIT, app.modelFor("claude"), 4300, "");
        app.selectTab(1);
        v.claude.openConv(id);
    }
    if (ad === "gecmis") {
        var b = [["Pil ömrü", 2], ["Bir mektubu İngilizceye çevir", 4], ["Mercimek çorbası tarifi", 2], ["QML'de liste nasıl kaydırılır?", 6], ["Haftalık koşu planı", 3]];
        for (var i = 0; i < b.length; i++) { var k = app.newConv("claude", b[i][0], app.modelFor("claude")); for (var j = 0; j < b[i][1]; j++) app.addMsg(k, j % 2 ? "assistant" : "user", "…", "", 0, ""); }
        app.selectTab(1);
        bul(v.claude, "reload").reload();
        v.claude.historyOpen = true;
    }
    if (ad === "ayar") app.selectTab(4);
}
