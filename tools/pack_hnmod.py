#!/usr/bin/env python
"""Empacota o native mod .hnmod (bundle de mixins Rust do Horizon).

Junta horizon-native.json com mixins/ordemparanormal/ e grava:
  - dist/ordemparanormal-<versao>.hnmod
  - C:\\Users\\cruzc\\AppData\\Roaming\\horizon\\instances\\vanilla-26-3\\horizon-native-mods\\ordemparanormal.hnmod

O build nativo (compilar o jogo com os mixins) é feito pelo launcher:
  horizon-launcher native-build --instance vanilla-26-3 --trust-native-code
(ou o botão "Rebuild" na página de Mods — decisão de confiança do jogador).

Uso: python tools/pack_hnmod.py
"""
import json
import os
import re
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MIXINS = os.path.join(ROOT, 'mixins', 'ordemparanormal')
INSTANCE = (os.environ.get('APPDATA', '') +
            r'\horizon\instances\vanilla-26-3\horizon-native-mods')

HORIZON_REV = '280c0ed1227262fda4972902acc7302334e3574d'
MIXINS_REV = '5a64af938ec86b00d53d16a408aabc0038fb3e57'
GAME = '26.3'

mixin_toml = open(os.path.join(MIXINS, 'horizon-mixin.toml'), encoding='utf-8').read()
version = re.search(r'^version\s*=\s*"([^"]+)"', mixin_toml, re.M).group(1)

manifest = {
    'schema': 1,
    'id': 'ordemparanormal',
    'version': version,
    'game': GAME,
    'horizon': HORIZON_REV,
    'mixins': MIXINS_REV,
}

entries = [('horizon-native.json',
            (json.dumps(manifest, indent=2) + '\n').encode('utf-8'))]
for fn in sorted(os.listdir(MIXINS)):
    entries.append((f'mixins/ordemparanormal/{fn}',
                    open(os.path.join(MIXINS, fn), 'rb').read()))

os.makedirs(os.path.join(ROOT, 'dist'), exist_ok=True)
out_repo = os.path.join(ROOT, 'dist', f'ordemparanormal-{version}.hnmod')
with zipfile.ZipFile(out_repo, 'w', zipfile.ZIP_DEFLATED) as z:
    for arc, data in entries:
        z.writestr(arc, data)

os.makedirs(INSTANCE, exist_ok=True)
out_inst = os.path.join(INSTANCE, 'ordemparanormal.hnmod')
with zipfile.ZipFile(out_inst, 'w', zipfile.ZIP_DEFLATED) as z:
    for arc, data in entries:
        z.writestr(arc, data)

print(f'versao {version}: {len(entries)} entradas')
print(out_repo)
print(out_inst)
