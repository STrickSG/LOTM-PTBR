from PIL import Image, ImageDraw, ImageFilter
import math, random
FX='D:/Jakob/Programming/NeoForge/LotMCraft/src/main/resources/assets/lotmcraft/textures/fx/'
GUI='D:/Jakob/Programming/NeoForge/LotMCraft/src/main/resources/assets/lotmcraft/textures/gui/insanity/'
import os; os.makedirs(GUI, exist_ok=True)
rnd=random.Random(3)

def white_alpha(L): return Image.merge('RGBA',[L.point(lambda v:255)]*3+[L])

# ---- falling water curtain: soft vertical streaks, fades top/bottom
W,H=64,256
L=Image.new('L',(W,H),0); d=ImageDraw.Draw(L)
for _ in range(70):
    x=rnd.uniform(0,W); y0=rnd.uniform(-40,H); ln=rnd.uniform(30,140); w=rnd.uniform(0.6,2.2); a=rnd.randint(70,220)
    d.line([(x,y0),(x+rnd.uniform(-1,1),y0+ln)],fill=a,width=max(1,int(w)))
L=L.filter(ImageFilter.GaussianBlur(0.9))
px=L.load()
for y in range(H):
    for x in range(W):
        t=y/(H-1); k=min(1,t/0.12)*min(1,(1-t)/0.2); edge=min(1,x/8,(W-1-x)/8)
        px[x,y]=int(px[x,y]*k*edge)
white_alpha(L).save(FX+'water_curtain.png')

# ---- insanity: vein vignette (white veins; tinted in code), 512x288 screen-shaped
W,H=512,288
L=Image.new('L',(W,H),0); d=ImageDraw.Draw(L)
def vein(x,y,ang,length,width,depth):
    if depth==0 or length<6: return
    steps=int(length/4)
    for _ in range(steps):
        nx=x+4*math.cos(ang); ny=y+4*math.sin(ang)
        d.line([(x,y),(nx,ny)],fill=255,width=max(1,int(width)))
        x,y=nx,ny; ang+=rnd.uniform(-0.35,0.35); width*=0.985
        if rnd.random()<0.08: vein(x,y,ang+rnd.choice([-1,1])*rnd.uniform(0.5,1.1),length*0.45,width*0.6,depth-1)
cx,cy=W/2,H/2
for k in range(46):
    side=k%4
    if side==0: x,y=rnd.uniform(0,W),0
    elif side==1: x,y=rnd.uniform(0,W),H
    elif side==2: x,y=0,rnd.uniform(0,H)
    else: x,y=W,rnd.uniform(0,H)
    ang=math.atan2(cy-y,cx-x)+rnd.uniform(-0.6,0.6)
    vein(x,y,ang,rnd.uniform(60,170),rnd.uniform(2,5),3)
L=L.filter(ImageFilter.GaussianBlur(0.7))
# fade towards the centre so veins only creep from the edges
px=L.load()
for y in range(H):
    for x in range(W):
        r=math.hypot((x-cx)/cx,(y-cy)/cy)
        px[x,y]=int(px[x,y]*max(0,min(1,(r-0.45)/0.5)))
white_alpha(L).save(GUI+'veins.png')

# ---- eye that opens: 4 frames horizontally (closed -> open), 64x32 each
FW,FH=64,32
sheet=Image.new('RGBA',(FW*4,FH),(0,0,0,0))
for f in range(4):
    img=Image.new('RGBA',(FW,FH),(0,0,0,0)); d=ImageDraw.Draw(img)
    o=[0.08,0.35,0.7,1.0][f]
    h=int(13*o)+1
    d.ellipse([4,16-h,60,16+h],fill=(235,225,210,255))
    if o>0.2:
        r=int(10*min(1,o+0.2))
        d.ellipse([32-r,16-r,32+r,16+r],fill=(150,10,20,255))
        d.ellipse([32-3,16-r+1,32+3,16+r-1],fill=(5,0,0,255))
        for _ in range(6):
            a=rnd.uniform(0,2*math.pi); d.line([(32+math.cos(a)*r,16+math.sin(a)*r),(32+math.cos(a)*26,16+math.sin(a)*12)],fill=(170,30,30,200))
    mask=Image.new('L',(FW,FH),0); ImageDraw.Draw(mask).ellipse([4,16-h,60,16+h],fill=255)
    img.putalpha(Image.composite(img.split()[3],Image.new('L',(FW,FH),0),mask))
    sheet.paste(img,(f*FW,0))
sheet.save(GUI+'eye.png')

# ---- shadow figure silhouette 64x128 (black, soft edges)
img=Image.new('L',(64,128),0); d=ImageDraw.Draw(img)
d.ellipse([22,6,42,30],fill=255)                         # head
d.polygon([(32,24),(10,48),(6,124),(58,124),(54,48)],fill=255)  # shrouded body
d.polygon([(10,50),(0,96),(8,98),(16,60)],fill=255)       # long arm
d.polygon([(54,50),(64,100),(56,102),(48,60)],fill=255)
img=img.filter(ImageFilter.GaussianBlur(2.2))
fig=Image.merge('RGBA',[Image.new('L',img.size,0)]*3+[img])
d2=ImageDraw.Draw(fig); d2.point([(28,17),(36,17)],fill=(200,20,20,255))
fig.save(GUI+'figure.png')
print('ok')
