"""Fire raven: ember-feathered raven, mob model space (y down, feet at y=24, head towards -z)."""
import math, random
from PIL import Image, ImageDraw
from modelgen import *

root = Part('root')
body = root.child('body', (0, 17, 0), (-0.12, 0, 0), field=True)
body.box(-3, -3, -5, 6, 6, 10, 'coal', glow='coal_glow')                 # torso
body.box(-3.5, -2, -6, 7, 5, 4, 'feather', glow='feather_glow')         # chest ruff
body.box(-2, 2.5, -2, 4, 1, 5, 'coal')                                  # belly
legs = body.child('legs', (0, 3, 0))
for x in (-1.5, 0.5):
    legs.box(x, 0, -1, 1, 3, 1, 'beak')
    legs.box(x - 0.5, 2.5, -2, 2, 1, 2, 'beak')

head = body.child('head', (0, -2, -6), (0.12, 0, 0), field=True)
head.box(-2.5, -4, -5, 5, 5, 5, 'coal', glow='eye_glow')
head.box(-3, -4.5, -2, 6, 3, 2, 'feather', glow='feather_glow')         # crest at the back of the head
head.box(-1, -2.5, -9, 2, 2, 4, 'beak')                                 # upper beak
head.box(-0.5, -0.5, -8, 1, 1, 3, 'beak')                               # lower beak
crest = head.child('crest', (0, -4.5, -1), (0.5, 0, 0))
crest.box(-0.5, -4, 0, 1, 4, 3, 'flame', glow='flame_glow')             # flame plume

for side, name in ((1, 'wing_l'), (-1, 'wing_r')):
    w = body.child(name, (3 * side, -2, -2), field=True)
    def bx(part, x0, y0, z0, ww, h, d, mat, glow=None):
        if side < 0: x0 = -(x0 + ww)
        part.box(x0, y0, z0, ww, h, d, mat, glow=glow)
    bx(w, 0, -0.5, -1, 8, 1, 8, 'feather', 'feather_glow')
    bx(w, 0, -1, -1, 6, 1, 3, 'coal')                                   # leading edge
    outer = w.child(name + '_tip', (8 * side, 0, 0), field=True)
    bx(outer, 0, -0.5, -1, 7, 1, 7, 'feather', 'feather_glow')
    for k, ang in enumerate((-0.25, 0.05, 0.35)):
        f = outer.child(f'{name}_p{k}', (6 * side, 0, 1 + k * 2), (0, ang * side, 0))
        bx(f, 0, -0.5, -1, 7, 1, 2, 'feather', 'feather_glow')

tail = body.child('tail', (0, -1, 5), (-0.3, 0, 0), field=True)
for k, ang in enumerate((-0.38, -0.13, 0.13, 0.38)):
    f = tail.child(f'tail_{k}', (0, 0, 0), (0, ang, 0))
    f.box(-1, -0.5, 0, 2, 1, 9, 'feather', glow='feather_glow')

TEX_W = 64
TEX_H = pack(root, TEX_W)


def coal(face, w, h, rnd):
    img = base_fill(w, h, rnd, (34, 22, 22), 6)
    d = ImageDraw.Draw(img)
    for _ in range(max(1, w * h // 25)):
        x, y = rnd.randrange(w), rnd.randrange(h)
        d.line([(x, y), (x + rnd.randint(-2, 2), y + rnd.randint(-2, 2))], fill=(150, 40, 10, 255))
    return shade_edges(img, 0.7, 1.15)


def coal_glow(face, w, h, rnd):
    img = Image.new('RGBA', (w, h), (0, 0, 0, 0)); d = ImageDraw.Draw(img)
    r2 = random.Random(w * 7 + h * 13 + len(face))
    for _ in range(max(1, w * h // 25)):
        x, y = r2.randrange(w), r2.randrange(h)
        d.line([(x, y), (x + r2.randint(-2, 2), y + r2.randint(-2, 2))], fill=(255, 120, 30, 255))
    return img


def feather(face, w, h, rnd):
    img = Image.new('RGBA', (w, h)); px = img.load()
    for yy in range(h):
        for xx in range(w):
            t = (xx / max(1, w - 1) + yy / max(1, h - 1)) / 2
            n = rnd.randint(-6, 6)
            px[xx, yy] = (int(46 + 120 * t) + n, int(18 + 22 * t) + n // 2, 16 + n // 3, 255)
    for xx in range(0, w, 2):
        for yy in range(h):
            r, g, b, a = px[xx, yy]; px[xx, yy] = (int(r * 0.8), int(g * 0.8), int(b * 0.8), a)
    return shade_edges(img, 0.75, 1.1)


def feather_glow(face, w, h, rnd):
    img = Image.new('RGBA', (w, h), (0, 0, 0, 0)); px = img.load()
    for yy in range(h):
        for xx in range(w):
            t = (xx / max(1, w - 1) + yy / max(1, h - 1)) / 2
            edge = xx == w - 1 or yy == h - 1
            if edge or (t > 0.7 and (xx + yy) % 3 == 0):
                k = 0.55 + 0.45 * t
                px[xx, yy] = (255, int(150 * k + 60), int(40 * k), 255)
    return img


def beak(face, w, h, rnd):
    return shade_edges(base_fill(w, h, rnd, (48, 44, 46), 5), 0.7, 1.25)


def eye_glow(face, w, h, rnd):
    img = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    if face in ('east', 'west') and w >= 4 and h >= 4:
        ImageDraw.Draw(img).rectangle([1, 1, 2, 2], fill=(255, 230, 90, 255))
    return img


def flame(face, w, h, rnd):
    return base_fill(w, h, rnd, (255, 170, 60), 10)


def flame_glow(face, w, h, rnd):
    img = Image.new('RGBA', (w, h)); px = img.load()
    for yy in range(h):
        for xx in range(w):
            t = yy / max(1, h - 1)
            px[xx, yy] = (255, int(230 - 120 * t), int(120 - 100 * t), 255)
    return img


MATS = {'coal': coal, 'coal_glow': coal_glow, 'feather': feather, 'feather_glow': feather_glow, 'beak': beak,
        'eye_glow': eye_glow, 'flame': flame, 'flame_glow': flame_glow}

if __name__ == '__main__':
    OUT = 'D:/Jakob/Programming/NeoForge/LotMCraft/src/main/resources/assets/lotmcraft/textures/entity/fire_raven/'
    alb, emi = paint(root, TEX_W, TEX_H, MATS, seed=5)
    alb.save(OUT + 'fire_raven_v2.png')
    emi.save(OUT + 'fire_raven_v2_glow.png')
    decl, init = java_fields(root)
    open('raven_parts.txt', 'w').write(java_parts(root))
    open('raven_fields.txt', 'w').write(decl + '\n----\n' + init)
    print('tex', TEX_W, TEX_H)
