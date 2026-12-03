# -*- coding: utf-8 -*-
"""PC tarafi: uret.py ile kabugu uretir, VM'de calistir_<Uygulama>.bat'i Win+R ile baslatir,
her sahne hazir oldugunda VM ekran goruntusu alir ve qmlviewer penceresini kirpar.
Cikti: D:\\WM\\paylasim\\qtest\\cikti\\<Uygulama>\\<sahne>.png  (+ VM'deki uyarilar icin _gunluk yok;
uyarilari gormek icin pencereyi elle ac).

Kullanim:  python ekran_test.py BelleKitap [BelleMail ...]
On kosul: VM (win7) acik ve VM'de \\vboxsvr\paylasim\qtest\izle.bat calisiyor (simge durumunda).
"""
import os, subprocess, sys, time
from PIL import Image, ImageChops

import uret

VBOX = r"C:\Program Files\Oracle\VirtualBox\VBoxManage.exe"
Q = uret.HEDEF
HAZIR = os.path.join(Q, "hazir.txt")


def vbox(*a):
    subprocess.run([VBOX, "controlvm", "win7"] + list(a), check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)


def goruntu(yol):
    vbox("screenshotpng", yol)
    return Image.open(yol).convert("RGB")


def pencere_bul(ham, taban, w, h):
    """Masaustunden en cok farkli w x h dikdortgenin sol ustu (konsol imleci gibi kucuk degisimler etkilemez)."""
    import numpy as np
    m = (np.asarray(ImageChops.difference(ham, taban).convert("L")) > 24).astype(np.int32)
    H, W = m.shape
    w, h = min(w, W), min(h, H)
    ii = np.zeros((H + 1, W + 1), np.int64)
    ii[1:, 1:] = m.cumsum(0).cumsum(1)
    toplam = ii[h:, w:] - ii[:-h, w:] - ii[h:, :-w] + ii[:-h, :-w]
    y, x = np.unravel_index(np.argmax(toplam), toplam.shape)
    return int(x), int(y)


def calistir(uyg):
    uret.uret(uyg)
    cikti = os.path.join(Q, "cikti", uyg)
    os.makedirs(cikti, exist_ok=True)
    if os.path.exists(HAZIR):
        os.remove(HAZIR)
    taban = None
    # VM'de izle.bat calisiyor olmali: istek.txt'yi gorunce calistir_<uyg>.bat'i cagirir
    with open(os.path.join(Q, "istek.txt"), "w") as f:
        f.write(uyg)
    t0 = time.time()
    adet = 0
    while time.time() - t0 < 900:
        time.sleep(1)
        if not os.path.exists(HAZIR):
            continue
        try:
            ad = open(HAZIR).read().strip()
        except OSError:
            continue
        if ad == "BITTI":
            os.remove(HAZIR)
            break
        if ad == "taban":   # VM kopyalamayi bitirdi, henuz pencere yok
            time.sleep(0.5)
            taban = goruntu(os.path.join(cikti, "_masaustu.png"))
            os.remove(HAZIR)
            continue
        time.sleep(0.8)
        ham = goruntu(os.path.join(cikti, "_ham.png"))
        # qmlviewer penceresi: boyut sahne adindan (S_360x640_ana); masaustunden farkli bolgenin sol ustu
        w, h = [int(x) for x in ad.split("_")[1].split("x")]
        x0, y0 = pencere_bul(ham, taban, w, h)
        ham.crop((x0, y0, x0 + w, y0 + h)).save(os.path.join(cikti, ad[2:] + ".png"))
        adet += 1
        os.remove(HAZIR)
    for x in ("_ham.png", "_masaustu.png"):
        p = os.path.join(cikti, x)
        if os.path.exists(p):
            os.remove(p)
    ozet(cikti)
    print("%s: %d ekran -> %s" % (uyg, adet, cikti))


def ozet(cikti):
    """Her boyut icin tum sahneleri yan yana tek resimde toplar: _ozet_<boyut>.png"""
    dosyalar = sorted(f for f in os.listdir(cikti) if f.endswith(".png") and not f.startswith("_"))
    for boyut in sorted(set(f.split("_")[0] for f in dosyalar)):
        ims = [(f, Image.open(os.path.join(cikti, f))) for f in dosyalar if f.startswith(boyut + "_")]
        w, h = ims[0][1].size
        sutun = 4 if w < 500 else 2
        satir = (len(ims) + sutun - 1) // sutun
        o = Image.new("RGB", (sutun * (w + 10), satir * (h + 10)), "white")
        for i, (f, im) in enumerate(ims):
            o.paste(im, ((i % sutun) * (w + 10), (i // sutun) * (h + 10)))
        o.save(os.path.join(cikti, "_ozet_" + boyut + ".png"))


if __name__ == "__main__":
    for u in sys.argv[1:]:
        calistir(u)
