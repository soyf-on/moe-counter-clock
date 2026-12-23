import QtQuick

/** A label with an on/off switch. */
Row {
    id: root
    property string label
    property bool on: false
    signal toggled(bool on)
    spacing: 8

    Text { anchors.verticalCenter: parent.verticalCenter; text: root.label; color: "#d5d7e0"; font.pixelSize: 14 }
    Rectangle {
        anchors.verticalCenter: parent.verticalCenter
        width: 40; height: 22; radius: 11
        color: root.on ? "#9db2ff" : "#3a3d4a"
        Behavior on color { ColorAnimation { duration: 120 } }
        Rectangle {
            y: 3; x: root.on ? 21 : 3
            width: 16; height: 16; radius: 8
            color: root.on ? "#15161c" : "#d5d7e0"
            Behavior on x { NumberAnimation { duration: 120 } }
        }
        MouseArea { anchors.fill: parent; cursorShape: Qt.PointingHandCursor; onClicked: root.toggled(!root.on) }
    }
}
