#!/bin/sh
# Install (or update) the Moe-Counter desktop clock for the current user. `./install.sh --uninstall` removes it.
set -eu
cd "$(dirname "$0")"
data="${XDG_DATA_HOME:-$HOME/.local/share}"
dir="$data/moe-counter-clock"
bin="$HOME/.local/bin"
entry="$data/applications/moe-counter-clock.desktop"

if [ "${1:-}" = "--uninstall" ]; then
    if [ -x "$bin/moe-clock" ]; then
        "$bin/moe-clock" stop >/dev/null 2>&1 || true
        "$bin/moe-clock" autostart off || true
    fi
    rm -rf "$dir"
    rm -f "$bin/moe-clock" "$entry"
    echo "Removed. Your settings are still in ${XDG_CONFIG_HOME:-$HOME/.config}/moe-counter-clock"
    exit 0
fi

for tool in curl tar sha256sum; do
    command -v "$tool" >/dev/null || { echo "Please install $tool first." >&2; exit 1; }
done
command -v qs >/dev/null || command -v quickshell >/dev/null || { echo "Please install Quickshell first: https://quickshell.org/docs/guide/install-setup" >&2; exit 1; }

tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
sums="$PWD/themes.sha256"

# The pictures belong to their artists, not to this project, so they come straight from Moe-Counter.
# Skipped when they are already there and unchanged.
mkdir -p "$dir/themes" "$tmp/have/assets"
ln -s "$dir/themes" "$tmp/have/assets/theme"
if ! (cd "$tmp/have" && sha256sum --status -c "$sums" 2>/dev/null); then
    url=$(sed 's/^{"source":"\([^"]*\)".*/\1/' ../themes.json)
    echo "Downloading the themes from Moe-Counter (about 3 MB)..."
    curl -fsSL --retry 2 -o "$tmp/themes.tar.gz" "$url"
    mkdir "$tmp/new"
    tar -xzf "$tmp/themes.tar.gz" -C "$tmp/new" --strip-components=1
    (cd "$tmp/new" && sha256sum --quiet -c "$sums") || { echo "The download is damaged or was changed. Nothing was installed." >&2; exit 1; }
    rm -rf "$dir/themes"
    mkdir "$dir/themes"
    cut -d/ -f3 "$sums" | sort -u | while read -r name; do cp -R "$tmp/new/assets/theme/$name" "$dir/themes/"; done
fi

cp ./*.qml ../themes.json "$dir/"
mkdir -p "$bin" "${entry%/*}"
cp moe-clock "$bin/moe-clock"
chmod +x "$bin/moe-clock"
cat > "$entry" <<EOF
[Desktop Entry]
Type=Application
Name=Moe clock themes
Comment=Pick a theme for the desktop clock
Exec="$bin/moe-clock" picker
Icon=preferences-system-time
Categories=Utility;Clock;
EOF

echo "Installed. Start it with: $bin/moe-clock start"
case ":$PATH:" in *":$bin:"*) ;; *) echo "($bin is not in your PATH, so the short name moe-clock won't work yet.)" ;; esac
