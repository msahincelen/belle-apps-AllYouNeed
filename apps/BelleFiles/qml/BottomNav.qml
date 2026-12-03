import QtQuick 1.1

// Ince alt cubuk: simge ve ad yan yana. Sol/Sag tuslari sekme degistirir.
Rectangle {
    id: root
    property int current: 0
    signal selected(int index)

    height: ekran.dar ? 50 : 44
    color: app.surface

    Rectangle { anchors { left: parent.left; right: parent.right; top: parent.top } height: 1; color: app.divider }

    ListModel {
        id: items
        ListElement { label: QT_TR_NOOP("Notlar"); icon: "home" }
        ListElement { label: QT_TR_NOOP("Dosyalar"); icon: "folder" }
        ListElement { label: QT_TR_NOOP("Drive"); icon: "drive" }
        ListElement { label: QT_TR_NOOP("Son"); icon: "clock" }
        ListElement { label: QT_TR_NOOP("Yedek"); icon: "backup" }
        ListElement { label: QT_TR_NOOP("Ayarlar"); icon: "gear" }
    }

    Row {
        anchors.fill: parent
        Repeater {
            model: items
            delegate: Item {
                width: root.width / 6
                height: root.height
                property bool active: index === root.current
                // dar ekranda (dokunmatik telefon dikey, 6 sekme x 60 px) simge ustte, ad altta
                Rectangle {
                    x: (parent.width - width) / 2; y: ekran.dar ? 3 : (parent.height - height) / 2
                    width: ekran.dar ? Math.min(parent.width - 6, 48) : Math.min(parent.width - 6, 22 + 4 + yz.paintedWidth + 22)
                    height: ekran.dar ? 26 : 32; radius: height / 2
                    color: active ? app.pill : (ma.pressed ? app.pressed : "transparent")
                }
                Image {
                    id: sm
                    x: ekran.dar ? (parent.width - 22) / 2 : (parent.width - 22 - 4 - yz.paintedWidth) / 2
                    y: ekran.dar ? 5 : (parent.height - 22) / 2
                    width: 22; height: 22; smooth: true
                    source: "../images/" + icon + (active ? "_a" : "_g") + ".png"
                }
                Text { id: yz; visible: !ekran.dar; x: sm.x + 26; y: (parent.height - paintedHeight) / 2; text: qsTr(label); color: active ? app.brand : app.textPrimary; font.pixelSize: 13; font.bold: active }
                Text { visible: ekran.dar; x: 1; y: 31; width: parent.width - 2; horizontalAlignment: Text.AlignHCenter; elide: Text.ElideRight; text: yz.text; color: yz.color; font.pixelSize: 11; font.bold: active }
                MouseArea { id: ma; anchors.fill: parent; onClicked: root.selected(index) }
            }
        }
    }
}
