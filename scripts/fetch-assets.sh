#!/usr/bin/env bash
# Downloads design assets when their temporary source URLs are available.
# If a source URL has expired, create local fallback artwork so the APK build
# can continue without depending on temporary external links.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

python3 -m pip install --quiet pillow

python3 - <<'PY'
import json, hashlib, urllib.request, os, io
from PIL import Image, ImageDraw

src = json.load(open('assets/sources.json'))
res = 'app/src/main/res'
os.makedirs(f'{res}/drawable-nodpi', exist_ok=True)
for d in ['xxxhdpi', 'xxhdpi', 'xhdpi', 'hdpi', 'mdpi']:
    os.makedirs(f'{res}/mipmap-{d}', exist_ok=True)

def fetch(key):
    e = src[key]
    try:
        req = urllib.request.Request(e['url'], headers={'User-Agent': 'VeterVPN-Android-Build'})
        data = urllib.request.urlopen(req, timeout=30).read()
        if hashlib.sha256(data).hexdigest() != e['sha256']:
            raise ValueError(f"checksum mismatch for {key}")
        return Image.open(io.BytesIO(data)).convert('RGB')
    except Exception as exc:
        print(f"Asset {key} unavailable ({exc}); using generated fallback.")
        return None

changed = False
bg_path = f'{res}/drawable-nodpi/bg_winter.png'
if not os.path.exists(bg_path):
    bg = fetch('background')
    if bg is None:
        bg = Image.new('RGB', (768, 1344), (12, 19, 34))
        px = bg.load()
        for y in range(bg.height):
            t = y / max(1, bg.height - 1)
            c = (int(10 + 7*t), int(18 + 10*t), int(34 + 20*t))
            for x in range(bg.width):
                px[x, y] = c
        draw = ImageDraw.Draw(bg, 'RGBA')
        for x, y, r in [(80,150,3),(220,310,2),(590,190,3),(680,470,2),(130,700,2),(520,900,3),(300,1120,2)]:
            draw.ellipse((x-r,y-r,x+r,y+r), fill=(210,230,255,170))
    bg.resize((768, 1344), Image.LANCZOS).save(bg_path, optimize=True)
    changed = True

icon = fetch('icon')
if icon is None:
    icon = Image.new('RGB', (512, 512), (12, 20, 38))
    draw = ImageDraw.Draw(icon)
    draw.rounded_rectangle((104, 104, 408, 408), radius=76, fill=(26, 105, 190))
    draw.arc((170, 150, 342, 340), 200, 520, fill=(245, 250, 255), width=28)
    draw.line((205, 275, 250, 320, 330, 220), fill=(245, 250, 255), width=30)
if not os.path.exists(f'{res}/mipmap-xxxhdpi/ic_launcher_foreground.png'):
    icon.resize((512, 512), Image.LANCZOS).save(f'{res}/mipmap-xxxhdpi/ic_launcher.png', optimize=True)
    icon.resize((512, 512), Image.LANCZOS).save(f'{res}/mipmap-xxxhdpi/ic_launcher_round.png', optimize=True)
    for d, s in [('xxhdpi', 144), ('xhdpi', 96), ('hdpi', 72), ('mdpi', 48)]:
        small = icon.resize((s, s), Image.LANCZOS)
        small.save(f'{res}/mipmap-{d}/ic_launcher.png', optimize=True)
        small.save(f'{res}/mipmap-{d}/ic_launcher_round.png', optimize=True)
    canvas = Image.new('RGBA', (432, 432), (0, 0, 0, 0))
    content = icon.resize((300, 300), Image.LANCZOS)
    canvas.paste(content, (66, 66))
    canvas.save(f'{res}/mipmap-xxxhdpi/ic_launcher_foreground.png', optimize=True)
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
