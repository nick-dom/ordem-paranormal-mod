# Modpack — Ordem Paranormal: Session (Horizon 26.3)

Pacote de atmosfera para sessões de Ordem Paranormal RPG no Horizon. Instale os mods
**pelo launcher do Horizon** (aba *Mods → Horizon*), que valida SHA-256 de cada pacote
revisado no catálogo oficial. Este repositório **não redistribui** os mods de terceiros
— o `CREDITS.md` na raiz lista autor(es), obra original, licença e link de cada um.

## Composição

### Núcleo atmosférico (instale nesta ordem)

| # | Mod (busca no launcher) | Efeito na sessão |
|---|---|---|
| 1 | **Dynamic FPS** | Host de LAN não perde FPS com a janela em segundo plano |
| 2 | **I'm Fast** | Otimização geral (mundo com muitas entidades/ameaças) |
| 3 | **Gamma** | Escureça o brilho: cenas noturnas e masmorras de verdade |
| 4 | **Simple Fog Control** | Névoa densa (preset `ordem-paranormal` abaixo) |
| 5 | **Nocturne** (shader) | Sombras profundas; ative em *Options → Shaders* |
| 6 | **AmbientSounds** | Caverna/vento/tempestade com fade — o Outro Lado respira |
| 7 | **EnhancedVisuals** | Vinheta de sangue e batimentos quando *Machucado*; combina com o pulso da HUD de PV |
| 8 | **Sound Physics Remastered** | Reverb/oclusão (sussurros ao longe). *Parcial: aguarda hook de som do Horizon* |
| 9 | **Visuality** | Partículas ambientes discretas |

### Mesa de RPG (recomendado)

| # | Mod | Efeito |
|---|---|---|
| 10 | **Voice Chat** | Voz por proximidade: o mestre sussurra do outro lado da sala |
| 11 | **Chat Heads** | Rostos nas mensagens — imersão da mesa |
| 12 | **Zoom** (Official) | Investigar pistas de longe |

### Opcionais

- **Inventory Blur** (CC-BY-NC-4.0): estética; não usar em projetos comerciais.
- **FPS Counter** (Official): diagnóstico.

### De propósito fora do pack

- Minimaps/waypoints e visão noturna — quebram investigação e terror (ver CREDITS.md §3).

## Configurações pré-ajustadas (`config/`)

Copie os arquivos de `modpack/config/` para a pasta `config/` da instância
(ou ajuste manualmente conforme indicado em cada arquivo). Eles documentam os
valores usados na sessão padrão da Ordem:

- `gamma.txt` — brilho 25% (escuro, mas jogável)
- `fog-control.txt` — névoa começando a 24 blocos, densidade alta à noite
- `ambientsounds.txt` — camadas de caverna/vento ativas, música vanilla reduzida
- `voice-chat.txt` — raio de proximidade 24 blocos, atenuação suave

> Formatos de configuração variam por versão do mod; cada arquivo indica os
> valores-alvo para conferir na UI do mod (*Options → Mods → <mod>*).

## Instalação

1. **Mod do RPG** (obrigatório): instale `dist/ordemparanormal-1.1.0.hmod` + build
   nativo (`.hnmod`) no launcher (guia completo no `README.md` da raiz).
2. Abra o launcher → **Mods → Horizon** e instale os mods da tabela acima.
3. Copie `modpack/config/*` para `horizon/instances/<instância>/config/`.
4. Em *Options → Shaders*, selecione **Nocturne**.
5. Reinicie a instância e rode `/ordem selftest` no mundo para validar o mod do RPG.

### Script de verificação

`python modpack/verificar.py` confere, na pasta da instância informada, quais mods do
pack já estão instalados (procura os `.hmod` em `horizon-mods/`) e imprime o que falta:

```bash
python modpack/verificar.py "C:/Users/<voce>/AppData/Roaming/horizon/instances/vanilla-26-3"
```
