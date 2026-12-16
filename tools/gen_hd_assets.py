# -*- coding: utf-8 -*-
"""Assets HD offline: armas 32x32 (+ variantes silenciador/laser), itens,
símbolos rituais 64x64 e skins de entidades 64x64 + camadas emissivas."""
import zlib, struct, os, json, random

ROOT = r"C:\Users\cruzc\Projects\ordem-paranormal-mod\src\main\resources\assets\ordemparanormal"
TI = os.path.join(ROOT, "textures", "item")
TR = os.path.join(ROOT, "textures", "ritual")
TE = os.path.join(ROOT, "textures", "entity")
for d in (TI, TR, TE):
    os.makedirs(d, exist_ok=True)

def png(path, size, px):
    raw = b""
    for row in px:
        raw += b"\x00" + b"".join(struct.pack("4B", *(tuple(p) + (255,) * (4 - len(p)))) for p in row)
    def ch(t, d):
        return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)
    open(path, "wb").write(b"\x89PNG\r\n\x1a\n" + ch(b"IHDR", struct.pack(">IIBBBBB", size, size, 8, 6, 0, 0, 0))
                           + ch(b"IDAT", zlib.compress(raw)) + ch(b"IEND", b""))

class C:
    def __init__(self, s=32):
        self.s = s
        self.p = [[(0, 0, 0, 0)] * s for _ in range(s)]
    def px(self, x, y, c):
        if 0 <= x < self.s and 0 <= y < self.s:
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
            if x0 == x1 and y0 == y1: break
            e2 = 2 * err
            if e2 > -dy: err -= dy; x0 += sx
            if e2 < dx: err += dx; y0 += sy
    def outline(self, c):
        self.rect(0, 0, self.s - 1, 0, c); self.rect(0, self.s - 1, self.s - 1, self.s - 1, c)
        self.rect(0, 0, 0, self.s - 1, c); self.rect(self.s - 1, 0, self.s - 1, self.s - 1, c)
    def metal(self, x0, y0, x1, y1, base=(150,155,165)):
        """Bloco metálico com sombreamento vertical e brilho especular."""
        for y in range(y0, y1 + 1):
            f = 0.75 + 0.45 * (1 - (y - y0) / max(1, (y1 - y0)))
            col = tuple(min(255, int(v * f)) for v in base) + (255,)
            self.rect(x0, y, x1, y, col)
        self.rect(x0, y0, x1, y0, tuple(min(255, v + 60) for v in base) + (255,))
        self.rect(x0, y1, x1, y1, tuple(max(0, v - 50) for v in base) + (255,))
    def grip(self, x0, y0, x1, y1, base=(96,64,36)):
        for y in range(y0, y1 + 1):
            col = tuple(max(0, v - (8 if y % 2 else 0)) for v in base) + (255,)
            self.rect(x0, y, x1, y, col)
        for y in range(y0 + 1, y1, 3):
            self.rect(x0, y, x1, y, tuple(max(0, v - 25) for v in base) + (255,))

STEEL = (165, 170, 180); DARK = (52, 54, 60); DARKL = (88, 91, 100)
WOOD = (110, 74, 42); RED = (183, 28, 28); GOLD = (222, 178, 62)

def save(c, name):
    png(os.path.join(TI, name + ".png"), c.s, c.p)

# ---------- Armas 32x32 (horizontais, cano à direita) ----------
def pistola(c, laser=False, sil=False):
    c.metal(14, 10, 30, 15, DARKL if not sil else (70, 75, 85))
    if sil: c.metal(30, 11, 31, 14, (60, 65, 75))                    # silenciador
    c.metal(8, 13, 15, 18, DARK)                                     # corpo
    c.grip(8, 18, 13, 28)                                            # cabo
    c.rect(9, 19, 12, 26, (120, 84, 48, 255))
    c.rect(14, 15, 15, 16, (30, 30, 34, 255))                        # gatilho
    c.rect(13, 10, 14, 11, (200, 205, 215, 255))                     # mira
    if laser: c.px(31, 12, (255, 30, 60, 255)); c.px(30, 12, (255, 120, 140, 180))
def revolver(c, laser=False, sil=False):
    c.metal(16, 10, 30, 14, STEEL)
    c.metal(11, 9, 17, 17, (185, 190, 200))                          # tambor
    c.rect(13, 11, 15, 15, (90, 95, 105, 255))
    c.metal(9, 14, 13, 17, DARK)
    c.grip(8, 17, 12, 27)
    if laser: c.px(31, 11, (255, 30, 60, 255))
def submetralhadora(c, laser=False, sil=False):
    c.metal(16, 9, 29, 12, DARKL)
    if sil: c.metal(29, 9, 31, 11, (60, 65, 75))
    c.metal(8, 9, 17, 16, DARK)
    c.rect(11, 16, 14, 27, (40, 42, 48, 255))                        # carregador
    c.rect(11, 16, 14, 27, (40, 42, 48, 255))
    for y in range(18, 26, 3): c.rect(11, y, 14, y, (25, 26, 30, 255))
    c.grip(7, 16, 10, 24)
    c.rect(5, 11, 8, 14, (70, 72, 80, 255))                          # coronha dobrável
    if laser: c.px(30, 9, (255, 30, 60, 255))
def espingarda(c, laser=False, sil=False):
    c.metal(12, 11, 31, 14, (140, 145, 155))
    c.metal(12, 15, 24, 17, (100, 105, 115))                         # tubo
    c.grip(2, 13, 11, 22, (88, 58, 32))                              # coronha
    c.grip(14, 18, 20, 21, WOOD)                                     # bombeamento
    c.rect(31, 12, 31, 13, (30, 30, 34, 255))
def fuzil_caca(c, laser=False, sil=False):
    c.metal(14, 10, 31, 12, (150, 155, 165))
    c.metal(10, 12, 16, 16, DARK)
    c.grip(1, 13, 10, 22, (88, 58, 32))
    c.rect(18, 6, 25, 9, (35, 38, 44, 255))                          # luneta
    c.rect(19, 7, 20, 8, (90, 200, 255, 255))                        # lente
    c.grip(11, 16, 14, 22)
    if sil: c.metal(31, 10, 31, 12, (60, 65, 75))
def fuzil_assalto(c, laser=False, sil=False):
    c.metal(18, 10, 31, 13, DARKL)
    if sil: c.metal(31, 10, 31, 13, (60, 65, 75))
    c.metal(8, 10, 19, 16, DARK)
    c.rect(12, 16, 15, 27, (40, 42, 48, 255))                        # carregador curvo
    c.rect(5, 11, 8, 15, (70, 72, 80, 255))                          # coronha
    c.grip(9, 16, 11, 22)
    c.rect(20, 7, 22, 9, (200, 205, 215, 255))                       # alça de mira
    if laser: c.px(31, 10, (255, 30, 60, 255))

def katana(c):
    for i in range(20):
        y = 24 - i
        c.rect(8 + i, y - 1, 9 + i, y, (215, 220, 228, 255))
        c.px(9 + i, y, (240, 243, 248, 255))
    c.line(7, 25, 9, 24, GOLD, 2)                                    # tsuba
    for i in range(5):
        c.rect(3 + i, 27 - i // 2, 4 + i, 28 - i // 2, (120, 30, 30, 255) if i % 2 else (60, 20, 20, 255))
def montante(c):
    c.line(6, 26, 22, 10, (175, 180, 190), 3)
    c.line(7, 26, 23, 10, (215, 220, 228), 1)
    c.line(4, 22, 9, 27, GOLD, 2)                                    # guarda ampla
    c.grip(2, 27, 5, 29, (70, 45, 25))
    c.rect(1, 29, 3, 30, GOLD)
def motosserra(c):
    c.metal(2, 12, 10, 22, (200, 96, 24))                            # corpo laranja
    c.rect(3, 14, 9, 16, (150, 66, 14, 255))
    c.metal(10, 9, 28, 16, (120, 125, 135))                          # barra
    c.rect(10, 8, 28, 9, (60, 62, 70, 255))
    for x in range(11, 28, 3): c.px(x, 7, (30, 30, 34, 255))         # dentes
    c.rect(9, 6, 12, 9, (220, 90, 20, 255))                          # pegada
    c.px(29, 12, (255, 220, 120, 255))
def lanterna_uv(c):
    c.metal(4, 12, 22, 22, (40, 42, 52))
    c.rect(5, 14, 20, 15, (25, 26, 32, 255))
    c.metal(22, 10, 28, 24, (150, 80, 255))                          # lente UV
    c.rect(23, 13, 27, 21, (210, 170, 255, 255))
    c.grip(8, 22, 14, 29, (55, 55, 65))
    c.rect(2, 14, 4, 20, (70, 72, 84, 255))                          # botões
def radio(c):
    c.metal(6, 6, 22, 26, (46, 48, 55))
    c.rect(8, 9, 20, 15, (30, 32, 38, 255))                          # tela
    c.rect(9, 11, 13, 13, (90, 200, 80, 255))                        # sinal
    for y in range(18, 25, 2): c.rect(8, y, 20, y, (28, 29, 34, 255))
    c.line(24, 4, 27, 9, (120, 125, 135), 1)                         # antena
    c.rect(24, 18, 27, 21, (200, 60, 40, 255))                       # botão PTT
def cicatrizante(c):
    c.rect(10, 4, 21, 8, (200, 225, 235, 190))                       # gargalo
    c.rect(13, 2, 18, 4, (235, 235, 235, 255))                       # tampa
    c.rect(7, 8, 24, 28, (200, 225, 235, 160))                       # frasco
    c.rect(7, 16, 24, 28, (198, 40, 40, 220))                        # líquido
    c.rect(9, 12, 22, 14, (255, 255, 255, 200))                      # brilho
    c.rect(10, 19, 21, 20, (255, 255, 255, 120))                     # rótulo

GUNS = {
    "pistola": pistola, "revolver": revolver, "submetralhadora": submetralhadora,
    "espingarda": espingarda, "fuzil_de_caca": fuzil_caca, "fuzil_de_assalto": fuzil_assalto,
}
for name, fn in GUNS.items():
    c = C(32); fn(c); save(c, name)
    c = C(32); fn(c, sil=True); save(c, name + "_silenciado")
    c = C(32); fn(c, laser=True); save(c, name + "_laser")
for name, fn in [("katana", katana), ("montante", montante), ("motosserra", motosserra),
                 ("lanterna_uv", lanterna_uv), ("radio_comunicador", radio), ("cicatrizante", cicatrizante)]:
    c = C(32); fn(c); save(c, name)

# ---------- Modelos com predicados (silenciador / mira laser) ----------
def write_model(name, texture, overrides=None):
    m = {"parent": "item/handheld", "textures": {"layer0": "ordemparanormal:item/" + texture}}
    if overrides: m["overrides"] = overrides
    json.dump(m, open(os.path.join(ROOT, "models", "item", name + ".json"), "w"), indent=2)

for name in GUNS:
    write_model(name, name, overrides=[
        {"predicate": {"ordemparanormal:silenciado": 1}, "model": f"ordemparanormal:item/{name}_silenciado"},
        {"predicate": {"ordemparanormal:laser": 1}, "model": f"ordemparanormal:item/{name}_laser"},
    ])
    write_model(name + "_silenciado", name + "_silenciado")
    write_model(name + "_laser", name + "_laser")
write_model("radio_comunicador", "radio_comunicador")

# ---------- Símbolos rituais 64x64 (círculos ritualísticos) ----------
def simbolo(elemento, cor, cor2):
    c = C(64)
    cx = cy = 31.5
    for a in range(0, 3600, 8):
        import math
        ang = a / 10.0 * math.pi / 180
        r1, r2 = 26, 29
        x1, y1 = cx + r1 * math.cos(ang), cy + r1 * math.sin(ang)
        x2, y2 = cx + r2 * math.cos(ang), cy + r2 * math.sin(ang)
        c.line(int(x1), int(y1), int(x2), int(y2), cor, 1)
    for a in range(0, 3600, 120):  # triângulo interno
        import math
        pts = []
        for k in range(3):
            ang = (a / 10 + k * 120) * math.pi / 180
            pts.append((int(cx + 20 * math.cos(ang)), int(cy + 20 * math.sin(ang))))
        c.line(*pts[0], *pts[1], cor2, 1); c.line(*pts[1], *pts[2], cor2, 1); c.line(*pts[2], *pts[0], cor2, 1)
    for a in range(0, 360, 45):  # runas no anel
        import math
        ang = a * math.pi / 180
        x, y = int(cx + 24 * math.cos(ang)), int(cy + 24 * math.sin(ang))
        c.rect(x - 1, y - 1, x + 1, y + 1, (255, 255, 255, 200))
    c.px(31, 31, cor); c.px(32, 31, cor); c.px(31, 32, cor2); c.px(32, 32, cor2)
    png(os.path.join(TR, "simbolo_" + elemento + ".png"), 64, c.p)

simbolo("sangue", (140, 20, 20, 230), (200, 40, 40, 200))
simbolo("morte", (40, 40, 45, 230), (90, 95, 100, 200))
simbolo("conhecimento", (190, 150, 40, 230), (250, 210, 90, 200))
simbolo("energia", (120, 40, 200, 230), (80, 220, 255, 200))
simbolo("medo", (200, 200, 210, 200), (255, 255, 255, 160))

# ---------- Skins de entidades 64x64 + camada emissiva ----------
def skin(path, base, dark, glow_eyes=True, glow_color=(255, 240, 160)):
    rnd = random.Random(hash(path) & 0xffff)
    c = C(64)
    for y in range(64):
        for x in range(64):
            f = rnd.uniform(0.7, 1.05)
            col = tuple(min(255, int(v * f)) for v in (base if y > 20 else dark)) + (255,)
            c.p[y][x] = col
    # barriga/ventre mais claro
    for y in range(20, 30):
        for x in range(64):
            c.p[y][x] = tuple(min(255, int(v * 1.15)) for v in dark) + (255,)
    png(os.path.join(TE, path + ".png"), 64, c.p)
    # camada emissiva: transparente com olhos brilhantes (face frontal da cabeça 8x8 @ (8,8))
    g = C(64)
    if glow_eyes:
        for ex, ey in [(10, 12), (13, 12)]:
            g.rect(ex, ey, ex + 1, ey + 1, glow_color + (255,))
            g.px(ex, ey + 1, glow_color + (140,))
    png(os.path.join(TE, path + "_glow.png"), 64, g.p)

skin("paranormal_bestial", (120, 30, 30), (70, 15, 15), glow_color=(255, 80, 60))
skin("paranormal_esguio", (95, 105, 90), (55, 60, 50), glow_color=(160, 255, 120))
skin("paranormal_flutuante", (110, 60, 190), (60, 30, 120), glow_color=(180, 120, 255))
print("assets HD ok")
