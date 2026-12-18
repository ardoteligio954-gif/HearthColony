"""Улучшенные текстуры: скины жителей (с затенением граней и деталями) и 4 блока. Запуск: python tools/gen_textures_v2.py"""
import os, random, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import importlib.util
# берём класс Img (PNG-писатель) из первого генератора, не запуская его
src = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "gen_assets.py"), encoding="utf-8").read().split("# ---------- модели ----------")[0]
ns = {"__file__": os.path.join(os.path.dirname(os.path.abspath(__file__)), "gen_assets.py")}; exec(src, ns); Img = ns["Img"]; A = ns["A"]

def mul(c, b): return tuple(max(0, min(255, int(v * b))) for v in c[:3])
def add(c, k): return tuple(max(0, min(255, v + k)) for v in c[:3])

# ---------------- СКИНЫ ----------------
BR = {"top": 1.12, "front": 1.0, "right": 0.86, "left": 0.86, "back": 0.78, "bottom": 0.65}
def faces(u, v, w, h, d):
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
            "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}
PARTS = {"head": (0, 0, 8, 8, 8), "body": (16, 16, 8, 12, 4), "rarm": (40, 16, 4, 12, 4),
         "larm": (32, 48, 4, 12, 4), "rleg": (0, 16, 4, 12, 4), "lleg": (16, 48, 4, 12, 4)}

class Skin:
    def __init__(s, seed):
        s.img = Img(64, 64); s.r = random.Random(seed)
    def paint(s, part, face, fn):
        x0, y0, w, h = faces(*PARTS[part])[face]
        for ly in range(h):
            for lx in range(w):
                c = fn(lx, ly, w, h)
                if c is None: continue
                c = mul(c, BR[face]); k = s.r.randint(-5, 5)
                s.img.px(x0 + lx, y0 + ly, add(c, k))
    def all(s, part, fn):
        for f in BR: s.paint(part, f, fn)

def solid(c): return lambda x, y, w, h: c
def rows(*specs):            # [(ymax, color), ...] сверху вниз
    def fn(x, y, w, h):
        for ym, c in specs:
            if y < ym: return c
        return specs[-1][1]
    return fn

SKIN_C = (226, 176, 134); SKIN_S = (205, 152, 112)

def face_front(hair, eye=(60, 90, 150), beard=None, brow=None):
    def fn(x, y, w, h):
        c = SKIN_C
        if y <= 1 and True: c = hair                        # чёлка
        if y == 2 and x in (0, 7): c = hair
        if y == 3 and x in (1, 2, 5, 6): c = add(hair, 10)  # брови
        if y == 4:
            if x in (1, 6): c = (250, 250, 250)
            if x in (2, 5): c = eye
        if y == 5 and x in (3, 4): c = SKIN_S               # нос
        if y == 6 and x in (3, 4): c = (160, 80, 70)        # рот
        if y >= 5 and x in (0, 7): c = SKIN_S
        if beard and y >= 5 and 1 <= x <= 6 and not (y == 6 and x in (3, 4)): c = beard
        if beard and y == 6 and x in (3, 4): c = (140, 70, 60)
        return c
    return fn

def make_skin(name, cfg):
    s = Skin(hash(name) & 0xffff)
    hair, shirt, pants, boots = cfg["hair"], cfg["shirt"], cfg["pants"], cfg["boots"]
    # голова
    s.all("head", solid(SKIN_C))
    s.paint("head", "top", solid(hair)); s.paint("head", "back", solid(hair))
    for f in ("right", "left"): s.paint("head", f, lambda x, y, w, h: hair if y < 3 or x > 5 else SKIN_C)
    s.paint("head", "front", face_front(hair, cfg.get("eye", (60, 90, 150)), cfg.get("beard")))
    if cfg.get("headgear"): cfg["headgear"](s)
    # торс
    s.all("body", solid(shirt))
    # руки
    for p in ("rarm", "larm"):
        s.all(p, rows((9, cfg.get("sleeve", shirt)), (12, cfg.get("glove", SKIN_C))))
        s.paint(p, "bottom", solid(cfg.get("glove", SKIN_C)))
    # ноги
    for p in ("rleg", "lleg"):
        s.all(p, rows((9, pants), (12, boots)))
        s.paint(p, "bottom", solid(boots))
    if cfg.get("detail"): cfg["detail"](s)
    s.img.save(f"{A}/textures/entity/colonist/{name}.png")

# --- безработный
def d_none(s):
    s.paint("body", "front", lambda x, y, w, h: (92, 62, 34) if y == 8 else ((190, 175, 140) if (x in (5, 6) and y in (2, 3)) else None))
    s.paint("body", "front", lambda x, y, w, h: (150, 110, 60) if (y == 8 and x == 3) else None)
    for f in ("right", "left", "back"): s.paint("body", f, lambda x, y, w, h: (92, 62, 34) if y == 8 else None)
    s.paint("body", "front", lambda x, y, w, h: (235, 225, 195) if y == 0 and 2 <= x <= 5 else None)  # воротник
# --- лесоруб
def plaid(x, y, w, h):
    base = (172, 36, 36)
    if (x + y) % 4 == 0: base = (110, 18, 18)
    if x % 4 == 1 or y % 4 == 1: base = add(base, -25)
    if x % 4 == 1 and y % 4 == 1: base = (30, 10, 10)
    return base
def d_lj(s):
    for f in BR: s.paint("body", f, plaid)
    for p in ("rarm", "larm"):
        for f in BR: s.paint(p, f, lambda x, y, w, h: plaid(x, y, w, h) if y < 9 else ((110, 74, 40) if y < 12 else None))
    s.paint("body", "front", lambda x, y, w, h: (60, 70, 120) if x in (1, 6) and y >= 4 else (plaid(x, y, w, h) if y < 4 or x not in (1, 6) else None))
    s.paint("body", "front", lambda x, y, w, h: (215, 190, 80) if (x in (1, 6) and y == 6) else None)  # пуговицы
    for p in ("rleg", "lleg"):
        s.all(p, rows((9, (64, 82, 128)), (12, (70, 48, 28))))
        s.paint(p, "front", lambda x, y, w, h: (45, 58, 100) if (x == 1 and 2 < y < 9) else ((64, 82, 128) if y < 9 else (70, 48, 28)))
    s.paint("body", "front", lambda x, y, w, h: (60, 40, 22) if y == 9 else None)
    s.paint("body", "front", lambda x, y, w, h: (200, 175, 70) if (y == 9 and x in (3, 4)) else None)
# --- охотник
def head_hood(s):
    hood = (52, 92, 48)
    s.paint("head", "top", solid(hood)); s.paint("head", "back", solid(add(hood, -10)))
    for f in ("right", "left"): s.paint("head", f, lambda x, y, w, h: hood if x > 1 or y < 3 else SKIN_C)
    f0 = face_front((60, 40, 25), (70, 110, 60))
    s.paint("head", "front", lambda x, y, w, h: hood if (y < 2 or x in (0, 7)) else f0(x, y, w, h))
def d_hunt(s):
    cloak = (46, 80, 42)
    s.paint("body", "back", lambda x, y, w, h: cloak)
    s.paint("body", "back", lambda x, y, w, h: (120, 82, 44) if (2 <= x <= 5 and 1 <= y <= 8) else None)       # колчан
    s.paint("body", "back", lambda x, y, w, h: ((235, 235, 225) if x % 2 == 0 else (190, 50, 50)) if (y == 0 and 2 <= x <= 5) else None)  # оперение
    s.paint("body", "front", lambda x, y, w, h: (116, 78, 42) if (x == y - 1 + 0 and y < 9) or (x == y and y < 9) else None)  # ремень по диагонали
    s.paint("body", "front", lambda x, y, w, h: (84, 56, 30) if y == 9 else None)
    s.paint("body", "front", lambda x, y, w, h: (215, 190, 90) if (y == 9 and x in (3, 4)) else None)
    for p in ("rarm", "larm"): s.all(p, rows((9, cloak), (12, (96, 66, 36))))
    for p in ("rleg", "lleg"): s.all(p, rows((9, (112, 86, 56)), (12, (58, 40, 24))))
    for p in ("rleg", "lleg"): s.paint(p, "front", lambda x, y, w, h: (92, 66, 40) if y == 6 else ((112, 86, 56) if y < 9 else (58, 40, 24)))
# --- охранник
STEEL = (158, 164, 180); STEEL_D = (110, 116, 132); GOLD = (222, 184, 62)
def head_helm(s):
    for f in ("top", "back", "right", "left"): s.paint("head", f, lambda x, y, w, h: STEEL if (f in ("top", "back") or y < 5) else SKIN_C)
    s.paint("head", "top", lambda x, y, w, h: GOLD if x in (3, 4) else STEEL)         # гребень
    f0 = face_front((60, 40, 25), (60, 90, 150))
    def front(x, y, w, h):
        if y < 3: return GOLD if (y == 2) else STEEL
        if x in (3, 4) and y < 6: return STEEL_D                                       # наносник
        if x in (0, 7): return STEEL
        return f0(x, y, w, h) if y >= 3 else None
    s.paint("head", "front", front)
def d_guard(s):
    s.paint("body", "front", lambda x, y, w, h: STEEL if y < 9 else (70, 60, 50))
    s.paint("body", "front", lambda x, y, w, h: GOLD if (x in (3, 4) and 1 <= y <= 6) or (y == 3 and 1 <= x <= 6) else None)  # крест
    s.paint("body", "front", lambda x, y, w, h: (235, 240, 250) if (y == 0 and 1 <= x <= 6) else None)
    s.paint("body", "back", lambda x, y, w, h: STEEL_D if y < 9 else (70, 60, 50))
    s.paint("body", "front", lambda x, y, w, h: GOLD if (y == 9 and x in (3, 4)) else ((60, 40, 25) if y == 9 else None))
    for p in ("rarm", "larm"):
        for f in BR: s.paint(p, f, lambda x, y, w, h: STEEL if y < 3 else ((96, 102, 118) if y < 9 else (60, 60, 70)))
    for p in ("rleg", "lleg"):
        s.all(p, rows((9, (78, 84, 100)), (12, (40, 40, 48))))
        s.paint(p, "front", lambda x, y, w, h: STEEL if y == 5 or y == 6 else ((78, 84, 100) if y < 9 else (40, 40, 48)))

CFG = {
 "none": dict(hair=(92, 62, 36), shirt=(206, 192, 156), pants=(112, 92, 70), boots=(60, 44, 30), detail=d_none),
 "lumberjack": dict(hair=(70, 44, 22), shirt=(172, 36, 36), pants=(64, 82, 128), boots=(70, 48, 28), beard=(84, 54, 28), detail=d_lj),
 "hunter": dict(hair=(60, 40, 25), shirt=(66, 108, 58), pants=(112, 86, 56), boots=(58, 40, 24), headgear=head_hood, detail=d_hunt, glove=(96, 66, 36)),
 "guard": dict(hair=(60, 40, 25), shirt=STEEL, pants=(78, 84, 100), boots=(40, 40, 48), headgear=head_helm, detail=d_guard, sleeve=(96, 102, 118), glove=(60, 60, 70)),
}
for n, c in CFG.items(): make_skin(n, c)

# ---------------- БЛОКИ (16x16) ----------------
def planks(img, base, dark, seed, vertical=True):
    r = random.Random(seed)
    for y in range(16):
        for x in range(16):
            c = base
            seam = (x % 5 == 0) if vertical else (y % 5 == 0)
            if seam: c = dark
            c = add(c, r.randint(-7, 7))
            if (x + y * 3) % 7 == 0 and not seam: c = add(c, -10)       # волокна
            img.px(x, y, c)
def frame(img, c1, c2):
    for i in range(16):
        for (x, y) in ((i, 0), (i, 15), (0, i), (15, i)): img.px(x, y, c1)
        for (x, y) in ((i, 1), (i, 14), (1, i), (14, i)):
            if 1 <= x <= 14 and 1 <= y <= 14: img.px(x, y, c2)
def nails(img, c):
    for p in ((2, 2), (13, 2), (2, 13), (13, 13)): img.px(*p, c)

# пост лесоруба: доски + топор в рамке
b = Img(16, 16); planks(b, (150, 106, 60), (96, 64, 34), 11); frame(b, (70, 44, 24), (112, 76, 40)); nails(b, (200, 200, 205))
for i in range(8): b.px(5 + i // 1 if False else 4 + i, 12 - i, (96, 62, 34)); b.px(5 + i, 12 - i, (126, 86, 48))
for (x, y) in ((8, 3), (9, 3), (10, 3), (8, 4), (9, 4), (10, 4), (11, 4), (9, 5), (10, 5), (11, 5), (11, 6), (10, 6)): b.px(x, y, (206, 210, 222))
for (x, y) in ((8, 3), (9, 3), (8, 4)): b.px(x, y, (240, 244, 252))
b.save(f"{A}/textures/block/lumberjack_post.png")

# пост охотника: тёмные доски, мох, скрещённые стрелы и рога
h = Img(16, 16); planks(h, (88, 112, 66), (52, 70, 40), 12); frame(h, (40, 56, 30), (64, 88, 48)); nails(h, (190, 170, 90))
for i in range(10):
    h.px(3 + i, 3 + i, (150, 110, 60)); h.px(12 - i, 3 + i, (150, 110, 60))
for (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13)): h.px(x, y, (230, 230, 220))      # наконечники/оперение
h.rect(6, 6, 10, 10, (170, 52, 48)); h.rect(7, 7, 9, 9, (240, 236, 220))            # мишень
for x in range(2, 14): h.px(x, 14, (60, 96, 44)) if x % 3 else None                  # мох
h.save(f"{A}/textures/block/hunter_post.png")

# казарменный маркер: каменные кирпичи + геральдический щит с мечом
k = Img(16, 16); r = random.Random(13)
for y in range(16):
    for x in range(16):
        row = y // 4; off = 4 if row % 2 else 0
        seam = (y % 4 == 3) or ((x + off) % 8 == 7)
        c = (92, 94, 102) if seam else (132, 134, 142)
        k.px(x, y, add(c, r.randint(-6, 6)))
for x in range(16): k.px(x, 0, (160, 162, 170))
shield = [(5, 3, 11), (5, 4, 11), (5, 5, 11), (5, 6, 11), (6, 7, 10), (6, 8, 10), (7, 9, 9), (7, 10, 9), (8, 11, 8)]
for (xa, y, xb) in shield:
    for x in range(xa, xb): k.px(x, y, (42, 72, 150))
for (xa, y, xb) in shield: k.px(xa, y, (225, 185, 60)); k.px(xb - 1, y, (225, 185, 60))
for x in range(5, 11): k.px(x, 3, (225, 185, 60))
for y in range(4, 11): k.px(7, y, (235, 238, 245)); k.px(8, y, (200, 204, 215))   # клинок
for x in range(5, 11): k.px(x, 6, (225, 185, 60))                                  # гарда
k.px(7, 11, (140, 90, 40)); k.px(8, 11, (110, 70, 30))
k.save(f"{A}/textures/block/barracks_marker.png")

# почтовый ящик: синий корпус, белая окантовка, красный флажок/щель, табличка
m = Img(16, 16); r = random.Random(14)
for y in range(16):
    for x in range(16): m.px(x, y, add((52, 96, 178), r.randint(-5, 5) + (8 if y < 4 else (-12 if y > 12 else 0))))
for i in range(16): m.px(i, 0, (235, 238, 245)); m.px(i, 15, (30, 54, 110)); m.px(0, i, (235, 238, 245)); m.px(15, i, (30, 54, 110))
m.rect(2, 4, 14, 5, (20, 36, 80)); m.rect(2, 5, 14, 6, (92, 140, 220))              # щель для писем
m.rect(5, 8, 11, 13, (240, 236, 220)); m.rect(5, 8, 11, 9, (200, 60, 56))             # табличка
for y in (10, 11): m.rect(6, y, 10, y + 1, (140, 130, 110))
m.rect(2, 8, 3, 12, (215, 60, 56)); m.rect(2, 8, 4, 9, (235, 90, 80))                 # флажок
m.save(f"{A}/textures/block/mailbox.png")

# предметы: ядро костра с огнём и топор лесоруба
c = Img(16, 16)
for y in range(16):
    for x in range(16):
        d = ((x - 7.5) ** 2 + (y - 8) ** 2) ** 0.5
        if d <= 6.2:
            t = d / 6.2
            col = (255, int(235 - 120 * t), int(90 - 70 * t)) if d > 2.2 else (255, 250, 200)
            c.px(x, y, col)
        elif d <= 7.0: c.px(x, y, (84, 36, 18))
for (x, y) in ((5, 4), (6, 4), (5, 5)): c.px(x, y, (255, 255, 235))
for (x, y) in ((7, 0), (8, 1), (7, 2), (8, 2), (9, 3)): c.px(x, y, (255, 170, 40))   # язычок пламени
for (x, y) in ((8, 0), (8, 1)): c.px(x, y, (255, 230, 120))
c.save(f"{A}/textures/item/hearth_core.png")

a = Img(16, 16)
for i in range(12):
    a.px(2 + i, 14 - i, (88, 58, 30)); a.px(3 + i, 14 - i, (132, 92, 52)); a.px(2 + i, 13 - i, (108, 74, 40)) if i > 2 else None
for (x, y, col) in [(7, 1, (240, 244, 252)), (8, 1, (240, 244, 252)), (9, 1, (222, 226, 238)), (6, 2, (222, 226, 238)), (7, 2, (206, 210, 224)),
                    (8, 2, (206, 210, 224)), (9, 2, (190, 194, 210)), (10, 2, (190, 194, 210)), (6, 3, (190, 194, 210)), (7, 3, (190, 194, 210)),
                    (8, 3, (170, 176, 194)), (9, 3, (170, 176, 194)), (10, 3, (170, 176, 194)), (11, 3, (150, 156, 176)), (7, 4, (150, 156, 176)),
                    (8, 4, (150, 156, 176)), (9, 4, (150, 156, 176)), (10, 4, (130, 136, 156)), (11, 4, (130, 136, 156)), (9, 5, (130, 136, 156)), (10, 5, (130, 136, 156))]:
    a.px(x, y, col)
a.px(3, 12, (70, 160, 70)); a.px(2, 13, (70, 160, 70)); a.px(3, 13, (50, 130, 50))      # зелёная обмотка рукояти
a.save(f"{A}/textures/item/lumberjack_axe.png")
print("textures v2 done")
