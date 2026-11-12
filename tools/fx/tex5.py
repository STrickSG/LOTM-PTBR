from PIL import Image, ImageDraw, ImageFilter
import math, random
FX='D:/Jakob/Programming/NeoForge/LotMCraft/src/main/resources/assets/lotmcraft/textures/fx/'
rnd=random.Random(12)

def rgba(w,h): return Image.new('RGBA',(w,h),(0,0,0,0))

# ---- water ribbon (trail texture, runs along U): translucent body, bright rims, flowing highlight streaks
W,H=128,32
img=rgba(W,H); px=img.load()
streaks=[(rnd.uniform(0,W),rnd.uniform(0.2,0.8),rnd.uniform(10,40)) for _ in range(14)]
for y in range(H):
    v=y/(H-1); d=abs(v-0.5)*2
    for x in range(W):
        body=max(0,1-d**2.2)
        rim=math.exp(-((d-0.82)/0.08)**2)
        hl=0
        for sx,sy,ln in streaks:
            if abs(v-sy)<0.04 and (x-sx)%W<ln: hl=max(hl,1-abs(v-sy)/0.04)
        r=int(150+105*max(rim,hl)); g=int(205+50*max(rim,hl)); b=255
        a=min(1,0.38*body+0.75*rim+0.6*hl)
        px[x,y]=(r,g,b,int(255*a))
img.filter(ImageFilter.GaussianBlur(0.6)).save(FX+'water_ribbon.png')

# ---- elongated droplet streak (for stretched billboards): soft tail, bright head with a highlight
W,H=16,64
img=rgba(W,H); px=img.load()
for y in range(H):
    t=y/(H-1)                                  # 0 tail .. 1 head
    width=0.15+0.85*t**1.6
    for x in range(W):
        u=abs(x-(W-1)/2)/(W/2)
        if u>width: continue
        e=u/width
        a=(0.25+0.6*t)*(1-e**3)
        rim=e>0.7
        c=(235,250,255) if rim or (t>0.82 and x<W/2) else (140,205,250)
        px[x,y]=c+(int(255*min(1,a+(0.3 if rim else 0))),)
img.filter(ImageFilter.GaussianBlur(0.5)).save(FX+'water_streak.png')

# ---- caustic water surface (tileable): translucent blue with soft, wavy bright refraction lines
N=256
img=rgba(N,N); px=img.load()
pts=[(rnd.uniform(0,N),rnd.uniform(0,N)) for _ in range(30)]
for y in range(N):
    for x in range(N):
        wx=x+7*math.sin(2*math.pi*y/N*3)+4*math.sin(2*math.pi*(x+y)/N*2)
        wy=y+7*math.sin(2*math.pi*x/N*2)+4*math.cos(2*math.pi*(x-y)/N*3)
        ds=sorted(math.hypot(((wx-qx+N/2)%N)-N/2,((wy-qy+N/2)%N)-N/2) for qx,qy in pts)
        edge=ds[1]-ds[0]
        line=math.exp(-(edge/5.0)**2)*0.85+math.exp(-(edge/1.6)**2)*0.4
        depth=0.5+0.5*math.sin(2*math.pi*(x/N+y/N))
        r=int(30+190*line+20*depth); g=int(110+135*line+20*depth); b=int(190+65*line)
        a=0.42+0.45*min(1,line)
        px[x,y]=(min(255,r),min(255,g),min(255,b),int(255*a))
img.filter(ImageFilter.GaussianBlur(1.2)).save(FX+'water_surface.png')

# ---- crown splash, 4 frames (64x64 each, 4x1 sheet): ring rising, droplets flying, collapse
S=64; sheet=rgba(S*4,S)
for f in range(4):
    fr=rgba(S,S); d=ImageDraw.Draw(fr)
    k=(f+1)/4
    cx,base=S/2,S-6
    h=10+30*math.sin(min(1,k*1.4)*math.pi/2)*(1 if f<3 else 0.55)
    w=12+16*k
    for i in range(18):                        # crown wall of thin streams
        a=math.pi*i/17
        x=cx-w*math.cos(a)
        top=base-h*(0.6+0.4*math.sin(a))
        d.line([(x,base),(x+(x-cx)*0.15,top)],fill=(170,220,255,150),width=2)
    d.ellipse([cx-w,base-4,cx+w,base+4],outline=(230,248,255,230),width=2)
    if f>=1:
        for i in range(10):                    # flying droplets above the crown
            a=math.pi*rnd.uniform(0.05,0.95)
            x=cx-w*math.cos(a)*1.1; y=base-h*(1+0.4*k)*rnd.uniform(0.7,1.1)
            r=rnd.uniform(1.2,2.4)
            d.ellipse([x-r,y-r,x+r,y+r],fill=(225,245,255,220))
    fr=fr.filter(ImageFilter.GaussianBlur(0.6))
    sheet.alpha_composite(fr,(f*S,0))
sheet.save(FX+'water_splash_sheet.png')
print('ok')
