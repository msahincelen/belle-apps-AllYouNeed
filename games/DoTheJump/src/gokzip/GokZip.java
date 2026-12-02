package gokzip;

import javax.microedition.lcdui.Display;
import javax.microedition.midlet.MIDlet;

/** DoTheJump — Nokia E6 için dikey zıplama oyunu. */
public final class GokZip extends MIDlet {

    private Oyun oyun;
    private Display ekran;

    protected void startApp() {
        if (oyun == null) {
            ekran = Display.getDisplay(this);
            oyun = new Oyun(this);
            ekran.setCurrent(oyun);
            oyun.baslat();
        } else {
            ekran.setCurrent(oyun);
            oyun.onPlanaGel();
        }
    }

    protected void pauseApp() {
        if (oyun != null) oyun.arkaPlanaGit();
    }

    protected void destroyApp(boolean kosulsuz) {
        if (oyun != null) oyun.durdur();
    }

    void cikis() {
        destroyApp(true);
        notifyDestroyed();
    }

    void titret(int ms) {
        try {
            if (ekran != null) ekran.vibrate(ms);
        } catch (Throwable t) {
            // titreşim desteklenmiyor
        }
    }
}
