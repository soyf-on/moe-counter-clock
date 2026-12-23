# moe-counter-clock

A clock for your **Linux desktop** and your **Android home screen**, drawn with the digits from
[Moe-Counter](https://github.com/journey-ad/Moe-Counter). 58 themes, and you can switch between them at any time.

![The clock and the theme picker on Linux](docs/linux.png)

## Linux

Needs a Wayland desktop and [Quickshell](https://quickshell.org/docs/guide/install-setup) 0.2 or newer. It runs next to
whatever bar or shell you already have and doesn't change its settings.

| Desktop | |
|---|---|
| Hyprland, KDE Plasma (KWin) | tested |
| Sway, niri, labwc and others with layer-shell | should work, not tested |
| GNOME, X11 | not supported |

```bash
git clone https://github.com/soyf-on/moe-counter-clock
cd moe-counter-clock/linux
./install.sh
moe-clock start
```

If `moe-clock` isn't found, `~/.local/bin` is not in your `PATH`.

| Do this | to |
|---|---|
| drag the clock | move it (each monitor has its own spot) |
| scroll on it | go to the next or previous theme |
| click it | open the theme picker, with the size, date and 12/24-hour settings |

**Start it at login**

- Hyprland: `exec-once = moe-clock start` (Lua config: `hl.exec_cmd("moe-clock start")` in your startup code)
- Sway: `exec moe-clock start`
- KDE Plasma: run `moe-clock autostart on` once

`moe-clock help` lists all commands, which are handy for keybinds: `moe-clock next`, `moe-clock set miku`, `moe-clock picker`.
A few more options, such as `dateFormat`, are in `~/.config/moe-counter-clock/config.json`. Run `moe-clock restart` after editing it.

Update with `git pull && ./install.sh && moe-clock restart`. Remove with `./install.sh --uninstall`.

## Android

![The widget and the theme picker on Android](docs/android.png)

Needs Android 8 or newer.

1. Install `moe-clock.apk` from the [releases page](https://github.com/soyf-on/moe-counter-clock/releases), or build it yourself (below).
2. Open **Moe Clock** and tap **Download themes**.
3. Pick a theme and tap **Add widget**.
4. Tap **Keep the clock on time**, so your phone doesn't stop the clock to save power. On Xiaomi phones, turn on **Autostart** as well.

Tap the digits to open the picker, or tap the date for the next theme. Each widget can have its own theme. Animated themes
stand still, because Android widgets can't play them.

The app only goes online for that one download. To build it, you need the Android SDK (platform 36), a JDK and `zip`:

```bash
android/build.sh
```

## Credits and licence

The code is under the [MIT licence](LICENSE).

**The pictures are not part of this project.** Moe-Counter's own licence leaves them out too, and they belong to their
artists. The installer and the app download them from [Moe-Counter](https://github.com/journey-ad/Moe-Counter), and the
screenshots above only show what the clock looks like. If you made one of these themes and want it left out, please open an
issue. Two explicit themes are left out.

Not affiliated with Moe-Counter. Thanks to journey-ad and everyone who drew the digits!
