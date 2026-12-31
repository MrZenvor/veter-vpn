#!/usr/bin/env bash
# Downloads the generated design assets (background + icon) on first build,
# resizes them into Android resources and commits them back to the repo so
# future builds are self-contained.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

python3 -m pip install --quiet pillow

python3 - <<'PY'
import json, hashlib, urllib.request, os, io
from PIL import Image

src = json.load(open('assets/sources.json'))
res = 'app/src/main/res'
os.makedirs(f'{res}/drawable-nodpi', exist_ok=True)
for d in ['xxxhdpi', 'xxhdpi', 'xhdpi', 'hdpi', 'mdpi']:
    os.makedirs(f'{res}/mipmap-{d}', exist_ok=True)

def fetch(key):
    e = src[key]
    data = urllib.request.urlopen(e['url'], timeout=120).read()
    if hashlib.sha256(data).hexdigest() != e['sha256']:
        raise SystemExit(f'checksum mismatch for {key}')
    return Image.open(io.BytesIO(data)).convert('RGB')

changed = False

bg_path = f'{res}/drawable-nodpi/bg_winter.png'
if not os.path.exists(bg_path):
    bg = fetch('background').resize((768, 1344), Image.LANCZOS)
    bg.save(bg_path, optimize=True)
    changed = True

fg_path = f'{res}/mipmap-xxxhdpi/ic_launcher_foreground.png'
if not os.path.exists(fg_path):
    icon = fetch('icon')
    icon.resize((512, 512), Image.LANCZOS).save(f'{res}/mipmap-xxxhdpi/ic_launcher.png', optimize=True)
    icon.resize((512, 512), Image.LANCZOS).save(f'{res}/mipmap-xxxhdpi/ic_launcher_round.png', optimize=True)
    for d, s in [('xxhdpi', 144), ('xhdpi', 96), ('hdpi', 72), ('mdpi', 48)]:
        small = icon.resize((s, s), Image.LANCZOS)
        small.save(f'{res}/mipmap-{d}/ic_launcher.png', optimize=True)
        small.save(f'{res}/mipmap-{d}/ic_launcher_round.png', optimize=True)
    canvas = Image.new('RGBA', (432, 432), (0, 0, 0, 0))
    content = icon.resize((300, 300), Image.LANCZOS)
    canvas.paste(content, (66, 66))
    canvas.save(fg_path, optimize=True)
    changed = True

print('assets changed:', changed)
open('/tmp/assets_changed', 'w').write('1' if changed else '0')
PY

if [ "$(cat /tmp/assets_changed)" = "1" ]; then
  git config user.name "github-actions[bot]"
  git config user.email "41898282+github-actions[bot]@users.noreply.github.com"
  git add app/src/main/res/drawable-nodpi app/src/main/res/mipmap-*
  git commit -m "Add generated winter design assets"
  git push
fi
