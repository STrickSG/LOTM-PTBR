import math, random
from PIL import Image, ImageDraw, ImageFilter
from modelgen import *

R = 27.08          # inner radius of the pointed arch
C = 2.08           # arc centre offset from the middle
SPRING = -44       # springline (model y, up is negative)
THICK = 9


def arc_x(y):
    """|x| of the inner arch edge at model height y (y < SPRING)."""
    dy = y - SPRING
    return -(C - math.sqrt(max(0.0, R * R - dy * dy)))


root = Part('root')

# ---------------------------------------------------------------- plinth
plinth = root.child('plinth', field=True)
plinth.box(-48, -3, -15, 96, 3, 30, 'stone_dark')
plinth.box(-42, -5, -11, 84, 2, 22, 'stone')
plinth.box(-26, -6, -12, 52, 1, 6, 'bone')                 # threshold edge of bone


# ---------------------------------------------------------------- pillars
def pillar(name, side):
    p = root.child(name, field=True)
    cx = -32 * side
    def bx(x0, y0, z0, w, h, d, mat, **k):
        # x0 is given for the left pillar; mirror for the right one
        if side < 0:
            x0 = -(x0 + w)
        p.box(x0, y0, z0, w, h, d, mat, **k)
    bx(-40, -13, -10, 16, 8, 20, 'stone')                     # base
    bx(-41, -15, -11, 18, 2, 22, 'stone_dark')
    bx(-38, -54, -8, 12, 39, 16, 'stone')                     # shaft
    bx(-34, -51, -9, 4, 33, 1, 'rune', glow='rune_glow')      # rune channel
    bx(-39, -54, -9, 2, 39, 2, 'bone')                        # bone ribs on the corners
    bx(-27, -54, -9, 2, 39, 2, 'bone')
    bx(-39, -54, 7, 2, 39, 2, 'bone')
    bx(-27, -54, 7, 2, 39, 2, 'bone')
    for k in range(4):                                       # vertebra rings
        bx(-39, -48 + k * 9, -9, 14, 2, 18, 'bone', inflate=0.05)
    bx(-40, -60, -10, 16, 6, 20, 'stone')                     # capital
    bx(-41, -63, -11, 18, 3, 22, 'stone_dark')
    bx(-36, -62, -14, 8, 8, 6, 'skull', glow='skull_glow')    # skull on the capital
    bx(-35, -55, -13, 6, 3, 5, 'bone')                        # its jaw
    # pinnacle with a soul flame
    bx(-36, -73, -6, 8, 10, 12, 'stone')
    bx(-35, -75, -5, 6, 2, 10, 'stone_dark')
    bx(-34, -83, -3, 4, 8, 6, 'stone')
    bx(-33, -88, -2, 2, 5, 4, 'bone')
    fl = p.child(name + '_flame', (cx, -90, 0), field=True)
    fl.box(-1.5, -6, -1.5, 3, 6, 3, 'flame', glow='flame_glow', inflate=0.2)
    return p


pillar('pillar_l', 1)
pillar('pillar_r', -1)

# ---------------------------------------------------------------- arch
arch = root.child('arch', field=True)
N = 7
phi_max = math.acos(C / R)
for side in (1, -1):
    centre = (C * side, SPRING, 0)
    for i in range(N):
        a0, a1 = phi_max * i / N, phi_max * (i + 1) / N
        mid = (a0 + a1) / 2
        chord = 2 * (R + THICK) * math.sin((a1 - a0) / 2) + 1.2
        L = int(math.ceil(chord))
        rot = mid if side == 1 else -mid
        seg = arch.child(f'voussoir_{"l" if side == 1 else "r"}{i}', centre, (0, 0, rot))
        x0 = -(R + THICK) if side == 1 else R
        seg.box(x0, -L / 2, -9, THICK, L, 18, 'stone' if i % 2 == 0 else 'stone_dark')
        # bone inlay along the inner edge
        xi = -R - 1 if side == 1 else R
        seg.box(xi, -L / 2, -10, 1 if False else 2, L, 2, 'bone')
arch.box(-5, -84, -10, 10, 14, 20, 'stone_dark')                 # keystone
arch.box(-3, -82, -11, 6, 9, 1, 'rune', glow='rune_glow')
crest = arch.child('crest', (0, -84, -3), field=True)
crest.box(-7, -12, -8, 14, 12, 13, 'skull', glow='skull_glow')
crest.box(-5, -2, -9, 10, 4, 10, 'bone')                         # jaw
for side in (1, -1):
    horn = crest.child(f'horn_{"l" if side == 1 else "r"}0', (6 * side, -9, -2), (0, 0, 1.15 * side))
    size = [5, 4, 3, 2]
    for k in range(4):
        s = size[k]
        horn.box(-s / 2 if side == -1 else -s / 2, -8, -s / 2, s, 8, s, 'bone')
        horn = horn.child(f'horn_{"l" if side == 1 else "r"}{k + 1}', (0, -8, 0), (0.12, 0, -0.42 * side))

# ---------------------------------------------------------------- void behind the doors
void = root.child('abyss', field=True)
void.box(-25, -44, 3, 50, 39, 1, 'void', glow='void_glow')
y = SPRING
while y > -71:
    top = y - 4
    w = 2 * arc_x(top + 0.5) if top > -71 else 0
    w = int(round(min(w, 2 * arc_x(y))))
    if w <= 0: break
    void.box(-w / 2, top, 3, w, 4, 1, 'void', glow='void_glow')
    y = top


# ---------------------------------------------------------------- doors
def door(name, side):
    hinge = -25 * side
    p = root.child(name, (hinge, 0, 0), field=True)
    def bx(x0, y0, z0, w, h, d, mat, **k):
        if side < 0: x0 = -(x0 + w)
        p.box(x0, y0, z0, w, h, d, mat, **k)
    bx(0, -44, -1, 25, 39, 3, 'iron')
    y = SPRING
    while y > -71:
        top = y - 4
        edge = arc_x(top + 0.5)
        w = int(math.floor(25 - (25 - edge) if False else edge))
        if w <= 0: break
        bx(25 - w, top, -1, w, 4, 3, 'iron')
        y = top
    for yy in (-14, -30):
        bx(1, yy, -2, 23, 2, 1, 'bone')
    bx(22, -42, -2, 2, 36, 1, 'bone')
    bx(9, -42, -3, 7, 7, 2, 'skull', glow='skull_glow')           # boss
    bx(17, -25, -3, 4, 4, 1, 'trim', glow='trim_glow')            # ring knocker
    for yy in (-40, -21, -9):
        for xx in (2, 7, 12, 17):
            bx(xx, yy, -2, 1, 1, 1, 'trim')
    return p


door('door_l', 1)
door('door_r', -1)

# ---------------------------------------------------------------- tentacles
tent = root.child('tentacles', (0, -24, 0), field=True)
spots = [(-14, -14), (14, -16), (-8, 6), (9, 8), (0, -30), (-18, 12), (18, 10)]
for i, (tx, ty) in enumerate(spots):
    yaw = -math.atan2(tx, 16)
    pitch = -0.2 + ty * 0.02
    seg = tent.child(f't{i}_0', (tx, ty, 1), (pitch, yaw, 0), field=True)
    sizes = [6, 5, 5, 4, 3, 3, 2]
    for j, s in enumerate(sizes):
        L = 8 if j < 5 else 6
        seg.box(-s / 2, -s / 2, -L, s, s, L, 'flesh', glow='flesh_glow')
        if j < len(sizes) - 1:
            seg = seg.child(f't{i}_{j + 1}', (0, 0, -L), field=True)

TEX_W = 256
TEX_H = pack(root, TEX_W)


# ---------------------------------------------------------------- materials
def mat_stone(c, cracks=True):
    def fn(face, w, h, rnd):
        img = base_fill(w, h, rnd, c, 9)
        d = ImageDraw.Draw(img)
        if cracks and w * h > 30:
            for _ in range(max(1, (w * h) // 120)):
                x, y = rnd.randrange(w), rnd.randrange(h)
                for _ in range(rnd.randint(3, 8)):
                    nx, ny = x + rnd.randint(-2, 2), y + rnd.randint(0, 2)
                    d.line([(x, y), (nx, ny)], fill=(c[0] - 22, c[1] - 22, c[2] - 20, 255))
                    x, y = nx, ny
            for _ in range(max(1, (w * h) // 90)):   # faint soul moss
                d.point((rnd.randrange(w), rnd.randrange(h)), fill=(50, 92, 84, 255))
        return shade_edges(img, 0.7, 1.12)
    return fn


def bone(face, w, h, rnd):
    img = Image.new('RGBA', (w, h)); px = img.load()
    for yy in range(h):
        for xx in range(w):
            t = yy / max(1, h - 1)
            n = rnd.randint(-8, 8)
            px[xx, yy] = (int(222 - 30 * t) + n, int(212 - 34 * t) + n, int(184 - 40 * t) + n, 255)
    for _ in range(max(0, (w * h) // 60)):
        px[rnd.randrange(w), rnd.randrange(h)] = (150, 138, 112, 255)
    return shade_edges(img, 0.72, 1.08)


def skull(face, w, h, rnd):
    img = bone(face, w, h, rnd)
    if face == 'north' and w >= 6 and h >= 6:
        d = ImageDraw.Draw(img)
        ew = max(1, w // 4); eh = max(1, h // 4)
        ey = h // 3
        d.rectangle([w // 2 - ew - 1, ey, w // 2 - 1, ey + eh], fill=(18, 14, 12, 255))
        d.rectangle([w // 2 + 1, ey, w // 2 + ew + 1 - 1, ey + eh], fill=(18, 14, 12, 255))
        d.rectangle([w // 2 - 1, ey + eh + 1, w // 2, ey + eh + 2], fill=(40, 32, 28, 255))
        for xx in range(1, w - 1, 2):
            d.point((xx, h - 2), fill=(70, 60, 50, 255))
    return img


def skull_glow(face, w, h, rnd):
    img = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    if face == 'north' and w >= 6 and h >= 6:
        d = ImageDraw.Draw(img)
        ew = max(1, w // 4); eh = max(1, h // 4); ey = h // 3
        d.rectangle([w // 2 - ew - 1, ey, w // 2 - 1, ey + eh], fill=(70, 255, 210, 255))
        d.rectangle([w // 2 + 1, ey, w // 2 + ew, ey + eh], fill=(70, 255, 210, 255))
    return img


def iron(face, w, h, rnd):
    img = base_fill(w, h, rnd, (40, 42, 47), 6)
    d = ImageDraw.Draw(img)
    for xx in range(0, w, 6):
        d.line([(xx, 0), (xx, h)], fill=(28, 29, 33, 255))
    for yy in range(0, h, 10):
        d.line([(0, yy), (w, yy)], fill=(56, 58, 64, 255))
    return shade_edges(img, 0.75, 1.2)


def trim(face, w, h, rnd):
    return shade_edges(base_fill(w, h, rnd, (66, 128, 114), 10), 0.7, 1.2)


def trim_glow(face, w, h, rnd):
    img = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    if face == 'north':
        ImageDraw.Draw(img).rectangle([0, 0, w - 1, h - 1], outline=(60, 220, 180, 255))
    return img


GLYPHS = [[(0, 0, 2, 0), (1, 0, 1, 3)], [(0, 0, 0, 3), (0, 1, 2, 2)], [(0, 3, 1, 0), (1, 0, 2, 3)],
          [(0, 0, 2, 3), (2, 0, 0, 3)], [(1, 0, 1, 3), (0, 1, 2, 1), (0, 3, 2, 3)]]


def rune_strokes(w, h, rnd):
    strokes = []
    y = 1
    while y + 4 < h:
        g = rnd.choice(GLYPHS)
        ox = max(0, (w - 3) // 2)
        for x0, y0, x1, y1 in g:
            strokes.append((ox + x0, y + y0, ox + x1, y + y1))
        y += 5
    return strokes


_rune_cache = {}


def rune(face, w, h, rnd):
    img = base_fill(w, h, rnd, (30, 32, 38), 5)
    if face == 'north':
        st = rune_strokes(w, h, random.Random(w * 31 + h))
        d = ImageDraw.Draw(img)
        for s_ in st: d.line(s_, fill=(16, 40, 36, 255))
    return img


def rune_glow(face, w, h, rnd):
    img = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    if face == 'north':
        st = rune_strokes(w, h, random.Random(w * 31 + h))
        d = ImageDraw.Draw(img)
        for s_ in st: d.line(s_, fill=(80, 255, 205, 255))
    return img


def void_(face, w, h, rnd):
    img = Image.new('RGBA', (w, h)); px = img.load()
    for yy in range(h):
        for xx in range(w):
            px[xx, yy] = (4, 7, 9, 255)
    return img


def void_glow(face, w, h, rnd):
    img = Image.new('RGBA', (w, h), (0, 0, 0, 0)); px = img.load()
    if face != 'north': return img
    for yy in range(h):
        for xx in range(w):
            if rnd.random() < 0.035:
                k = rnd.randint(90, 255)
                px[xx, yy] = (int(k * 0.4), k, int(k * 0.85), 255)
            else:
                px[xx, yy] = (0, 18, 16, 255)
    return img


def flesh(face, w, h, rnd):
    img = base_fill(w, h, rnd, (44, 24, 44), 8)
    d = ImageDraw.Draw(img)
    for yy in range(0, h, 3):
        d.line([(0, yy), (w, yy)], fill=(62, 36, 60, 255))
    return shade_edges(img, 0.7, 1.15)


def flesh_glow(face, w, h, rnd):
    img = Image.new('RGBA', (w, h), (0, 0, 0, 0)); px = img.load()
    if face in ('down', 'north', 'south') or rnd.random() < 0.3:
        for yy in range(1, h, 3):
            for xx in range(1 + (yy // 3) % 2, w, 3):
                px[xx, yy] = (50, 200, 170, 255)
    return img


def flame(face, w, h, rnd):
    return base_fill(w, h, rnd, (170, 255, 230), 12)


def flame_glow(face, w, h, rnd):
    img = Image.new('RGBA', (w, h)); px = img.load()
    for yy in range(h):
        for xx in range(w):
            t = yy / max(1, h - 1)
            px[xx, yy] = (int(90 + 120 * t), 255, int(200 + 30 * t), 255)
    return img


MATS = {'stone': mat_stone((58, 62, 68)), 'stone_dark': mat_stone((38, 40, 46)), 'bone': bone, 'skull': skull,
        'skull_glow': skull_glow, 'iron': iron, 'trim': trim, 'trim_glow': trim_glow, 'rune': rune, 'rune_glow': rune_glow,
        'void': void_, 'void_glow': void_glow, 'flesh': flesh, 'flesh_glow': flesh_glow, 'flame': flame, 'flame_glow': flame_glow}

if __name__ == '__main__':
    OUT = 'D:/Jakob/Programming/NeoForge/LotMCraft/src/main/resources/assets/lotmcraft/textures/entity/underworld_gate/'
    alb, emi = paint(root, TEX_W, TEX_H, MATS, seed=11)
    alb.save(OUT + 'underworld_gate_v2.png')
    emi.save(OUT + 'underworld_gate_v2_glow.png')
    decl, init = java_fields(root)
    open('gate_parts.txt', 'w').write(java_parts(root))
    open('gate_fields.txt', 'w').write(decl + '\n----\n' + init)
    print('tex', TEX_W, TEX_H, 'boxes', sum(len(p.boxes) for p in root.walk()))
