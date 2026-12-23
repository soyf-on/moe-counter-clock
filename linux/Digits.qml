pragma ComponentBehavior: Bound
import QtQuick

/** The current time, drawn with one theme. */
Row {
    id: root
    required property var theme
    property real size: 160
    property color colonColor: "white"
    property color colonOutline: "#73000000"

    readonly property real zoom: theme ? size / theme.h : 1
    // A few themes are one continuous picture with a left and a right end (_start, _end)
    readonly property bool framed: !!theme?.parts._start
    readonly property var pieces: !theme ? [] : [...(framed ? ["_start"] : []), ...Themes.glyphs, ...(theme.parts._end ? ["_end"] : [])]

    height: size

    Repeater {
        model: root.pieces.length
        delegate: Item {
            id: piece
            required property int index
            readonly property string glyph: root.pieces[index] ?? ""
            readonly property var part: root.theme?.parts[glyph] ?? null
            readonly property bool crisp: Settings.pixelated && root.zoom > 1

            height: root.size
            // Framed themes get the ":" on top of the picture, without a gap. (Row skips items of width 0.)
            width: part ? part.w * root.zoom : root.framed ? 0.5 : root.size * 0.18
            z: glyph === ":" ? 1 : 0

            Loader {
                active: piece.part !== null
                anchors.bottom: parent.bottom
                width: parent.width
                height: (piece.part?.h ?? 0) * root.zoom
                sourceComponent: root.theme?.animated ? moving : still
            }
            Component {
                id: still
                Image {
                    source: piece.part?.path ?? ""
                    smooth: !piece.crisp
                    mipmap: root.zoom < 1
                }
            }
            Component {
                id: moving
                AnimatedImage {
                    source: piece.part?.path ?? ""
                    smooth: !piece.crisp
                }
            }

            // Moe-Counter only has digits, so the ":" is drawn here
            Column {
                visible: piece.glyph === ":"
                anchors.centerIn: parent
                spacing: root.size * 0.14
                Repeater {
                    model: 2
                    Rectangle {
                        width: Math.max(3, root.size * (root.framed ? 0.05 : 0.085))
                        height: width
                        radius: width / 2
                        color: root.framed ? "#333333" : root.colonColor
                        border.width: Math.max(1, root.size * 0.012)
                        border.color: root.colonOutline
                    }
                }
            }
        }
    }
}
