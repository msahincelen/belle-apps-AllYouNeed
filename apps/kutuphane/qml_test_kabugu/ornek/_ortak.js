// Ortak taklit degerleri (uret.py O.js'in basina ekler). Uygulama dosyasi su islevleri tanimlayabilir:
//   ozellik(nesne, uye) / islev(nesne, uye, args): undefined donerse asagidaki varsayilan kullanilir
//   sahne(app, ad): sahneyi kur (app = main.qml kok nesnesi); bul(app, "uye") ile id'si disaridan gorunmeyen sayfayi bul
function o(n, u) {
    if (typeof ozellik === "function") { var r = ozellik(n, u); if (r !== undefined) return r; }
    if (n === "dil") { if (u === "secim" || u === "kod") return "tr"; if (u === "arapcaVar") return true; }
    if (n === "depo") { if (u === "etkinAd") return "Hafıza kartı (E:)"; if (u === "secim") return "auto"; if (u === "yenidenBaslat") return false; }
    return "";
}
function f(n, u, a) {
    if (typeof islev === "function") { var r = islev(n, u, a); if (r !== undefined) return r; }
    if (n === "dil" && (u === "kodu" || u === "otomatikKod")) return "tr";
    if (n === "depo") { if (u === "secenekler" || u === "suruculer") return []; if (u === "ad") return "Otomatik"; return ""; }
    return "";
}
// id'si disaridan gorunmeyen bir alt ogeyi, sahip oldugu bir uyeye gore bul (derinlik 3)
function bul(k, uye, d) {
    d = d || 0;
    if (!k || d > 3) return null;
    var c = k.children || [];
    for (var i = 0; i < c.length; i++) if (c[i][uye] !== undefined) return c[i];
    for (var j = 0; j < c.length; j++) { var r = bul(c[j], uye, d + 1); if (r) return r; }
    return null;
}
function sahne(app, ad) { }
