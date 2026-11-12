from PIL import Image, ImageDraw, ImageFilter
import math, random
G='D:/Jakob/Programming/NeoForge/LotMCraft/src/main/resources/assets/ldlib2/resources/global/'
OUT='D:/Jakob/Programming/NeoForge/LotMCraft/src/main/resources/assets/lotmcraft/textures/fx/'
random.seed(7)
# door rune circle
N=512; c=N/2
img=Image.new('RGBA',(N,N),(0,0,0,0)); d=ImageDraw.Draw(img)
def ring(r,w,a): d.ellipse([c-r,c-r,c+r,c+r],outline=(255,255,255,a),width=w)
ring(250,4,255); ring(236,2,200); ring(178,3,230); ring(166,1,160); ring(96,2,200)
atlas=Image.open(G+'spirit_runes_atlas.png').convert('RGBA')
cells=[atlas.crop(((k%4)*128,(k//4)*128,(k%4)*128+128,(k//4)*128+128)).resize((34,34),Image.LANCZOS) for k in range(16)]
n=18
for k in range(n):
    a=2*math.pi*k/n; r=207
    rc=cells[k%16].rotate(-math.degrees(a)-90,expand=True,resample=Image.BICUBIC)
    img.alpha_composite(rc,(int(c+r*math.cos(a)-rc.width/2),int(c+r*math.sin(a)-rc.height/2)))
# keyhole door glyph + star in centre
for k in range(8):
    a=2*math.pi*k/8
    d.line([(c+96*math.cos(a),c+96*math.sin(a)),(c+178*math.cos(a+math.pi/8),c+178*math.sin(a+math.pi/8))],fill=(255,255,255,170),width=2)
    d.line([(c+96*math.cos(a),c+96*math.sin(a)),(c+178*math.cos(a-math.pi/8),c+178*math.sin(a-math.pi/8))],fill=(255,255,255,170),width=2)
d.rounded_rectangle([c-30,c-56,c+30,c+56],radius=30,outline=(255,255,255,240),width=4)
d.ellipse([c-10,c-20,c+10,c],fill=(255,255,255,255)); d.polygon([(c-6,c-6),(c+6,c-6),(c+10,c+28),(c-10,c+28)],fill=(255,255,255,255))
glow=img.filter(ImageFilter.GaussianBlur(5))
out=Image.alpha_composite(Image.merge('RGBA',[glow.split()[3].point(lambda v:255)]*3+[glow.split()[3].point(lambda v:int(v*.6))]),img)
out.save(OUT+'door_rune_circle.png')
# frost floor: radial ice crystal ferns, white/alpha
img=Image.new('RGBA',(N,N),(0,0,0,0)); d=ImageDraw.Draw(img)
def branch(x,y,a,l,w,depth):
    if depth==0 or l<4: return
    x2=x+l*math.cos(a); y2=y+l*math.sin(a)
    d.line([(x,y),(x2,y2)],fill=(255,255,255,int(120+40*depth)),width=max(1,w))
    for t in (0.35,0.6,0.85):
        bx=x+(x2-x)*t; by=y+(y2-y)*t
        for s in (-1,1): branch(bx,by,a+s*math.radians(60),l*0.32,w-1,depth-1)
    branch(x2,y2,a+random.uniform(-.3,.3),l*0.6,w,depth-1)
for k in range(14):
    a=2*math.pi*k/14+random.uniform(-.1,.1)
    branch(c+20*math.cos(a),c+20*math.sin(a),a,110,3,4)
# soft frost fill with ragged edge
fill=Image.new('L',(N,N),0); fd=ImageDraw.Draw(fill)
pts=[(c+(225+random.uniform(-18,8))*math.cos(2*math.pi*k/90),c+(225+random.uniform(-18,8))*math.sin(2*math.pi*k/90)) for k in range(90)]
fd.polygon(pts,fill=70); fill=fill.filter(ImageFilter.GaussianBlur(10))
base=Image.merge('RGBA',[fill.point(lambda v:255)]*3+[fill])
out=Image.alpha_composite(base,img.filter(ImageFilter.GaussianBlur(0.6)))
out.save(OUT+'frost_floor.png')
print('ok')

# radial sun corona (soft rays), white on transparent
N=512; c=N/2
img=Image.new('L',(N,N),0); px=img.load()
rnd=random.Random(21)
rays=[(rnd.uniform(0,2*math.pi), rnd.uniform(0.012,0.04), rnd.uniform(0.55,1.0)) for _ in range(28)]
for y in range(N):
    for x in range(N):
        dx,dy=x-c,y-c; r=math.hypot(dx,dy)/c
        if r>1: continue
        a=math.atan2(dy,dx); v=0
        for ang,w,ln in rays:
            d=abs((a-ang+math.pi)%(2*math.pi)-math.pi)
            if d<w*3: v=max(v, math.exp(-(d/w)**2)*max(0,1-r/ln))
        core=max(0,1-r/0.22)**2
        px[x,y]=int(255*min(1,v*0.9+core))
img=img.filter(ImageFilter.GaussianBlur(1.2))
Image.merge('RGBA',[img.point(lambda v:255)]*3+[img]).save(OUT+'sun_rays.png')
print('rays ok')
