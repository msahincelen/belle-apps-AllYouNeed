import QtQuick 1.1

// Ince alt cubuk: simge ve ad yan yana
Rectangle {
    id: root
    property int current: 0
    signal selected(int index)
    height: ekran.dar ? 52 : 42
    color: app.surface
    Rectangle { anchors { left: parent.left; right: parent.right; top: parent.top } height: 1; color: app.divider }
    Row {
        anchors.fill: parent
        Repeater {
            model: [[qsTr("Keşfet"), "discover"], [qsTr("Ara"), "search"], [qsTr("Kitaplık"), "library"], [qsTr("Ayarlar"), "gear"]]
            Item {
                width: root.width / 4
                height: root.height
                property bool sel: index === root.current
                // dar ekranda (dokunmatik telefon dikey) simge ustte, yazi altta
                Rectangle {
                    x: (parent.width - width) / 2; y: ekran.dar ? 3 : (parent.height - height) / 2
                    width: ekran.dar ? 52 : Math.min(parent.width - 6, 24 + 6 + yz.paintedWidth + 22)
                    height: ekran.dar ? 28 : 32; radius: height / 2
                    color: ma.pressed ? app.pressed : (sel ? Qt.rgba(1, 1, 1, 0.08) : "transparent")
                }
                Image {
                    id: sm
                    x: ekran.dar ? (parent.width - 24) / 2 : (parent.width - 24 - 6 - yz.paintedWidth) / 2
                    y: ekran.dar ? 5 : (parent.height - 24) / 2
                    width: 24; height: 24; smooth: true
                    source: "../images/" + modelData[1] + (sel ? "_a" : "_g") + ".png"
                }
                Text { id: yz; visible: !ekran.dar; x: sm.x + 30; y: (parent.height - paintedHeight) / 2; text: modelData[0]; color: sel ? app.accent : app.textSecondary; font.pixelSize: 15; font.bold: sel }
                Text { visible: ekran.dar; x: 2; y: 33; width: parent.width - 4; horizontalAlignment: Text.AlignHCenter; elide: Text.ElideRight; text: yz.text; color: yz.color; font.pixelSize: 12; font.bold: sel }
                MouseArea { id: ma; anchors.fill: parent; onClicked: root.selected(index) }
            }
        }
    }
}
