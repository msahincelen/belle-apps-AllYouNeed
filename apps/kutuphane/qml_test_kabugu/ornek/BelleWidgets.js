var sahneler = ["ana", "hava", "pil", "sistem", "ayar"];
// Ornek veri (bu test icin uyduruldu): pil, RAM/CPU ve hava durumu
var GUNLER = ["Bugün", "Per", "Cum", "Cmt", "Paz", "Pzt", "Sal"];
var KOD = [2, 3, 61, 80, 1, 0, 2];
var ACIK = ["Parçalı bulutlu", "Bulutlu", "Hafif yağmur", "Sağanak", "Az bulutlu", "Açık", "Parçalı bulutlu"];
function tahmin() {
    var o = [], mx = [19, 17, 14, 15, 18, 20, 19], mn = [11, 10, 9, 9, 10, 12, 11], yg = [10, 30, 80, 65, 5, 0, 10], rz = [14, 18, 25, 22, 12, 9, 13];
    for (var i = 0; i < 7; i++) o.push({ day: GUNLER[i], max: mx[i], min: mn[i], code: KOD[i], desc: ACIK[i], rain: yg[i], wind: rz[i], sunrise: "07:58", sunset: "17:22" });
    return o;
}
function saatlik() {
    var o = [], s = new Date().getHours();
    for (var i = 0; i < 24; i++) { var h = (s + i) % 24; o.push({ saat: (h < 10 ? "0" : "") + h + ":00", code: h > 18 || h < 7 ? 0 : (i > 14 ? 61 : 2), temp: Math.round(14 + 5 * Math.sin((h - 9) / 24 * 2 * Math.PI)), rain: i > 14 && i < 20 ? 60 : 0 }); }
    return o;
}
function gecmis() {
    var o = [], t = Math.floor(new Date().getTime() / 1000);
    for (var i = 0; i < 96; i++) { var ileri = 95 - i; var sarj = i > 20 && i < 34; o.push({ t: t - ileri * 900, level: sarj ? 30 + (i - 20) * 5 : (i <= 20 ? 70 - i * 2 : Math.max(5, 100 - (i - 34) * 0.4)), charging: sarj }); }
    return o;
}
var DEGER = {
    city: "İzmir", hasWeather: true, temp: 18, wcode: 2, weatherText: "Parçalı bulutlu", wind: 14, weatherStatus: "", weatherUpdated: "Güncellendi 14:20",
    level: 76, state: 1, stateText: "Pil kullanılıyor", finePercent: true, estimate: "Tahmini 1 gün 6 saat", updated: "14:31",
    ramPercent: 58, cpuPercent: 21, ramFreeMB: 107, ramTotalMB: 256, widgetStatus: "Widget ana ekranda, her dakika güncelleniyor",
    previewUrl: "", style: "rows", weatherLine: "İzmir 18° Parçalı bulutlu", fullAlert: true, lowAlert: 15, historyVersion: 0
};
function ozellik(n, u) {
    if (n !== "pil") return undefined;
    if (u === "forecast") return tahmin();
    if (u === "hourly") return saatlik();
    return DEGER[u];
}
function islev(n, u, a) {
    if (n === "pil" && u === "history") return gecmis();
    return undefined;
}
function sahne(app, ad) {
    app.loadHistory();
    if (ad === "hava" || ad === "pil" || ad === "sistem") app.open(ad);
    if (ad === "ayar") app.open("ayarlar");
}
