var sahneler = ["notlar", "dosyalar", "editor", "son", "ayar"];
// Ornek dosya sistemi (bu test icin uyduruldu); zaman saniye (toTime_t)
var T = Math.round(new Date().getTime() / 1000);
var G = 86400;
var FS = {
    "": [["C:", 1], ["E:", 1]],
    "E:": [["Notlar", 1], ["Belgeler", 1], ["Fotoğraflar", 1], ["Müzik", 1], ["Downloads", 1], ["okuma_listesi.txt", 0, 2140, 3 * G], ["yedek_2026-11.zip", 0, 4718592, 9 * G]],
    "C:": [["Data", 1], ["Private", 1], ["System", 1]],
    "E:/Notlar": [["Alışveriş listesi.txt", 0, 312, 0.1 * G], ["Toplantı notları.txt", 0, 1820, 1 * G], ["Kitap önerileri.txt", 0, 960, 2 * G], ["Yolculuk planı.txt", 0, 2410, 4 * G], ["Şifreli değil, sadece fikirler.txt", 0, 540, 6 * G], ["Tarifler", 1]],
    "E:/Belgeler": [["Kira sözleşmesi.pdf", 0, 812000, 40 * G], ["Özgeçmiş.docx", 0, 64000, 20 * G]]
};
var METIN = "Alışveriş listesi\n\n- Ekmek\n- Süt (yarım yağlı)\n- Domates, salatalık\n- Beyaz peynir\n- Zeytin\n- Kahve\n- Pil (AA, 4 adet)\n\nEczaneye uğra: vitamin.\nCumartesi pazara git, mandalina al.";
function ad(p) { var i = p.lastIndexOf("/"); return i < 0 ? p : p.substring(i + 1); }
function ust(p) { var i = p.lastIndexOf("/"); return i < 0 ? "" : p.substring(0, i); }
function uzanti(p) { var a = ad(p), i = a.lastIndexOf("."); return i < 0 ? "" : a.substring(i + 1).toLowerCase(); }
function liste(p) {
    var l = FS[p] || [], o = [];
    for (var i = 0; i < l.length; i++) {
        var yol = p === "" ? l[i][0] : p + "/" + l[i][0];
        o.push({ name: l[i][0], path: yol, dir: l[i][1] === 1, ext: uzanti(yol), text: uzanti(yol) === "txt", size: l[i][2] || 0, time: l[i][3] !== undefined ? T - Math.round(l[i][3]) : 0 });
    }
    return o;
}
function islev(n, u, a) {
    if (n !== "fs") return undefined;
    var p = a.length ? "" + a[0] : "";
    if (u === "notesDir") return "E:/Notlar";
    if (u === "listDir") return liste(p);
    if (u === "isDir") return FS[p] !== undefined;
    if (u === "exists") { if (p === "") return false; if (FS[p] !== undefined) return true; var l = FS[ust(p)] || []; for (var i = 0; i < l.length; i++) if (l[i][0] === ad(p)) return true; return false; }
    if (u === "draftPath") return "E:/Notlar/.taslak";
    if (u === "fileName") return ad(p);
    if (u === "folderOf" || u === "parentDir") return ust(p);
    if (u === "suffix") return uzanti(p);
    if (u === "baseName") return ad(p).replace(/\.[^.]*$/, "");
    if (u === "join") return a[0] + "/" + a[1];
    if (u === "readText") return { ok: true, text: METIN, encoding: "UTF-8", eol: "lf", bom: false, binary: false };
    if (u === "isText") return uzanti(p) === "txt";
    if (u === "now") return T;
    if (u === "exportDir") return "E:/Belgeler";
    if (u === "info") return { size: 312, time: T - 3600, text: true, readOnly: false };
    return undefined;
}
function sahne(app, ad) {
    if (ad === "notlar") app.selectTab(0);
    if (ad === "dosyalar") {
        app.favorilereEkle(["E:/Notlar", "E:/Belgeler/Kira sözleşmesi.pdf", "E:/okuma_listesi.txt"]);
        app.selectTab(1);
        var c = bul(app, "notesMode").parent.children;
        for (var i = 0; i < c.length; i++) if (c[i].notesMode === false) c[i].openPath("E:", "");
        app.refreshAll();
    }
    if (ad === "editor") { app.selectTab(0); app.openFile("E:/Notlar/Alışveriş listesi.txt", ""); }
    if (ad === "son") {
        app.addRecent("E:/Notlar/Alışveriş listesi.txt", 0);
        app.addRecent("E:/Notlar/Toplantı notları.txt", 120);
        app.addRecent("E:/okuma_listesi.txt", 0);
        app.selectTab(3);
    }
    if (ad === "ayar") app.selectTab(5);
}
