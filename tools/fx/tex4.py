from PIL import Image, ImageFilter
import math, random
FX='D:/Jakob/Programming/NeoForge/LotMCraft/src/main/resources/assets/lotmcraft/textures/fx/'
Image.new('RGBA',(16,16),(0,0,0,255)).save(FX+'black.png')
# accretion disk: annulus with bright spiral lanes; white-hot inside -> orange -> deep red outside
N=512; c=N/2; rnd=random.Random(9)
img=Image.new('RGBA',(N,N)); px=img.load()
arms=[(rnd.randint(1,6), rnd.uniform(0,2*math.pi), rnd.uniform(0.4,1.0), rnd.uniform(6,10)) for _ in range(26)]
def lerp(p,q,t): return tuple(p[i]+(q[i]-p[i])*t for i in range(3))
HOT=(1.0,0.93,0.7); MID=(1.0,0.5,0.12); COLD=(0.55,0.06,0.03)
for y in range(N):
    for x in range(N):
        dx,dy=(x-c)/c,(y-c)/c; r=math.hypot(dx,dy)
        if r<0.28 or r>1: px[x,y]=(0,0,0,0); continue
        a=math.atan2(dy,dx); t=(r-0.28)/0.72
        lanes=0
        for k,ph,w,tw in arms:
            lanes+=w*max(0,math.sin(a*k+ph+math.log(r)*tw))**10
        lanes=min(1,lanes*0.6)
        col=lerp(HOT,MID,t/0.45) if t<0.45 else lerp(MID,COLD,(t-0.45)/0.55)
        bright=0.35+0.65*lanes
        bright=max(bright, 1-t/0.08)
        col=tuple(min(1,ch*(0.55+0.6*bright)) for ch in col)
        alpha=(0.25+0.75*bright)*(1-t)**0.6*min(1,(1-r)/0.1)*min(1,(r-0.28)/0.025)
        px[x,y]=tuple(int(255*max(0,ch)) for ch in col)+(int(255*max(0,min(1,alpha))),)
img.filter(ImageFilter.GaussianBlur(0.8)).save(FX+'accretion_disk.png')
print('ok')
