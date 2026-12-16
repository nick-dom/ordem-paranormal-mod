# Créditos & Licenças — Ordem Paranormal RPG (Horizon)

Padrão de atribuição do projeto: **cada recurso de terceiros** (arte, som, código, mod)
listado com autor(es), fonte, licença e o que foi modificado. Recursos próprios estão
marcados como **Original**.

---

## 1. Sistema de RPG

| Recurso | Autor(es) | Fonte | Licença | Modificações |
|---|---|---|---|---|
| Ordem Paranormal RPG (v0.2 Beta — regras, classes, origens, arsenal, condições) | Cellbit / Ordem Paranormal | [ordemparanormal.com.br](https://www.ordemparanormal.com.br/) | Todos os direitos reservados ao autor | **Adaptação de fã não-oficial, sem fins lucrativos**: mecânicas reinterpretadas para Minecraft Horizon. Nenhum texto integral do livro é distribuído. |

## 2. Assets do mod (`.hmod`) — todos **Originais**

| Recurso | Origem | Licença |
|---|---|---|
| Texturas de itens, blocos e ícones (`assets/ordemparanormal/textures/`) | Geradas proceduralmente para este projeto (scripts em `tools/gen_textures.py` e geradores ad-hoc) | Mesma licença do projeto |
| Texturas da HUD v1.1 (`textures/gui/sprites/hud/`: barras PV/PE/SAN, moldura `painel`, ícones de defesa/carga/munição/reação, ícones de condições, glows de crítico/desastre) | Geradas proceduralmente (pixel art programática 8×8 / 16×8 / 32×8 / 64×64) | Mesma licença do projeto |
| Sons de interface e ambiente do mod (notas, plings) | Usa os sons nativos do Horizon/Minecraft via `sounds.json` do jogo — **nenhum áudio de terceiros é redistribuído** | — |
| Código Rust (`mixins/ordemparanormal/`) | Escrito para este projeto com a API de mixins nativos do Horizon | Mesma licença do projeto |
| Textura `livro_mestre.png` | Derivada recolorida da `manual_agente.png` **deste mesmo projeto** (escarlate/dourado) | Mesma licença do projeto |

## 3. Modpack recomendado (`modpack/`) — mods de terceiros

Instalados **pelo launcher do Horizon** (catálogo revisado:
[horizon-rust/horizon-mods](https://github.com/horizon-rust/horizon-mods) ·
[playhorizon.dev/mods](https://playhorizon.dev/mods)). Nenhum binário de terceiros é
redistribuído neste repositório — os créditos abaixo cobrem o que o modpack referencia.

### Atmosfera de terror & investigação

| Mod (catálogo Horizon) | Autor(es) do port | Obra original / autor | Licença | Papel no modpack |
|---|---|---|---|---|
| **AmbientSounds** (`native-mod`) | AdLf0208 | [AmbientSounds](https://github.com/CreativeMD/AmbientSounds) — CreativeMD, AriaFreeze | LGPL-3.0-only | Camadas ambientes de caverna/vento/tempestade com fade |
| **EnhancedVisuals** (`native-mod`) | ports (CreativeMD, AriaFreeze, Sonicjumper, chase0023 no original) | [EnhancedVisuals](https://github.com/CreativeMD/EnhancedVisuals) — CreativeMD | LGPL-3.0-only | Sangue, vinhetas de dano, batimentos cardíacos — reforça *Machucado* e SAN baixa |
| **Sound Physics Remastered** (`native-mod`) | Sparticle62ops (port), henkelmax (original) | [Sound Physics Remastered](https://github.com/henkelmax/Sound-Physics-Remastered) | GPL-3.0-only | Reverb/oclusão de som (sussurros em corredores). *Port ainda parcial: efeito total depende do hook de playback* |
| **Nocturne** (`.hshader`) | Mikolaj Labuda | Original | MIT | Sombras e escuridão atmosférica |
| **Gamma** (`native-mod`) | qwinterx | Original | MIT | Controle de brilho para cenas noturnas |
| **Simple Fog Control** (`native-mod`) | ez-ok | Original | MIT | Névoa densa configurável |
| **Visuality** (`native-mod`) | ZiQu-dev (port), PinkGoosik (original) | [Visuality](https://github.com/PinkGoosik/visuality) | MIT | Partículas ambientes (brilhos, faíscas) |

### Social / mesa de RPG

| Mod | Autor(es) do port | Obra original | Licença | Papel |
|---|---|---|---|---|
| **Voice Chat** (`native-mod`) | JKearnsl | Original (proximidade) | MIT | Voz por proximidade — ideal para sessões de mesa |
| **Chat Heads** (`native-mod`) | OrangeRosee | Original | MPL-2.0 | Rostos no chat — imersão da mesa |

### Qualidade de vida & performance

| Mod | Autor(es) | Licença | Papel |
|---|---|---|---|
| **Dynamic FPS** (`native-mod`) | Jorungandr | MIT | FPS reduzido em segundo plano (host de LAN) |
| **I'm Fast** (`native-mod`) | Bielhiss, Gabriel Hiss, AdLf0208 | MIT | Otimização geral |
| **Zoom** (`mod`, Official) | Horizon | MIT | Zoom de investigação (inspecionar pistas de longe) |
| **FPS Counter** (`mod`, Official) | Horizon | MIT | Diagnóstico leve de performance |
| **Inventory Blur** (`native-mod`, **opcional**) | Enchanted-Games, sparticle | **CC-BY-NC-4.0** (uso não-comercial — compatível com este projeto de fã, cite ao redistribuir) | Blur estético nos menus |

### Não recomendados de propósito

- **Minimaps/waypoints** (Minimap, Trailgrid Maps, World Atlas): quebram a tensão de
  investigação e o medo do desconhecido. Fica a seu critério.
- Mods de visão noturna (Nismo's Night Vision): anulam a atmosfera de escuridão.

## 4. Plataforma

| Recurso | Autor | Fonte | Licença |
|---|---|---|---|
| Horizon (jogo + SDK de mixins nativos) | Projeto Horizon | [github.com/horizon-rust/horizon](https://github.com/horizon-rust/horizon) | Ver repositório |
| horizon-mod-template / horizon-mixins (ferramentas) | Projeto Horizon | [github.com/horizon-rust/horizon-mod-template](https://github.com/horizon-rust/horizon-mod-template) | Ver repositório |

---

### Como citar ao redistribuir este projeto

Mantenha este arquivo intacto, preserve os créditos da seção 1 (Ordem Paranormal/Cellbit)
e, se redistribuir o modpack pronto, inclua os créditos completos da seção 3 — os mods
 LGPL/GPL exigem a atribuição e a licença original junto do pacote.
