pragma Singleton
import QtQuick
import Quickshell
import Quickshell.Io

/** Everything the user can change, kept in ~/.config/moe-counter-clock/config.json. */
Singleton {
    id: root

    property string theme: "moebooru"
    property real size: 160            // digit height in pixels
    property bool pixelated: true      // enlarge pixel art without blurring it
    property bool showDate: true
    property string dateFormat: "dddd, d MMMM"
    property string hours: "auto"      // "auto" (from the system language), "12" or "24"
    property var hiddenMonitors: []    // monitor names, e.g. ["DP-1"]
    property var positions: ({})       // monitor name -> middle of the clock, as a part of the screen: { x: 0.5, y: 0.3 }

    readonly property var keys: ["theme", "size", "pixelated", "showDate", "dateFormat", "hours", "hiddenMonitors", "positions"]
    readonly property bool use24h: hours === "24" || (hours !== "12" && !/a/i.test(Qt.locale().timeFormat(Locale.ShortFormat).replace(/'[^']*'/g, "")))

    function save(): void { saveSoon.restart(); }
    function positionOn(monitor: string): var { return positions[monitor] ?? { x: 0.5, y: 0.3 }; }
    function setPosition(monitor: string, x: real, y: real): void {
        positions = Object.assign({}, positions, { [monitor]: { x: x, y: y } });
        save();
    }
    function shownOn(monitor: string): bool { return !hiddenMonitors.includes(monitor); }
    function setShownOn(monitor: string, shown: bool): void {
        hiddenMonitors = hiddenMonitors.filter(m => m !== monitor).concat(shown ? [] : [monitor]);
        save();
    }
    function writeNow(): void {
        const out = {};
        for (const k of keys) out[k] = root[k];
        file.setText(JSON.stringify(out, null, 2) + "\n");
    }

    Timer { id: saveSoon; interval: 300; onTriggered: root.writeNow() }
    FileView {
        id: file
        path: `${Quickshell.env("XDG_CONFIG_HOME") || Quickshell.env("HOME") + "/.config"}/moe-counter-clock/config.json`
        blockLoading: true
        printErrors: false // no file yet on the first start
        onSaveFailed: error => console.warn("could not save the settings:", FileViewError.toString(error))
    }
    Component.onCompleted: {
        const text = file.text();
        if (!text) return;
        try {
            const saved = JSON.parse(text);
            // ignore values of the wrong kind, so a typo can't break the clock
            for (const k of keys)
                if (saved[k] !== undefined && saved[k] !== null && typeof saved[k] === typeof root[k] && Array.isArray(saved[k]) === Array.isArray(root[k]))
                    root[k] = saved[k];
            size = Math.max(40, Math.min(600, size));
        } catch (e) {
            console.warn("config.json is not valid JSON, using the defaults:", e);
        }
    }
}
