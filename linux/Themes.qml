pragma Singleton
import QtQuick
import Quickshell
import Quickshell.Io

/** The list of themes, the current one, and the time split into digits. */
Singleton {
    id: root
    property var all: []
    readonly property var current: all.find(t => t.name === Settings.theme) ?? all.find(t => t.name === "moebooru") ?? all[0] ?? null

    property bool pickerOpen: false
    property var pickerScreen: null // null: the compositor picks (normally the focused monitor)
    function openPicker(screen: var): void { pickerScreen = screen; pickerOpen = true; }
    function closePicker(): void { pickerOpen = false; }

    readonly property var glyphs: {
        const h = clock.hours, hour = Settings.use24h ? h : (h % 12 || 12);
        return [...String(hour).padStart(2, "0"), ":", ...String(clock.minutes).padStart(2, "0")];
    }
    /** The line below the digits: am/pm (or the whole time, for themes without numbers) and the date. */
    readonly property string caption: {
        const time = Qt.formatTime(clock.date, Settings.use24h ? "HH:mm" : "h:mm ap");
        const parts = [];
        if (current?.noNumbers) parts.push(time);
        else if (!Settings.use24h) parts.push(clock.hours < 12 ? "am" : "pm");
        if (Settings.showDate) parts.push(Qt.locale().toString(clock.date, Settings.dateFormat));
        return parts.join("  •  ");
    }

    function choose(name: string): bool {
        if (!all.some(t => t.name === name)) return false;
        Settings.theme = name;
        Settings.save();
        return true;
    }
    function step(by: int): void {
        if (all.length > 0) choose(all[(all.indexOf(current) + by + all.length) % all.length].name);
    }

    SystemClock { id: clock; precision: SystemClock.Minutes }
    FileView {
        path: Quickshell.shellPath("themes.json")
        blockLoading: true
        onLoaded: {
            const themes = JSON.parse(text()).themes;
            for (const t of themes)
                for (const key in t.parts) t.parts[key].path = Quickshell.shellPath(`themes/${t.name}/${t.parts[key].f}`);
            root.all = themes;
        }
    }
}
