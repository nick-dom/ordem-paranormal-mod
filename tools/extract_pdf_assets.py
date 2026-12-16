# -*- coding: utf-8 -*-
"""Extrator offline de artes do PDF local (regra: pipeline híbrido, etapa 1).

Lê o PDF de Ordem Paranormal v0.2 SEM acesso à rede e extrai as imagens
embutidas para tools/assets_cache/pdf/.

Estratégias (em ordem):
1. pypdf/PyPDF2 se instalado (pip install pypdf — opcional, não é exigido);
2. Varredura crua dos streams do PDF:
   - DCTDecode  -> JPEG salvo como-is (.jpg);
   - FlateDecode -> bitmap RGB/cinza reconstruído, redimensionado com filtro
     NEAREST (implementado aqui, sem PIL) e salvo como PNG.
Sem PIL, JPEGs são salvos no tamanho original (aviso no log).

Uso: python tools/extract_pdf_assets.py [caminho_do_pdf]
"""
import os, re, sys, zlib, struct

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "assets_cache", "pdf")
CANDIDATOS = [
    r"C:\Users\cruzc\AppData\Roaming\le-chat-desktop\code-attachments\af38470f-b42a-4be9-cd41-d42f4c9fca24\f2c7ee60-a45f-4ba3-8d0e-d185f79d191d\a0bd9a36-cc87-4fe4-b7f9-52da5e3f0b69-outros---ordem-paranormal.pdf",
    os.path.join(HERE, "ordem-paranormal.pdf"),
]

def achar_pdf(arg=None):
    if arg and os.path.isfile(arg):
        return arg
    for c in CANDIDATOS:
        if os.path.isfile(c):
            return c
    return None

# ---------------- PNG writer (sem dependências) ----------------
def png_write(path, w, h, rows_rgba):
    raw = b""
    for row in rows_rgba:
        raw += b"\x00" + b"".join(bytes(p) for p in row)
    def ch(t, d):
        return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)
    open(path, "wb").write(b"\x89PNG\r\n\x1a\n"
        + ch(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
        + ch(b"IDAT", zlib.compress(raw)) + ch(b"IEND", b""))

def nearest_resize(rows, w, h, tw, th):
    out = []
    for ty in range(th):
        sy = min(h - 1, ty * h // th)
        row = rows[sy]
        linha = []
        for tx in range(tw):
            sx = min(w - 1, tx * w // tw)
            linha.append(row[sx])
        out.append(linha)
    return out

# ---------------- Varredura crua do PDF ----------------
STREAM_RE = re.compile(rb"<<([^>]*?/Subtype\s*/Image[^>]*?)>>\s*stream\r?\n")

def extrair_cru(pdf_bytes, destino):
    n_jpg = n_png = 0
    for m in STREAM_RE.finditer(pdf_bytes):
        dic = m.group(1)
        start = m.end()
        end = pdf_bytes.find(b"endstream", start)
        if end < 0:
            continue
        dados = pdf_bytes[start:end].rstrip(b"\r\n")

        def inteiro(chave, padrao=0):  # noqa
            mm = re.search(rb"/" + chave.encode() + rb"\s+(-?\d+)", dic)
            return int(mm.group(1)) if mm else padrao

        w, h = inteiro("Width"), inteiro("Height")
        if w <= 0 or h <= 0:
            continue
        filtro = b"DCTDecode" if b"/DCTDecode" in dic else (b"FlateDecode" if b"/FlateDecode" in dic else None)
        try:
            if filtro == b"DCTDecode":
                n_jpg += 1
                open(os.path.join(destino, f"pdf_img_{n_jpg:03d}.jpg"), "wb").write(dados)
                continue
            if filtro != b"FlateDecode":
                continue
            bruto = zlib.decompress(dados)
            bpc = inteiro("BitsPerComponent", 8)
            cinza = b"/DeviceGray" in dic or b"/CalGray" in dic
            # Paletas/CMYK: pula (raro em ilustrações; evita lixo colorido)
            if b"/Indexed" in dic or b"/CMYK" in dic:
                continue
            comp = 1 if cinza else 3
            esperado = w * h * comp * (bpc // 8)
            if len(bruto) < esperado:
                continue
            if bpc != 8:
                continue
            rows = []
            for y in range(h):
                linha = []
                off = y * w * comp
                for x in range(w):
                    if cinza:
                        g = bruto[off + x]
                        linha.append((g, g, g, 255))
                    else:
                        i = off + x * 3
                        linha.append((bruto[i], bruto[i+1], bruto[i+2], 255))
                rows.append(linha)
            tw, th = (32, 32) if max(w, h) < 256 else (64, 64)
            png_write(os.path.join(destino, f"pdf_img_{n_png+n_jpg+1:03d}_{w}x{h}.png"),
                      tw, th, nearest_resize(rows, w, h, tw, th))
            n_png += 1
        except Exception:
            continue
    return n_jpg, n_png

def main():
    os.makedirs(OUT, exist_ok=True)
    pdf = achar_pdf(sys.argv[1] if len(sys.argv) > 1 else None)
    if not pdf:
        print("[extract] PDF não encontrado. Passe o caminho como argumento.")
        return 1
    print(f"[extract] Lendo {pdf} (offline, sem rede)...")
    bruto = open(pdf, "rb").read()
    # 1) pypdf se disponível
    try:
        import pypdf  # type: ignore
        n = 0
        r = pypdf.PdfReader(pdf)
        for pg in r.pages:
            for nome, img in (pg.images or {}).items():
                try:
                    open(os.path.join(OUT, f"pdf_p{n:03d}_{nome}"), "wb").write(img.data)
                    n += 1
                except Exception:
                    pass
        print(f"[extract] pypdf: {n} imagens extraídas.")
    except ImportError:
        n_jpg, n_png = extrair_cru(bruto, OUT)
        print(f"[extract] varredura crua: {n_jpg} JPEG + {n_png} PNG (NEAREST) em {OUT}")
    print("[extract] Concluído. Copie as artes desejadas para")
    print("  src/main/resources/assets/ordemparanormal/textures/{item,ritual,entity}/")
    return 0

if __name__ == "__main__":
    sys.exit(main())
