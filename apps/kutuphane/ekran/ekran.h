// Ortak ekran duzeni yardimcisi (QML'e "ekran" adiyla acilir).
// Ayni SIS hem Nokia E6'da (640x480 yatay, klavyeli) hem dokunmatik Belle telefonlarda
// (Nokia 700/701/603/808: 360x640 dikey, yan cevrilince 640x360) calissin diye arayuz
// bu degerlere bakarak duzenini secer.
//
//   main.cpp (setSource'tan ONCE):
//       #include "ekran.h"
//       EkranDuzeni::kur(&view);
//   QML:
//       ekran.dar      genislik < 480  (dikey dokunmatik telefon: 360)  -> paneller alt alta, kisa yazilar
//       ekran.alcak    yukseklik < 420 (yatay dokunmatik telefon: 360)  -> ince baslik/alt cubuk
//       ekran.dikey    yukseklik > genislik
//       ekran.klavyesiz dar || alcak: dokunmatik telefon, fiziksel klavye yok -> kisayol harflerini gizle
//       ekran.genislik / ekran.yukseklik / ekran.boyut ("360x640")
//       ekran.test     telefonsuz deneme modu acik mi
//
// Deneme modu (E6'da dokunmatik telefon gorunumu): C:/Data/E6/ekran.ini icine
//       test=360x640     (ya da test=640x360)
// yazilirsa arayuz o boyutta kurulur ve E6 ekranina sigacak kadar kucultulup ortalanir
// (360x640 -> 270x480, 640x360 tam boy). Dosya silinince normal acilir.
#ifndef BELLE_EKRAN_H
#define BELLE_EKRAN_H

#include <QtCore/QObject>
#include <QtCore/QEvent>
#include <QtCore/QFile>
#include <QtCore/QTimer>
#include <QtCore/QStringList>
#include <QtGui/QGraphicsObject>
#include <QtDeclarative/QDeclarativeView>
#include <QtDeclarative/QDeclarativeContext>

class EkranDuzeni : public QObject
{
    Q_OBJECT
    Q_PROPERTY(int genislik READ genislik NOTIFY degisti)
    Q_PROPERTY(int yukseklik READ yukseklik NOTIFY degisti)
    Q_PROPERTY(bool dar READ dar NOTIFY degisti)
    Q_PROPERTY(bool alcak READ alcak NOTIFY degisti)
    Q_PROPERTY(bool dikey READ dikey NOTIFY degisti)
    Q_PROPERTY(bool klavyesiz READ klavyesiz NOTIFY degisti)
    Q_PROPERTY(QString boyut READ boyut NOTIFY degisti)
    Q_PROPERTY(bool test READ test CONSTANT)

public:
    static EkranDuzeni *kur(QDeclarativeView *view)
    {
        EkranDuzeni *e = new EkranDuzeni(view);
        view->rootContext()->setContextProperty("ekran", e);
        return e;
    }

    int genislik() const { return m_g; }
    int yukseklik() const { return m_y; }
    bool dar() const { return m_g > 0 && m_g < 480; }
    bool alcak() const { return m_y > 0 && m_y < 420; }
    bool dikey() const { return m_y > m_g; }
    bool klavyesiz() const { return dar() || alcak(); }
    QString boyut() const { return QString::number(m_g) + "x" + QString::number(m_y); }
    bool test() const { return m_tg > 0; }

signals:
    void degisti();

protected:
    bool eventFilter(QObject *o, QEvent *ev)
    {
        if (o == m_view && ev->type() == QEvent::Resize)
            QTimer::singleShot(0, this, SLOT(uygula()));   // QDeclarativeView kok ogeyi boyutlandirdiktan sonra
        return false;
    }

private slots:
    void uygula()
    {
        int vg = m_view->width(), vy = m_view->height();
        int g = vg, y = vy;
        QGraphicsObject *kok = m_view->rootObject();
        if (test() && vg > 0 && vy > 0) {
            g = m_tg; y = m_ty;
            if (kok) {
                qreal s = qMin(qreal(vg) / g, qreal(vy) / y);
                kok->setProperty("width", g);
                kok->setProperty("height", y);
                kok->setScale(s);
                kok->setPos((vg - g * s) / 2, (vy - y * s) / 2);
                m_view->setSceneRect(0, 0, vg, vy);
            }
        }
        if (g != m_g || y != m_y) { m_g = g; m_y = y; emit degisti(); }
    }

private:
    explicit EkranDuzeni(QDeclarativeView *view)
        : QObject(view), m_view(view), m_g(view->width()), m_y(view->height()), m_tg(0), m_ty(0)
    {
        QFile f("C:/Data/E6/ekran.ini");
        if (f.open(QIODevice::ReadOnly)) {
            foreach (const QString &satir, QString::fromUtf8(f.readAll()).split('\n')) {
                QString s = satir.trimmed();
                if (!s.startsWith("test=")) continue;
                QStringList p = s.mid(5).split('x');
                if (p.size() == 2 && p[0].toInt() >= 200 && p[1].toInt() >= 200) { m_tg = p[0].toInt(); m_ty = p[1].toInt(); }
            }
        }
        if (test()) { m_g = m_tg; m_y = m_ty; }
        view->installEventFilter(this);
        connect(view, SIGNAL(statusChanged(QDeclarativeView::Status)), this, SLOT(uygula()));
    }

    QDeclarativeView *m_view;
    int m_g, m_y, m_tg, m_ty;
};

#endif
