package gokzip;
import javax.microedition.media.Manager;
/** Ses sınıfının çalma mantığını sahte oynatıcıyla sınar. */
public class SesTest {
    static void bekle(int ms) { try { Thread.sleep(ms); } catch (InterruptedException e) {} }
    static int say(String parca) { int n = 0; for (String s : Manager.gunluk) if (s.contains(parca)) n++; return n; }
    public static void main(String[] a) throws Exception {
        int hata = 0;
        Ses ses = new Ses();
        ses.baslat();
        bekle(600);
        int[] sira = {Ses.ZIPLA, Ses.TIK, Ses.ZIPLA, Ses.YAY, Ses.TIK, Ses.TIK, Ses.EZME, Ses.ZIPLA};
        for (int id : sira) { ses.cal(id); bekle(250); }
        bekle(700);
        System.out.println("--- surekli yontem gunlugu");
        for (String s : Manager.gunluk) System.out.println(s);
        int oyunStop = say("p1 stop");
        System.out.println("oyun sirasinda efekt stop sayisi: " + oyunStop + ", start sayisi: " + say("p1 start") + ", oynatici: " + Manager.oynaticiSayisi);
        if (oyunStop != 0 || say("p1 start") != 1 || Manager.oynaticiSayisi != 2) { System.out.println("HATA: surekli calma kesildi"); hata++; }
        if (say("(calarken)") < sira.length) { System.out.println("HATA: sesler calarken atlanmadi"); hata++; }
        if (say("sar 0ms (calarken)") < 1) { System.out.println("HATA: ses bitince sessizlige donulmedi"); hata++; }
        if (say("olustur audio/midi") != 1 || say("p2 dongu -1") != 1 || say("p2 start") != 1 || say("p2 stop") != 0) { System.out.println("HATA: muzik dongude calmiyor"); hata++; }
        if (say("p1 seviye 60") != 1 || say("p2 seviye 36") != 1) { System.out.println("HATA: ses duzeyleri"); hata++; }
        System.out.println("ses duzeyleri: efekt " + say("p1 seviye 60") + "x60, muzik " + say("p2 seviye 36") + "x36");
        // MIDI dosyası geçerli mi (Java'nın MIDI okuyucusuyla)
        javax.sound.midi.Sequence sq = javax.sound.midi.MidiSystem.getSequence(new java.io.ByteArrayInputStream(Muzik.midi()));
        System.out.println("muzik: " + (sq.getMicrosecondLength() / 1000) + " ms, olay: " + sq.getTracks()[0].size());
        if (sq.getMicrosecondLength() < 12000000 || sq.getMicrosecondLength() > 20000000) { System.out.println("HATA: muzik suresi"); hata++; }
        // müzik kapatılınca yalnız müzik durmalı
        ses.muzikAcik(false); bekle(200);
        if (say("p2 stop") != 1 || say("p1 stop") != 0) { System.out.println("HATA: muzik kapatma"); hata++; }
        ses.muzikAcik(true); bekle(200);
        if (say("p2 start") != 2) { System.out.println("HATA: muzik yeniden acma"); hata++; }
        // arka plan: durmalı; ön plan: tek başlatma
        ses.etkin(false); bekle(200);
        ses.etkin(true); bekle(200);
        if (say("p1 stop") != 1 || say("p1 start") != 2) { System.out.println("HATA: arka plan/on plan"); hata++; }
        // ses kapalı: durmalı, cal() bir şey yapmamalı
        ses.sesAcik(false); bekle(200);
        int once = Manager.gunluk.size();
        ses.cal(Ses.ZIPLA); bekle(200);
        if (say("p1 stop") != 2 || Manager.gunluk.size() != once) { System.out.println("HATA: ses kapali"); hata++; }
        ses.sesAcik(true); bekle(200);
        ses.bitir(); bekle(200);

        // çalarken sarma desteklenmeyen telefon: TEK yönteme geçmeli, sesler yine çalmalı
        Manager.gunluk.clear(); Manager.calarkenSarmaHatasi = true; Manager.oynaticiSayisi = 0;
        Ses s2 = new Ses(); s2.baslat(); bekle(600);
        s2.cal(Ses.ZIPLA); bekle(300); s2.cal(Ses.TIK); bekle(300);
        System.out.println("--- yedek (TEK) yontem gunlugu");
        for (String s : Manager.gunluk) System.out.println(s);
        if (say("p1 start") < 3) { System.out.println("HATA: yedek yontemde sesler calmadi"); hata++; }
        s2.bitir(); bekle(200);
        System.out.println("SES TESTI " + (hata == 0 ? "GECTI" : "KALDI, hata=" + hata));
        System.exit(hata == 0 ? 0 : 1);
    }
}
