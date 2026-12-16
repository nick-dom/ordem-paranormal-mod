# Ordem Paranormal RPG — Mod Horizon v1.1.0

Adaptação do sistema **Ordem Paranormal RPG (v0.2 Beta — Capítulos 1 a 4)** para o **Horizon 26.3** com lógica nativa em **Rust** (`.hnmod` via horizon-mixins) + conteúdo (`.hmod`: itens, blocos, receitas, rituais, ameaças, traduções pt-BR/en-US).

> **Fidelidade:** atributos, perícias, classes, origens, patentes/NEX, arsenal, condições, combate, interlúdios, maldições e Membrana seguem a v0.2. Rituais, bestiário, maldições, trilhas e origens são **tabelas em Rust nativo** (fonte única em `mixins/ordemparanormal/runtime.rs`) — o `.hmod` carrega apenas itens, blocos, receitas, loot e arte (o que o engine exige em JSON).

---

## 1. Instalação

1. No **Horizon Launcher**, instale o conteúdo `.hmod`:
   - `dist/ordemparanormal-1.0.0.hmod` (arraste para o launcher ou copie para a pasta de mods de conteúdo da instância).
2. Faça o **build nativo** do Rust: com o `.hmod` + `mixins/` presentes, use a opção *native-build* do launcher (compila o `mixins/ordemparanormal` e instala o `.hnmod` na instância).
3. Reinicie a instância `vanilla-26-3`.

A HUD do mod (tecla **K**) só aparece para quem está com o build nativo instalado; convidados de LAN **sem** o mod ainda recebem chat, títulos e sons, mas não a HUD.

---

## 2. Atalhos (teclas, só com o build nativo)

| Tecla | Função |
|---|---|
| **K** | HUD temática: cicla **Completa → Compacta → Oculta**. Completa: barras gráficas animadas de PV (pulsa quando Machucado), PE e SAN (estática visual abaixo de 50%/25%) com texturas próprias, defesa, carga, munição, reação e ícones de condições; barra de cena/iniciativa no topo; pop-up de 20/1 natural |
| `/ordem hud <completa\|compacta\|oculta\|maior\|menor> [escala%]` | Configura modo e escala da HUD (50–200%) |
| `/ordem iniciativa` (ou `/o iniciativa`) | Rola iniciativa de todos os conectados e exibe a ordem na barra de combate |
| **C** | Ficha Interativa: 28 perícias clicáveis (rolam o teste na hora), habilidades de origem/classe/trilha, grimório e ações co-op (estabilizar/acalmar) |
| **G** | Reação Defensiva: postura de 1,5 s (cooldown 1 rodada) — **Bloqueio** (RD = Fortitude, melee) ou **Esquiva** (Reflexos, projétil) |

---

## 3. Comandos (`/ordem` ou o alias rápido `/o`)

`/o r` = rolar · `/o c` = conjurar · `/o f` = ficha.

| Comando | Descrição |
|---|---|
| `/ordem criar` | Assistente de ficha (botões clicáveis: classe, origem, atributos) ou presets 1-clique (`[Preset Combatente/Especialista/Ocultista]`) |
| `/ordem ficha` | Mostra a ficha completa |
| `/ordem rolar <pericia> [dt]` | Rolagem d20 + bônus |
| `/ordem conjurar <ritual>` | Conjura ritual (Custo do Paranormal: Ocultismo DT 20+PE; falha queima SAN) |
| `/ordem grimorio` | Grimório com botões `[Conjurar]` e hover detalhado |
| `/ordem trilha [id]` | Lista/escolhe uma das **15 trilhas** (NEX ≥ 10%, classe certa) |
| `/ordem kit <recruta\|operador\|especial>` | Entrega equipamento compatível com a patente |
| `/ordem npc criar <nome> \| <fala> \| <pericia>:<dt>:<secreta>` | Cria testemunha interrogável |
| `/ordem selftest` | Auto-teste: valida registros, JSONs, receitas e traduções |
| `/ordem mestre` | Liga o Modo Mestre (testes/PE ignorados) e **entrega o Livro do Mestre** |
| `/o pv\|pe\|san\|pp\|nex <jogador> <+/-n>` | Ajusta recursos de um agente (mestre) |
| `/o curar <jogador>`, `/o estabilizar <jogador>`, `/o acalmar <jogador>` | Intervenções rápidas |
| `/o pedirteste <jogador> [pericia]` | Pop-up de rolagem na tela do jogador |
| `/o dica <jogador> <mensagem>` | Dica privada (visões paranormais, pistas) |
| `/o cena <investigacao\|combate\|interludio\|fim>` | Muda a cena para toda a mesa |
| `/o membrana <intacta\|estavel\|danificada\|arruinada>` | Nível da Membrana da região (−1 PE, +5 DT de Ocultismo nas ruins) |
| `/o invocar <ameaça>` | Invoca ameaça do bestiário JSON |
| `/o npc criar ...` | Cria NPC testemunha (aldeão) |

---

## 4. Livro do Mestre (`ordemparanormal:livro_mestre`)

Clique direito abre o **Painel do Mestre** (menus clicáveis no chat):

- **Agentes:** todos os conectados com PV/PE/SAN/condições e botões `[+5 PV] [-5 PV] [+2 PE] [-2 SAN] [Curar Tudo] [+5 PP] [+5% NEX] [Pedir Teste] [Dica]`.
- **Cenas & Membrana:** Investigação/Combate/Interlúdio, Membrana em 4 níveis.
- **Bestiário:** `[Invocar]` para cada ameaça do JSON.
- **Referência:** lista de comandos + `[Executar Auto-Teste]`.

Receita: livro + 2 papel + redstone + olho de ender.

## 5. Manual do Agente (`ordemparanormal:manual_agente`)

Tutorial navegável em 4 páginas (chat clicável): atributos/classes/ficha → combate e armas → investigação e interlúdio → rituais e sanidade.

---

## 6. Mecânicas implementadas

- **Ficha persistente** por UUID em `config/ordemparanormal/fichas/` (auto-save ao alterar, ao sair e a cada 60 s).
- **Tick 1×/s:** maldições (*Ardente, Insone, Lodoso, Sortuda*), *Sangrando* (1d6/6 s), Dano Massivo (Fortitude DT 15+2/10 excedente), *Morrendo* (3 rodadas) e *Enlouquecendo* (Acalmar DT 20).
- **15 trilhas de classe** com bônus reais (Aniquilador, Guerreiro, Tropa de Choque, Atirador de Elite, Infiltrador, Médico de Campo, Negociador, Técnico, Conduíte, Flagelador, Graduado, Intuitivo, Lâmina Paranormal, Comandante de Campo, Operações Especiais).
- **Armas:** fogo com munição compatível + raycast + modificações (Silenciador, Calibre Grosso, Certeira, Cruel…), brancas somam FOR, granadas com física real (fragmentação 6d6, incendiária fogo persistente, fumaça cega, atordoamento).
- **Blocos:** Pista (Investigação/Percepção, −5 sem kit, +2 com Lupa), Bancada de Modificações (arma na mão principal + mod na offhand), Lanterna UV revela pistas (partículas em raio de 6).
- **Ameaças:** PV/Defesa/Vd do JSON, Presença Perturbadora (Vontade), ciclo de elementos `Sangue > Conhecimento > Energia > Morte > Sangue` (vulnerabilidade ×2), resistência física por Vd e ataques especiais por elemento.
- **Terror psicológico:** SAN < 50% sussurros privados; < 25% passos falsos + mensagens de paranoia na actionbar.
- **Multiplayer/LAN:** fichas, HUD, painéis, cenas e efeitos sincronizados para host e convidados.

---

## 7. Modpack recomendado (atmosfera)

A pasta [`modpack/`](modpack/README.md) traz a curadoria de mods do catálogo oficial do
Horizon (Autores e licenças em [`CREDITS.md`](CREDITS.md)): EnhancedVisuals (sangue e
batimentos), AmbientSounds, Sound Physics Remastered, Nocturne (shader), Gamma, Fog
Control, Voice Chat (mesa), Zoom, Dynamic FPS e otimizações — com presets de config em
`modpack/config/` e verificador em `modpack/verificar.py`.

## 8. Créditos e licenças

Cada asset e mod de terceiros está listado com autor, fonte, licença e modificações em
[`CREDITS.md`](CREDITS.md). Todas as texturas/sons do mod são originais; o sistema é
adaptação de fã não-oficial de Ordem Paranormal RPG (Cellbit). No jogo: Manual do Agente
→ página 5.

## 9. Desenvolvimento

```bash
# testes unitários (56)
cargo test --offline

# plano/apply dos mixins (13 injeções)
horizon-mixins plan --workspace <src> --mods ordemparanormal
horizon-mixins apply --workspace <src> --mods ordemparanormal --out <stage>

# empacotar conteúdo
python tools/pack_hmod.py   # dist/ordemparanormal-1.0.0.hmod
python tools/pack_hnmod.py  # dist/ordemparanormal-1.0.0.hnmod
```

### Limitações conhecidas (Horizon 26.3)

- Inventário só é manipulável no jogador local (kits e modificações entregam no inventário de quem executa).
- NPCs testemunha vivem por sessão (não persistem no save do mundo).
- Jogadores sem o build nativo não têm HUD/teclas, mas recebem chat, títulos e sons.
