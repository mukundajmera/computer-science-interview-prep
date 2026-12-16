#!/usr/bin/env bash
# Install or update the unattended runner for the current user. Safe to run again.
set -euo pipefail
state="$HOME/.lane-runner"
jar="${1:-$HOME/lane-test/junit-platform-console-standalone-1.10.2.jar}"
url="$(git -C "$(dirname "$0")" remote get-url origin)"
mkdir -p "$state/lib" "$HOME/.config/systemd/user"
[[ -d "$state/repo/.git" ]] || git clone -q "$url" "$state/repo"
git -C "$state/repo" fetch -q origin
git -C "$state/repo" checkout -q -f --detach origin/main
cp "$jar" "$state/lib/junit-console.jar"
# systemd user services get a bare PATH; record where the lane CLIs live now.
dirs=""
for exe in agy codex omniroute gh git java javac node; do
  p="$(command -v "$exe")" || { echo "warning: $exe not found" >&2; continue; }
  d="$(dirname "$p")"
  [[ "$exe" == codex || "$exe" == omniroute || "$exe" == node ]] && d="$(dirname "$(readlink -f "$(command -v node)")")"
  [[ ":$dirs:" == *":$d:"* ]] || dirs="${dirs:+$dirs:}$d"
done
printf 'PATH=%s:/usr/bin:/bin\n' "$dirs" > "$state/service.env"
cp "$state/repo/scripts/lane_runner/systemd/lane-supervisor.service" "$HOME/.config/systemd/user/"
systemctl --user daemon-reload
systemctl --user enable --now lane-supervisor.service
loginctl show-user "$USER" -p Linger
