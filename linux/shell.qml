import QtQuick
import Quickshell
import Quickshell.Io

ShellRoot {
    Variants {
        model: Quickshell.screens
        ClockWindow {}
    }
    Picker {}

    // used by the `moe-clock` command
    IpcHandler {
        target: "clock"
        function picker(): void { Themes.pickerOpen ? Themes.closePicker() : Themes.openPicker(null); }
        function next(): string { Themes.step(1); return Settings.theme; }
        function prev(): string { Themes.step(-1); return Settings.theme; }
        function set(name: string): string { return Themes.choose(name) ? name : `unknown theme: ${name}`; }
        function get(): string { return Themes.current?.name ?? ""; }
        function list(): string { return Themes.all.map(t => t.name).join("\n"); }
    }
}
