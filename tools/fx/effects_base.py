from fxlib import *

GOLD = hexc('ffc94a'); AMBER = hexc('ff9a2e'); PALE_GOLD = hexc('fff1c4'); WHITE = (1, 1, 1)
SUN = hexc('ffd76a'); HEAL = hexc('b8ffb0'); TEAL = hexc('4fffd8')
ICE = hexc('9fe4ff'); ICE_DEEP = hexc('3f9cff'); FROST = hexc('e6f8ff')
FIRE = hexc('ff7a1f'); FIRE_HOT = hexc('ffd27a'); EMBER = hexc('ff4a10'); LAVA = hexc('ff3c00')
SMOKE = hexc('2a2522'); ASH = hexc('5a524c')
CRIMSON = hexc('c8143c'); BLOOD = hexc('6a0018'); DUSK = hexc('3a0a2a')
PINK = hexc('ffb3e6'); LAVENDER = hexc('d8b8ff')
SEA = hexc('7fd8ff'); STORM = hexc('d9f3ff')
SOUL = hexc('6dffd2'); SOUL_DEEP = hexc('0f5a4a'); BONE = hexc('e8e2cc')
STAR = hexc('c9e9ff'); DOOR = hexc('63fffa'); VOIDC = hexc('1a1240')

WHITE_KEYS = [(0, WHITE), (1, WHITE)]


def fade_rgb(c0, c1):
    return [(0, c0), (1, c1)]


