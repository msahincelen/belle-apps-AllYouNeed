import QtQuick 1.1

// Ince alt cubuk: amblem ve isim yan yana (sohbete daha cok yer kalsin)
Rectangle {
    id: root
    property int current: 0
    signal selected(int index)

    height: ekran.dar ? 54 : 46
    color: app.surface

    Rectangle { anchors { left: parent.left; right: parent.right; top: parent.top } height: 1; color: app.divider }

    ListModel {
        id: items
        ListElement { label: "GPT"; icon: "nav_gpt" }
        ListElement { label: QT_TR_NOOP("Claude"); icon: "nav_claude" }
        ListElement { label: QT_TR_NOOP("Gemini"); icon: "nav_gemini" }
        ListElement { label: QT_TR_NOOP("Grok"); icon: "nav_grok" }
        ListElement { label: QT_TR_NOOP("Ayarlar"); icon: "nav_gear" }
    }

    Row {
        anchors.fill: parent
        Repeater {
            model: items
            delegate: Item {
                width: root.width / 5
                height: root.height
                property bool active: index === root.current
                // dar ekranda (dokunmatik telefon dikey) amblem ustte, isim altta
                Rectangle {
                    x: (parent.width - width) / 2; y: ekran.dar ? 3 : (parent.height - height) / 2
                    width: ekran.dar ? Math.min(parent.width - 6, 52) : Math.min(parent.width - 8, 26 + 5 + yz.paintedWidth + 24)
                    height: ekran.dar ? 30 : 34; radius: height / 2
                    color: active ? app.pill : (ma.pressed ? app.pressed : "transparent")
                }
                Image {
                    id: sm
                    x: ekran.dar ? (parent.width - 26) / 2 : (parent.width - 26 - 5 - yz.paintedWidth) / 2
                    y: ekran.dar ? 5 : (parent.height - 26) / 2
                    width: 26; height: 26; smooth: true
                    source: "../images/" + icon + (active && icon !== "nav_gear" ? "_on" : (app.dark ? "_light" : "")) + ".png"
                }
                Text { id: yz; visible: !ekran.dar; x: sm.x + 31; y: (parent.height - paintedHeight) / 2; text: qsTr(label); color: active ? app.accentText : app.textPrimary; font.pixelSize: 16; font.bold: active }
                Text { visible: ekran.dar; x: 2; y: 35; width: parent.width - 4; horizontalAlignment: Text.AlignHCenter; elide: Text.ElideRight; text: yz.text; color: yz.color; font.pixelSize: 12; font.bold: active }
                MouseArea { id: ma; anchors.fill: parent; onClicked: root.selected(index) }
            }
        }
    }
}
