# -*- coding: utf-8 -*-
"""Gera texturas 16x16 (PNG RGBA) + models + blockstates + lang para o mod Ordem Paranormal."""
import zlib, struct, os, json

ROOT = r"C:\Users\cruzc\Projects\ordem-paranormal-mod\src\main\resources\assets\ordemparanormal"
TEX_ITEM = os.path.join(ROOT, "textures", "item")
TEX_BLOCK = os.path.join(ROOT, "textures", "block")
os.makedirs(TEX_ITEM, exist_ok=True)
os.makedirs(TEX_BLOCK, exist_ok=True)

def png(path, px):  # px: 16 linhas x 16 colunas de (r,g,b,a)
    raw = b""
    for row in px:
        raw += b"\x00" + b"".join(struct.pack("4B", *p) for p in row)
    def chunk(t, d):
        return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)
    data = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 6, 0, 0, 0)) \
        + chunk(b"IDAT", zlib.compress(raw)) + chunk(b"IEND", b"")
    with open(path, "wb") as f:
        f.write(data)

class C:
    def __init__(self):
        self.p = [[(0, 0, 0, 0)] * 16 for _ in range(16)]
    def px(self, x, y, c):
        if 0 <= x < 16 and 0 <= y < 16:
            self.p[y][x] = c
    def rect(self, x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.px(x, y, c)
    def line(self, x0, y0, x1, y1, c, t=1):
        dx, dy = abs(x1 - x0), abs(y1 - y0)
        sx, sy = (1 if x0 < x1 else -1), (1 if y0 < y1 else -1)
        err = dx - dy
        while True:
            for i in range(t):
                self.px(x0 + i, y0, c)
            if x0 == x1 and y0 == y1:
                break
            e2 = 2 * err
            if e2 > -dy: err -= dy; x0 += sx
            if e2 < dx: err += dx; y0 += sy
    def border(self, c):
        self.rect(0, 0, 15, 0, c); self.rect(0, 15, 15, 15, c)
        self.rect(0, 0, 0, 15, c); self.rect(15, 0, 15, 15, c)

# Paletas
STEEL = (192, 197, 206, 255); STEEL_D = (130, 138, 150, 255)
IRON = (160, 160, 168, 255); GRAY = (72, 74, 80, 255); GRAY_L = (110, 112, 120, 255)
WOOD = (121, 85, 51, 255); WOOD_D = (87, 58, 32, 255)
GUN = (52, 54, 60, 255); GUN_L = (86, 89, 97, 255)
BRASS = (198, 158, 70, 255); COPPER = (184, 105, 52, 255)
RED = (183, 28, 28, 255); GOLD = (222, 178, 62, 255)
BROWN = (110, 74, 42, 255); LEATHER = (158, 112, 66, 255)
GLASS = (200, 225, 235, 160); WHITE = (235, 235, 235, 255)

def save(c, name, block=False):
    png(os.path.join(TEX_BLOCK if block else TEX_ITEM, name + ".png"), c.p)

# ---------- Corpo a corpo ----------
def blade(c, x0, y0, x1, y1, t=2, col=STEEL, edge=STEEL_D):
    c.line(x0, y0, x1, y1, col, t)
    c.line(x0, y0 + t, x1, y1 + t, edge, 1)

def handle(c, x0, y0, x1, y1):
    c.rect(x0, y0, x1, y1, WOOD); c.rect(x0, y0, x1, y0, WOOD_D)

c = C(); blade(c, 5, 9, 11, 4); handle(c, 3, 11, 5, 13); c.px(5, 10, GRAY); save(c, "faca")
c = C(); blade(c, 6, 9, 10, 5); handle(c, 4, 11, 6, 12); save(c, "punhal")
c = C(); c.line(3, 13, 12, 3, WOOD, 2); c.line(4, 13, 12, 4, WOOD_D, 1); save(c, "bastao")
c = C(); c.line(4, 12, 9, 6, WOOD, 2); c.rect(8, 2, 13, 7, GRAY_L); c.rect(9, 3, 12, 6, GRAY); save(c, "martelo")
c = C(); blade(c, 4, 11, 13, 2, 3); handle(c, 2, 13, 4, 14); save(c, "machete")
c = C(); c.line(3, 14, 10, 7, WOOD, 1); c.rect(10, 3, 13, 6, STEEL); c.px(12, 2, STEEL_D); save(c, "lanca")
c = C(); c.line(3, 13, 10, 6, WOOD, 2); c.rect(10, 3, 12, 5, (140, 80, 200, 255)); c.px(11, 2, (190, 140, 240, 255)); save(c, "cajado")
c = C(); blade(c, 4, 12, 12, 4, 1, (210, 214, 222, 255)); c.line(5, 12, 13, 5, STEEL_D, 1); handle(c, 2, 13, 3, 14); c.px(4, 11, (120, 30, 30, 255)); save(c, "katana")
c = C(); c.line(4, 12, 10, 6, WOOD, 2); c.rect(9, 2, 13, 6, STEEL); c.rect(11, 3, 13, 6, STEEL_D); c.px(9, 2, (230, 233, 238, 255)); save(c, "machado")
c = C(); blade(c, 3, 13, 12, 4, 3); c.line(4, 11, 6, 13, GOLD, 1); handle(c, 1, 14, 3, 15); save(c, "montante")
c = C(); c.rect(1, 8, 5, 12, (200, 96, 24, 255)); c.rect(2, 9, 4, 11, (160, 70, 16, 255)); c.rect(5, 4, 13, 8, GRAY_L); c.line(6, 3, 13, 3, GRAY, 1); c.px(13, 5, GRAY); save(c, "motosserra")

# ---------- Armas de fogo ----------
c = C(); c.rect(7, 6, 13, 8, GUN); c.rect(5, 8, 9, 10, GUN_L); c.rect(5, 10, 7, 13, GRAY); c.px(9, 9, GRAY_D := (40, 42, 46, 255)); save(c, "pistola")
c = C(); c.rect(8, 6, 13, 8, GUN); c.rect(6, 6, 9, 9, GUN_L); c.rect(5, 10, 7, 13, (94, 62, 34, 255)); save(c, "revolver")
c = C(); c.rect(8, 6, 13, 7, GUN); c.rect(4, 6, 9, 9, GUN_L); c.rect(6, 9, 8, 13, GRAY); c.rect(4, 9, 5, 11, GRAY); save(c, "submetralhadora")
c = C(); c.rect(4, 6, 14, 7, GUN_L); c.rect(0, 8, 4, 12, BROWN); c.rect(7, 8, 10, 10, WOOD); c.px(14, 6, GRAY_D); save(c, "espingarda")
c = C(); c.rect(6, 5, 14, 6, GUN_L); c.rect(3, 6, 8, 9, GUN); c.rect(0, 7, 3, 12, BROWN); c.rect(8, 3, 11, 4, GRAY_D); save(c, "fuzil_de_caca")
c = C(); c.rect(9, 6, 14, 7, GUN_L); c.rect(4, 6, 10, 9, GUN); c.rect(6, 9, 8, 13, GRAY); c.rect(1, 7, 4, 11, BROWN); save(c, "fuzil_de_assalto")
# arco: arco + corda + flecha
c = C()
for y in range(2, 15):
    x = 9 - abs(y - 8) * 5 // 7
    c.px(x, y, WOOD); c.px(x + 1, y, WOOD_D)
c.line(4, 2, 4, 14, (230, 230, 230, 255), 1)
c.line(5, 8, 12, 8, (150, 120, 70, 255), 1); c.px(13, 8, STEEL)
save(c, "arco_composto")

# ---------- Munições ----------
for name, wide, body, tip in [("balas_leves", 1, BRASS, COPPER), ("balas_pesadas", 2, (170, 130, 60, 255), (140, 80, 40, 255))]:
    c = C()
    for x in (3, 7, 11):
        c.rect(x, 8, x + wide - 1, 12, body); c.rect(x, 6, x + wide - 1, 7, tip)
    save(c, name)
c = C()
for x in (3, 7, 11):
    c.rect(x, 5, x + 1, 11, RED); c.rect(x, 12, x + 1, 13, GOLD)
save(c, "cartuchos")
c = C()
c.line(3, 12, 9, 6, (150, 120, 70, 255), 1); c.px(10, 5, STEEL); c.px(11, 4, STEEL)
c.px(2, 13, WHITE); c.px(3, 13, WHITE); c.px(2, 12, WHITE)
c.line(8, 12, 13, 9, (150, 120, 70, 255), 1); c.px(14, 8, STEEL)
c.px(7, 13, WHITE); c.px(8, 13, WHITE)
save(c, "flechas")

# ---------- Proteções ----------
c = C(); c.rect(4, 4, 12, 13, LEATHER); c.rect(7, 4, 9, 6, (0, 0, 0, 0)); c.rect(5, 6, 6, 13, (120, 84, 50, 255)); save(c, "protecao_leve")
c = C(); c.rect(3, 4, 13, 13, IRON); c.rect(6, 4, 10, 6, (0, 0, 0, 0)); c.rect(4, 6, 5, 13, STEEL_D); c.rect(11, 6, 12, 13, STEEL_D)
for x, y in [(4, 5), (12, 5), (5, 9), (11, 9)]: c.px(x, y, WHITE)
save(c, "protecao_pesada")
c = C(); c.rect(4, 3, 12, 11, IRON); c.rect(5, 12, 11, 12, IRON); c.px(6, 13, IRON); c.px(9, 13, IRON); c.px(7, 14, IRON); c.px(8, 14, IRON)
c.rect(7, 4, 9, 10, RED); c.rect(5, 6, 11, 8, RED); c.border((40, 40, 46, 255))
save(c, "escudo_op")

# ---------- Cicatrizante ----------
c = C(); c.rect(7, 3, 9, 5, GLASS); c.rect(5, 6, 11, 13, GLASS); c.rect(5, 9, 11, 13, (198, 40, 40, 220)); c.rect(7, 2, 9, 2, WHITE); c.px(6, 7, WHITE); save(c, "cicatrizante")

# ---------- Granadas ----------
for name, col in [("granada_fragmentacao", (61, 107, 53, 255)), ("granada_fumaca", (125, 138, 143, 255)),
                  ("granada_incendiaria", (201, 79, 30, 255)), ("granada_atordoamento", (216, 182, 42, 255))]:
    c = C(); c.rect(5, 6, 11, 12, col); c.rect(6, 13, 10, 13, tuple(max(0, v - 40) for v in col[:3]) + (255,))
    c.rect(7, 4, 9, 5, GRAY_L); c.px(10, 3, STEEL); c.px(11, 2, STEEL)
    save(c, name)

# ---------- Modificações ----------
for name, dot in [("mod_certeira", (76, 175, 80, 255)), ("mod_cruel", (183, 28, 28, 255)),
                  ("mod_perigosa", (230, 74, 25, 255)), ("mod_discreta", (85, 85, 85, 255)),
                  ("mod_mira_laser", (255, 23, 68, 255)), ("mod_silenciador", (38, 50, 56, 255)),
                  ("mod_calibre_grosso", (109, 76, 65, 255)), ("mod_reforcada", (21, 101, 192, 255))]:
    c = C(); c.rect(4, 5, 12, 12, (48, 48, 52, 255)); c.border((28, 28, 30, 255))
    for x in range(5, 13, 2):
        c.px(x, 4, BRASS); c.px(x, 13, BRASS)
    c.rect(7, 7, 9, 9, dot); c.px(8, 8, WHITE)
    save(c, name)

# ---------- Blocos ----------
c = C(); c.rect(0, 0, 15, 15, (74, 42, 42, 255)); c.border((40, 20, 20, 255))
c.rect(6, 5, 10, 11, GOLD); c.rect(7, 6, 9, 10, (74, 42, 42, 255)); c.rect(8, 7, 8, 9, GOLD)
save(c, "bau_da_ordem", block=True)
c = C(); c.rect(0, 0, 15, 15, (107, 107, 107, 255)); c.border((60, 60, 60, 255))
c.rect(1, 1, 14, 4, (154, 154, 154, 255))
c.line(4, 8, 11, 12, (200, 200, 205, 255), 2); c.rect(9, 6, 12, 9, (120, 120, 126, 255))
save(c, "bancada_modificacoes", block=True)
c = C(); c.rect(0, 0, 15, 15, (217, 199, 154, 255)); c.border((160, 138, 90, 255))
c.rect(6, 4, 10, 4, (74, 54, 28, 255)); c.px(10, 5, (74, 54, 28, 255)); c.px(9, 6, (74, 54, 28, 255))
c.px(8, 7, (74, 54, 28, 255)); c.px(8, 8, (74, 54, 28, 255)); c.px(8, 10, (74, 54, 28, 255))
save(c, "pista", block=True)

# ---------- Models ----------
MODELS = os.path.join(ROOT, "models"); os.makedirs(MODELS, exist_ok=True)
ITEM_MODELS = os.path.join(MODELS, "item"); os.makedirs(ITEM_MODELS, exist_ok=True)
BLOCK_MODELS = os.path.join(MODELS, "block"); os.makedirs(BLOCK_MODELS, exist_ok=True)
BLOCKSTATES = os.path.join(ROOT, "blockstates"); os.makedirs(BLOCKSTATES, exist_ok=True)

BLOCKS = ["bau_da_ordem", "bancada_modificacoes", "pista"]
HANDHELD = {"faca","punhal","bastao","martelo","machete","lanca","cajado","katana","machado","montante","motosserra",
            "pistola","revolver","submetralhadora","espingarda","fuzil_de_caca","fuzil_de_assalto","arco_composto"}

for b in BLOCKS:
    with open(os.path.join(BLOCK_MODELS, b + ".json"), "w") as f:
        json.dump({"parent": "block/cube_all", "textures": {"all": f"ordemparanormal:block/{b}"}}, f, indent=2)
    with open(os.path.join(BLOCKSTATES, b + ".json"), "w") as f:
        json.dump({"variants": {"": {"model": f"ordemparanormal:block/{b}"}}}, f, indent=2)
    with open(os.path.join(ITEM_MODELS, b + ".json"), "w") as f:
        json.dump({"parent": f"ordemparanormal:block/{b}"}, f, indent=2)

texs = sorted(os.listdir(TEX_ITEM))
for t in texs:
    i = t[:-4]
    if i in BLOCKS: continue
    parent = "item/handheld" if i in HANDHELD else "item/generated"
    with open(os.path.join(ITEM_MODELS, i + ".json"), "w") as f:
        json.dump({"parent": parent, "textures": {"layer0": f"ordemparanormal:item/{i}"}}, f, indent=2)
print("texturas:", len(texs), "| blocos:", len(BLOCKS))

# ---------- Lang ----------
NAMES_PT = {
 "faca":"Faca","punhal":"Punhal","bastao":"Bastão","martelo":"Martelo","machete":"Machete","lanca":"Lança",
 "cajado":"Cajado","katana":"Katana","machado":"Machado","montante":"Montante","motosserra":"Motosserra",
 "pistola":"Pistola","revolver":"Revólver","submetralhadora":"Submetralhadora","espingarda":"Espingarda",
 "fuzil_de_caca":"Fuzil de Caça","fuzil_de_assalto":"Fuzil de Assalto","arco_composto":"Arco Composto",
 "balas_leves":"Balas Leves/Curtas","balas_pesadas":"Balas Pesadas/Longas","cartuchos":"Cartuchos","flechas":"Flechas",
 "protecao_leve":"Proteção Leve","protecao_pesada":"Proteção Pesada","escudo_op":"Escudo da Ordem",
 "cicatrizante":"Cicatrizante","granada_fragmentacao":"Granada de Fragmentação","granada_fumaca":"Granada de Fumaça",
 "granada_incendiaria":"Granada Incendiária","granada_atordoamento":"Granada de Atordoamento",
 "mod_certeira":"Modificação: Certeira","mod_cruel":"Modificação: Cruel","mod_perigosa":"Modificação: Perigosa",
 "mod_discreta":"Modificação: Discreta","mod_mira_laser":"Modificação: Mira Laser","mod_silenciador":"Modificação: Silenciador",
 "mod_calibre_grosso":"Modificação: Calibre Grosso","mod_reforcada":"Modificação: Reforçada",
 "bau_da_ordem":"Baú da Ordem","bancada_modificacoes":"Bancada de Modificações","pista":"Bloco de Pista",
 "creative_tab_ordemparanormal_principal":"Ordem Paranormal RPG"}
NAMES_EN = {k: v for k, v in NAMES_PT.items()}
NAMES_EN.update({"faca":"Knife","punhal":"Dirk","bastao":"Baton","martelo":"Hammer","machete":"Machete","lanca":"Spear",
 "cajado":"Staff","machado":"Axe","montante":"Zweihander","motosserra":"Chainsaw","revolver":"Revolver",
 "espingarda":"Shotgun","fuzil_de_caca":"Hunting Rifle","fuzil_de_assalto":"Assault Rifle","arco_composto":"Compound Bow",
 "balas_leves":"Light/Short Bullets","balas_pesadas":"Heavy/Long Bullets","cartuchos":"Shells","flechas":"Arrows",
 "protecao_leve":"Light Armor","protecao_pesada":"Heavy Armor","escudo_op":"Order Shield","cicatrizante":"Healing Salve",
 "granada_fragmentacao":"Frag Grenade","granada_fumaca":"Smoke Grenade","granada_incendiaria":"Incendiary Grenade",
 "granada_atordoamento":"Stun Grenade","mod_certeira":"Mod: Steady","mod_cruel":"Mod: Cruel","mod_perigosa":"Mod: Deadly",
 "mod_discreta":"Mod: Concealed","mod_mira_laser":"Mod: Laser Sight","mod_silenciador":"Mod: Suppressor",
 "mod_calibre_grosso":"Mod: Heavy Caliber","mod_reforcada":"Mod: Reinforced","bau_da_ordem":"Order Chest",
 "bancada_modificacoes":"Weapon Workbench","pista":"Clue Block"})

def prefix(d, kind):
    return {f"{kind}.ordemparanormal.{k}": v for k, v in d.items()}

for lang, names in [("pt_br", NAMES_PT), ("en_us", NAMES_EN)]:
    p = os.path.join(ROOT, "lang", lang + ".json")
    with open(p, encoding="utf-8") as f:
        d = json.load(f)
    d.update(prefix(names, "item"))
    d.update(prefix({k: v for k, v in names.items() if k in BLOCKS}, "block"))
    with open(p, "w", encoding="utf-8") as f:
        json.dump(d, f, ensure_ascii=False, indent=2)
print("lang atualizado")
