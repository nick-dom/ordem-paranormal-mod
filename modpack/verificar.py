#!/usr/bin/env python3
"""Verifica quais mods do pack Ordem Paranormal já estão instalados na instância.

Uso: python modpack/verificar.py <pasta-da-instancia>
Procura os .hmod em <instancia>/horizon-mods/ (e horizon-native-mods/) e lista
os ausentes, com o nome exato a buscar no launcher (Mods -> Horizon).
"""
import os
import sys

PACK = {
    "dynamicfps": "Dynamic FPS",
    "imfast": "I'm Fast",
    "gamma": "Gamma",
    "fog_control": "Simple Fog Control",
    "nocturne": "Nocturne",
    "ambientsounds": "AmbientSounds",
    "enhancedvisuals": "EnhancedVisuals",
    "sound_physics_remastered": "Sound Physics Remastered",
    "visuality": "Visuality",
    "voice_chat": "Voice Chat",
    "chat_heads": "Chat Heads",
    "zoom": "Zoom",
    "inventory_blur": "Inventory Blur (opcional)",
    "fps_overlay": "FPS Counter (opcional)",
}

def main():
    if len(sys.argv) != 2 or not os.path.isdir(sys.argv[1]):
        print(__doc__)
        return 1
    inst = sys.argv[1]
    instalados = set()
    for sub in ("horizon-mods", "horizon-native-mods"):
        d = os.path.join(inst, sub)
        if os.path.isdir(d):
            for f in os.listdir(d):
                instalados.add(os.path.splitext(f)[0].lower())
    faltando = []
    for mid, nome in PACK.items():
        if any(mid in i for i in instalados):
            print(f"  OK       {nome}")
        else:
            faltando.append(nome)
    if faltando:
        print("\nFaltando (buscar no launcher, aba Mods -> Horizon):")
        for n in faltando:
            print(f"  - {n}")
    else:
        print("\nPack completo. Boa sessão, agente.")
    return 0

if __name__ == "__main__":
    sys.exit(main())
