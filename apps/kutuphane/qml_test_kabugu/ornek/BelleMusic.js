var sahneler = ["kesfet", "calar", "kuyruk", "kitaplik", "ayar"];
// Ornek veri: liste adlari uydurma, sarkilar telif suresi dolmus klasik eserler (ag istegi yapilmaz)
var kisisel = false;
var SARKILAR = [
    { key: "s1", name: "Gymnopédie No. 1", singer: "Erik Satie", duration: 205, image: "", service: "ytmusic" },
    { key: "s2", name: "Clair de Lune", singer: "Claude Debussy", duration: 302, image: "", service: "ytmusic" },
    { key: "s3", name: "Für Elise", singer: "Ludwig van Beethoven", duration: 174, image: "", service: "ytmusic" },
    { key: "s4", name: "Canon in D", singer: "Johann Pachelbel", duration: 341, image: "", service: "ytmusic" },
    { key: "s5", name: "Dört Mevsim: İlkbahar", singer: "Antonio Vivaldi", duration: 618, image: "", service: "ytmusic" },
    { key: "s6", name: "Nocturne Op. 9 No. 2", singer: "Frédéric Chopin", duration: 270, image: "", service: "ytmusic" },
    { key: "s7", name: "Üsküdar'a Gider İken", singer: "Anonim", duration: 196, image: "", service: "ytmusic" }
];
var LISTELER = [
    ["Sabah Kahvesi", "Sakin piyano  •  32 şarkı"], ["Klasik Başyapıtlar", "Barok ve romantik  •  48 şarkı"], ["Odaklanma", "Sözsüz  •  60 şarkı"],
    ["Türküler", "Anadolu ezgileri  •  40 şarkı"], ["Yolculuk", "Uzun yol için  •  55 şarkı"], ["Akşam Cazı", "Hafif caz  •  36 şarkı"], ["Yağmurlu Gün", "Akustik  •  28 şarkı"]
];
function islev(n, u, a) {
    if (n === "music" && u === "sizeText") return "18,4 MB";
    return undefined;
}
function ozellik(n, u) {
    if (n === "music" && u === "queueCount") return 0;
    return undefined;
}
function liste(sayfa) {
    var c = sayfa.children;
    for (var i = 0; i < c.length; i++) if (c[i].cacheBuffer !== undefined && c[i].model) return c[i].model;
    return null;
}
function calarKur(app) {
    var p = bul(app, "jumpTo");
    p.fill(SARKILAR);
    p.index = 1;
    p.current = p.trackAt(1);
    p.wantPlay = false;
    p.playing = true;
    p.position = 118000;
    return p;
}
function kesfetDoldur(app) {
    var d = bul(app, "loadMore");
    d.seq = d.seq + 1; d.loading = false; d.more = false; d.error = "";
    var m = liste(d); m.clear();
    for (var i = 0; i < LISTELER.length; i++) m.append({ listKey: "l" + i, name: LISTELER[i][0], singer: LISTELER[i][1], image: "", service: "ytmusic" });
}
function sahne(app, ad) {
    if (ad === "kesfet") {
        app.selectTab(0);
        calarKur(app);
        kesfetDoldur(app);
        // VM internete bagliysa gercek liste gelip ustune yazmasin: bir kez daha doldur
        var t = Qt.createQmlObject('import QtQuick 1.1; Timer { interval: 1500; running: true }', app);
        t.triggered.connect(function () { kesfetDoldur(app); });
    }
    if (ad === "calar" || ad === "kuyruk") { calarKur(app); app.setFav(SARKILAR[1], true); app.openPlayer(); if (ad === "kuyruk") bul(app, "showQueue").showQueue(); }
    if (ad === "kitaplik") {
        app.setFavMany(SARKILAR.slice(0, 5), true);
        app.createPlaylist("Çalışırken");
        app.createPlaylist("Gece yürüyüşü");
        app.selectTab(2);
        bul(app, "newList").reload();
    }
    if (ad === "ayar") app.selectTab(3);
}
