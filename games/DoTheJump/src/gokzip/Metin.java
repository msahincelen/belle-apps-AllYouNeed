package gokzip;

/** Arayüz dili: 0 Türkçe, 1 İngilizce. */
final class Metin {

    static final int TR = 0, EN = 1;
    static int dil = TR;

    private static final String[] Z_TR = {"Kolay", "Normal", "Zor"}, Z_EN = {"Easy", "Normal", "Hard"};
    private static final String[] ZB_TR = {"KOLAY", "NORMAL", "ZOR"}, ZB_EN = {"EASY", "NORMAL", "HARD"};

    static String t(String tr, String en) {
        return dil == EN ? en : tr;
    }

    static String zorluk(int z) {
        return dil == EN ? Z_EN[z] : Z_TR[z];
    }

    static String zorlukB(int z) {
        return dil == EN ? ZB_EN[z] : ZB_TR[z];
    }

    /** Telefonun dil ayarına göre varsayılan (Türkçe değilse İngilizce). */
    static int varsayilan() {
        try {
            String l = System.getProperty("microedition.locale");
            if (l != null && l.length() >= 2 && !l.toLowerCase().startsWith("tr")) return EN;
        } catch (Throwable t) {
            // yok say
        }
        return TR;
    }

    private Metin() {
    }
}
