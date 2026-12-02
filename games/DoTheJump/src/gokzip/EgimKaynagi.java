package gokzip;

/**
 * İvmeölçer arayüzü. Asıl uygulama (Egim) yalnızca Class.forName ile yüklenir;
 * böylece JSR-256 bulunmayan telefonlarda oyun yine sorunsuz açılır.
 */
interface EgimKaynagi {
    /** Sensörü açar; başarısızsa false. */
    boolean ac();

    /** -1..1 arası yatay eğim (yerçekimine oranla). */
    float deger();

    /** -1..1 arası, cihazın uzun ekseni boyunca eğim (telefon yana çevrildiğinde). */
    float degerY();

    /** Okumayı başlatır/duraklatır (pil tasarrufu). */
    void okuma(boolean acik);

    void kapat();
}
