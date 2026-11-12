"""Uniqueness relics: one code-model per pathway, generated with modelgen.

Model space: pixels, y DOWN (negative = up), front faces -z, relic centred on the origin, ~16 px tall.
Materials are 'kind:hex' strings: metal, gem, glow, stone, dark, bone, wood, glass, cloth, soil.
gem / glow / glass also paint the emissive map. Parts created with tag=True are exposed to the Java
behaviours (UniquenessBehaviours) by name.
"""
import math
from PIL import Image, ImageDraw
from modelgen import Part, pack, paint, java_parts, base_fill, shade_edges

OUT_TEX = 'D:/Jakob/Programming/NeoForge/LotMCraft/src/main/resources/assets/lotmcraft/textures/entity/uniqueness/'
OUT_JAVA = 'D:/Jakob/Programming/NeoForge/LotMCraft/src/main/java/de/jakob/lotm/entity/client/uniqueness/UniquenessModels.java'
TAU = math.tau
GLOWING = ('gem', 'glow', 'glass')


# ------------------------------------------------------------------ helpers
def P(parent, name, pivot=(0, 0, 0), rot=(0, 0, 0), tag=False):
    p = parent.child(name, pivot, rot)
    p.tag = tag
    return p


def cbox(part, cx, cy, cz, w, h, d, mat, infl=0.0):
    part.box(cx - w / 2, cy - h / 2, cz - d / 2, w, h, d, mat,
             glow=mat if mat.split(':')[0] in GLOWING else None, inflate=infl)


def ball(part, cx, cy, cz, r, mat):
    """Rounded blob from three crossed boxes."""
    cbox(part, cx, cy, cz, 2 * r, 2 * r * 0.72, 2 * r * 0.72, mat)
    cbox(part, cx, cy, cz, 2 * r * 0.72, 2 * r, 2 * r * 0.72, mat)
    cbox(part, cx, cy, cz, 2 * r * 0.72, 2 * r * 0.72, 2 * r, mat)


def ring_y(parent, name, r, n, seg, mat, y=0, tag=False, offset=0.0):
    rp = P(parent, name, (0, y, 0), tag=tag)
    for i in range(n):
        s = P(rp, f'{name}_{i}', (0, 0, 0), (0, TAU * i / n + offset, 0))
        cbox(s, r, 0, 0, seg[0], seg[1], seg[2], mat)
    return rp


def ring_z(parent, name, r, n, seg, mat, pivot=(0, 0, 0), rot=(0, 0, 0), tag=False, offset=0.0, arc=TAU):
    rp = P(parent, name, pivot, rot, tag=tag)
    for i in range(n):
        s = P(rp, f'{name}_{i}', (0, 0, 0), (0, 0, offset + arc * i / n))
        cbox(s, r, 0, 0, seg[0], seg[1], seg[2], mat)
    return rp


MODELS = {}


def model(name):
    def deco(fn):
        root = Part('root'); root.tag = False
        fn(root)
        MODELS[name] = root
        return fn
    return deco


# ------------------------------------------------------------------ the relics
@model('fool')                       # a translucent mask marked with the symbol of the Fool
def fool(r):
    MASK = 'glass:e9e4ff'; RIM = 'glass:c8bfff'; SIGIL = 'glow:b48cff'
    m = P(r, 'mask', tag=True)
    cbox(m, 0, -5.5, 0, 7, 2, 1.5, MASK)                  # brow
    cbox(m, -3.5, -3.5, 0, 2, 2, 1.5, MASK); cbox(m, 3.5, -3.5, 0, 2, 2, 1.5, MASK)   # temples (eye holes between)
    cbox(m, 0, -3.5, 0, 1.6, 2, 1.5, MASK)                # bridge
    cbox(m, 0, -1, 0, 9, 3, 1.5, MASK)                    # cheeks
    cbox(m, 0, -1.5, -1, 1.6, 3, 1, RIM)                  # nose ridge
    cbox(m, 0, 2, 0, 7, 3, 1.5, MASK)                     # mouth / chin
    cbox(m, 0, 4.2, 0, 4, 1.4, 1.5, MASK)
    cbox(m, 0, 1.6, -0.8, 3, 0.6, 0.6, 'dark:1a1030')     # thin mouth
    for x in (-4.6, 4.6):
        cbox(m, x, -2, 0.3, 0.6, 6, 1.2, RIM)              # side rims
    # the Fool's symbol on the forehead: an eye above a crooked crown of three points
    cbox(m, 0, -7.2, -0.8, 3, 1, 0.6, SIGIL)
    cbox(m, 0, -7.2, -1.1, 1, 1, 0.6, 'glow:ffffff')
    for x in (-1.5, 0, 1.5):
        cbox(m, x, -8.6, -0.8, 0.6, 1.2 if x else 1.8, 0.6, SIGIL)


@model('door')                       # a pair of eyeballs made of pure starlight
def door(r):
    STAR = 'glow:dcfbff'; IRIS = 'gem:63fffa'; PUPIL = 'glow:ffffff'; DUST = 'glow:9ff8ff'
    pair = P(r, 'pair', tag=True)
    for side, nm in ((-1, 'eye_l'), (1, 'eye_r')):
        e = P(pair, nm, (3.6 * side, 0, 0), tag=True)
        ball(e, 0, 0, 0, 2.8, STAR)
        cbox(e, 0, 0, -2.6, 2.6, 2.6, 0.6, IRIS)
        cbox(e, 0, 0, -2.9, 1, 1, 0.4, PUPIL)
        for k, (x, y) in enumerate([(1.6, -1.8), (-1.9, 1.2), (0.6, 2.2), (-1.2, -2.1)]):
            cbox(e, x, y, -1.4 + k * 0.6, 0.5, 0.5, 0.5, DUST)
    motes = ring_y(r, 'motes', 6.5, 8, (0.5, 0.5, 0.5), DUST, tag=True)


@model('error')                      # a crystal monocle
def error(r):
    CRYSTAL = 'gem:7fb6ff'; LENS = 'glass:cde4ff'; CHAIN = 'metal:a8b8d8'; FACET = 'glow:e4f0ff'
    mono = P(r, 'monocle', (0, -6, 0), tag=True)          # pivot at the top of the chain
    ring_z(mono, 'lens_ring', 4.2, 16, (1.2, 1.9, 1.4), CRYSTAL, pivot=(0, 7, 0))
    lens = P(mono, 'lens', (0, 7, 0), tag=True)
    cbox(lens, 0, 0, 0, 6, 6, 0.5, LENS); cbox(lens, 0, 0, 0, 7, 4, 0.5, LENS); cbox(lens, 0, 0, 0, 4, 7, 0.5, LENS)
    cbox(lens, -1.5, -1.5, -0.4, 1.5, 0.5, 0.3, FACET)
    for i in range(4):
        cbox(mono, 0, 0.6 + i * 0.75, 0, 0.6, 0.7, 0.6, CHAIN)
    cbox(mono, 0, -0.5, 0, 1.4, 1.2, 1.4, CRYSTAL)


@model('visionary')                  # a greyish-white fusion of brain and mind
def visionary(r):
    BRAIN = 'bone:d9d8d4'; FOLD = 'stone:b7b5b0'; MIND = 'glass:eaf6ff'; SPARK = 'glow:f4fbff'
    b = P(r, 'brain', tag=True)
    for side in (-1, 1):
        ball(b, 2.2 * side, -0.5, 0, 3.2, BRAIN)
        for k in range(3):
            cbox(b, (1.2 + k * 1.2) * side, -3.4, -1 + k, 0.6, 0.8, 4, FOLD)
    cbox(b, 0, -0.5, 0, 0.6, 6, 6.5, FOLD)                 # fissure
    ball(b, 0, 3, 1, 1.8, BRAIN)                          # stem
    cbox(b, 0, 5, 1, 1.2, 2.5, 1.2, BRAIN)
    mind = P(r, 'mind', tag=True)
    ball(mind, 0, -0.5, 0, 5.6, MIND)
    for i in range(8):
        a = TAU * i / 8
        cbox(P(mind, f'spark_{i}', (math.cos(a) * 6, -0.5 + math.sin(a * 2) * 2, math.sin(a) * 6), tag=True), 0, 0, 0, 0.6, 0.6, 0.6, SPARK)


@model('hanged_man')                 # a dense shadow
def hanged_man(r):
    SHADOW = 'dark:07050a'; DEEP = 'dark:120a14'; EYES = 'glow:8a0a0a'
    core = P(r, 'shadow', tag=True)
    ball(core, 0, 0, 0, 4.2, SHADOW)
    for i, (x, y, z, s) in enumerate([(3, -2, 1, 2.4), (-3, -1.5, -1, 2.6), (1, 3, -2, 2.2), (-2, 2.5, 2, 2.0), (0, -4, 0, 2.2)]):
        ball(P(core, f'blob_{i}', (x, y, z), tag=True), 0, 0, 0, s, DEEP)
    for i in range(6):
        a = TAU * i / 6
        t = P(core, f'tendril_{i}', (math.cos(a) * 3, 3, math.sin(a) * 3), tag=True)
        for k in range(4):
            cbox(t, 0, 1 + k * 1.6, 0, 1.2 - k * 0.2, 1.8, 1.2 - k * 0.2, SHADOW)
    cbox(core, -1.2, -0.8, -4, 0.6, 0.4, 0.4, EYES); cbox(core, 1.2, -0.8, -4, 0.6, 0.4, 0.4, EYES)


@model('sun')                        # a radiant, miniature golden sun
def sun(r):
    SURFACE = 'glow:ffcf4a'; HOT = 'glow:fff4c8'; FLARE = 'gem:ffad33'
    s = P(r, 'sun', tag=True)
    ball(s, 0, 0, 0, 4.4, SURFACE)
    ball(s, 0, 0, 0, 3.6, HOT)
    corona = P(r, 'corona', tag=True)
    for plane in range(3):                                   # rays in three planes so it radiates in 3D
        for i in range(8):
            a = TAU * i / 8 + plane * 0.4
            ray = P(corona, f'ray_{plane}_{i}', (0, 0, 0), ((0, math.pi / 2, 0)[plane], (0, 0, math.pi / 2)[plane] + (0, 0.6, 0)[plane], a), tag=True)
            L = 2.8 if i % 2 else 1.8
            cbox(ray, 4.6 + L / 2, 0, 0, L, 0.8, 0.8, FLARE)
    ring_y(r, 'prominence', 5.6, 10, (0.8, 0.8, 1.6), HOT, tag=True)


@model('tyrant')                     # a raging storm wreathed in lightning
def tyrant(r):
    CLOUD = 'stone:4a5568'; CLOUD_D = 'stone:2f3747'; RAIN = 'glass:9fc4ff'; BOLT = 'glow:e6f6ff'
    for k, (y, rad, n) in enumerate([(-3, 5.5, 9), (-1, 6.5, 11), (1, 5, 9), (3, 3.2, 7), (5, 1.8, 5)]):
        ring_y(r, f'cloud_{k}', rad, n, (2.6, 2.2, 3), CLOUD if k % 2 else CLOUD_D, y=y, tag=True, offset=k * 0.4)
    eye = P(r, 'eye_wall', tag=True)
    ball(eye, 0, -2, 0, 3, CLOUD_D)
    for i in range(3):
        bolt = P(r, f'bolt_{i}', (0, 0, 0), (0, TAU * i / 3, 0), tag=True)
        x = 5.5
        for k, (dx, dy) in enumerate([(0, -4), (1, -2), (-0.5, 0), (1, 2), (0, 4)]):
            cbox(bolt, x + dx, dy, 0, 0.7, 2.2, 0.7, BOLT)
    for i in range(6):
        a = TAU * i / 6
        cbox(P(r, f'rain_{i}', (math.cos(a) * 3, 6, math.sin(a) * 3), tag=True), 0, 0, 0, 0.3, 1.5, 0.3, RAIN)


@model('white_tower')                # a white tower made of illusory books
def white_tower(r):
    BOOK = 'glass:f4f6ff'; SPINE = 'glass:d0d8ff'; PAGE = 'glow:fffbe8'; TOP = 'glow:8cadff'
    for k in range(6):
        y = 6 - k * 2.3
        w = 8 - k * 0.8
        floor = P(r, f'floor_{k}', (0, y, 0), (0, k * 0.5, 0), tag=True)
        cbox(floor, 0, 0, 0, w, 1.6, w * 0.75, BOOK)
        cbox(floor, 0, 0, -w * 0.375, w, 1.6, 0.4, SPINE)
        cbox(floor, 0.4, 0, 0, w - 0.6, 1.0, w * 0.75 - 0.4, PAGE)
    cbox(r, 0, -8.2, 0, 1.4, 2.5, 1.4, TOP)
    for i in range(4):
        a = TAU * i / 4 + 0.4
        page = P(r, f'page_{i}', (math.cos(a) * 6.5, -2 + i, math.sin(a) * 6.5), tag=True)
        cbox(page, 0, 0, 0, 2, 0.2, 1.4, PAGE)


@model('darkness')                   # a black, night-like scythe
def darkness(r):
    SHAFT = 'dark:0b0814'; BLADE = 'dark:05040a'; EDGE = 'glow:6a4cff'; STAR = 'glow:e9e2ff'
    s = P(r, 'scythe', (0, 0, 0), (0, 0, 0.35), tag=True)
    cbox(s, 0, 2, 0, 1.2, 17, 1.2, SHAFT)
    cbox(s, 0, 10.8, 0, 1.8, 1, 1.8, EDGE)
    # curved blade: an arc around a centre left of the shaft, starting at the shaft's top and sweeping left/down
    R = 8.85
    blade = P(s, 'blade', (-6, 0, 0))
    n = 10
    for i in range(n):
        th0 = math.radians(-47) - math.radians(105) * i / n
        th1 = math.radians(-47) - math.radians(105) * (i + 1) / n
        mid = (th0 + th1) / 2
        L = 2 * R * math.sin(abs(th1 - th0) / 2) + 0.4
        w = 2.6 - 2.0 * i / (n - 1)
        seg = P(blade, f'blade_{i}', (0, 0, 0), (0, 0, mid))
        cbox(seg, R - w / 2, 0, 0, w, L, 0.5, BLADE)
        cbox(seg, R - w - 0.15, 0, 0, 0.35, L, 0.55, EDGE)     # glowing inner edge
    for k, (x, y) in enumerate([(-4, -7), (-7, -4.5), (-2, -5.5), (-6, -7.5)]):
        cbox(s, x, y, -0.5, 0.4, 0.4, 0.4, STAR)


@model('death')                      # an illusory book formed of coiled feathered serpents
def death(r):
    COVER = 'glass:9bb48a'; PAGES = 'glass:e7f2df'; SERPENT = 'gem:5a8f4a'; FEATHER = 'glass:cfe8c0'; EYE = 'glow:d8ffb0'
    book = P(r, 'book', tag=True)
    cbox(book, 0, 0, 0, 1.2, 9, 1.2, COVER)               # spine
    for side, nm in ((-1, 'cover_l'), (1, 'cover_r')):
        c = P(book, nm, (0, 0, 0), (0, 0.5 * side, 0), tag=True)
        cbox(c, 3.5 * side, 0, 0, 7, 9, 0.6, COVER)
        cbox(c, 3.3 * side, 0, 0.5 * -side * 0 + 0.6, 6.4, 8.2, 0.6, PAGES)
    coil = P(r, 'serpents', tag=True)
    for s in range(2):
        for i in range(16):
            a = TAU * i / 12 + s * math.pi
            x, z, y = math.cos(a) * (5.2 - i * 0.12), math.sin(a) * (5.2 - i * 0.12), -6 + i * 0.85
            cbox(coil, x, y, z, 1.4, 1.4, 1.4, SERPENT)
            if i % 3 == 1:
                cbox(coil, x * 1.15, y, z * 1.15, 0.4, 1.6, 1.0, FEATHER)
        cbox(coil, math.cos(s * math.pi) * 5.2, -6.8, math.sin(s * math.pi) * 5.2, 1.8, 1.4, 1.8, SERPENT)
        cbox(coil, math.cos(s * math.pi) * 5.2, -7.0, math.sin(s * math.pi) * 5.2 - 0.9, 0.4, 0.4, 0.4, EYE)


@model('twilight_giant')             # an exaggerated longsword glowing orange-red with twilight
def twilight_giant(r):
    STEEL = 'metal:8a5a40'; GLOW = 'glow:ff7a3a'; GUARD = 'metal:5a3a2a'; GRIP = 'wood:3a2418'; GEM = 'gem:ffb347'
    s = P(r, 'sword', tag=True)
    cbox(s, 0, 2.5, 0, 3, 15, 0.9, STEEL)                  # broad blade (point down)
    cbox(s, 0, 2.5, -0.5, 1, 14, 0.3, GLOW)                # glowing fuller
    cbox(s, 0, 2.5, 0.5, 1, 14, 0.3, GLOW)
    cbox(s, 0, 10.5, 0, 1.8, 1.5, 0.9, STEEL); cbox(s, 0, 11.6, 0, 0.8, 1, 0.9, STEEL)   # tip
    for x in (-1.6, 1.6):
        cbox(s, x, 2.5, 0, 0.4, 15, 1.0, GLOW)             # glowing edges
    cbox(s, 0, -5.5, 0, 9, 1.4, 1.6, GUARD)                # crossguard
    cbox(s, -4.8, -6, 0, 1.2, 2.2, 1.6, GUARD); cbox(s, 4.8, -6, 0, 1.2, 2.2, 1.6, GUARD)
    cbox(s, 0, -5.5, -0.9, 1.4, 1.4, 0.4, GEM)
    cbox(s, 0, -8.5, 0, 1.3, 4.5, 1.3, GRIP)
    cbox(s, 0, -11.2, 0, 2, 1.6, 2, GUARD)


@model('demoness')                   # a female statue made of white bones
def demoness(r):
    BONE = 'bone:f1ece0'; BONE_D = 'bone:d9d0bc'; EYE = 'glow:e65cff'
    st = P(r, 'statue', tag=True)
    cbox(st, 0, 9, 0, 6, 1, 4, BONE_D)                     # plinth
    for x in (-1, 1):
        cbox(st, x, 5.5, 0, 0.9, 6, 0.9, BONE)              # legs
    cbox(st, 0, 4.8, 0, 3, 1, 2, BONE_D)                    # dress hem of ribs
    cbox(st, 0, 2, 0, 2.8, 1.4, 1.6, BONE)                  # pelvis
    cbox(st, 0, -0.5, 0, 0.6, 4, 0.6, BONE)                 # spine
    for k in range(3):
        cbox(st, 0, -1.8 + k * 1.0, -0.2, 3.2 - k * 0.5, 0.4, 2.0, BONE)   # ribs
    cbox(st, 0, -3, 0, 3.4, 0.6, 1, BONE)                   # shoulders
    for side in (-1, 1):
        arm = P(st, f'arm_{"l" if side < 0 else "r"}', (1.8 * side, -3, 0), (0, 0, -0.25 * side), tag=True)
        cbox(arm, 0, 2, 0, 0.6, 4, 0.6, BONE)
        cbox(arm, 0, 4.4, -0.6, 0.6, 1.4, 1.6, BONE)
    head = P(st, 'head', (0, -3.6, 0), tag=True)
    cbox(head, 0, -1.6, 0, 2.2, 2.6, 2.2, BONE)
    cbox(head, -0.5, -1.8, -1.1, 0.4, 0.4, 0.3, EYE); cbox(head, 0.5, -1.8, -1.1, 0.4, 0.4, 0.3, EYE)
    cbox(head, 0, -1.3, 0.9, 2.4, 3.6, 0.8, BONE_D)         # long hair of bone
    cbox(head, 0, -3.1, 0, 2.6, 0.6, 2.4, BONE_D)


@model('red_priest')                 # a charred, bloodstained banner on an iron-black flagpole
def red_priest(r):
    POLE = 'metal:1c1a1a'; CLOTH = 'cloth:6e0f0c'; CHAR = 'cloth:2a1512'; BLOOD = 'cloth:9e0b0b'; EMBER = 'glow:ff6a1a'
    cbox(r, -3.5, 1, 0, 1, 18, 1, POLE)
    cbox(r, -3.5, -8.5, 0, 1.8, 1.2, 1.8, POLE)
    cbox(r, -3.5, 10, 0, 0.6, 1.4, 0.6, POLE)
    cbox(r, 0.8, -7, 0, 9, 0.6, 0.6, POLE)                  # crossbar
    banner = P(r, 'banner', (-3, -6.5, 0), tag=True)
    prev = banner
    for k in range(5):                                      # hangs in 5 segments that ripple
        seg = P(prev, f'cloth_{k}', (0, 0 if k == 0 else 2.6, 0), tag=True)
        w = 8 - (0.5 if k == 4 else 0)
        cbox(seg, w / 2 + 0.2, 1.3, 0, w, 2.6, 0.4, CLOTH if k % 2 == 0 else BLOOD)
        if k >= 3:
            cbox(seg, 1 + k * 0.9, 2.2, -0.1, 2.4, 0.9, 0.5, CHAR)
            cbox(seg, 5.6, 2.4, -0.1, 1.2, 0.6, 0.5, EMBER)
        prev = seg
    cbox(P(banner, 'emblem', (4.2, 4, -0.3)), 0, 0, 0, 2.2, 2.2, 0.3, 'cloth:1a0505')


@model('hermit')                     # a dull, apathetic, eyelashless ethereal eye
def hermit(r):
    WHITE = 'glass:dcd6ea'; IRIS = 'glass:7c6a96'; PUPIL = 'dark:1a1424'; LID = 'glass:b9b0cc'
    e = P(r, 'eye', tag=True)
    ball(e, 0, 0, 0, 4.2, WHITE)
    look = P(e, 'gaze', tag=True)
    cbox(look, 0, 0, -3.9, 3.4, 3.4, 0.6, IRIS)
    cbox(look, 0, 0, -4.2, 1.4, 1.4, 0.4, PUPIL)
    for side, nm in ((-1, 'lid_top'), (1, 'lid_bottom')):
        lid = P(e, nm, (0, 0, 0), (0.75 * side if side < 0 else 0.9, 0, 0), tag=True)
        cbox(lid, 0, 2.6 * side, -2.4, 8.4, 3.6, 1.8, LID)


@model('paragon')                    # an exceptionally perfect, hazy glow of vast information
def paragon(r):
    CORE = 'glow:fff1d6'; HAZE = 'glass:ffd6a6'; DATA = 'glow:f58e40'; GLYPH = 'glow:fff8ee'
    core = P(r, 'core', tag=True)
    ball(core, 0, 0, 0, 2.6, CORE)
    ball(core, 0, 0, 0, 4.0, HAZE)
    for k, (rad, n, tilt) in enumerate([(6, 10, 0.0), (7.2, 12, 1.1), (5, 8, -0.9)]):
        orbit = P(r, f'orbit_{k}', (0, 0, 0), (tilt, 0, tilt * 0.6), tag=True)
        for i in range(n):
            a = TAU * i / n
            cbox(orbit, math.cos(a) * rad, 0, math.sin(a) * rad, 0.9 if i % 3 else 1.4, 0.9 if i % 3 else 0.3, 0.9,
                 DATA if i % 2 else GLYPH)


@model('wheel_of_fortune')           # an ordinary six-sided white die with red pips
def wheel_of_fortune(r):
    WHITE = 'bone:f7f5ef'; PIP = 'gem:c8141e'
    d = P(r, 'die', tag=True)
    cbox(d, 0, 0, 0, 8, 8, 8, WHITE)
    cbox(d, 0, 0, 0, 8.6, 7.2, 7.2, WHITE); cbox(d, 0, 0, 0, 7.2, 8.6, 7.2, WHITE); cbox(d, 0, 0, 0, 7.2, 7.2, 8.6, WHITE)
    o = 4.35
    faces = {  # pip layouts on a 3x3 grid (-1..1)
        1: [(0, 0)], 2: [(-1, -1), (1, 1)], 3: [(-1, -1), (0, 0), (1, 1)], 4: [(-1, -1), (1, -1), (-1, 1), (1, 1)],
        5: [(-1, -1), (1, -1), (0, 0), (-1, 1), (1, 1)], 6: [(-1, -1), (-1, 0), (-1, 1), (1, -1), (1, 0), (1, 1)]}
    # opposite faces sum to 7: front 1 / back 6, top 2 / bottom 5, left 3 / right 4
    place = {1: ('z', -1), 6: ('z', 1), 2: ('y', -1), 5: ('y', 1), 3: ('x', -1), 4: ('x', 1)}
    for n, pips in faces.items():
        axis, sgn = place[n]
        for u, v in pips:
            a, b = u * 2.2, v * 2.2
            if axis == 'z': cbox(d, a, b, sgn * o, 1.4, 1.4, 0.3, PIP)
            if axis == 'y': cbox(d, a, sgn * o, b, 1.4, 0.3, 1.4, PIP)
            if axis == 'x': cbox(d, sgn * o, a, b, 0.3, 1.4, 1.4, PIP)


@model('mother')                     # brown soil sprouting grass, grains, trees, mushrooms and reproductive organs
def mother(r):
    SOIL = 'soil:5b3a22'; SOIL_D = 'soil:43291a'; GRASS = 'cloth:5fae47'; GRAIN = 'cloth:d9b54a'; BARK = 'wood:6b4a2c'
    LEAF = 'cloth:3f8f3a'; CAP = 'cloth:b2382a'; STEM = 'bone:efe6d2'; FLESH = 'gem:e98aa0'; POLLEN = 'glow:fff1a8'
    soil = P(r, 'soil', tag=True)
    ball(soil, 0, 3, 0, 4.6, SOIL)
    cbox(soil, 2, 5, 1, 4, 3, 4, SOIL_D); cbox(soil, -2.5, 5.5, -1, 3, 2.5, 3, SOIL_D)
    tree = P(soil, 'tree', (-1.5, -0.5, 0.5), tag=True)
    cbox(tree, 0, -2.5, 0, 1, 5, 1, BARK)
    ball(tree, 0, -6, 0, 2.2, LEAF)
    for i, (x, z) in enumerate([(2.5, -2), (1, 3), (-3.5, -1.5), (3.5, 1.5)]):
        g = P(soil, f'grass_{i}', (x, -0.5, z), tag=True)
        cbox(g, 0, -1.5, 0, 0.4, 3, 0.4, GRASS); cbox(g, 0.5, -1, 0, 0.4, 2, 0.4, GRASS)
    for i, (x, z) in enumerate([(2.8, 0.2), (-0.5, -3)]):
        w = P(soil, f'grain_{i}', (x, -0.6, z), tag=True)
        cbox(w, 0, -2.5, 0, 0.3, 5, 0.3, GRASS); cbox(w, 0, -5.6, 0, 0.8, 1.8, 0.8, GRAIN)
    for i, (x, z, s) in enumerate([(-3.8, 2, 1.0), (0.8, 3.5, 0.7)]):
        mu = P(soil, f'mushroom_{i}', (x, 0, z), tag=True)
        cbox(mu, 0, -1 * s, 0, 0.6 * s, 2 * s, 0.6 * s, STEM); cbox(mu, 0, -2.3 * s, 0, 2.2 * s, 0.8 * s, 2.2 * s, CAP)
    for i, (x, y, z) in enumerate([(3.6, 2.5, -2.2), (-3.4, 3.5, 2.6), (0.5, 6.5, -2.8)]):
        o = P(soil, f'organ_{i}', (x, y, z), tag=True)
        ball(o, 0, 0, 0, 1.2, FLESH)
        cbox(o, 0, 0, -1.2, 0.5, 0.5, 0.5, POLLEN)


@model('abyss')                      # a dense black abyss with countless layers and no bottom
def abyss(r):
    for k, s in enumerate([11, 9, 7.4, 6, 4.8, 3.7, 2.7, 1.8]):
        layer = P(r, f'layer_{k}', (0, 0, 0), (k * 0.3, k * 0.5, 0), tag=True)
        dark = 'glass:%02x0408' % (4 + k * 3) if k < 7 else 'dark:120306'
        cbox(layer, 0, 0, 0, s, s, s, dark)
        e = s / 2 + 0.05
        rim = 'glass:%02x1010' % (60 + k * 18)
        for x in (-e, e):
            cbox(layer, x, 0, -e, 0.3, s, 0.3, rim)
    cbox(r, 0, 0, 0, 1, 1, 1, 'glow:ff2a2a')


@model('black_emperor')              # a crown inlaid with many dark gems
def black_emperor(r):
    GOLD = 'metal:3a3330'; TRIM = 'metal:7a6a52'; GEM = 'gem:3d2a9c'; GEM2 = 'gem:5a1030'; VELVET = 'cloth:1a1030'
    c = P(r, 'crown', tag=True)
    ring_y(c, 'band', 5.2, 14, (1.2, 3.6, 2.6), GOLD, y=2)
    ring_y(c, 'trim', 5.6, 14, (0.5, 0.6, 2.6), TRIM, y=3.9)
    cbox(c, 0, 1, 0, 8, 2.4, 8, VELVET)
    for i in range(7):
        a = TAU * i / 7
        sp = P(c, f'point_{i}', (math.cos(a) * 5.2, 0, math.sin(a) * 5.2), (0, -a, 0))
        cbox(sp, 0, -1.8, 0, 1.2, 3.6, 1.6, GOLD)
        cbox(sp, 0, -4, 0, 0.8, 1.2, 1.0, GOLD)
        cbox(P(c, f'gem_{i}', (math.cos(a) * 5.9, 2, math.sin(a) * 5.9), (0, -a, 0), tag=True), 0, 0, 0, 1.0, 1.3, 1.3, GEM if i % 2 else GEM2)
    cbox(c, 0, -2.5, 0, 1.4, 1.4, 1.4, GEM)


@model('justiciar')                  # a book bound by thin brass sheets
def justiciar(r):
    LEATHER = 'cloth:4a3524'; BRASS = 'metal:d1a85a'; PAGE = 'glow:fbf1d6'; SEAL = 'gem:fcd99f'
    book = P(r, 'book', tag=True)
    cbox(book, 0, 0, 0, 1.6, 10, 2, LEATHER)
    for side, nm in ((-1, 'cover_l'), (1, 'cover_r')):
        c = P(book, nm, (0, 0, 0), (0, 0.12 * side, 0), tag=True)
        cbox(c, 3.6 * side, 0, 0, 7.2, 10, 0.8, LEATHER)
        cbox(c, 3.6 * side, 0, -0.5, 6.4, 9.2, 0.25, BRASS)           # brass sheet
        for y in (-4, 4):
            cbox(c, 6.6 * side, y, -0.55, 1.2, 1.2, 0.3, BRASS)        # corners
        cbox(c, 3.4 * side, 0, 0.6, 6.4, 9.2, 0.6, PAGE)
    cbox(book, 7.4, 0, 0, 0.6, 2, 2.6, BRASS)                           # clasp
    cbox(book, -3.6, 0, -0.8, 2, 2, 0.3, SEAL)


# ------------------------------------------------------------------ materials
def col(hx):
    return tuple(int(hx[i:i + 2], 16) for i in (0, 2, 4))


def scale(c, k):
    return tuple(max(0, min(255, int(x * k))) for x in c)


def material(spec):
    kind, hx = spec.split(':')
    c = col(hx)

    def fn(face, w, h, rnd):
        if kind == 'metal':
            img = Image.new('RGBA', (w, h)); px = img.load()
            for yy in range(h):
                for xx in range(w):
                    t = (xx + yy * 0.7) / max(1, w + h * 0.7 - 1)
                    k = 0.75 + 0.5 * math.exp(-((t - 0.35) ** 2) / 0.02) + rnd.uniform(-0.04, 0.04)
                    px[xx, yy] = scale(c, k) + (255,)
            return shade_edges(img, 0.65, 1.25)
        if kind in ('stone', 'bone'):
            return shade_edges(base_fill(w, h, rnd, c, 8 if kind == 'stone' else 5), 0.75, 1.1)
        if kind == 'soil':
            img = base_fill(w, h, rnd, c, 14); px = img.load()
            for _ in range((w * h) // 10 + 1):
                px[rnd.randrange(w), rnd.randrange(h)] = scale(c, rnd.choice((0.6, 1.4))) + (255,)
            return shade_edges(img, 0.8, 1.1)
        if kind == 'wood':
            img = base_fill(w, h, rnd, c, 6); d = ImageDraw.Draw(img)
            for xx in range(0, w, 2): d.line([(xx, 0), (xx, h)], fill=scale(c, 0.8) + (255,))
            return shade_edges(img, 0.7, 1.15)
        if kind == 'cloth':
            img = base_fill(w, h, rnd, c, 10); d = ImageDraw.Draw(img)
            if w > 2 and h > 2: d.line([(0, h // 2), (w, h // 2)], fill=scale(c, 0.75) + (255,))
            return shade_edges(img, 0.78, 1.12)
        if kind == 'dark':
            img = base_fill(w, h, rnd, c, 3); px = img.load()
            for _ in range((w * h) // 14 + 1):
                px[rnd.randrange(w), rnd.randrange(h)] = scale(c, 2.6) + (255,)
            return shade_edges(img, 0.8, 1.3)
        if kind == 'gem':
            img = Image.new('RGBA', (w, h)); px = img.load()
            for yy in range(h):
                for xx in range(w):
                    dd = math.hypot((xx + 0.5) / w - 0.4, (yy + 0.5) / h - 0.35)
                    px[xx, yy] = scale(c, 1.35 - dd * 1.2) + (255,)
            return shade_edges(img, 0.6, 1.4)
        if kind == 'glass':
            img = Image.new('RGBA', (w, h)); px = img.load()
            for yy in range(h):
                for xx in range(w):
                    edge = xx in (0, w - 1) or yy in (0, h - 1)
                    px[xx, yy] = scale(c, 1.15 if edge else 0.95) + ((215 if edge else 110),)
            return img
        if kind == 'glow':
            return base_fill(w, h, rnd, c, 10)
        raise ValueError(kind)
    return fn


def emissive(spec):
    kind, hx = spec.split(':')
    c = col(hx)

    def fn(face, w, h, rnd):
        img = Image.new('RGBA', (w, h), (0, 0, 0, 0)); px = img.load()
        for yy in range(h):
            for xx in range(w):
                if kind == 'glow':
                    px[xx, yy] = c + (255,)
                elif kind == 'gem':
                    dd = math.hypot((xx + 0.5) / w - 0.5, (yy + 0.5) / h - 0.5)
                    px[xx, yy] = scale(c, 0.9 - dd) + (255,)
                elif kind == 'glass':
                    edge = xx in (0, w - 1) or yy in (0, h - 1)
                    px[xx, yy] = scale(c, 0.6 if edge else 0.18) + (255,)
        return img
    return fn


class Mats(dict):
    def __init__(self, glow_pass=False):
        super().__init__()
        self.glow_pass = glow_pass

    def __missing__(self, key):
        return emissive(key) if self.glow_pass else material(key)


def paint_both(root, tw, th):
    alb = paint(root, tw, th, Mats(False), seed=4)[0]
    glow = paint(root, tw, th, Mats(True), seed=4)[1]
    return alb, glow


# ------------------------------------------------------------------ java
def tagged(root):
    out = []
    def rec(p, path):
        for c in p.children:
            cp = path + [c.name]
            if getattr(c, 'tag', False):
                out.append((c.name, 'root' + ''.join(f'.getChild("{n}")' for n in cp)))
            rec(c, cp)
    rec(root, [])
    return out


def emit():
    import os
    os.makedirs(OUT_TEX, exist_ok=True)
    methods, layers, regs, cases = [], [], [], []
    for name, root in MODELS.items():
        tw = 128
        th = pack(root, tw)
        alb, glow = paint_both(root, tw, th)
        alb.save(OUT_TEX + f'{name}.png')
        glow.save(OUT_TEX + f'{name}_glow.png')
        methods.append(f'''	public static LayerDefinition {name}() {{
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

{java_parts(root)}

		return LayerDefinition.create(meshdefinition, {tw}, {th});
	}}
''')
        layers.append(f'\t\tLAYERS.put("{name}", new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "uniqueness_{name}"), "main"));')
        regs.append(f'\t\tregister.accept(LAYERS.get("{name}"), UniquenessModels::{name});')
        puts = '\n'.join(f'\t\t\t\tparts.put("{n}", {expr});' for n, expr in tagged(root))
        cases.append(f'\t\t\tcase "{name}" -> {{\n{puts}\n\t\t\t}}')
    java = f'''package de.jakob.lotm.entity.client.uniqueness;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/** Uniqueness relic models. GENERATED by tools/fx/uniq_models.py - edit the script, not this file. */
public final class UniquenessModels {{
	public static final Map<String, ModelLayerLocation> LAYERS = new HashMap<>();

	static {{
{chr(10).join(layers)}
	}}

	private UniquenessModels() {{
	}}

	public static void registerLayers(BiConsumer<ModelLayerLocation, Supplier<LayerDefinition>> register) {{
{chr(10).join(regs)}
	}}

	/** Named parts the behaviours animate. */
	public static Map<String, ModelPart> parts(String pathway, ModelPart root) {{
		Map<String, ModelPart> parts = new HashMap<>();
		switch (pathway) {{
{chr(10).join(cases)}
			default -> {{
			}}
		}}
		return parts;
	}}

{chr(10).join(methods)}}}
'''
    open(OUT_JAVA, 'w', encoding='utf-8').write(java)
    print('models', len(MODELS), list(MODELS))


if __name__ == '__main__':
    emit()
