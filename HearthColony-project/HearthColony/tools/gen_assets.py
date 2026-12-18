"""Генератор ресурсов: JSON (модели, blockstates, items, lang, рецепты, пресет мира) + PNG-текстуры.
Только стандартная библиотека. Запуск (необязательно, результат уже лежит в проекте): python tools/gen_assets.py"""
import json, os, struct, zlib, random

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
NS = "hearthcolony"
A = os.path.join(ROOT, "assets", NS)
D = os.path.join(ROOT, "data", NS)

def wj(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)

# ---------- PNG ----------
class Img:
    def __init__(s, w, h): s.w, s.h = w, h; s.p = [[(0, 0, 0, 0)] * w for _ in range(h)]
    def px(s, x, y, c):
        if 0 <= x < s.w and 0 <= y < s.h: s.p[y][x] = c if len(c) == 4 else c + (255,)
    def rect(s, x0, y0, x1, y1, c):
        for y in range(y0, y1):
            for x in range(x0, x1): s.px(x, y, c)
    def save(s, path):
        os.makedirs(os.path.dirname(path), exist_ok=True)
        raw = b"".join(b"\x00" + b"".join(bytes(px) for px in row) for row in s.p)
        def ch(t, d): return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xffffffff)
        open(path, "wb").write(b"\x89PNG\r\n\x1a\n" + ch(b"IHDR", struct.pack(">IIBBBBB", s.w, s.h, 8, 6, 0, 0, 0))
                               + ch(b"IDAT", zlib.compress(raw, 9)) + ch(b"IEND", b""))

def noisy(img, base, amp, seed):
    r = random.Random(seed)
    for y in range(img.h):
        for x in range(img.w):
            k = r.randint(-amp, amp); img.px(x, y, tuple(max(0, min(255, v + k)) for v in base))

def border(img, c):
    for i in range(img.w): img.px(i, 0, c); img.px(i, img.h - 1, c); img.px(0, i, c); img.px(img.w - 1, i, c)

def tex_block():
    m = Img(16, 16); noisy(m, (60, 100, 170), 8, 1); border(m, (30, 50, 100)); m.rect(2, 6, 14, 7, (230, 230, 240)); m.rect(7, 9, 9, 13, (240, 220, 80))
    m.save(f"{A}/textures/block/mailbox.png")
    l = Img(16, 16); noisy(l, (125, 88, 50), 10, 2); border(l, (70, 45, 25))
    for y in range(2, 14, 3): l.rect(1, y, 15, y + 1, (95, 64, 36))
    for i in range(5): l.px(6 + i, 4 + i, (190, 190, 200)); l.px(10 - i + 1, 4 + i, (190, 190, 200))
    l.rect(5, 3, 9, 6, (200, 200, 210)); l.save(f"{A}/textures/block/lumberjack_post.png")
    h = Img(16, 16); noisy(h, (62, 102, 52), 9, 3); border(h, (30, 55, 28))
    for y in range(2, 14, 4): h.rect(1, y, 15, y + 1, (110, 80, 45))
    h.rect(6, 6, 10, 10, (170, 40, 40)); h.rect(7, 7, 9, 9, (240, 240, 240)); h.save(f"{A}/textures/block/hunter_post.png")
    b = Img(16, 16); noisy(b, (112, 112, 118), 6, 4); border(b, (60, 60, 66))
    for y in (5, 10): b.rect(0, y, 16, y + 1, (70, 70, 76))
    for x in (4, 11): b.rect(x, 0, x + 1, 5, (70, 70, 76)); b.rect(x - 2, 5, x - 1, 10, (70, 70, 76))
    b.rect(6, 6, 10, 10, (210, 170, 50)); b.rect(7, 4, 9, 12, (230, 190, 60)); b.rect(5, 7, 11, 9, (230, 190, 60)); b.save(f"{A}/textures/block/barracks_marker.png")

def tex_items():
    c = Img(16, 16)
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d <= 6.5: t = d / 6.5; c.px(x, y, (255, int(220 - 110 * t), int(60 - 40 * t)))
            if 6.0 < d <= 6.8: c.px(x, y, (90, 40, 20))
    c.px(6, 5, (255, 255, 220)); c.px(7, 5, (255, 255, 220)); c.save(f"{A}/textures/item/hearth_core.png")
    a = Img(16, 16)
    for i in range(11): a.px(2 + i, 13 - i, (110, 75, 40)); a.px(3 + i, 13 - i, (140, 98, 55))
    a.rect(8, 2, 13, 5, (205, 205, 215)); a.rect(11, 5, 14, 8, (205, 205, 215)); a.rect(8, 4, 11, 6, (160, 160, 175))
    a.px(13, 2, (240, 240, 250)); a.px(12, 2, (240, 240, 250)); a.px(2, 13, (60, 150, 60)); a.save(f"{A}/textures/item/lumberjack_axe.png")

SKIN = (224, 172, 130)
def skin(name, body, legs, hair, hat=None, plate=None, plaid=None, extra=None):
    s = Img(64, 64)
    s.rect(0, 0, 32, 16, SKIN)                     # голова
    s.rect(8, 0, 16, 8, hair); s.rect(0, 8, 32, 11, hair); s.rect(24, 8, 32, 16, hair)
    s.px(10, 12, (40, 40, 40)); s.px(13, 12, (40, 40, 40)); s.rect(11, 14, 13, 15, (150, 70, 60))
    if hat: s.rect(8, 0, 16, 8, hat); s.rect(0, 8, 32, 10, hat)
    s.rect(16, 16, 40, 32, body)                   # торс
    s.rect(16, 28, 40, 30, (70, 45, 25))           # пояс
    for (x0, y0) in ((40, 16), (32, 48)):          # руки
        s.rect(x0, y0, x0 + 16, y0 + 12, body); s.rect(x0, y0 + 12, x0 + 16, y0 + 16, SKIN)
    for (x0, y0) in ((0, 16), (16, 48)):           # ноги
        s.rect(x0, y0, x0 + 16, y0 + 12, legs); s.rect(x0, y0 + 12, x0 + 16, y0 + 16, (50, 35, 25))
    if plaid:
        for y in range(16, 28):
            for x in range(16, 40):
                if (x // 2 + y // 2) % 2 == 0: s.px(x, y, plaid)
    if plate:
        s.rect(20, 20, 36, 28, plate); s.rect(20, 20, 36, 21, (230, 230, 235))
        s.rect(0, 0, 32, 3, plate); s.rect(8, 0, 16, 8, plate); s.rect(0, 8, 32, 10, plate)
    if extra: extra(s)
    s.save(f"{A}/textures/entity/colonist/{name}.png")

def tex_skins():
    skin("none", (225, 215, 190), (110, 95, 80), (90, 60, 35))
    skin("lumberjack", (170, 40, 40), (55, 65, 100), (80, 50, 25), plaid=(60, 20, 20),
         extra=lambda s: s.rect(11, 13, 13, 16, (80, 50, 25)))   # борода
    skin("hunter", (70, 110, 60), (100, 80, 50), (70, 45, 25), hat=(50, 85, 45),
         extra=lambda s: (s.rect(16, 16, 20, 28, (110, 75, 40)), s.rect(36, 16, 40, 28, (110, 75, 40))))
    skin("guard", (120, 125, 140), (70, 75, 90), (60, 40, 25), plate=(165, 170, 185),
         extra=lambda s: s.rect(18, 24, 38, 26, (212, 175, 55)))

# ---------- модели ----------
def cube(name): wj(f"{A}/models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{NS}:block/{name}"}})
def face(u): return {"uv": u, "texture": "#0"}
def elem(f, t):
    return {"from": f, "to": t, "faces": {k: face([0, 0, 16, 16]) for k in ("north", "south", "east", "west", "up", "down")}}

def models():
    for n in ("lumberjack_post", "hunter_post", "barracks_marker"): cube(n)
    wj(f"{A}/models/block/mailbox.json", {
        "textures": {"0": f"{NS}:block/mailbox", "particle": f"{NS}:block/mailbox"},
        "elements": [elem([7, 0, 7], [9, 9, 9]), elem([3, 9, 5], [13, 14, 11]), elem([13, 11, 7], [14, 15, 8])]})
    for n in ("mailbox", "lumberjack_post", "hunter_post", "barracks_marker"):
        wj(f"{A}/blockstates/{n}.json", {"variants": {"": {"model": f"{NS}:block/{n}"}}})
        wj(f"{A}/items/{n}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:block/{n}"}})
    wj(f"{A}/models/item/hearth_core.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/hearth_core"}})
    wj(f"{A}/models/item/lumberjack_axe.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": f"{NS}:item/lumberjack_axe"}})
    for n in ("hearth_core", "lumberjack_axe"):
        wj(f"{A}/items/{n}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/{n}"}})

def lang():
    ru = {"item.hearthcolony.hearth_core": "Ядро костра", "item.hearthcolony.lumberjack_axe": "Топор лесоруба",
          "block.hearthcolony.mailbox": "Почтовый ящик", "block.hearthcolony.lumberjack_post": "Пост лесоруба",
          "block.hearthcolony.hunter_post": "Пост охотника", "block.hearthcolony.barracks_marker": "Казарменный маркер",
          "entity.hearthcolony.colonist": "Житель колонии", "generator.hearthcolony.island": "Hearth Colony: Остров"}
    en = {"item.hearthcolony.hearth_core": "Hearth Core", "item.hearthcolony.lumberjack_axe": "Lumberjack's Axe",
          "block.hearthcolony.mailbox": "Mailbox", "block.hearthcolony.lumberjack_post": "Lumberjack Post",
          "block.hearthcolony.hunter_post": "Hunter Post", "block.hearthcolony.barracks_marker": "Barracks Marker",
          "entity.hearthcolony.colonist": "Colonist", "generator.hearthcolony.island": "Hearth Colony: Island"}
    wj(f"{A}/lang/ru_ru.json", ru); wj(f"{A}/lang/en_us.json", en)

# ---------- рецепты ----------
def shaped(name, pattern, key, result, count=1):
    wj(f"{D}/recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
                                    "key": key, "result": {"id": f"{NS}:{result}", "count": count}})

def recipes():
    shaped("hearth_core", ["CPC", "PIP", "CPC"], {"C": "minecraft:coal_block", "P": "#minecraft:planks", "I": "minecraft:iron_ingot"}, "hearth_core")
    shaped("mailbox", ["PPP", "ICI", "PPP"], {"P": "#minecraft:planks", "C": "minecraft:chest", "I": "minecraft:iron_ingot"}, "mailbox")
    shaped("lumberjack_post", ["LAL", "LTL", "LLL"], {"L": "#minecraft:logs", "A": "minecraft:iron_axe", "T": "minecraft:crafting_table"}, "lumberjack_post")
    shaped("hunter_post", ["PLP", "BFB", "PPP"], {"P": "#minecraft:planks", "L": "minecraft:leather", "B": "minecraft:bone", "F": "minecraft:campfire"}, "hunter_post")
    shaped("barracks_marker", ["SIS", "SHS", "SSS"], {"S": "minecraft:stone_bricks", "I": "minecraft:iron_ingot", "H": "minecraft:shield"}, "barracks_marker")
    shaped("lumberjack_axe", ["CPC", "PAP"], {"C": "minecraft:charcoal", "P": "#minecraft:planks", "A": "minecraft:iron_axe"}, "lumberjack_axe")

# ---------- мир: пресет "остров" (плоский мир: бедрок..камень + вода до Y=63) ----------
def preset():
    flat = {"type": "minecraft:overworld", "generator": {"type": "minecraft:flat", "settings": {
        "biome": "minecraft:forest", "features": False, "lakes": False, "structure_overrides": [],
        "layers": [{"block": "minecraft:bedrock", "height": 1}, {"block": "minecraft:deepslate", "height": 40},
                   {"block": "minecraft:stone", "height": 85}, {"block": "minecraft:water", "height": 2}]}}}
    nether = {"type": "minecraft:the_nether", "generator": {"type": "minecraft:noise", "settings": "minecraft:nether",
              "biome_source": {"type": "minecraft:multi_noise", "preset": "minecraft:nether"}}}
    end = {"type": "minecraft:the_end", "generator": {"type": "minecraft:noise", "settings": "minecraft:end",
           "biome_source": {"type": "minecraft:the_end"}}}
    wj(f"{D}/worldgen/world_preset/island.json", {"dimensions": {"minecraft:overworld": flat, "minecraft:the_nether": nether, "minecraft:the_end": end}})
    wj(os.path.join(ROOT, "data", "minecraft", "tags", "worldgen", "world_preset", "normal.json"), {"replace": False, "values": [f"{NS}:island"]})

tex_block(); tex_items(); tex_skins(); models(); lang(); recipes(); preset()
print("assets generated")
