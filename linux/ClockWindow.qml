import QtQuick
import Quickshell
import Quickshell.Wayland

/** The clock on one monitor: a see-through layer above the wallpaper where only the clock takes clicks. */
PanelWindow {
    id: root
    required property var modelData
    screen: modelData
    visible: Settings.shownOn(modelData.name)
    color: "transparent"
    anchors { top: true; bottom: true; left: true; right: true }
    exclusionMode: ExclusionMode.Ignore
    WlrLayershell.layer: WlrLayer.Bottom
    WlrLayershell.namespace: "moe-counter-clock"
    mask: Region { item: clock }

    MouseArea {
        id: clock
        readonly property var place: Settings.positionOn(root.modelData.name)
        readonly property real maxX: Math.max(0, root.width - width)
        readonly property real maxY: Math.max(0, root.height - height)
        property bool dragged: false
        property real wheelSum: 0

        width: Math.max(digits.width, caption.width)
        height: digits.height + (caption.visible ? caption.height + 6 : 0)

        // The saved spot is the middle of the clock, so it stays put when a theme is wider or narrower.
        // Not while dragging: a digit changing width would pull the clock out of your hand.
        Binding on x { when: !clock.drag.active; value: Math.max(0, Math.min(clock.place.x * root.width - clock.width / 2, clock.maxX)); restoreMode: Binding.RestoreNone }
        Binding on y { when: !clock.drag.active; value: Math.max(0, Math.min(clock.place.y * root.height - clock.height / 2, clock.maxY)); restoreMode: Binding.RestoreNone }

        cursorShape: drag.active ? Qt.ClosedHandCursor : Qt.OpenHandCursor
        drag { target: clock; minimumX: 0; maximumX: maxX; minimumY: 0; maximumY: maxY }
        drag.onActiveChanged: {
            if (drag.active) dragged = true;
            else Settings.setPosition(root.modelData.name, (x + width / 2) / root.width, (y + height / 2) / root.height);
        }
        onPressed: dragged = false
        onClicked: if (!dragged) Themes.openPicker(root.modelData)
        onWheel: wheel => { // touchpads send many small steps
            wheelSum += wheel.angleDelta.y;
            if (Math.abs(wheelSum) < 120) return;
            Themes.step(wheelSum < 0 ? 1 : -1);
            wheelSum = 0;
        }

        Digits {
            id: digits
            anchors.horizontalCenter: parent.horizontalCenter
            theme: Themes.current
            size: Settings.size
        }
        Text {
            id: caption
            anchors { horizontalCenter: parent.horizontalCenter; top: digits.bottom; topMargin: 6 }
            visible: text.length > 0
            text: Themes.caption
            color: "white"
            style: Text.Outline
            styleColor: "#80000000"
            font { pixelSize: Math.max(14, Math.min(28, Settings.size * 0.13)); weight: Font.Medium }
        }
    }
}
