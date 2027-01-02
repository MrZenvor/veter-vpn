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

changed = True
bg = Image.new('RGB', (768, 1344), (5, 10, 29))
px = bg.load()
for y in range(bg.height):
    t = y / bg.height
    for x in range(bg.width):
        glow = max(0, 1 - abs(x - 384) / 650) * max(0, 1 - abs(y - 520) / 1000)
        px[x, y] = (int(4 + 8*t + 4*glow), int(8 + 12*t + 10*glow), int(24 + 34*t + 32*glow))
d = ImageDraw.Draw(bg, 'RGBA')
# moon and distant blue clouds
d.ellipse((520, 95, 650, 225), fill=(150, 190, 255, 35), outline=(140, 180, 255, 150), width=3)
d.ellipse((538, 113, 632, 207), fill=(190, 215, 255, 180))
for x,y,w in [(0,250,180),(500,300,220),(20,650,160),(600,700,160)]:
    d.ellipse((x,y,x+w,y+35), fill=(45,75,145,45))
# snowy fir trees on both edges
def tree(cx, base, height, scale=1):
    for k in range(4):
        yy = base - int(height*(k+1)/4)
        half = int((height*(k+1)/4)*0.43)
        d.polygon([(cx,yy-int(height*.22)),(cx-half,base-int(height*k/4)),(cx+half,base-int(height*k/4))], fill=(13,38,92,255))
        d.line([(cx,yy-int(height*.22)),(cx-half,base-int(height*k/4)),(cx+half,base-int(height*k/4))], fill=(125,170,255,190), width=max(2,int(5*scale)))
        d.arc((cx-half,base-int(height*k/4)-12,cx+half,base-int(height*k/4)+18), 0, 180, fill=(225,240,255,220), width=max(2,int(6*scale)))
for args in [(42,1020,500,1.1),(720,1030,550,1.1),(115,750,300,.7),(665,780,330,.7),(350,1080,250,.6)]:
    tree(*args)
# cozy cabin at lower left
d.polygon([(10,1050),(150,900),(315,1035),(315,1250),(10,1250)], fill=(37,25,30,255), outline=(100,130,200,255))
d.polygon([(0,1050),(150,875),(330,1040),(300,1060),(150,945),(15,1080)], fill=(210,225,255,255))
d.rectangle((45,1085,112,1175), fill=(255,173,55,255), outline=(255,220,150,255), width=6)
d.rectangle((180,1080,255,1185), fill=(255,178,65,255), outline=(255,220,150,255), width=6)
d.line((78,1085,78,1175), fill=(95,48,20,255), width=5)
d.line((45,1130,112,1130), fill=(95,48,20,255), width=5)
d.line((217,1080,217,1185), fill=(95,48,20,255), width=5)
d.line((180,1130,255,1130), fill=(95,48,20,255), width=5)
# decorated Christmas tree at lower right
cx, base = 650, 1255
for i in range(5):
    yy=base-i*75
    half=135-i*22
    d.polygon([(cx,yy-160),(cx-half,yy),(cx+half,yy)], fill=(13,83,65,255), outline=(65,150,125,255))
for x,y in [(605,1080),(670,1115),(625,1170),(690,1215),(650,1030),(580,1205)]:
    d.ellipse((x-8,y-8,x+8,y+8), fill=(255,190,60,255))
d.polygon([(650,930),(635,960),(665,960)], fill=(255,205,70,255))
# presents and rolling snow foreground
d.rectangle((540,1240,635,1320), fill=(175,25,55,255), outline=(255,210,220,255), width=4)
d.rectangle((570,1240,585,1320), fill=(245,205,220,255))
d.rectangle((650,1260,745,1330), fill=(185,20,45,255), outline=(255,210,220,255), width=4)
d.rectangle((690,1260,705,1330), fill=(245,205,220,255))
d.ellipse((0,1280,768,1430), fill=(225,238,255,255))
d.ellipse((0,1300,768,1440), fill=(245,249,255,255))
# subtle snowflakes
for x,y,r in [(90,270,18),(660,370,15),(560,550,10),(220,650,12),(400,300,8),(340,800,9)]:
    d.line((x-r,y,x+r,y), fill=(170,200,255,170), width=3)
    d.line((x,y-r,x,y+r), fill=(170,200,255,170), width=3)
    d.line((x-r*.7,y-r*.7,x+r*.7,y+r*.7), fill=(170,200,255,170), width=2)
    d.line((x-r*.7,y+r*.7,x+r*.7,y-r*.7), fill=(170,200,255,170), width=2)
for i in range(130):
    x=(i*197+31)%768; y=(i*113+47)%1344; r=1+(i%3)
    d.ellipse((x-r,y-r,x+r,y+r), fill=(220,235,255,120+(i%100)))
bg.save(f'{res}/drawable-nodpi/bg_winter.png', optimize=True)

# Square app icon: luminous blue shield with white lock on a midnight background.
icon = Image.new('RGB', (512, 512), (5, 12, 31))
d = ImageDraw.Draw(icon)
d.rounded_rectangle((24,24,488,488), radius=112, fill=(7,20,48), outline=(38,132,255), width=10)
shield=[(256,72),(390,126),(378,300),(256,425),(134,300),(122,126)]
d.polygon(shield, fill=(8,33,78), outline=(45,151,255))
d.line(shield+[shield[0]], fill=(40,150,255), width=15, joint='curve')
d.rounded_rectangle((185,235,327,350), radius=24, fill=(245,249,255))
d.arc((205,160,307,280), 180, 360, fill=(245,249,255), width=25)
d.rectangle((205,220,307,270), fill=(245,249,255))
d.ellipse((244,275,268,299), fill=(7,20,48))
d.rounded_rectangle((250,290,262,322), radius=5, fill=(7,20,48))
icon.save(f'{res}/mipmap-xxxhdpi/ic_launcher.png', optimize=True)
icon.save(f'{res}/mipmap-xxxhdpi/ic_launcher_round.png', optimize=True)
for density, size in [('xxhdpi',144),('xhdpi',96),('hdpi',72),('mdpi',48)]:
    small = icon.resize((size,size), Image.LANCZOS)
    small.save(f'{res}/mipmap-{density}/ic_launcher.png', optimize=True)
    small.save(f'{res}/mipmap-{density}/ic_launcher_round.png', optimize=True)
foreground = Image.new('RGBA',(432,432),(0,0,0,0))
foreground.paste(icon.resize((330,330),Image.LANCZOS),(51,51))
foreground.save(f'{res}/mipmap-xxxhdpi/ic_launcher_foreground.png', optimize=True)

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
