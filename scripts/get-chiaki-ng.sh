#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DEST="$ROOT/third_party/chiaki-ng"
TAG="v1.10.1"
if [[ -e "$DEST/.git" ]]; then
  git -C "$DEST" fetch --tags origin
else
  mkdir -p "$ROOT/third_party"
  git clone https://github.com/chiaki-ng/chiaki-ng.git "$DEST"
fi
git -C "$DEST" checkout --detach "$TAG"
printf 'Checked out chiaki-ng %s at %s\n' "$TAG" "$(git -C "$DEST" rev-parse HEAD)"
