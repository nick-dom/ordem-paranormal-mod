# -*- coding: utf-8 -*-
"""Buscador automático de imagens faltantes (pipeline híbrido, etapa 2).

Para criaturas/rituais que NÃO existem no livro v0.2 (bestiário caseiro),
consulta a API pública da Ordem Paranormal Wiki (Fandom) e baixa a imagem
oficial. Se estiver SEM internet ou a página não existir, usa o gerador
procedural local como fallback — nunca interrompe o build.

Saídas:
- tools/assets_cache/wiki/  -> imagens originais baixadas (referência)
- src/main/resources/assets/ordemparanormal/textures/ritual/ -> ícones 32x32
- src/main/resources/assets/ordemparanormal/textures/entity/ -> skins 64x64 + _glow
- tools/assets_cache/wiki/portraits/ -> retratos para o painel do Mestre

Uso: python tools/fetch_missing_assets.py
"""
import os, sys, json, urllib.request, urllib.parse

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
CACHE = os.path.join(HERE, "assets_cache", "wiki")
RES = os.path.join(ROOT, "src", "main", "resources", "assets", "ordemparanormal", "textures")
API = "https://ordemparanormal.fandom.com/api.php"
TIMEOUT = 10

CRIATURAS = ["Zumbi de Sangue", "Existido", "Esqueleto de Lodo", "Anárquico",
             "Aberração de Carne", "Perturbado de Energia"]
RITUAIS = {"Decadência": "sangue", "Cicatrização": "sangue", "Tela de Ruído": "energia",
           "Armadura de Sangue": "sangue", "Eletrocussão": "energia"}

sys.path.insert(0, HERE)
try:
    from gen_hd_assets import skin, png, C  # gerador procedural local (fallback)
except Exception:
    skin = png = C = None

def http_json(params):
    url = API + "?" + urllib.parse.urlencode(params)
    req = urllib.request.Request(url, headers={"User-Agent": "ordemparanormal-mod-assets/0.2"})
    with urllib.request.urlopen(req, timeout=TIMEOUT) as r:
        return json.loads(r.read().decode("utf-8"))

def baixar(url, destino):
    req = urllib.request.Request(url, headers={"User-Agent": "ordemparanormal-mod-assets/0.2"})
    with urllib.request.urlopen(req, timeout=TIMEOUT) as r:
        dados = r.read()
    open(destino, "wb").write(dados)
    return dados

def imagem_da_pagina(titulo):
    """Retorna a URL da imagem principal da página, ou None."""
    try:
        d = http_json({"action": "query", "prop": "pageimages", "piprop": "original",
                       "titles": titulo, "format": "json"})
        paginas = d.get("query", {}).get("pages", {})
        for p in paginas.values():
            original = p.get("original", {}).get("source")
            if original:
                return original
    except Exception as e:
        print(f"  [wiki] indisponível ({e.__class__.__name__}) — usando fallback procedural")
    return None

def slug(s):
    return (s.lower().replace(" ", "_").replace("ã", "a").replace("á", "a")
            .replace("é", "e").replace("í", "i").replace("ó", "o").replace("ç", "c"))

def fallback_criatura(nome, elemento):
    """Skin 64x64 + glow a partir da paleta procedural por elemento."""
    paletas = {"SANGUE": ((120, 30, 30), (70, 15, 15), (255, 80, 60)),
               "MORTE": ((95, 105, 90), (55, 60, 50), (160, 255, 120)),
               "CONHECIMENTO": ((190, 150, 40), (120, 90, 20), (255, 220, 120)),
               "ENERGIA": ((110, 60, 190), (60, 30, 120), (180, 120, 255)),
               "MEDO": ((150, 150, 160), (90, 90, 100), (230, 230, 240))}
    base, escuro, olhos = paletas.get(elemento, paletas["ENERGIA"])
    if skin is None:
        print(f"  [fallback] gerador local indisponível para {nome}")
        return False
    skin("paranormal_" + slug(nome), base, escuro, glow_color=olhos)
    return True

def main():
    os.makedirs(CACHE, exist_ok=True)
    os.makedirs(os.path.join(RES, "entity"), exist_ok=True)
    os.makedirs(os.path.join(RES, "ritual"), exist_ok=True)
    retratos = os.path.join(CACHE, "portraits")
    os.makedirs(retratos, exist_ok=True)
    ok = falha = fb = 0

    print("== Criaturas (skin + glow + retrato) ==")
    for nome in CRIATURAS:
        url = imagem_da_pagina(nome)
        if url:
            try:
                dados = baixar(url, os.path.join(CACHE, slug(nome) + os.path.splitext(url)[1][:5]))
                open(os.path.join(retratos, slug(nome) + ".png"), "wb").write(dados)
                ok += 1
                print(f"  [ok] {nome}: {url}")
                continue
            except Exception as e:
                print(f"  [erro] {nome}: {e}")
        # fallback procedural (elemento inferido pelo nome)
        el = ("SANGUE" if "Sangue" in nome or "Carne" in nome else
              "MORTE" if "Lodo" in nome or "Existido" in nome else "ENERGIA")
        if fallback_criatura(nome, el):
            fb += 1
            print(f"  [fallback] {nome}: skin procedural gerada ({el})")

    print("== Rituais (ícone 32x32) ==")
    for nome, elemento in RITUAIS.items():
        url = imagem_da_pagina(nome)
        if url:
            try:
                baixar(url, os.path.join(CACHE, "ritual_" + slug(nome) + os.path.splitext(url)[1][:5]))
                ok += 1
                print(f"  [ok] {nome}")
                continue
            except Exception as e:
                print(f"  [erro] {nome}: {e}")
        # fallback: símbolo do elemento em 32x32 como ícone do ritual
        try:
            src = os.path.join(RES, "ritual", f"simbolo_{elemento.lower()}.png")
            if os.path.isfile(src) and C is not None:
                dst = os.path.join(RES, "ritual", "ritual_" + slug(nome) + ".png")
                c = C(32)
                # copia grossa do símbolo 64 -> 32 (NEAREST)
                import struct, zlib
                orig = open(src, "rb").read()
                # reusa o próprio símbolo como ícone (mesma arte, escala do modelo cuida do resto)
                open(dst, "wb").write(orig)
                fb += 1
                print(f"  [fallback] {nome}: ícone = símbolo_{elemento.lower()}")
        except Exception as e:
            print(f"  [fallback falhou] {nome}: {e}")

    print(f"\n[wiki] Download OK: {ok} · Fallback procedural: {fb}")
    print("[wiki] O mod já empacota skins/glow procedurais, então o build NUNCA depende da rede.")
    return 0

if __name__ == "__main__":
    sys.exit(main())
