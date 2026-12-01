import QtQuick 1.1
import "Util.js" as Util

// Profil fotografi; foto yoksa (ya da henuz inmediyse) bas harfli renkli daire.
// foto: tg medya anahtari ("av_..."). Dosya onbellekteyse hemen gosterilir, yoksa indirilir.
Item {
    id: root
    property string name: ""
    property string key: name
    property string peer: ""
    property string foto: ""
    property string yol: ""
    property int size: 56

    width: size
    height: size

    function yukle() {
        yol = "";
        if (foto === "") return;
        var p = tg.medyaYolu(foto);
        if (p !== "") yol = p;
        else tg.medyaIndir(foto);
    }
    onFotoChanged: yukle()
    Component.onCompleted: yukle()

    Connections {
        target: tg
        onMedyaHazir: if (root.foto !== "" && anahtar === root.foto) root.yol = yol
    }

    Rectangle {
        anchors.fill: parent
        radius: root.size / 2
        color: Util.colorFor(root.key)
        smooth: true
        visible: resim.status !== Image.Ready
        Text {
            anchors.centerIn: parent
            text: Util.initials(root.name)
            color: "#FFFFFF"
            font.pixelSize: Math.round(root.size * 0.40)
            font.bold: true
        }
    }
    Image {
        id: resim
        anchors.fill: parent
        source: root.yol !== "" ? cihaz.url(root.yol) : ""
        sourceSize.width: root.size
        sourceSize.height: root.size
        fillMode: Image.PreserveAspectCrop
        asynchronous: true
        smooth: true
        clip: true
    }
}
