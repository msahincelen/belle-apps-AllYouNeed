#include "dil.h"

#include <QtCore/QCoreApplication>
#include <QtCore/QFile>
#include <QtCore/QFileInfo>
#include <QtCore/QDir>
#include <QtCore/QLocale>
#include <QtCore/QSettings>
#include <QtCore/QTextStream>

Dil *Dil::s_tek = 0;

static QString kacisCoz(const QString &s)
{
    if (!s.contains('\\')) return s;
    QString o;
    o.reserve(s.size());
    for (int i = 0; i < s.size(); i++) {
        if (s.at(i) == '\\' && i + 1 < s.size()) {
            const QChar c = s.at(++i);
            if (c == 'n') o += '\n';
            else if (c == 't') o += '\t';
            else o += c;
        } else o += s.at(i);
    }
    return o;
}

bool SozlukCevirmen::yukle(const QString &dosya)
{
    QFile f(dosya);
    if (!f.open(QIODevice::ReadOnly)) return false;
    QTextStream ts(&f);
    ts.setCodec("UTF-8");
    while (!ts.atEnd()) {
        const QString satir = ts.readLine();
        if (satir.isEmpty() || satir.startsWith('#')) continue;
        const int sekme = satir.indexOf('\t');
        if (sekme <= 0) continue;
        const QString en = satir.mid(sekme + 1);
        if (en.isEmpty()) continue;
        m_s.insert(kacisCoz(satir.left(sekme)), kacisCoz(en));
    }
    return !m_s.isEmpty();
}

// QML qsTr metni UTF-8 olarak gonderir; baglam (dosya adi) kullanilmaz: ayni metin her yerde ayni cevrilir
QString SozlukCevirmen::translate(const char *, const char *sourceText, const char *) const
{
    if (!sourceText || !*sourceText) return QString();
    return m_s.value(QString::fromUtf8(sourceText));
}

Dil::Dil(QObject *parent) : QObject(parent), m_kod("tr"), m_secim("auto"), m_cev(0) {}

QString Dil::ayarDosyasi()
{
#if defined(Q_OS_SYMBIAN)
    return QString("C:/Data/E6/dil.ini");
#else
    return QDir::homePath() + "/E6/dil.ini";
#endif
}

static QString arYolu(const QString &enYolu)
{
    QString a = enYolu;
    a.replace(QString("en.txt"), QString("ar.txt"));
    return a;
}

QString Dil::otomatikKod()
{
    const QLocale::Language l = QLocale::system().language();
    if (l == QLocale::Turkish) return QString("tr");
    if (l == QLocale::Arabic && s_tek && s_tek->arapcaVar()) return QString("ar");
    return QString("en");
}

// secimden bu oturumda kullanilacak dil (Arapca sozlugu olmayan uygulamada "ar" -> "en")
QString Dil::hedefKod(const QString &secim)
{
    if (secim == "auto") return otomatikKod();
    if (secim == "ar" && !(s_tek && s_tek->arapcaVar())) return QString("en");
    return secim;
}

bool Dil::arapcaVar() const
{
    return !m_arSozluk.isEmpty() && QFile::exists(m_arSozluk);
}

Dil *Dil::kur(QCoreApplication *app, const QString &sozluk)
{
    if (s_tek) return s_tek;
    Dil *d = new Dil(app);
    s_tek = d;
    QSettings s(ayarDosyasi(), QSettings::IniFormat);
    d->m_secim = s.value("dil", "auto").toString();
    if (d->m_secim != "tr" && d->m_secim != "en" && d->m_secim != "ar") d->m_secim = "auto";
    d->m_arSozluk = arYolu(sozluk);
    d->m_kod = hedefKod(d->m_secim);
    if (d->m_kod == "en" || d->m_kod == "ar") {
        // Arapca: once Ingilizce, ustune Arapca (Arapcasi olmayan metin Ingilizce gorunur)
        d->m_cev = new SozlukCevirmen(d);
        bool ok = d->m_cev->yukle(sozluk);
        if (d->m_kod == "ar") ok = d->m_cev->yukle(d->m_arSozluk) || ok;
        if (ok) app->installTranslator(d->m_cev);
        else { delete d->m_cev; d->m_cev = 0; }
    }
    return d;
}

QString Dil::t(const QString &tr)
{
    if (s_tek && s_tek->m_cev) {
        const QString e = s_tek->m_cev->bul(tr);
        if (!e.isEmpty()) return e;
    }
    return tr;
}

QString Dil::t(const char *utf8)
{
    return t(QString::fromUtf8(utf8));
}

bool Dil::yenidenBaslat() const
{
    return hedefKod(m_secim) != m_kod;
}

void Dil::sec(const QString &secim)
{
    const QString v = (secim == "tr" || secim == "en" || secim == "ar") ? secim : QString("auto");
    if (v == m_secim) return;
    QDir().mkpath(QFileInfo(ayarDosyasi()).absolutePath());
    QSettings s(ayarDosyasi(), QSettings::IniFormat);
    s.setValue("dil", v);
    s.sync();
    m_secim = v;
    emit degisti();
}
