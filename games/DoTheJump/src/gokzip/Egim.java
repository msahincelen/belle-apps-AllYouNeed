package gokzip;

import javax.microedition.io.Connector;
import javax.microedition.sensor.ChannelInfo;
import javax.microedition.sensor.Data;
import javax.microedition.sensor.SensorConnection;
import javax.microedition.sensor.SensorInfo;
import javax.microedition.sensor.SensorManager;

/** JSR-256 ivmeölçer okuyucusu (Nokia Symbian). */
final class Egim implements EgimKaynagi, Runnable {

    private SensorConnection baglanti;
    private volatile float deger, degerY;
    private volatile boolean calisiyor = true;
    private volatile boolean okuyor;

    public boolean ac() {
        try {
            SensorInfo[] s = SensorManager.findSensors("acceleration", null);
            if (s == null || s.length == 0) return false;
            String url = null;
            for (int i = 0; i < s.length; i++) {
                if ("user".equals(s[i].getContextType())) {
                    url = s[i].getUrl();
                    break;
                }
            }
            if (url == null) url = s[0].getUrl();
            baglanti = (SensorConnection) Connector.open(url);
            Thread t = new Thread(this);
            t.start();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public float deger() {
        return deger;
    }

    public float degerY() {
        return degerY;
    }

    public void okuma(boolean acik) {
        okuyor = acik;
    }

    public void kapat() {
        calisiyor = false;
        try {
            if (baglanti != null) baglanti.close();
        } catch (Throwable t) {
            // yok say
        }
    }

    public void run() {
        float yumusak = 0, yumusakY = 0;
        while (calisiyor) {
            if (!okuyor) {
                uyu(200);
                continue;
            }
            try {
                Data[] d = baglanti.getData(1);
                float x = 0, y = 0, z = 0;
                for (int i = 0; i < d.length; i++) {
                    ChannelInfo ci = d[i].getChannelInfo();
                    float v;
                    if (ci.getDataType() == ChannelInfo.TYPE_DOUBLE) v = (float) d[i].getDoubleValues()[0];
                    else if (ci.getDataType() == ChannelInfo.TYPE_INT) v = d[i].getIntValues()[0];
                    else continue;
                    String ad = ci.getName();
                    if (ad.endsWith("x")) x = v;
                    else if (ad.endsWith("y")) y = v;
                    else if (ad.endsWith("z")) z = v;
                }
                float g = (float) Math.sqrt(x * x + y * y + z * z);
                if (g > 0.0001f) {
                    yumusak += (x / g - yumusak) * 0.5f;
                    deger = yumusak;
                    yumusakY += (y / g - yumusakY) * 0.5f;
                    degerY = yumusakY;
                }
                uyu(15);
            } catch (Throwable t) {
                uyu(100);
            }
        }
    }

    private static void uyu(int ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            // devam
        }
    }
}
