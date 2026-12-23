pragma ComponentBehavior: Bound
import QtQuick
import Quickshell
import Quickshell.Wayland

/** All themes in a grid, plus the settings. Esc or a click outside closes it. */
LazyLoader {
    id: root
    active: Themes.pickerOpen

    PanelWindow {
        id: win
        screen: Themes.pickerScreen ?? null
        color: "transparent"
        anchors { top: true; bottom: true; left: true; right: true }
        exclusionMode: ExclusionMode.Ignore
        WlrLayershell.layer: WlrLayer.Overlay
        WlrLayershell.keyboardFocus: WlrKeyboardFocus.Exclusive
        WlrLayershell.namespace: "moe-counter-clock-picker"

        MouseArea { anchors.fill: parent; onClicked: Themes.closePicker() }

        Rectangle {
            id: panel
            objectName: "panel"
            anchors.centerIn: parent
            width: Math.min(1040, parent.width - 40)
            height: Math.min(760, parent.height - 40)
            radius: 24
            color: "#f515161c"
            border { width: 1; color: "#20ffffff" }
            focus: true
            Keys.onEscapePressed: Themes.closePicker()
            MouseArea { anchors.fill: parent } // a click on the panel doesn't close it

            Text {
                id: title
                anchors { left: parent.left; top: parent.top; margins: 24 }
                text: "Moe clock"
                color: "white"
                font { pixelSize: 24; weight: Font.DemiBold }
            }
            Text {
                anchors { left: title.right; leftMargin: 12; baseline: title.baseline }
                text: `${Themes.all.length} themes`
                color: "#a9acb8"
                font.pixelSize: 14
            }
            Text {
                anchors { right: parent.right; verticalCenter: title.verticalCenter; margins: 24 }
                text: "✕"
                color: closeMouse.containsMouse ? "white" : "#a9acb8"
                font.pixelSize: 20
                MouseArea { id: closeMouse; anchors { fill: parent; margins: -10 } hoverEnabled: true; cursorShape: Qt.PointingHandCursor; onClicked: Themes.closePicker() }
            }

            GridView {
                id: grid
                anchors { left: parent.left; right: parent.right; top: title.bottom; bottom: controls.top; margins: 18; bottomMargin: 14 }
                clip: true
                cellWidth: Math.floor(width / Math.max(1, Math.floor(width / 240)))
                cellHeight: 126
                boundsBehavior: Flickable.StopAtBounds
                model: Themes.all
                Component.onCompleted: positionViewAtIndex(Math.max(0, Themes.all.indexOf(Themes.current)), GridView.Center)
                delegate: Item {
                    id: cell
                    required property var modelData
                    readonly property bool selected: Themes.current?.name === modelData.name
                    width: grid.cellWidth
                    height: grid.cellHeight
                    Rectangle {
                        anchors { fill: parent; margins: 5 }
                        radius: 16
                        color: cell.selected ? "#343a55" : cellMouse.containsMouse ? "#2d303b" : "#23252e"
                        border { width: cell.selected ? 2 : 0; color: "#9db2ff" }
                        Digits {
                            anchors.horizontalCenter: parent.horizontalCenter
                            y: 10
                            theme: cell.modelData
                            size: 72
                            colonOutline: "transparent"
                            scale: Math.min(1, (parent.width - 16) / Math.max(1, width)) // shrink very wide themes
                        }
                        Text {
                            anchors { left: parent.left; right: parent.right; bottom: parent.bottom; margins: 8 }
                            horizontalAlignment: Text.AlignHCenter
                            elide: Text.ElideRight
                            text: cell.modelData.name
                            color: cell.selected ? "#9db2ff" : "#d5d7e0"
                            font.pixelSize: 13
                        }
                        MouseArea {
                            id: cellMouse
                            anchors.fill: parent
                            hoverEnabled: true
                            cursorShape: Qt.PointingHandCursor
                            onClicked: Themes.choose(cell.modelData.name)
                        }
                    }
                }
            }

            Flow {
                id: controls
                anchors { left: parent.left; right: parent.right; bottom: parent.bottom; margins: 24 }
                spacing: 22
                Row {
                    spacing: 10
                    Text { anchors.verticalCenter: parent.verticalCenter; text: "Size"; color: "#d5d7e0"; font.pixelSize: 14 }
                    MouseArea {
                        id: slider
                        readonly property real from: 40
                        readonly property real to: 400
                        readonly property real at: Math.max(0, Math.min(1, (Settings.size - from) / (to - from)))
                        width: 240; height: 22
                        cursorShape: Qt.PointingHandCursor
                        function pick(): void {
                            Settings.size = Math.round(from + Math.max(0, Math.min(1, (mouseX - 8) / (width - 16))) * (to - from));
                            Settings.save();
                        }
                        onPressed: pick()
                        onPositionChanged: pick()
                        Rectangle { anchors.verticalCenter: parent.verticalCenter; width: parent.width; height: 6; radius: 3; color: "#3a3d4a" }
                        Rectangle { anchors.verticalCenter: parent.verticalCenter; width: knob.x + 8; height: 6; radius: 3; color: "#9db2ff" }
                        Rectangle { id: knob; anchors.verticalCenter: parent.verticalCenter; x: slider.at * (slider.width - 16); width: 16; height: 16; radius: 8; color: "white" }
                    }
                }
                Toggle { label: "Crisp pixels"; on: Settings.pixelated; onToggled: v => { Settings.pixelated = v; Settings.save(); } }
                Toggle { label: "Date"; on: Settings.showDate; onToggled: v => { Settings.showDate = v; Settings.save(); } }
                Toggle { label: "24-hour"; on: Settings.use24h; onToggled: v => { Settings.hours = v ? "24" : "12"; Settings.save(); } }
                Toggle {
                    visible: !!win.screen && Quickshell.screens.length > 1
                    label: `Show on ${win.screen?.name ?? ""}`
                    on: Settings.shownOn(win.screen?.name ?? "")
                    onToggled: v => Settings.setShownOn(win.screen.name, v)
                }
            }
        }
    }
}
