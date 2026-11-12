import math, random
from PIL import Image, ImageDraw, ImageFilter
from modelgen import *

HALF = 12          # half width of the opening
SPRING = -28       # springline of the round arch
RAD = HALF         # semicircular arch
TH = 4             # arch ring thickness


def arc_half(y):
    dy = SPRING - y
    return math.sqrt(max(0.0, RAD * RAD - dy * dy))


root = Part('root')

frame = root.child('frame', field=True)
frame.box(-18, -2, -5, 36, 2, 10, 'marble_dark')                       # base slab
frame.box(-16, -3, -4, 32, 1, 8, 'silver')                             # silver threshold
for side in (1, -1):
    x0 = -HALF - 4 if side == 1 else HALF
    frame.box(x0, -28, -3, 4, 25, 6, 'marble')                         # post
    frame.box(x0 - (1 if side == 1 else 0), -6, -4, 5, 3, 8, 'marble_dark')   # plinth
    frame.box(x0 - (1 if side == 1 else 0), -31, -4, 5, 3, 8, 'marble_dark')  # impost
    frame.box(x0 + 1, -26, -3.5, 2, 18, 1, 'inlay', glow='inlay_glow')     # star channel
# arch ring
N = 7
for i in range(N):
    a0, a1 = math.pi * i / N, math.pi * (i + 1) / N
    mid = (a0 + a1) / 2
    L = int(math.ceil(2 * (RAD + TH) * math.sin((a1 - a0) / 2) + 1))
    seg = frame.child(f'ring_{i}', (0, SPRING, 0), (0, 0, mid))
    seg.box(-(RAD + TH), -L / 2, -3, TH, L, 6, 'marble' if i % 2 == 0 else 'marble_light')
    seg.box(-RAD - 0.5, -L / 2, -3.5, 1, L, 1, 'silver')
frame.box(-3, -46, -4, 6, 7, 8, 'marble_light')                         # keystone
frame.box(-1.5, -45, -4.5, 3, 5, 1, 'keyhole', glow='keyhole_glow')
frame.box(-2, -50, -1, 4, 4, 2, 'silver', glow='star_glow')             # star finial
# leaf (hinged on the left post)
leaf = root.child('leaf', (-HALF, 0, 0), field=True)
leaf.box(0, -28, -1, 24, 25, 2, 'wood')
y = SPRING
while y > SPRING - RAD:
    top = y - 3
    w = int(math.floor(2 * arc_half(top + 0.2)))
    if w <= 1: break
    leaf.box(HALF - w / 2, top, -1, w, 3, 2, 'wood')
    y = top
for (x, yy, w, h) in [(3, -25, 7, 9), (14, -25, 7, 9), (3, -13, 7, 8), (14, -13, 7, 8)]:
    leaf.box(x, yy, -1.6, w, h, 1, 'wood_panel')
leaf.box(0.5, -27, -1.8, 1, 23, 1, 'silver')                            # hinge strap
leaf.box(19, -16, -2.5, 2, 3, 2, 'silver', glow='star_glow')            # handle
for (sx, sy) in [(6, -20), (17, -20), (6, -9), (17, -9), (12, -33)]:
    leaf.box(sx - 0.5, sy - 0.5, -2, 1, 1, 1, 'silver', glow='star_glow')

TEX_W = 128
TEX_H = pack(root, TEX_W)


def marble(c):
    def fn(face, w, h, rnd):
        img = base_fill(w, h, rnd, c, 5)
        d = ImageDraw.Draw(img)
        for _ in range(max(1, (w * h) // 50)):
            x, y = rnd.randrange(w), rnd.randrange(h)
            for _ in range(rnd.randint(3, 7)):
                nx, ny = x + rnd.randint(-1, 2), y + rnd.randint(-1, 1)
                d.line([(x, y), (nx, ny)], fill=(c[0] - 26, c[1] - 22, c[2] - 12, 255))
                x, y = nx, ny
        return shade_edges(img, 0.78, 1.06)
    return fn


def silver(face, w, h, rnd):
    img = Image.new('RGBA', (w, h)); px = img.load()
    for yy in range(h):
        for xx in range(w):
            t = (xx + yy) / max(1, w + h - 2)
            k = int(150 + 90 * (1 - abs(t - 0.4) * 1.6)) + rnd.randint(-6, 6)
            px[xx, yy] = (k, min(255, k + 10), min(255, k + 22), 255)
    return img


def wood(face, w, h, rnd):
    img = base_fill(w, h, rnd, (60, 44, 76), 5)          # deep violet-stained wood
    d = ImageDraw.Draw(img)
    for xx in range(0, w, 3):
        d.line([(xx, 0), (xx, h)], fill=(44, 31, 58, 255))
    for _ in range((w * h) // 40):
        d.point((rnd.randrange(w), rnd.randrange(h)), fill=(80, 60, 98, 255))
    return shade_edges(img, 0.75, 1.15)


def wood_panel(face, w, h, rnd):
    img = base_fill(w, h, rnd, (74, 56, 94), 4)
    d = ImageDraw.Draw(img)
    if face == 'north' and w > 3 and h > 3:
        d.rectangle([1, 1, w - 2, h - 2], outline=(150, 170, 195, 255))
    return shade_edges(img, 0.7, 1.2)


def inlay(face, w, h, rnd):
    return base_fill(w, h, rnd, (30, 36, 70), 4)


def inlay_glow(face, w, h, rnd):
    img = Image.new('RGBA', (w, h), (0, 0, 0, 0)); px = img.load()
    if face != 'north': return img
    for yy in range(h):
        for xx in range(w):
            px[xx, yy] = (10, 40, 60, 255)
            if rnd.random() < 0.18:
                px[xx, yy] = (150, 240, 255, 255)
    return img


def keyhole(face, w, h, rnd):
    img = base_fill(w, h, rnd, (20, 20, 34), 3)
    return img


def keyhole_glow(face, w, h, rnd):
    img = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    if face == 'north':
        d = ImageDraw.Draw(img)
        cx = w // 2
        d.point((cx, 1), fill=(110, 255, 250, 255))
        d.line([(cx, 1), (cx, h - 1)], fill=(110, 255, 250, 255))
    return img


def star_glow(face, w, h, rnd):
    img = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    ImageDraw.Draw(img).rectangle([0, 0, w - 1, h - 1], fill=(170, 245, 255, 255))
    return img


MATS = {'marble': marble((214, 216, 226)), 'marble_dark': marble((168, 172, 190)), 'marble_light': marble((234, 236, 244)),
        'silver': silver, 'wood': wood, 'wood_panel': wood_panel, 'inlay': inlay, 'inlay_glow': inlay_glow,
        'keyhole': keyhole, 'keyhole_glow': keyhole_glow, 'star_glow': star_glow}


def portal_texture(path):
    """Tileable deep-space starfield (additive: black = transparent)."""
    S = 128
    rnd = random.Random(5)
    img = Image.new('RGB', (S, S), (0, 0, 0))
    neb = Image.new('RGB', (S, S), (0, 0, 0)); nd = ImageDraw.Draw(neb)
    for _ in range(26):
        x, y, r = rnd.randrange(S), rnd.randrange(S), rnd.randint(10, 30)
        col = rnd.choice([(30, 90, 140), (60, 40, 130), (20, 120, 130)])
        for ox in (-S, 0, S):
            for oy in (-S, 0, S):
                nd.ellipse([x - r + ox, y - r + oy, x + r + ox, y + r + oy], fill=col)
    neb = neb.filter(ImageFilter.GaussianBlur(9))
    img = Image.blend(img, neb, 0.55)
    px = img.load()
    for _ in range(170):
        x, y = rnd.randrange(S), rnd.randrange(S)
        k = rnd.randint(120, 255)
        px[x, y] = (k, k, min(255, k + 20))
        if k > 230:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                px[(x + dx) % S, (y + dy) % S] = (k // 2, k // 2, k // 2 + 20)
    img.save(path)


if __name__ == '__main__':
    OUT = 'D:/Jakob/Programming/NeoForge/LotMCraft/src/main/resources/assets/lotmcraft/textures/entity/travelers_door/'
    alb, emi = paint(root, TEX_W, TEX_H, MATS, seed=3)
    alb.save(OUT + 'travelers_door_v2.png')
    emi.save(OUT + 'travelers_door_v2_glow.png')
    portal_texture(OUT + 'travelers_door_portal.png')
    decl, init = java_fields(root)
    open('door_parts.txt', 'w').write(java_parts(root))
    open('door_fields.txt', 'w').write(decl + '\n----\n' + init)
    print('tex', TEX_W, TEX_H)
