# Ordem Paranormal RPG — Mod para Minecraft

Adaptação do sistema **Ordem Paranormal RPG (v0.2 Beta — Capítulos 1 a 4)** para o **Minecraft Java Edition 1.21.1 (NeoForge)**.

> **Aviso de fidelidade:** o mod cobre o que a v0.2 Beta define oficialmente (atributos, perícias, classes, origens, patentes, arsenal, condições, combate, interlúdios). Como a edição **não possui** listas oficiais de Rituais, Poderes Paranormais ou Bestiário, esses sistemas foram implementados como **estruturas extensíveis (JSON/Data Pack)** — nada foi inventado como se fosse oficial. Você cadastra seus próprios rituais e ameaças em JSON (modelos inclusos).

---

## 1. Instalação

1. Instale o **NeoForge 1.21.1** (versão 21.1.268 ou compatível) numa instância do Minecraft (o Horizon Launcher e outros launchers aceitam instâncias NeoForge normais).
2. Copie **`ordemparanormal-neoforge-1.21.1-0.3.0.jar`** (incluído na raiz deste pacote) para a pasta `mods/` da instância.
3. Requer **Java 21** (padrão do Minecraft 1.21.1).
4. No mundo, ative cheats/comandos se quiser usar os comandos do Mestre (`/ordem`).

**Compilar do zero** (opcional): JDK 21 + `gradle build` na raiz do projeto. O jar sai em `build/libs/`.

---

## 2. Como jogar (fluxo do agente)

| Ação | Como fazer |
|---|---|
| **Criar a ficha** | Tecla **K** → tela de criação: distribua 4 pontos entre AGI/FOR/INT/PRE/VIG (inicial 1, máx 3 na criação), escolha **Classe** (Combatente/Especialista/Ocultista) e **Origem** (24 origens da v0.2, cada uma com 2 perícias treinadas + poder) e as perícias da classe. **Arquétipos prontos** (Combatente Soldado, Especialista Investigador, Ocultista Conduíte) preenchem tudo com 1 clique |
| **Recarregar arma** | Tecla **R** com arma de fogo na mão (pistola 12, revólver 6, submetralhadora 30, espingarda 6, fuzil de caça 5, fuzil de assalto 30) — barra de progresso na actionbar |
| **Reação Defensiva** | Tecla **G**: postura por 1.5s com cooldown de 1 rodada — o próximo ataque sofrido sofre **Bloqueio** (Fortitude, melee) ou **Esquiva** (Reflexos, projétil) |
| **Ver a ficha** | Tecla **K** (HUD mostra PV/PE/SAN no canto superior esquerdo) |
| **Poder de Origem** | **Menu Rápido (V)** → "Poder de Origem" ou `/ordem poder` (custa PE, 1× por cena) |
| **Menu Rápido (V)** | Roda de habilidades: Poder de Origem, Ataque Especial (Combatente), Perito/Eclético (Especialista), Grimório — tudo com custo de PE no servidor |
| **Grimório (rituais)** | Item **Grimório de Rituais** (criativo/kit do Mestre): lista todos os rituais carregados via JSON; clique conjura |
| **Modo Mestre** | `/ordem mestre` — PE grátis, todos os rituais sem custo, Kit completo de itens; `/ordem mestre off` desliga |
| **Dormir** | Dormir na cama recupera **PV e PE cheios** + SAN (2× Limite de PE) |
| **Comer** | Cada refeição recupera **+2 PE e +2 SAN** |
| **Trilha de Classe** | A partir de **NEX 10%**: `/ordem trilha <id>` (ex.: `aniquilador`, `infiltrador`, `conduite`) |
| **Interlúdio** | `/ordem interludio <dormir|alimentar|relaxar|revisar|manutencao> [1-3]` (qualidade do abrigo ×1 a ×3) |
| **Requisitar item** | No bloco **Baú da Ordem** (interagir mostra seus limites) + `/bau <item>` |
| **Modificar arma** | **Bancada de Modificações**: arma na mão principal + mod na secundária + clique direito |
| **Rolar teste** | `/ordem rolar <pericia> [dt]` — formato de mesa, mostra o pool de d20 |
| **Estabilizar aliado** | `/ordem estabilizar <jogador>` (Medicina DT 20) |
| **Prestar Ajuda** | `/ordem ajuda <jogador> <pericia>` a até 4 blocos (DT 10 → +1; +3 com Espírito Cívico) |
| **Curar com trilha** | `/ordem curar <jogador>` (Médico de Campo: 2 PE, 2d10+INT) |

### HUD
- **PV** (vermelho), **PE** (azul), **SAN** (roxo).
- Vinheta escura progressiva quando a SAN cai abaixo de **50% / 25% / 10%** (regra de atmosfera).

---

## 3. Comandos

### Jogador (`/op`)
- `/ordem ficha` · `/ordem status` · `/ordem rolar <pericia> [dt]` · `/ordem restaurar` · `/ordem poder`
- `/ordem interludio <acao> [qualidade]` · `/ordem trilha <trail>`
- `/ordem estabilizar <jogador>` · `/ordem curar <jogador>` · `/ordem ajuda <jogador> <pericia>`
- `/ordem mestre [on|off]` — **Modo Mestre**: sem custo de PE, todos os rituais liberados e Kit completo (para testar tudo)
- `/ordem invocar <id_criatura>` — **invoca uma ameaça data-driven** como criatura paranormal 3D (também via botão na aba Ameaças do Grimório)

### Criaturas Paranormais & Visual (100% offline)
- **Entidade nativa `ordemparanormal:paranormal`** (sem GeckoLib): o campo `"modelo"` do JSON de ameaça escolhe entre 4 arquétipos 3D — `BESTIAL` (Sangue), `ESGUIO` (Morte/Medo), `FLUTUANTE` (Conhecimento/Energia, levita com satélites orbitais), `COLOSSAL` (VD ≥ 7 ou explícito, escala 2.2×). Sem o campo, o elemento decide; inválido → BESTIAL (nunca renderiza quebrado).
- **Camada emissiva** (`RenderType.eyes` + `_glow.png`): olhos brilham no escuro.
- **Círculo ritualístico 3D**: todo ritual conjurado desenha por 30 ticks um círculo emissivo girando no chão com o símbolo 64×64 do elemento.
- **Armas HD 32×32** com predicados de modelo: aplicar **Silenciador** ou **Mira Laser** na Bancada de Modificações troca a textura da arma na mão automaticamente.
- **Novo item:** Rádio Comunicador (32×32).
- **Validador de texturas** no client setup: loga WARN se algum asset crítico não estiver empacotado (zero textura rosa/preta).

### Pipeline híbrido de assets (ferramentas dev, opcional)
- `python tools/gen_hd_assets.py` — regenera TODAS as texturas offline (armas 32×32 + variantes, símbolos 64×64, skins + glow).
- `python tools/extract_pdf_assets.py [pdf]` — extrai ilustrações embutidas do PDF do livro (241 artes extraídas para `tools/assets_cache/pdf/`; JPEGs ficam no tamanho original sem PIL).
- `python tools/fetch_missing_assets.py` — tenta baixar artes de criaturas/rituais caseiros da Ordem Paranormal Wiki (Fandom); **se não houver internet ou a página não existir, gera skins/símbolos procedurais** — o build nunca depende da rede. Retratos ficam em `tools/assets_cache/wiki/portraits/`.


### Mestre (op, `/ordem`)
- `/ordem ficha <jogador>` — inspeciona a ficha de qualquer jogador
- `/ordem nex <jogador> <5–99>` — define NEX e recalcula PV/PE/SAN
- `/ordem prestigio <jogador> <adicionar|definir> <valor>` — PP e Patente
- `/ordem cena <combate|investigacao|interludio>` — estado global da cena
- `/ordem pista <pericia> <dt> <texto>` — configura o **Bloco de Pista** que você está mirando
- `/ordem ameaca <id>` — aplica um template JSON de ameaça na entidade mirada
- `/bau <item|resetar>` — requisição de equipamentos com limites de categoria da Patente

### Investigação e Mistério (Cap. 4 — sistema completo)
- **Cena com urgência:** `/ordem cena investigacao <rodadas>` inicia com HUD no topo da tela ("CENA DE INVESTIGAÇÃO" + barra de rodadas); `/ordem cena encerrar` finaliza. Falhar por 5+ numa pista consome 1 rodada.
- **Pistas em qualquer bloco** (persistidas no mundo via SavedData):
  - `/ordem pista criar <id> <pericia> <dt> <true|false> <titulo> | <texto>` — vincula ao bloco mirado
  - `/ordem pista listar` (raio de 64 blocos) · `/ordem pista remover`
  - Campos: perícia, DT, oculta (revelada só pela Lanterna UV), `requisito_pista_id` (descoberta → DT −5; não descoberta → bloqueada)
  - Clique direito no bloco: teste oficial v0.2 (bônus de origem como *Faro para Pistas* e *Saber é Poder* aplicam via buffs). Sucesso → pista no **Diário de Caso** do grupo, som e partículas douradas. Falha por 5+ → −1 rodada + jogador bloqueado na pista.
- **Teste Estendido:** `/ordem estendido criar <pericia> <dt> <sucessos_meta> <texto_sucesso>` — progresso no actionbar (`Sucessos: 2/4 | Falhas: 1/3`); 3 falhas = evidência destruída e progresso zerado.
- **Itens:**
  - **Lanterna Tática (UV):** na mão, revela partículas douradas (pistas normais) ou roxas (ocultas) num raio de 6 blocos
  - **Dossiê — Diário de Caso:** GUI rolável com todas as pistas descobertas (título, perícia, quem descobriu, texto), sincronizada via pacotes em tempo real
  - **Kit de Investigação:** evita −5 nos testes de Investigação/Medicina/Tecnologia/Crime
  - **Lupa de Perito:** segurando, +2 em testes de Investigação/Percepção em pistas (1×/cena)

### Patentes (Tabela 3.1 da v0.2)
| PP | Patente | Limite |
|---|---|---|
| 0–19 | Recruta | 2× Cat I |
| 20–49 | Operador | 3× Cat I, 1× Cat II |
| 50–99 | Agente Especial | 3× I, 2× II, 1× III |
| 100–199 | Oficial de Operações | 3× I, 3× II, 2× III, 1× IV |
| 200+ | Agente de Elite | 3× I, 3× II, 3× III, 2× IV |

---

## 4. Conteúdo implementado

### Ficha e progressão (Cap. 1–2)
- **5 atributos** (0–5, criação 1+4pts, máx 3) com persistência em NBT que sobrevive a morte/troca de dimensão (`PlayerEvent.Clone`).
- **28 perícias** da Tabela 2.1 com atributo base, "somente treinada" e penalidade de carga.
- **Rolagem fiel:** atributo > 0 → rola N d20 e usa o **maior**; atributo 0 → 2d20 e usa o **menor** (+ bônus de treinamento 0/5/10/15 e dado de Perito d6/d8/d10/d12 conforme NEX).
- **PV/PE/SAN** por classe exatamente como no livro (Combatente 20+VIG / Especialista 16+VIG / Ocultista 12+VIG etc.).
- **24 Origens** com perícias e poderes (Desgarrado +5 PV, Lutador +1 dano melee, Militar +1 fogo, Policial +1 Defesa, Técnico +INT na carga, Agente de Saúde +INT em cura, etc.).
- **NEX 5→99%**, Limite de PE por rodada, PP e Patentes.
- **Defesa** = 10 + AGI + Proteção; **Carga** = 5×FOR (2 se FOR 0), sobrecarga aplica lentidão e penalidades.

### Arsenal (Cap. 3)
- **Corpo a corpo:** faca, punhal, bastão, martelo, machete, lança, cajado, katana, machado, montante, motosserra (dano do dado + FOR + bônus de origem).
- **Fogo:** pistola 1d12, revólver/submetralhadora 2d6, espingarda 4d6, fuzil de caça 2d8, fuzil de assalto 2d10, arco composto (+FOR). Consomem **munição** (balas leves/pesadas, cartuchos, flechas) e não somam atributo (regra da v0.2).
- **Proteções:** leve (+5 Def/2 espaços), pesada (+10 Def/5), escudo OP (+2 Def).
- **Utilitários:** cicatrizante (2d8+2 PV), granadas de fragmentação (6d6), incendiária (4d6+fogo), atordoamento e fumaça.
- **Bancada de Modificações:** certeira, cruel, perigosa, discreta, mira laser, silenciador (sem alertar mobs), calibre grosso, reforçada — cada mod eleva a categoria do item em +1.

### Combate e condições (Cap. 3–4 e Apêndice)
- **Cenas** automáticas: combate detectado por ataque; encerra após 15s fora de combate (config).
- **Dano Massivo:** golpe ≥ ½ PV máx → Fortitude DT 15 (+2 por 10 de dano acima); falha cai a 0 PV.
- **Morrendo/Morrer:** 1ª vez = estado Morrendo por 3 rodadas (360 ticks) com Caído + Inconsciente; estabilização por Medicina DT 20.
- **Condições:** Abalado, Apavorado, Alquebrado (+1 PE), Perturbado, Enlouquecendo (SAN 0, contagem de 3 rodadas), Atordoado, Desprevenido, Caído, Indefeso, Sangrando (1d6/rodada até Vigor DT 20), Machucado (auto em PV ≤ 50%), Inconsciente.
- **Infiltrador** (Ataque Furtivo +1d6 escalando) e trilhas com efeitos numéricos integrados.

### Investigação (Cap. 4)
- **Bloco de Pista** configurável pelo Mestre (perícia + DT + texto). Sucesso revela a pista (+1 PP); Desastre (1 natural) danifica; falha por 5+ consome tempo da cena.
- **Prestar Ajuda** cooperativa (DT 10 → +1/+3).

### Interlúdios (Cap. 4)
- 5 ações oficiais da v0.2 (dormir, alimentar-se, relaxar, revisar caso, manutenção) com multiplicador de qualidade do abrigo (×1 a ×3).

### The Outro Lado — extensível (Cap. 5)
- **Rituais** via Data Pack (`data/<ns>/rituais/*.json`) com interpretador de scripts: `damage_entity:NdS:ELEMENTO`, `heal:NdS`, `san_damage:NdS`, `effect:<mob_effect>:<seg>:<amp>`, `speed`, `particles:<ELEMENTO>`, `sound`.
- **Ameaças** via Data Pack (`data/<ns>/ameacas/*.json`): elemento, presença perturbadora (DT de Vontade + dano de SAN por rodada, com aura em tick) e Enigma de Medo (tag `enigma_de_medo`).
- Partículas por elemento (Sangue/Morte/Conhecimento/Energia/Medo) prontas para rituais e criaturas.

---

## 5. Schemas JSON (data-driven)

### `data/<namespace>/rituais/<id>.json`
```json
{
  "id": "meumod:meu_ritual",
  "nome": "Nome visível",
  "elemento": "SANGUE | MORTE | CONHECIMENTO | ENERGIA | MEDO",
  "circulo": 1,
  "custo_pe": 1,
  "execucao": "PADRAO | MOVIMENTO | COMPLETA | REACAO",
  "alcance": "PESSOAL | TOQUE | CURTO | MEDIO | LONGO",
  "alvo": "1 ser",
  "duracao": "INSTANTANEA | CENA | SUSTENTADA",
  "resistencia": "VONTADE_PARCIAL | FORTITUDE_ANULA | NENHUMA",
  "acao_script": "damage_entity:2d6:SANGUE; particles:SANGUE; sound"
}
```
Modelo pronto em `data/ordemparanormal/rituais/exemplo_ritual.json`. Recarregue com `/reload`.

### `data/<namespace>/ameacas/<id>.json`
```json
{
  "id": "meumod:minha_ameaca",
  "nome": "Nome visível",
  "elemento": "MEDO",
  "presenca_perturbadora": { "dt_vontade": 15, "dano_sanidade": "1d6" },
  "enigma_de_medo": false
}
```
Modelo em `data/ordemparanormal/ameacas/exemplo_ameaca.json`. Aplique com `/ordem ameaca meumod:minha_ameaca` mirando uma entidade viva.

### `config/ordemparanormal-common.toml` (gerado no 1º boot)
`roundTicks` (120), `sceneEndTicks` (300), `dyingTicks` (360), `madnessTicks` (360), `bleedSides` (6), `bleedDt` (20), `massiveDamageDt` (15), `mobDamageMultiplier` (1.0 — dano de mobs vanilla contra jogadores com ficha), `autoNexFromClues` (true), `autoNexFromKills` (true), `autoNexPointsPerLevel` (3 — a cada N pontos: +5% NEX).

### Performance (para multiplayer)
- Condições/auras tickam a cada **10 ticks** (delta preserva durações reais)
- Lanterna UV: consultada a cada 10 ticks, lendo diretamente o `ClueManager` (nunca varre o mundo)
- **Delta networking**: mudanças de PV/PE/SAN enviam só 3 ints (`SyncVitalsPayload`); ficha completa só na criação/NEX/login
- UIs (Grimório, Diário) ordenam/quebram texto apenas ao receber dados, nunca no `render()`
- Disparos e recargas aparecem na **ActionBar** (crítico verde, desastre vermelho) — chat limpo para testes de perícia e pistas

---

## 6. Arquitetura do código

```
src/main/java/br/com/ordemparanormal/
├── OrdemParanormal.java        # @Mod: registros, config, reload listeners
├── common/                     # lógica server-side autoritativa
│   ├── RpgData.java            # ficha em NBT (attrs, skills, NEX, PP, condições, buffs)
│   ├── Formulas.java           # PV/PE/SAN, Defesa, Carga, DT, Patentes, NEX
│   ├── Dice.java               # Nd20 máx / 2d20 mín + dados de bônus
│   ├── Skill/RpgAttribute/RpgClass/Origin/Trail/Condition
│   ├── Scene.java              # cenas de combate (entrada/saída/reset 1-cena)
│   ├── CombatEvents.java       # dano massivo, morrer/estabilizar, sangrar, auras
│   ├── OriginPowers.java       # tecla R / /ordem poder
│   ├── Interlude.java          # 5 ações de interlúdio
│   ├── OPCommands.java         # /ordem ...
│   ├── OrdemCommands.java      # /ordem ... e /bau
│   ├── weapon/                 # OPItems, OPGunItem, OPMeleeWeaponItem, munições, proteções, utilitários, WeaponStats
│   ├── blocks/                 # Baú da Ordem, Bancada de Mods, Bloco de Pista (+ BlockEntity)
│   └── data/                   # RitualLoader, ThreatLoader, RitualExecutor, ElementFX
├── network/OPNetwork.java      # S2C sync de ficha; C2S ficha/PE/poder (validação server-side)
└── client/                     # HUD PV/PE/SAN, vinheta de SAN, tela de ficha (K), keybinds K/R
```

Princípios seguidos (checklist S):
1. **Zero hardcode de balanceamento** — fórmulas em `Formulas`, armas em `WeaponStats` (com override via JSON), tempos/custos em TOML.
2. **Server-side autoritativo** — toda mudança de PV/PE/SAN/NEX acontece no servidor; o cliente só recebe sync para a HUD.
3. **Persistência na morte** — `PlayerEvent.Clone` copia a ficha completa.

---

## 6b. Native mod do Horizon Launcher

Este repositório também contém um **native mod para o Horizon launcher** (Minecraft em Rust) — pasta `mixins/ordemparanormal/` com `horizon-mixin.toml`, o que resolve o erro *"holds no native mod"*.

- **Motor de regras v0.2 em Rust puro** (`mixins/ordemparanormal/runtime.rs`): pools de d20 (maior com atributo > 0, menor com atributo 0), bônus de treinamento (+0/+5/+10/+15), fórmulas de PV/PE/SAN por classe e NEX, Defesa, carga, DT padrão, patentes por PP, Dano Massivo e PE com Alquebrado — tudo com testes unitários determinísticos (`cargo test`, PRNG xorshift64* sem crates externas).
- **Hook validado:** `HEAD` em `horizon_client::game::Game::break_block` (mesmo alvo do template oficial `horizon-rust/horizon-native-mod-template`), demonstrando o motor ao quebrar blocos.
- **Compatibilidade fixada** (`compatibility.json`): revisão do Horizon, SHA-256 da fonte-alvo e revisão do horizon-mixins — o launcher compila no Nightly correto com `native-build --trust-native-code`.
- O mod **Java/NeoForge** continua sendo o produto completo (regras, GUI, mundo, rituais); o bundle Horizon é a base nativa que roda no launcher Rust, onde mods Java não executam — apenas dados/assets são portados.

---

## 6c. Novidades v0.3

- **Manual do Agente** (`manual_agente`): guia in-game das regras (7 páginas, pt-BR) — clique direito para ler. Feito para substituir livros externos (ex.: Patchouli do mod de referência) sem dependências.
- **Catalisadores Elementais** (4 blocos): um ritual do mesmo elemento conjurado a até 4 blocos de distância custa **−1 PE**. Medo não tem catalisador — é invocado, não contido.
- **Frascos Elementais** (4 consumíveis): ao conjurar ritual do mesmo elemento, são consumidos e dão **−2 PE** adicionais (mín. 1).
- **Bandagem**: cura 1d4+1 PV e estanca a condição **Sangrando**.
- **Bancada Amaldiçoada**: clique direito com uma arma do mod a marca como amaldiçoada (10% de chance de a maldição vazar para quem a forjou; 2% por acerto de corromper o portador).
- **Maldições data-driven** (`data/<namespace>/maldicoes/`): Ardente, Lodoso, Insone e Sortuda inclusas; efeitos periódicos (poção/fogo/dano/mensagem); comando `/ordem maldicao <jogador> listar|add <id>|remover <id>`.
- **Névoa de Sanidade**: com SAN abaixo de 50% o mundo escurece e a névoa fecha a visão (progressiva, suave).
- **Grimório** com ícones de elemento por ritual; **Ficha** com selo da classe.
- **Compatibilidade vanilla**: facas/machados do mod entram nas tags `minecraft:swords`/`axes`/`enchantable/sword`.
- **Motor Rust (Horizon)** expandido: condições (Abalado/Apavorado/Alquebrado/Desprevenido/Indefeso), dano elemental com resistências/vulnerabilidades/imunidades, NEX por VD e maldições — com testes.

### Content mod do Horizon (`.hmod`)

O `ordemparanormal-0.3.0.hmod` (raiz do repo / ZIP) é o **mod de conteúdo** para a aba
**Mods** do Horizon: manifesto `horizon-mod.toml` + `assets/` + `data/` (texturas, lang,
receitas, tags, loot, rituais, ameaças e maldições). Copie para
`AppData\Roaming\horizon\instances\<instância>\horizon-mods\`. O motor de regras
continua no **native mod** (`horizon-native-mods\*.hnmod`), que o launcher compila.

## 7. Limitações honestas (transparência)

- **Rituais/Ameaças:** são *templates*; os exemplos inclusos são apenas modelos — nenhum conteúdo foi apresentado como oficial do livro.
- **Trilhas:** todas são registradas na ficha e as numéricas (Infiltrador, Técnico, Médico de Campo, Negociador, Flagelador etc.) têm efeito implementado; efeitos puramente táticos (ex.: Comandante de Campo conceder ação extra) são descritivos e devem ser mediados pelo Mestre via comandos.
- **Defesa:** o sistema calcula Defesa (10+AGI+proteção) e a usa nas fórmulas/penalidades, mas o dano vanilla do Minecraft não é convertido integralmente para o esquema de DT do RPG — armas do mod usam os dados da v0.2 por cima do combate vanilla.
- **Reações (Bloqueio/Esquiva/Contra-ataque)** por keybind: a base de PE/condições existe, mas a janela de reação em tempo real é simplificada (documentada para versão futura).
- **Compatibilidade TacZ/Patchouli:** as *interfaces* de dados (JSON de stats de armas externas) estão previstas em `WeaponStats`/configs, mas integrações automáticas com mods de terceiros não estão implementadas nesta versão. (GeckoLib **não é necessário** — os modelos das criaturas são Java nativo.)
- **Criaturas:** a IA é genérica (perseguir/atacar/melee); Presença Perturbadora e Enigma de Medo funcionam via tag `op_ameaca`. Os retratos da Wiki são referência dev-time (`tools/assets_cache/wiki/portraits/`) — no jogo, o Grimório exibe o símbolo do elemento.
- **Pipeline de assets:** os scripts rodam no desenvolvimento e o resultado é embutido no jar — o mod compilado roda 100% offline.

## 8. Licença e créditos

- Código: MIT.
- **Ordem Paranormal RPG** é propriedade de Cellbit/Bloco P — este projeto é uma adaptação *fan-made* das regras v0.2 Beta publicamente disponibilizadas, sem uso de arte ou texto protegido além das mecânicas.
- **Artes de mods da comunidade** (ícones de ritual, selos, catalisadores, frascos, bandagem, manual, bancada amaldiçoada) são usadas **com crédito** — veja [`CREDITS.md`](CREDITS.md) para a lista completa e a política de remoção. Todo o código é original; mecânicas dos mods de referência (guga, Espiral, ParanormalKillers, Ecos do Outro Lado) foram reimplementadas do zero.
