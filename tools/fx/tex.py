from PIL import Image, ImageDraw, ImageFilter
import math
OUT='D:/Jakob/Programming/NeoForge/LotMCraft/src/main/resources/assets/lotmcraft/textures/fx/'
def glowify(img, r=3, k=0.8):
    a=img.split()[3]
    g=a.filter(ImageFilter.GaussianBlur(r))
    base=Image.new('RGBA',img.size,(255,255,255,0))
    glow=Image.merge('RGBA',(g.point(lambda v:255),)*3+(g.point(lambda v:int(v*k)),))
    return Image.alpha_composite(glow,img)
# --- music notes 2x2 atlas, 64px cells
S=64
atlas=Image.new('RGBA',(S*2,S*2),(0,0,0,0))
def note(d,ox,oy,kind):
    w=(255,255,255,255)
    def head(cx,cy):
        d.ellipse([cx-9,cy-6,cx+9,cy+6],fill=w)
    if kind==0:   # eighth note
        head(ox+24,oy+46); d.rectangle([ox+31,oy+12,ox+34,oy+46],fill=w)
        d.polygon([(ox+34,oy+12),(ox+46,oy+22),(ox+44,oy+30),(ox+34,oy+22)],fill=w)
    elif kind==1: # beamed pair
        head(ox+16,oy+48); head(ox+42,oy+44)
        d.rectangle([ox+23,oy+14,ox+26,oy+48],fill=w); d.rectangle([ox+49,oy+10,ox+52,oy+44],fill=w)
        d.polygon([(ox+23,oy+14),(ox+52,oy+10),(ox+52,oy+17),(ox+23,oy+21)],fill=w)
    elif kind==2: # quarter
        head(ox+26,oy+46); d.rectangle([ox+33,oy+10,ox+36,oy+46],fill=w)
    else:         # double beamed sixteenths
        head(ox+16,oy+48); head(ox+42,oy+44)
        d.rectangle([ox+23,oy+14,ox+26,oy+48],fill=w); d.rectangle([ox+49,oy+10,ox+52,oy+44],fill=w)
        d.polygon([(ox+23,oy+14),(ox+52,oy+10),(ox+52,oy+16),(ox+23,oy+20)],fill=w)
        d.polygon([(ox+23,oy+23),(ox+52,oy+19),(ox+52,oy+25),(ox+23,oy+29)],fill=w)
for k in range(4):
    cell=Image.new('RGBA',(S,S),(0,0,0,0)); note(ImageDraw.Draw(cell),0,0,k)
    cell=glowify(cell,4,0.7)
    atlas.paste(cell,((k%2)*S,(k//2)*S))
atlas.save(OUT+'music_notes.png')
# --- wind streak 128x32
W,H=128,32
img=Image.new('RGBA',(W,H),(0,0,0,0)); px=img.load()
for x in range(W):
    for y in range(H):
        t=x/(W-1); prof=math.sin(math.pi*t)**0.7*(t**0.5)
        dy=abs(y-(H-1)/2)/(H/2)
        a=max(0,1-dy/(0.25+0.6*prof))**2*prof
        px[x,y]=(255,255,255,int(255*min(1,a)))
img.filter(ImageFilter.GaussianBlur(0.8)).save(OUT+'wind_streak.png')
# --- ice shard 32x64 crystal
img=Image.new('RGBA',(32,64),(0,0,0,0)); d=ImageDraw.Draw(img)
d.polygon([(16,1),(27,22),(21,62),(11,62),(5,22)],fill=(170,225,255,230))
d.polygon([(16,1),(16,62),(11,62),(5,22)],fill=(120,190,245,230))
d.line([(16,2),(16,60)],fill=(240,252,255,255),width=2)
d.line([(6,22),(26,22)],fill=(230,248,255,200),width=1)
img=glowify(img,2,0.5); img.save(OUT+'ice_shard.png')
# --- soft feather-ish raven ember wisp 64x64 (fire tongue)
img=Image.new('RGBA',(64,64),(0,0,0,0)); px=img.load()
for x in range(64):
    for y in range(64):
        u=(x-32)/32; v=y/63
        w=0.55*(1-v)**0.6*(v**0.35)*1.6
        a=max(0,1-abs(u)/max(w,1e-3)) if w>0 else 0
        px[x,y]=(255,255,255,int(255*a**1.5))
img.filter(ImageFilter.GaussianBlur(1.5)).save(OUT+'flame_tongue.png')
print('ok')
