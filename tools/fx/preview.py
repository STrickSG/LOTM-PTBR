import math, sys, importlib
from PIL import Image, ImageDraw
def rotm(rx, ry, rz):
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    X = [[1,0,0],[0,cx,-sx],[0,sx,cx]]; Y = [[cy,0,sy],[0,1,0],[-sy,0,cy]]; Z = [[cz,-sz,0],[sz,cz,0],[0,0,1]]
    def mm(a,b): return [[sum(a[i][k]*b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]
    return mm(mm(Z,Y),X)
def apply(M,t,v): return [sum(M[i][k]*v[k] for k in range(3))+t[i] for i in range(3)]
def compose(M1,t1,M2,t2):
    M=[[sum(M1[i][k]*M2[k][j] for k in range(3)) for j in range(3)] for i in range(3)]
    return M, apply(M1,t1,t2)
def render(root, alb, out, overrides={}, scale=6, view='front', W=900, H=800, oy=None):
    quads=[]
    def rec(p, M, t):
        rot = overrides.get(p.name, p.rot)
        L=rotm(*rot); M2,t2=compose(M,t,L,list(p.pivot))
        for b in p.boxes:
            x0,y0,z0=b.x-b.inflate,b.y-b.inflate,b.z-b.inflate; x1,y1,z1=b.x+b.w+b.inflate,b.y+b.h+b.inflate,b.z+b.d+b.inflate
            fs={'north':[(x0,y0,z0),(x1,y0,z0),(x1,y1,z0),(x0,y1,z0)],'south':[(x0,y0,z1),(x1,y0,z1),(x1,y1,z1),(x0,y1,z1)],
                'west':[(x0,y0,z0),(x0,y0,z1),(x0,y1,z1),(x0,y1,z0)],'east':[(x1,y0,z0),(x1,y0,z1),(x1,y1,z1),(x1,y1,z0)],
                'up':[(x0,y0,z0),(x1,y0,z0),(x1,y0,z1),(x0,y0,z1)],'down':[(x0,y1,z0),(x1,y1,z0),(x1,y1,z1),(x0,y1,z1)]}
            from modelgen import faces
            fr=faces(b)
            for fn,pts in fs.items():
                u,v,w,h=fr[fn]
                if w<=0 or h<=0: continue
                col=alb.crop((u,v,u+w,v+h)).resize((1,1),Image.BOX).getpixel((0,0))
                wp=[apply(M2,t2,list(q)) for q in pts]
                quads.append((wp,col,fn))
        for c in p.children: rec(c,M2,t2)
    rec(root,[[1,0,0],[0,1,0],[0,0,1]],[0,0,0])
    img=Image.new('RGB',(W,H),(150,170,190)); d=ImageDraw.Draw(img)
    # view: camera from front (-Z) rotated by yaw 'view' degrees around Y
    yaw=math.radians({'front':0,'angle':35,'side':80}.get(view,0))
    def proj(p):
        x,y,z=p; xr=x*math.cos(yaw)-z*math.sin(yaw); zr=x*math.sin(yaw)+z*math.cos(yaw)
        return (W/2+xr*scale, (oy or H-40)+y*scale, zr)
    items=[]
    for wp,col,fn in quads:
        pp=[proj(p) for p in wp]
        depth=sum(p[2] for p in pp)/4
        shade={'north':1.0,'up':1.15,'west':0.8,'east':0.8,'down':0.6,'south':0.7}[fn]
        items.append((depth,[(p[0],p[1]) for p in pp],tuple(min(255,int(c*shade)) for c in col[:3])))
    for depth,pts,col in sorted(items,key=lambda i:-i[0]):
        d.polygon(pts,fill=col,outline=tuple(max(0,c-25) for c in col))
    img.save(out)
