#!/usr/bin/env python
"""Empacota o content mod .hmod do Horizon.

Junta horizon-content/horizon-mod.toml (+ README/CREDITS) com os assets e
dados vanilla de src/main/resources e grava:
  - dist/ordemparanormal-<versao>.hmod
  - C:\\Users\\cruzc\\AppData\\Roaming\\horizon\\instances\\vanilla-26-3\\horizon-mods\\ordemparanormal.hmod

Uso: python tools/pack_hmod.py
Validar depois com o probe: hmod-test/target/release/probe.exe <caminho do .hmod>
"""
import json
import os
import re
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, 'src', 'main', 'resources')
HC = os.path.join(ROOT, 'horizon-content')
INSTANCE = (os.environ.get('APPDATA', '') +
            r'\horizon\instances\vanilla-26-3\horizon-mods')

manifest = open(os.path.join(HC, 'horizon-mod.toml'), encoding='utf-8').read()
version = re.search(r'^version\s*=\s*"([^"]+)"', manifest, re.M).group(1)

entries = [('horizon-mod.toml', manifest.encode('utf-8'))]
for name in ('README.md', 'CREDITS.md'):
    p = os.path.join(HC, name)
    if os.path.exists(p):
        entries.append((name, open(p, 'rb').read()))

for top in ('assets', 'data'):
    base = os.path.join(RES, top)
    for dirpath, _dirs, files in os.walk(base):
        for fn in files:
            full = os.path.join(dirpath, fn)
            arc = os.path.relpath(full, RES).replace('\\', '/')
            entries.append((arc, open(full, 'rb').read()))

# Sanidade: nenhum nome fora do que o Horizon aceita ([a-z0-9_.-/]).
for arc, _ in entries:
    if not re.fullmatch(r'[A-Za-z0-9_.\-/]+', arc):
        raise SystemExit(f'nome de arquivo invalido para o Horizon: {arc}')

os.makedirs(os.path.join(ROOT, 'dist'), exist_ok=True)
out_repo = os.path.join(ROOT, 'dist', f'ordemparanormal-{version}.hmod')
with zipfile.ZipFile(out_repo, 'w', zipfile.ZIP_DEFLATED) as z:
    for arc, data in entries:
        z.writestr(arc, data)

os.makedirs(INSTANCE, exist_ok=True)
out_inst = os.path.join(INSTANCE, 'ordemparanormal.hmod')
with zipfile.ZipFile(out_inst, 'w', zipfile.ZIP_DEFLATED) as z:
    for arc, data in entries:
        z.writestr(arc, data)

print(f'versao {version}: {len(entries)} entradas')
print(out_repo)
print(out_inst)
