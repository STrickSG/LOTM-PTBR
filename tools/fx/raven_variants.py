"""Paints a fire raven texture set (albedo + ember glow) per PriestFlameVariants colour."""
import random
from PIL import Image, ImageDraw
from modelgen import paint, base_fill, shade_edges
import raven_model as rm

OUT = 'D:/Jakob/Programming/NeoForge/LotMCraft/src/main/resources/assets/lotmcraft/textures/entity/fire_raven/'
VARIANTS = {
    'default': ('be2812', 'fc8c1a', 'fff8b4'), 'crimson': ('be2812', 'fc8c1a', 'fff8b4'),
    'whitish_red': ('e0a09f', 'f2c3ba', 'fdf9ed'), 'white': ('a88887', 'd6b5a9', 'faf8e8'),
    'whitish_blue': ('6a8fbe', '97b8e4', 'f5f8f6'), 'azure': ('005574', '0090c3', '88d0ff'),
    'azure_violent': ('7741ca', 'b68fd9', 'f7f5ed'), 'violent': ('550071', '9000be', 'cf73ff'),
    'dark': ('210005', '3e0010', '5d001c'),
}


def rgb(h): return tuple(int(h[k:k + 2], 16) for k in (0, 2, 4))


def scale(c, k): return tuple(max(0, min(255, int(x * k))) for x in c)


def mats(v):
    d, m, h = (rgb(x) for x in VARIANTS[v])
    dark = v == 'dark'
    body = scale(d, 0.28) if not dark else (14, 4, 6)
    glow_hot = h if not dark else (200, 20, 50)
    glow_mid = m if not dark else (140, 0, 30)

    def coal(face, w, hh, rnd):
        img = base_fill(w, hh, rnd, body, 5)
        dr = ImageDraw.Draw(img)
        for _ in range(max(1, w * hh // 25)):
            x, y = rnd.randrange(w), rnd.randrange(hh)
            dr.line([(x, y), (x + rnd.randint(-2, 2), y + rnd.randint(-2, 2))], fill=scale(d, 0.7) + (255,))
        return shade_edges(img, 0.7, 1.15)

    def coal_glow(face, w, hh, rnd):
        img = Image.new('RGBA', (w, hh), (0, 0, 0, 0)); dr = ImageDraw.Draw(img)
        r2 = random.Random(w * 7 + hh * 13 + len(face))
        for _ in range(max(1, w * hh // 25)):
            x, y = r2.randrange(w), r2.randrange(hh)
            dr.line([(x, y), (x + r2.randint(-2, 2), y + r2.randint(-2, 2))], fill=glow_mid + (255,))
        return img

    def feather(face, w, hh, rnd):
        img = Image.new('RGBA', (w, hh)); px = img.load()
        for yy in range(hh):
            for xx in range(w):
                t = (xx / max(1, w - 1) + yy / max(1, hh - 1)) / 2
                n = rnd.randint(-6, 6)
                c = tuple(int(body[i] + (d[i] - body[i]) * t) + n for i in range(3))
                px[xx, yy] = tuple(max(0, min(255, x)) for x in c) + (255,)
        for xx in range(0, w, 2):
            for yy in range(hh):
                r, g, b, a = px[xx, yy]; px[xx, yy] = (int(r * 0.8), int(g * 0.8), int(b * 0.8), a)
        return shade_edges(img, 0.75, 1.1)

    def feather_glow(face, w, hh, rnd):
        img = Image.new('RGBA', (w, hh), (0, 0, 0, 0)); px = img.load()
        for yy in range(hh):
            for xx in range(w):
                t = (xx / max(1, w - 1) + yy / max(1, hh - 1)) / 2
                edge = xx == w - 1 or yy == hh - 1
                if edge or (t > 0.7 and (xx + yy) % 3 == 0):
                    c = tuple(int(glow_mid[i] + (glow_hot[i] - glow_mid[i]) * t) for i in range(3))
                    px[xx, yy] = c + (255,)
        return img

    def eye_glow(face, w, hh, rnd):
        img = Image.new('RGBA', (w, hh), (0, 0, 0, 0))
        if face in ('east', 'west') and w >= 4 and hh >= 4:
            ImageDraw.Draw(img).rectangle([1, 1, 2, 2], fill=glow_hot + (255,))
        return img

    def flame(face, w, hh, rnd):
        return base_fill(w, hh, rnd, m if not dark else (60, 0, 15), 10)

    def flame_glow(face, w, hh, rnd):
        img = Image.new('RGBA', (w, hh)); px = img.load()
        for yy in range(hh):
            for xx in range(w):
                t = yy / max(1, hh - 1)
                px[xx, yy] = tuple(int(glow_hot[i] + (glow_mid[i] - glow_hot[i]) * t) for i in range(3)) + (255,)
        return img

    return {'coal': coal, 'coal_glow': coal_glow, 'feather': feather, 'feather_glow': feather_glow,
            'beak': rm.beak, 'eye_glow': eye_glow, 'flame': flame, 'flame_glow': flame_glow}


for v in VARIANTS:
    alb, emi = paint(rm.root, rm.TEX_W, rm.TEX_H, mats(v), seed=5)
    alb.save(OUT + f'fire_raven_{v}.png')
    emi.save(OUT + f'fire_raven_{v}_glow.png')
print('ok', len(VARIANTS))
