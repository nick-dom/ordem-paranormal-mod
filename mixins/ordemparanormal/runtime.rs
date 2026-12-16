// Ordem Paranormal RPG v0.4 — motor de dados em Rust puro (Horizon native mod).
// Este arquivo é a biblioteca standalone (cargo test) E o módulo injetado
// crate::game::ordemparanormal pelo horizon-mixins; nenhuma cópia gerada existe.
//
// Tradução fiel das regras v0.2 (Capítulos 1–4):
// - Pool de d20: atributo > 0 → rola `atributo` d20 e soma o MAIOR + perícia;
//   atributo == 0 → rola 2 d20 e soma o MENOR + perícia.
// - Graus de treinamento: +0 / +5 / +10 / +15.
// - PV, PE e SAN por classe e NEX; Defesa = 10 + AGI + proteção.
// - DT padrão = 10 + (limite de PE por rodada / 2) + atributo.
// - Patentes por PP; Dano Massivo (Fortitude DT 15 + 2 por 10 pontos acima da metade).
//
// v0.4: fichas persistidas em JSON (serde), assistente de criação clicável,
// grimório com rituais executáveis, armas de fogo/brancas, ameaças e tick 1s.

pub const TREINAMENTO_BONUS: [i32; 4] = [0, 5, 10, 15]; // Destreinado/Treinado/Veterano/Expert

#[derive(Clone, Copy, PartialEq, Eq, Debug, serde::Serialize, serde::Deserialize)]
pub enum Classe {
    Combatente,
    Especialista,
    Ocultista,
}

impl Default for Classe {
    fn default() -> Self {
        Classe::Especialista
    }
}

// Arrays fixos de tamanho arbitrário com serde (o derive cobre só até 32).
fn ser_arr<const N: usize, S: serde::Serializer>(
    v: &[i32; N],
    s: S,
) -> Result<S::Ok, S::Error> {
    s.serialize_some(&&v[..])
}

fn de_arr<'de, const N: usize, D: serde::Deserializer<'de>>(
    d: D,
) -> Result<[i32; N], D::Error> {
    let v: Vec<i32> = serde::Deserialize::deserialize(d)?;
    let err = || serde::de::Error::custom(format!("esperava {} valores", N));
    let arr: [i32; N] = v.try_into().map_err(|_| err())?;
    Ok(arr)
}

/// Atributos na ordem: AGI, FOR, INT, PRE, VIG (0 a 5).
#[derive(Clone, Copy, Debug, serde::Serialize, serde::Deserialize)]
pub struct Ficha {
    #[serde(default)]
    pub classe: Classe,
    /// [Agilidade, Força, Intelecto, Presença, Vigor]
    #[serde(
        default = "attrs_padrao",
        serialize_with = "ser_arr",
        deserialize_with = "de_arr"
    )]
    pub attrs: [i32; 5],
    /// NEX em percentual: 5 a 99.
    #[serde(default = "nex_padrao")]
    pub nex: i32,
    /// Graus de treinamento por perícia (0..=3), na ordem de Skill do mod Java (28).
    #[serde(default, serialize_with = "ser_arr", deserialize_with = "de_arr")]
    pub pericias: [i32; 28],
    /// Bônus de Proteção de equipamento (leve +5, pesada +10, escudo +2).
    #[serde(default)]
    pub protecao: i32,
}

fn attrs_padrao() -> [i32; 5] {
    [2, 1, 3, 1, 2]
}
fn nex_padrao() -> i32 {
    20
}

impl Default for Ficha {
    fn default() -> Self {
        let mut pericias = [0i32; 28];
        pericias[0] = 1; // Acrobacia
        pericias[2] = 2; // Artes
        pericias[4] = 1; // Atualidades
        pericias[7] = 1; // Diplomacia
        Ficha::novo(Classe::Especialista, attrs_padrao(), 20, pericias, 5)
    }
}

impl Ficha {
    pub fn novo(classe: Classe, attrs: [i32; 5], nex: i32, pericias: [i32; 28], protecao: i32) -> Self {
        Ficha { classe, attrs, nex: nex.clamp(5, 99), pericias, protecao }
    }

    pub fn agi(&self) -> i32 { self.attrs[0] }
    pub fn vig(&self) -> i32 { self.attrs[4] }

    /// Níveis de NEX acima de 5% (cada nível = 5 pontos de NEX).
    pub fn niveis_nex(&self) -> i32 {
        (self.nex - 5) / 5
    }

    pub fn pv_max(&self) -> i32 {
        let base = match self.classe {
            Classe::Combatente => 20,
            Classe::Especialista => 16,
            Classe::Ocultista => 12,
        };
        let por_nex = match self.classe {
            Classe::Combatente => 4,
            Classe::Especialista => 3,
            Classe::Ocultista => 2,
        };
        base + self.vig() + por_nex * self.niveis_nex()
    }

    pub fn pe_max(&self) -> i32 {
        let base = match self.classe {
            Classe::Combatente => 2,
            Classe::Especialista => 3,
            Classe::Ocultista => 4,
        };
        let por_nex = match self.classe {
            Classe::Combatente => 2,
            Classe::Especialista => 3,
            Classe::Ocultista => 4,
        };
        base + self.attrs[3] + por_nex * self.niveis_nex() // PRE = attrs[3]
    }

    pub fn san_max(&self) -> i32 {
        let base = match self.classe {
            Classe::Combatente => 12,
            Classe::Especialista => 16,
            Classe::Ocultista => 20,
        };
        let por_nex = match self.classe {
            Classe::Combatente => 3,
            Classe::Especialista => 4,
            Classe::Ocultista => 5,
        };
        base + por_nex * self.niveis_nex()
    }

    /// Defesa = 10 + AGI + Bônus de Proteção (Cap. 3).
    pub fn defesa(&self) -> i32 {
        10 + self.agi() + self.protecao
    }

    /// Capacidade de carga = 5 × FOR (FOR 0 → 2).
    pub fn carga_max(&self) -> i32 {
        if self.attrs[1] == 0 { 2 } else { 5 * self.attrs[1] }
    }

    /// Limite de PE por rodada (usado na DT padrão e no interlúdio).
    pub fn limite_pe_por_rodada(&self) -> i32 {
        (self.pe_max() / 3).max(1)
    }

    /// DT padrão de habilidades: 10 + (limite de PE / 2) + atributo.
    pub fn dt_padrao(&self, indice_atributo: usize) -> i32 {
        10 + self.limite_pe_por_rodada() / 2 + self.attrs[indice_atributo]
    }

    /// Bônus de perícia pelo grau de treinamento.
    pub fn bonus_pericia(&self, pericia: usize) -> i32 {
        TREINAMENTO_BONUS[self.pericias.get(pericia).copied().unwrap_or(0) as usize]
    }

    /// Dano Massivo: teste de Fortitude DT 15 + 2 a cada 10 pontos de dano
    /// acima da metade dos PV máximos. Retorna a DT.
    pub fn dt_dano_massivo(&self, dano: i32) -> i32 {
        let excesso = (dano - self.pv_max() / 2).max(0);
        15 + 2 * (excesso / 10)
    }

    /// Patente pela tabela de PP (Cap. 3 / regra G).
    pub fn patente(pp: i32) -> &'static str {
        match pp {
            0..=19 => "Recruta",
            20..=49 => "Operador",
            50..=99 => "Agente Especial",
            100..=199 => "Oficial de Operações",
            _ => "Agente de Elite",
        }
    }
}

/// PRNG determinístico (xorshift64*) — sem crates externas, build 100% offline.
pub struct Rng(pub u64);
impl Rng {
    pub fn nova(semente: u64) -> Self { Rng(semente.max(1)) }
    pub fn proximo(&mut self) -> u64 {
        let mut x = self.0;
        x ^= x >> 12;
        x ^= x << 25;
        x ^= x >> 27;
        self.0 = x;
        x.wrapping_mul(0x2545F4914F6CDD1D)
    }
    /// d20 (1..=20).
    pub fn d20(&mut self) -> i32 { (self.proximo() % 20) as i32 + 1 }
}

/// Teste de perícia v0.2 a partir de valores de d20 já rolados.
/// `atributo > 0` → maior dado + bônus; `atributo == 0` → menor dado + bônus.
/// Retorna (total, valor_usado, desastre (1 natural no dado usado), critico (20 natural)).
pub fn resolver_pool(valores: &[i32], atributo: i32, bonus: i32) -> (i32, i32, bool, bool) {
    let atributo_zero = atributo == 0 || valores.len() <= 1;
    let (usado, _idx) = if atributo_zero {
        valores.iter().enumerate().min_by_key(|(_, v)| **v).map(|(i, v)| (*v, i)).unwrap_or((0, 0))
    } else {
        valores.iter().enumerate().max_by_key(|(_, v)| **v).map(|(i, v)| (*v, i)).unwrap_or((0, 0))
    };
    let total = usado + bonus;
    (total, usado, usado == 1, usado == 20)
}

/// Teste completo com rolagem real.
pub fn testar_pericia(ficha: &Ficha, rng: &mut Rng, indice_atributo: usize, pericia: usize) -> (i32, i32, bool, bool) {
    let atributo = ficha.attrs[indice_atributo];
    let dados = if atributo == 0 { 2 } else { atributo };
    let valores: Vec<i32> = (0..dados).map(|_| rng.d20()).collect();
    resolver_pool(&valores, atributo, ficha.bonus_pericia(pericia))
}

/// Gasta PE considerando Alquebrado (+1 em tudo) — retorna None se não há PE.
pub fn gastar_pe(pe_atual: i32, custo: i32, alquebrado: bool) -> Option<i32> {
    let total = custo + if alquebrado { 1 } else { 0 };
    if pe_atual < total { None } else { Some(pe_atual - total) }
}

// ---------- Condições (regra O) ----------

/// Condições que modificam testes, custos e defesa.
#[derive(Clone, Copy, Default, Debug, PartialEq, Eq, serde::Serialize, serde::Deserialize)]
pub struct Condicoes {
    pub abalado: bool,      // -2 em testes
    pub apavorado: bool,    // -5 em testes (substitui Abalado)
    pub alquebrado: bool,   // +1 PE em habilidades
    pub desprevenido: bool, // -5 Defesa
    pub indefeso: bool,     // -10 Defesa
    pub sangrando: bool,    // 1d6 por rodada
}

impl Condicoes {
    /// Penalidade total aplicada a um teste de perícia.
    pub fn penalidade_teste(&self) -> i32 {
        if self.apavorado {
            -5
        } else if self.abalado {
            -2
        } else {
            0
        }
    }

    /// Modificador de Defesa (sempre negativo).
    pub fn mod_defesa(&self) -> i32 {
        let mut m = 0;
        if self.desprevenido { m -= 5; }
        if self.indefeso { m -= 10; } // acumula: indefeso implica desprevenido na prática
        m
    }
}

/// Teste de perícia com condições aplicadas (wrapper de `resolver_pool`).
pub fn resolver_pool_cond(
    valores: &[i32],
    atributo: i32,
    bonus: i32,
    cond: &Condicoes,
) -> (i32, i32, bool, bool) {
    let (total, usado, desastre, critico) = resolver_pool(valores, atributo, bonus);
    (total + cond.penalidade_teste(), usado, desastre, critico)
}

// ---------- Dano elemental (regra M: resistências/vulnerabilidades) ----------

#[derive(Clone, Copy, PartialEq, Eq, Debug)]
pub enum Elemento {
    Fisico,
    Sangue,
    Morte,
    Conhecimento,
    Energia,
    Medo,
}

impl Elemento {
    pub fn de_texto(s: &str) -> Elemento {
        match s.to_ascii_uppercase().as_str() {
            "SANGUE" => Elemento::Sangue,
            "MORTE" => Elemento::Morte,
            "CONHECIMENTO" => Elemento::Conhecimento,
            "ENERGIA" => Elemento::Energia,
            "MEDO" => Elemento::Medo,
            _ => Elemento::Fisico,
        }
    }
}

/// Resultado do dano após aplicar resistências, vulnerabilidades e imunidades.
#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub struct DanoFinal {
    pub valor: i32,
    pub resistido: bool,
    pub vulneravel: bool,
    pub imune: bool,
}

/// Aplica resistência (reduz `resistencia` pontos, mínimo 1 de dano),
/// vulnerabilidade (dobra) e imunidade (zera) do elemento.
pub fn dano_elemental(
    dano: i32,
    elemento: Elemento,
    resistencias: &[(Elemento, i32)],
    vulnerabilidades: &[Elemento],
    imunidades: &[Elemento],
) -> DanoFinal {
    if imunidades.contains(&elemento) {
        return DanoFinal { valor: 0, resistido: false, vulneravel: false, imune: true };
    }
    let mut valor = dano;
    let mut resistido = false;
    for (el, red) in resistencias {
        if *el == elemento {
            valor -= red;
            resistido = true;
        }
    }
    if valor < 1 { valor = 1; } // resiste não anula: fica com 1
    let vulneravel = vulnerabilidades.contains(&elemento);
    if vulneravel { valor *= 2; }
    DanoFinal { valor, resistido, vulneravel, imune: false }
}

/// NEX sugerido para uma ameaça, pela VD (escalonamento do Cap. 3/4):
/// VD 1-4 → 5%, VD 5-7 → 20%, VD 8-10 → 40%, VD 11-13 → 65%, VD 14+ → 99%.
pub fn nex_por_vd(vd: i32) -> i32 {
    match vd {
        i32::MIN..=4 => 5,
        5..=7 => 20,
        8..=10 => 40,
        11..=13 => 65,
        _ => 99,
    }
}

// ---------- Maldições (tabela espelho dos JSONs de data/*/maldicoes/) ----------

/// Uma maldição ativa: id lógico + timer em ticks.
#[derive(Clone, Debug, PartialEq, Eq, serde::Serialize, serde::Deserialize)]
pub struct Maldicao {
    pub id: String,
    pub nome: String,
    pub periodo_ticks: i32,
    pub timer: i32,
}

impl Maldicao {
    pub fn nova(id: &str, nome: &str, periodo_ticks: i32) -> Self {
        Maldicao {
            id: id.to_string(),
            nome: nome.to_string(),
            periodo_ticks,
            timer: 0,
        }
    }

    /// Passo de `step` ticks; dispara os efeitos quando completa o período.
    /// Retorna true quando disparou neste passo.
    #[allow(dead_code, reason = "usado pelos testes e pelo tick do Horizon")]
    pub fn passo(&mut self, step: i32) -> bool {
        self.timer += step;
        if self.timer >= self.periodo_ticks {
            self.timer = 0;
            true
        } else {
            false
        }
    }
}

/// Tabela das maldições embutidas (espelho de data/ordemparanormal/maldicoes/).
pub fn maldicao_padrao(id: &str) -> Option<Maldicao> {
    let (nome, periodo) = match id {
        "ardente" => ("Maldição Ardente", 600),
        "lodoso" => ("Maldição Lodoso", 600),
        "insone" => ("Maldição Insone", 1200),
        "sortuda" => ("Maldição Sortuda (invertida)", 800),
        _ => return None,
    };
    Some(Maldicao::nova(id, nome, periodo))
}

// ---------- Hook (mesmo alvo validado do template oficial) ----------

pub fn block_break_message(pos: [i32; 3]) -> String {
    format!("[ordemparanormal] Bloco quebrado em {}, {}, {} — teste de Vigor: {}",
            pos[0], pos[1], pos[2], vigor_demonstrativo())
}

fn vigor_demonstrativo() -> String {
    // Ficha de demonstração (o motor completo fica exposto para integração futura).
    let mut pericias = [0i32; 28];
    pericias[0] = 1;
    pericias[2] = 2;
    pericias[4] = 1;
    pericias[7] = 1;
    let ficha = Ficha::novo(Classe::Especialista, [2, 1, 3, 1, 2], 20, pericias, 5);
    let mut rng = Rng::nova(0x4F52_4445_4D21);
    let (total, dado, desastre, critico) = testar_pericia(&ficha, &mut rng, 4, 4); // VIG / Vigor
    format!(
        "{}{} ({})",
        if desastre { "DESASTRE! " } else { "" },
        if critico { "CRÍTICO! " } else { "" },
        { let _ = dado; total }
    )
}

pub fn before_break(pos: [i32; 3]) {
    eprintln!("{}", block_break_message(pos));
}

// ---------- Horizon: estado por jogador, comandos /ordem, itens, tick e persistência ----------
// Tudo aqui é puro (std apenas, sem tipos do jogo): os helpers injetados
// (op_register.rs, op_perform.rs, op_use_item.rs, op_tick.rs, op_join.rs,
// op_bloco.rs, op_ataque.rs) chamam estas funções.
//
// O estado é indexado por UUID (string) e persistido em JSON pelo StorageManager
// (config/ordemparanormal/fichas/<uuid>.json): carregado ao entrar, salvo após
// cada /ordem, ao sair e a cada 60 s pelo tick.

pub mod jogo {
    use super::{Classe, Condicoes, Ficha, Maldicao, Rng, maldicao_padrao};
    use super::armas;
    use super::rituais::{self, Acao};
    use std::collections::{HashMap, HashSet};
    use std::path::PathBuf;
    use std::sync::Mutex;
    use std::sync::atomic::{AtomicU64, AtomicBool, Ordering};

    /// As 28 perícias v0.2 (Tabela 2.1), na ordem do array `Ficha.pericias`
    /// (mesma ordem do enum Skill do mod Java).
    pub const PERICIAS: [&str; 28] = [
        "acrobacia", "adestramento", "artes", "atletismo", "atualidades", "ciencias", "crime",
        "diplomacia", "enganacao", "fortitude", "furtividade", "iniciativa", "intimidacao",
        "intuicao", "investigacao", "luta", "medicina", "ocultismo", "percepcao", "pilotagem",
        "pontaria", "profissao", "reflexos", "religiao", "sobrevivencia", "tatica", "tecnologia",
        "vontade",
    ];
    /// Atributo-base de cada perícia: 0=AGI 1=FOR 2=INT 3=PRE 4=VIG.
    pub const PERICIA_ATRIBUTO: [usize; 28] = [
        0, 3, 3, 1, 2, 2, 0, 3, 3, 4, 0, 0, 3, 2, 2, 1, 2, 2, 3, 0, 0, 2, 0, 3, 2, 2, 2, 3,
    ];
    /// Perícias "somente treinadas".
    pub const PERICIA_SOMENTE_TREINADA: [bool; 28] = [
        false, true, true, false, false, true, true, false, false, false, false, false, false,
        false, false, false, true, true, false, true, false, true, false, true, false, true,
        true, false,
    ];
    pub const ATRIBUTOS: [&str; 5] = ["agi", "for", "int", "pre", "vig"];
    pub const NOMES_ATRIBUTOS: [&str; 5] = [
        "Agilidade", "Força", "Intelecto", "Presença", "Vigor",
    ];

    // ----- Chat rico: linhas com cor, clique (run_command) e hover -----

    /// Uma linha de chat do mod: texto, cor opcional e um botão opcional
    /// (`clicar = (comando, tooltip)`), virado em `Text` pelo helper injetado.
    #[derive(Clone, Debug, Default, PartialEq, Eq)]
    pub struct Msg {
        pub texto: String,
        pub cor: Option<u32>,
        pub clicar: Option<(String, String)>,
    }

    impl Msg {
        pub fn novo(t: impl Into<String>) -> Msg {
            Msg { texto: t.into(), cor: None, clicar: None }
        }
        pub fn cor(mut self, c: u32) -> Msg {
            self.cor = Some(c);
            self
        }
        /// Botão clicável: `cmd` roda como comando; `dica` é o hover.
        pub fn botao(mut self, cmd: impl Into<String>, dica: impl Into<String>) -> Msg {
            self.clicar = Some((cmd.into(), dica.into()));
            self
        }
        pub fn erro(t: impl Into<String>) -> Msg {
            Msg::novo(t).cor(0xFF5555)
        }
        pub fn ok(t: impl Into<String>) -> Msg {
            Msg::novo(t).cor(0x55FF55)
        }
        pub fn info(t: impl Into<String>) -> Msg {
            Msg::novo(t).cor(0x55FFFF)
        }
        pub fn dica(t: impl Into<String>) -> Msg {
            Msg::novo(t).cor(0xAAAAAA)
        }
    }

    // ----- Estado do agente -----

    /// Bônus temporário de um ritual (`buff`), em ticks.
    #[derive(Clone, Debug, PartialEq, Eq, serde::Serialize, serde::Deserialize)]
    pub struct Buff {
        /// "defesa" ou o nome de uma perícia.
        #[serde(default)]
        pub alvo: String,
        #[serde(default)]
        pub valor: i32,
        #[serde(default)]
        pub ticks_restantes: i32,
    }

    /// Estado de um agente no Horizon (espelho da Ficha do mod Java).
    /// Serializado por jogador em `config/ordemparanormal/fichas/<uuid>.json`;
    /// todo campo tem `default`, então fichas de versões antigas carregam.
    #[derive(Clone, Debug, Default, serde::Serialize, serde::Deserialize)]
    pub struct Estado {
        #[serde(default)]
        pub nome: String,
        #[serde(default)]
        pub ficha: Ficha,
        #[serde(default)]
        pub pv: i32,
        #[serde(default)]
        pub pe: i32,
        #[serde(default)]
        pub san: i32,
        /// SAN máxima perdida por falhas graves em rituais (Custo do Paranormal).
        #[serde(default)]
        pub san_perdida: i32,
        #[serde(default)]
        pub pp: i32,
        #[serde(default)]
        pub condicoes: Condicoes,
        #[serde(default)]
        pub maldicoes: Vec<Maldicao>,
        /// Rituais conhecidos (ids de `rituais::RITUAIS`).
        #[serde(default)]
        pub conhecidos: Vec<String>,
        /// Bônus temporários de rituais.
        #[serde(default)]
        pub buffs: Vec<Buff>,
        /// Modificações de arma aplicadas na bancada: arma → ids de mods.
        #[serde(default)]
        pub mods_arma: HashMap<String, Vec<String>>,
        /// Origem escolhida no assistente (nome).
        #[serde(default)]
        pub origem: String,
        /// False quando a ficha ainda é o padrão (nunca configurada).
        #[serde(default)]
        pub ficha_criada: bool,
        /// Timer interno da condição Sangrando (1d6 a cada 6 s).
        #[serde(default)]
        pub sangue_timer: i32,
        /// Marcada quando algo mudou desde a última gravação (auto-save).
        #[serde(default)]
        pub suja: bool,
    }

    impl Estado {
        /// Ficha padrão de um agente recém-recrutado (NEX 20%, Especialista).
        pub fn nova() -> Self {
            let mut e = Estado::default();
            e.ficha = Ficha::default();
            e.pv = e.ficha.pv_max();
            e.pe = e.ficha.pe_max();
            e.san = e.ficha.san_max();
            e.conhecidos = rituais::conhecidos_padrao(Classe::Especialista);
            e
        }

        /// SAN máxima com o desgaste do Custo do Paranormal.
        pub fn san_max_atual(&self) -> i32 {
            (self.ficha.san_max() - self.san_perdida).max(1)
        }

        /// Defesa total: ficha + buffs de defesa + penalidades de condição.
        pub fn defesa_total(&self) -> i32 {
            let mut d = self.ficha.defesa() + self.condicoes.mod_defesa();
            for b in &self.buffs {
                if b.alvo == "defesa" {
                    d += b.valor;
                }
            }
            d
        }

        /// Bônus de buffs em uma perícia (alvo = nome da perícia).
        pub fn buff_pericia(&self, pericia: usize) -> i32 {
            let nome = PERICIAS.get(pericia).copied().unwrap_or("");
            self.buffs
                .iter()
                .filter(|b| b.alvo == nome)
                .map(|b| b.valor)
                .sum()
        }

        /// Bônus/passivos das maldições sobre uma rolagem.
        pub fn bonus_maldicoes(&self, pericia: usize) -> i32 {
            let mut extra = 0;
            for m in &self.maldicoes {
                match m.id.as_str() {
                    // Insone: noites sem dormir afiam a percepção.
                    "insone" if pericia == 11 || pericia == 18 => extra += 2,
                    // Lodoso: a lama pesa nos testes físicos.
                    "lodoso" if pericia == 0 || pericia == 3 => extra -= 2,
                    // Sortuda: o Outro Lado olha por você.
                    "sortuda" => extra += 1,
                    _ => {}
                }
            }
            extra
        }

        /// Recalcula PV/PE/SAN atuais após mudança de classe/NEX, mantendo o teto.
        pub fn revalidar(&mut self) {
            let (pv_max, pe_max) = (self.ficha.pv_max(), self.ficha.pe_max());
            self.pv = self.pv.clamp(0, pv_max);
            self.pe = self.pe.clamp(0, pe_max);
            self.san = self.san.clamp(0, self.san_max_atual());
        }

        fn linha_status(&self) -> String {
            format!(
                "{} | NEX {}% | PV {}/{} | PE {}/{} | SAN {}/{} | Defesa {} | PP {} ({})",
                if self.nome.is_empty() { "Agente" } else { &self.nome },
                self.ficha.nex,
                self.pv,
                self.ficha.pv_max(),
                self.pe,
                self.ficha.pe_max(),
                self.san,
                self.san_max_atual(),
                self.defesa_total(),
                self.pp,
                Ficha::patente(self.pp),
            )
        }
    }

    pub fn nome_classe(c: Classe) -> &'static str {
        match c {
            Classe::Combatente => "Combatente",
            Classe::Especialista => "Especialista",
            Classe::Ocultista => "Ocultista",
        }
    }

    // ---------- StorageManager: fichas em JSON por UUID ----------

    static DIRETORIO: Mutex<Option<PathBuf>> = Mutex::new(None);
    static SUJOS: Mutex<Option<HashSet<String>>> = Mutex::new(None);

    /// Define a pasta-raiz de dados (`config/` do jogo). Idempotente.
    pub fn definir_diretorio(dir: PathBuf) {
        *DIRETORIO.lock().unwrap_or_else(|e| e.into_inner()) = Some(dir);
    }

    pub fn diretorio() -> Option<PathBuf> {
        DIRETORIO.lock().unwrap_or_else(|e| e.into_inner()).clone()
    }

    fn caminho_ficha(uuid: &str) -> Option<PathBuf> {
        // O uuid vem de um u128 formatado, mas não confie em nada.
        let seguro: String = uuid
            .chars()
            .filter(|c| c.is_ascii_alphanumeric() || *c == '-')
            .collect();
        if seguro.is_empty() {
            return None;
        }
        diretorio().map(|d| {
            d.join("ordemparanormal")
                .join("fichas")
                .join(format!("{}.json", seguro))
        })
    }

    /// Grava a ficha de um jogador em `fichas/<uuid>.json`.
    pub fn salvar(e: &Estado, uuid: &str) -> bool {
        let Some(caminho) = caminho_ficha(uuid) else { return false };
        let Some(pasta) = caminho.parent() else { return false };
        let Ok(json) = serde_json::to_string_pretty(e) else { return false };
        let Ok(()) = std::fs::create_dir_all(pasta) else { return false };
        // Grava em arquivo temporário e troca, para nunca corromper a ficha.
        let tmp = caminho.with_extension("json.tmp");
        if std::fs::write(&tmp, json).is_err() {
            return false;
        }
        std::fs::rename(&tmp, &caminho).is_ok()
    }

    /// Lê a ficha de um jogador; None se não existe (ou o JSON não bate).
    pub fn carregar(uuid: &str) -> Option<Estado> {
        let caminho = caminho_ficha(uuid)?;
        let texto = std::fs::read_to_string(caminho).ok()?;
        serde_json::from_str(&texto).ok()
    }

    /// Marca a ficha como alterada para o auto-save.
    pub fn marcar_suja(uuid: &str) {
        SUJOS
            .lock()
            .unwrap_or_else(|e| e.into_inner())
            .get_or_insert_with(HashSet::new)
            .insert(uuid.to_string());
    }

    /// Salva imediatamente a ficha do jogador (se carregada). Usado após cada /ordem.
    pub fn salvar_jogador(uuid: &str) -> bool {
        let guard = ESTADOS.lock().unwrap_or_else(|e| e.into_inner());
        if let Some(mapa) = guard.as_ref() {
            if let Some(e) = mapa.get(uuid) {
                let ok = salvar(e, uuid);
                if ok {
                    drop(guard);
                    SUJOS
                        .lock()
                        .unwrap_or_else(|e| e.into_inner())
                        .get_or_insert_with(HashSet::new)
                        .remove(&uuid.to_string());
                }
                return ok;
            }
        }
        false
    }

    /// Auto-save: grava todas as fichas alteradas desde a última passada.
    pub fn salvar_sujas() -> usize {
        let sujas: Vec<String> = SUJOS
            .lock()
            .unwrap_or_else(|e| e.into_inner())
            .get_or_insert_with(HashSet::new)
            .iter()
            .cloned()
            .collect();
        let mut gravadas = 0;
        for uuid in sujas {
            if salvar_jogador(&uuid) {
                gravadas += 1;
            }
        }
        gravadas
    }

    pub fn ficha_existe_em_disco(uuid: &str) -> bool {
        caminho_ficha(uuid).map(|c| c.exists()).unwrap_or(false)
    }

    /// Esquece a ficha em memória (só testes: força recarga do disco).
    #[cfg(test)]
    pub fn esquecer(uuid: &str) {
        ESTADOS
            .lock()
            .unwrap_or_else(|e| e.into_inner())
            .get_or_insert_with(HashMap::new)
            .remove(uuid);
        CARREGADOS
            .lock()
            .unwrap_or_else(|e| e.into_inner())
            .get_or_insert_with(HashSet::new)
            .remove(&uuid.to_string());
    }

    // ---------- Estado em memória (carrega do disco na 1ª vez) ----------

    static ESTADOS: Mutex<Option<HashMap<String, Estado>>> = Mutex::new(None);
    static CARREGADOS: Mutex<Option<HashSet<String>>> = Mutex::new(None);
    static ULTIMO: Mutex<Option<String>> = Mutex::new(None);
    static HUD_LIGADO: AtomicBool = AtomicBool::new(false);
    static MESTRE: AtomicBool = AtomicBool::new(false);
    static WIZARDS: Mutex<Option<HashMap<String, Wizard>>> = Mutex::new(None);
    static ATIVO: Mutex<Option<(String, String)>> = Mutex::new(None);
    static SEGUNDOS: AtomicU64 = AtomicU64::new(0);
    static SEMENTE: AtomicU64 = AtomicU64::new(0x04D3_0001);

    /// O jogador (uuid, nome) que fez a última ação — quem o tick atende.
    pub fn definir_ativo(uuid: &str, nome: &str) {
        *ATIVO.lock().unwrap_or_else(|e| e.into_inner()) =
            Some((uuid.to_string(), nome.to_string()));
        ULTIMO
            .lock()
            .unwrap_or_else(|e| e.into_inner())
            .get_or_insert_with(|| uuid.to_string())
            .clone_from(&uuid.to_string());
    }

    pub fn jogador_ativo() -> Option<(String, String)> {
        ATIVO.lock().unwrap_or_else(|e| e.into_inner()).clone()
    }

    /// Acessa (criando/carregando do disco se preciso) a ficha do jogador.
    fn com_estado<R>(uuid: &str, nome: Option<&str>, f: impl FnOnce(&mut Estado) -> R) -> R {
        let mut guard = ESTADOS.lock().unwrap_or_else(|e| e.into_inner());
        let mapa = guard.get_or_insert_with(HashMap::new);
        if !mapa.contains_key(uuid) {
            let ja_carregado = CARREGADOS
                .lock()
                .unwrap_or_else(|e| e.into_inner())
                .get_or_insert_with(HashSet::new)
                .contains(uuid);
            let e = if ja_carregado {
                Estado::nova()
            } else {
                carregar(uuid).unwrap_or_else(Estado::nova)
            };
            CARREGADOS
                .lock()
                .unwrap_or_else(|e| e.into_inner())
                .get_or_insert_with(HashSet::new)
                .insert(uuid.to_string());
            mapa.insert(uuid.to_string(), e);
        }
        ULTIMO
            .lock()
            .unwrap_or_else(|e| e.into_inner())
            .get_or_insert_with(|| uuid.to_string())
            .clone_from(&uuid.to_string());
        let e = mapa.get_mut(uuid).expect("acabou de inserir");
        if let Some(n) = nome {
            if e.nome.is_empty() {
                e.nome = n.to_string();
            }
        }
        f(e)
    }

    fn estado_de(uuid: &str) -> Estado {
        com_estado(uuid, None, |e| e.clone())
    }

    /// O jogador entrou: carrega a ficha do disco (ou cria a padrão) e avisa.
    pub fn jogador_entrou(uuid: &str, nome: &str) -> Vec<Msg> {
        definir_ativo(uuid, nome);
        let mut msgs = Vec::new();
        let nova_ficha = !ficha_existe_em_disco(uuid);
        com_estado(uuid, Some(nome), |e| {
            if e.nome.is_empty() {
                e.nome = nome.to_string();
            }
            if nova_ficha {
                e.ficha_criada = false;
            }
        });
        if nova_ficha {
            msgs.push(Msg::ok(format!("Bem-vindo à Ordem, {}!", nome)));
            msgs.push(Msg::novo(
                "Nenhuma ficha encontrada — uma ficha padrão de Especialista (NEX 20%) foi aberta.",
            ));
            msgs.push(
                Msg::novo("Crie sua ficha pelo assistente:")
                    .cor(0xFFFF55)
                    .botao("/ordem criar", "Assistente de criação de ficha"),
            );
            msgs.push(
                Msg::dica("Ou use /ordem ajuda para os comandos; K alterna o HUD de status.")
                    .botao("/ordem ajuda", "Lista de comandos"),
            );
        } else {
            let e = estado_de(uuid);
            msgs.push(Msg::ok(format!(
                "Bem-vindo de volta, {}! Ficha carregada — {}",
                nome,
                e.linha_status()
            )));
        }
        msgs
    }

    /// O jogador saiu: salva a ficha em disco. True quando gravou.
    pub fn jogador_saiu(uuid: &str) -> bool {
        let ok = salvar_jogador(uuid);
        if ok {
            SUJOS
                .lock()
                .unwrap_or_else(|e| e.into_inner())
                .get_or_insert_with(HashSet::new)
                .remove(&uuid.to_string());
        }
        ok
    }

    pub fn mestre_ligado() -> bool {
        MESTRE.load(Ordering::Relaxed)
    }

    fn rng_da_rodada() -> Rng {
        let nanos = std::time::SystemTime::now()
            .duration_since(std::time::UNIX_EPOCH)
            .map(|d| d.subsec_nanos() as u64 ^ d.as_secs())
            .unwrap_or(0x5EED);
        let semente = nanos ^ SEMENTE.fetch_add(0x9E3779B97F4A7C15, Ordering::Relaxed);
        Rng::nova(semente)
    }

    fn indice_pericia(nome: &str) -> Option<usize> {
        let n: String = nome.chars().map(|c| c.to_ascii_lowercase()).collect();
        PERICIAS.iter().position(|p| *p == n)
    }

    fn indice_atributo(nome: &str) -> Option<usize> {
        let n = nome.to_ascii_lowercase();
        ATRIBUTOS.iter().position(|a| *a == n)
    }

    fn classe_de(nome: &str) -> Option<Classe> {
        match nome.to_ascii_lowercase().as_str() {
            "combatente" => Some(Classe::Combatente),
            "especialista" => Some(Classe::Especialista),
            "ocultista" => Some(Classe::Ocultista),
            _ => None,
        }
    }

    // ----- HUD de status (tecla K alterna; desenhado pelo hook `hud`) -----

    /// Tecla de ficha pressionada no jogo (client-side): alterna o HUD.
    pub fn hud_alternar() -> bool {
        let novo = !HUD_LIGADO.load(Ordering::Relaxed);
        HUD_LIGADO.store(novo, Ordering::Relaxed);
        novo
    }

    pub fn hud_ligado() -> bool {
        HUD_LIGADO.load(Ordering::Relaxed)
    }

    /// As linhas do HUD de status. Sem ficha criada, ensina os comandos.
    pub fn hud_linhas() -> Vec<String> {
        let alvo = ULTIMO.lock().unwrap_or_else(|e| e.into_inner()).clone();
        let Some(uuid) = alvo else {
            return vec![
                "Ordem Paranormal RPG".to_string(),
                "Use /ordem criar para criar sua ficha".to_string(),
                "Use /ordem ajuda para ver os comandos".to_string(),
            ];
        };
        let e = estado_de(&uuid);
        let mut linhas = vec![format!(
            "{} — NEX {}%{}",
            if e.nome.is_empty() { "Agente" } else { &e.nome },
            e.ficha.nex,
            if mestre_ligado() { " [MESTRE]" } else { "" }
        )];
        linhas.push(format!(
            "PV {}/{}  PE {}/{}  SAN {}/{}",
            e.pv, e.ficha.pv_max(), e.pe, e.ficha.pe_max(), e.san, e.san_max_atual()
        ));
        linhas.push(format!(
            "Defesa {} | Protecao +{} | PP {} ({})",
            e.defesa_total(),
            e.ficha.protecao,
            e.pp,
            Ficha::patente(e.pp)
        ));
        // Machucado: PV na metade ou menos — alerta visual no HUD.
        if e.pv <= e.ficha.pv_max() / 2 && e.pv > 0 {
            linhas.push("[!] MACHUCADO — metade dos PV ou menos".to_string());
        }
        if e.condicoes != Default::default() {
            linhas.push(descrever_condicoes(&e.condicoes));
        }
        for b in &e.buffs {
            linhas.push(format!("+{} {} ({}s)", b.valor, b.alvo, b.ticks_restantes / 20));
        }
        for m in &e.maldicoes {
            linhas.push(m.nome.to_string());
        }
        linhas
    }
    // ----- Comandos /ordem (chat rico) -----

    fn ajuda() -> Vec<Msg> {
        vec![
            Msg::novo("Ordem Paranormal RPG — comandos /ordem").cor(0xFFAA00),
            Msg::novo("/ordem ficha — mostra sua ficha"),
            Msg::novo("/ordem criar — assistente clicável de criação (classe, origem, atributos)"),
            Msg::novo("/ordem classe <combatente|especialista|ocultista>"),
            Msg::novo("/ordem atributo <agi|for|int|pre|vig> <0 a 5>"),
            Msg::novo("/ordem nex <5 a 99> — NEX em percentual"),
            Msg::novo("/ordem pericia <nome> <0=destreinado 1=treinado 2=veterano 3=expert>"),
            Msg::novo("/ordem rolar <pericia> — teste com pool de d20"),
            Msg::novo("/ordem protecao <valor> — bonus de protecao (defesa = 10 + AGI + protecao)"),
            Msg::novo("/ordem pp <valor> — pontos de patente"),
            Msg::novo("/ordem condicao <abalado|apavorado|alquebrado|desprevenido|indefeso|sangrando>"),
            Msg::novo("/ordem maldicao <ardente|lodoso|insone|sortuda> | remover <id> | listar"),
            Msg::novo("/ordem descanso — descanso completo (restaura PV, PE e SAN)"),
            Msg::novo("/ordem grimorio — menu clicável de rituais"),
            Msg::novo("/ordem conjurar <ritual> — conjura um ritual conhecido"),
            Msg::novo("/ordem aprender <ritual> — aprende (10 PP, ou de graça com /ordem mestre)"),
            Msg::novo("/ordem invocar <ameaca> — invoca uma ameaça (mestre)"),
            Msg::novo("/ordem mestre — alterna o modo mestre (custos e DTs ignorados)"),
            Msg::dica("Itens: bandagem e cicatrizante curam; frascos dão PE; manual abre o assistente; grimório abre os rituais; armas de fogo atiram com clique direito."),
        ]
    }

    fn ficha_texto(e: &Estado) -> Vec<Msg> {
        let mut linhas = vec![Msg::novo(format!("FICHA — {}", e.linha_status())).cor(0xFFAA00)];
        let attrs: Vec<String> = ATRIBUTOS
            .iter()
            .enumerate()
            .map(|(i, _)| format!("{} {}", NOMES_ATRIBUTOS[i], e.ficha.attrs[i]))
            .collect();
        linhas.push(Msg::novo(format!("Atributos: {}", attrs.join(", "))));
        let treinadas: Vec<String> = PERICIAS
            .iter()
            .enumerate()
            .filter(|(i, _)| e.ficha.pericias[*i] > 0)
            .map(|(i, p)| {
                let grau = ["Destreinado", "Treinado", "Veterano", "Expert"]
                    [e.ficha.pericias[i] as usize];
                format!("{} ({})", p, grau)
            })
            .collect();
        linhas.push(Msg::novo(format!(
            "Pericias treinadas: {}",
            if treinadas.is_empty() { "nenhuma".to_string() } else { treinadas.join(", ") }
        )));
        if !e.origem.is_empty() {
            linhas.push(Msg::novo(format!("Origem: {}", e.origem)));
        }
        if e.condicoes != Default::default() {
            linhas.push(Msg::novo(format!("Condicoes: {}", descrever_condicoes(&e.condicoes))));
        }
        if !e.buffs.is_empty() {
            let bs: Vec<String> = e
                .buffs
                .iter()
                .map(|b| format!("+{} {} ({}s)", b.valor, b.alvo, b.ticks_restantes / 20))
                .collect();
            linhas.push(Msg::novo(format!("Buffs: {}", bs.join(", "))).cor(0x55FF55));
        }
        for m in &e.maldicoes {
            linhas.push(
                Msg::novo(format!(
                    "Maldicao ativa: {} (periodo {}s)",
                    m.nome,
                    m.periodo_ticks / 20
                ))
                .cor(0xAA00AA),
            );
        }
        linhas.push(Msg::dica(format!(
            "Rituais conhecidos: {}. /ordem grimorio abre o menu.",
            e.conhecidos.len()
        )));
        linhas
    }

    fn descrever_condicoes(c: &Condicoes) -> String {
        let mut v: Vec<&str> = Vec::new();
        if c.apavorado {
            v.push("Apavorado");
        } else if c.abalado {
            v.push("Abalado");
        }
        if c.alquebrado {
            v.push("Alquebrado");
        }
        if c.desprevenido {
            v.push("Desprevenido");
        }
        if c.indefeso {
            v.push("Indefeso");
        }
        if c.sangrando {
            v.push("Sangrando");
        }
        v.join(", ")
    }

    /// Rola uma perícia (com buffs, maldições e condições). `extra` soma ao bônus.
    /// Devolve a mensagem e o total numérico.
    pub fn rolar_pericia_resultado(
        e: &Estado,
        rng: &mut Rng,
        p: usize,
        extra: i32,
    ) -> (Msg, i32) {
        let (total, dado, desastre, critico) =
            super::testar_pericia(&e.ficha, rng, PERICIA_ATRIBUTO[p], p);
        let bonus = e.ficha.bonus_pericia(p)
            + e.condicoes.penalidade_teste()
            + e.buff_pericia(p)
            + e.bonus_maldicoes(p)
            + extra;
        let msg = Msg::novo(format!(
            "Teste de {} ({}): d20 {} {} {:+} = {}{}{}",
            PERICIAS[p],
            NOMES_ATRIBUTOS[PERICIA_ATRIBUTO[p]],
            dado,
            if e.ficha.attrs[PERICIA_ATRIBUTO[p]] > 0 { "(maior)" } else { "(menor)" },
            bonus,
            total,
            if critico { " — CRITICO!" } else { "" },
            if desastre { " — DESASTRE!" } else { "" },
        ));
        (msg, total)
    }

    pub fn rolar_pericia_msgs(e: &Estado, rng: &mut Rng, p: usize, extra: i32) -> Msg {
        rolar_pericia_resultado(e, rng, p, extra).0
    }

    // ----- Assistente de criação de ficha (chat clicável) -----

    /// O passo atual do assistente de um jogador.
    #[derive(Clone, Debug, PartialEq, Eq)]
    pub struct Wizard {
        pub passo: u8, // 0 classe, 1 origem, 2 atributos
        pub pontos: i32,
        pub attrs: [i32; 5],
        pub classe: Option<Classe>,
        pub origem: Option<usize>,
    }

    impl Wizard {
        fn novo() -> Self {
            Wizard {
                passo: 0,
                pontos: 4,
                attrs: super::attrs_padrao(),
                classe: None,
                origem: None,
            }
        }
    }

    /// Uma origem: 2 perícias treinadas e um benefício (regra v0.2, 24 origens).
    pub struct Origem {
        pub slug: &'static str,
        pub nome: &'static str,
        pub pericias: [usize; 2],
        pub beneficio: &'static str,
    }

    pub const ORIGENS: &[Origem] = &[
        Origem { slug: "academico", nome: "Acadêmico", pericias: [5, 4], beneficio: "+5 em Ciências" },
        Origem { slug: "agente_saude", nome: "Agente de Saúde", pericias: [16, 9], beneficio: "+5 em Medicina" },
        Origem { slug: "amnesico", nome: "Amnésico", pericias: [13, 18], beneficio: "+5 em Intuição" },
        Origem { slug: "analista", nome: "Analista", pericias: [14, 26], beneficio: "+5 em Investigação" },
        Origem { slug: "artista", nome: "Artista", pericias: [2, 8], beneficio: "+5 em Enganação" },
        Origem { slug: "atleta", nome: "Atleta", pericias: [3, 0], beneficio: "+5 em Acrobacia" },
        Origem { slug: "colegial", nome: "Colegial", pericias: [4, 21], beneficio: "+5 em Atualidades" },
        Origem { slug: "criminoso", nome: "Criminoso", pericias: [6, 10], beneficio: "+5 em Crime" },
        Origem { slug: "cultista_arrependido", nome: "Cultista Arrependido", pericias: [17, 23], beneficio: "+5 em Religião" },
        Origem { slug: "curandeiro", nome: "Curandeiro", pericias: [16, 23], beneficio: "+5 em Medicina" },
        Origem { slug: "desgarrado", nome: "Desgarrado", pericias: [24, 18], beneficio: "+5 em Sobrevivência" },
        Origem { slug: "executor", nome: "Executor", pericias: [12, 15], beneficio: "+5 em Intimidação" },
        Origem { slug: "mercenario", nome: "Mercenário", pericias: [15, 20], beneficio: "+5 em Luta" },
        Origem { slug: "mentor", nome: "Mentor", pericias: [7, 27], beneficio: "+5 em Vontade" },
        Origem { slug: "migrante", nome: "Migrante", pericias: [24, 9], beneficio: "+5 em Fortitude" },
        Origem { slug: "operario", nome: "Operário", pericias: [21, 3], beneficio: "+5 em Atletismo" },
        Origem { slug: "policial", nome: "Policial", pericias: [20, 14], beneficio: "+5 em Pontaria" },
        Origem { slug: "relator", nome: "Relator", pericias: [4, 7], beneficio: "+5 em Diplomacia" },
        Origem { slug: "servo_publico", nome: "Servidor Público", pericias: [7, 4], beneficio: "+5 em Atualidades" },
        Origem { slug: "teorico", nome: "Teórico", pericias: [17, 5], beneficio: "+5 em Ocultismo" },
        Origem { slug: "ti", nome: "T.I.", pericias: [26, 14], beneficio: "+5 em Tecnologia" },
        Origem { slug: "trabalhador_rural", nome: "Trabalhador Rural", pericias: [21, 9], beneficio: "+5 em Fortitude" },
        Origem { slug: "universitario", nome: "Universitário", pericias: [5, 14], beneficio: "+5 em Ciências" },
        Origem { slug: "vitima", nome: "Vítima", pericias: [27, 13], beneficio: "+5 em Vontade" },
    ];

    fn origem_por_slug(slug: &str) -> Option<usize> {
        ORIGENS.iter().position(|o| o.slug == slug.to_ascii_lowercase())
    }

    fn wizard_de(uuid: &str) -> Option<Wizard> {
        WIZARDS
            .lock()
            .unwrap_or_else(|e| e.into_inner())
            .get_or_insert_with(HashMap::new)
            .get(uuid)
            .cloned()
    }

    fn wizard_guardar(uuid: &str, w: Wizard) {
        WIZARDS
            .lock()
            .unwrap_or_else(|e| e.into_inner())
            .get_or_insert_with(HashMap::new)
            .insert(uuid.to_string(), w);
    }

    /// `/ordem criar` — mostra (ou avança) o assistente clicável.
    pub fn criar_msgs(uuid: &str, args: &[&str]) -> Vec<Msg> {
        let mut w = wizard_de(uuid).unwrap_or_else(Wizard::novo);
        match args.first().copied() {
            None | Some("ajuda") => {}
            Some("classe") => {
                let Some(c) = args.get(1).copied().and_then(classe_de) else {
                    return vec![Msg::erro(
                        "Uso: /ordem criar classe <combatente|especialista|ocultista>",
                    )];
                };
                w.classe = Some(c);
                w.passo = w.passo.max(1);
                wizard_guardar(uuid, w.clone());
                return mostrar_passo(&w);
            }
            Some("origem") => {
                let Some(i) = args.get(1).copied().and_then(origem_por_slug) else {
                    return vec![Msg::erro("Origem desconhecida — use um botão do assistente.")];
                };
                w.origem = Some(i);
                w.passo = w.passo.max(2);
                wizard_guardar(uuid, w.clone());
                return mostrar_passo(&w);
            }
            Some("ponto") => {
                if w.passo < 2 {
                    wizard_guardar(uuid, w.clone());
                    return vec![Msg::erro("Escolha classe e origem primeiro.")];
                }
                let Some(a) = args.get(1).copied().and_then(indice_atributo) else {
                    return vec![Msg::erro("Uso: /ordem criar ponto <agi|for|int|pre|vig>")];
                };
                if w.pontos <= 0 {
                    wizard_guardar(uuid, w.clone());
                    return vec![Msg::erro("Sem pontos restantes — confirme com /ordem criar pronto.")];
                }
                if w.attrs[a] >= 5 {
                    wizard_guardar(uuid, w.clone());
                    return vec![Msg::erro(format!("{} já está no máximo (5).", NOMES_ATRIBUTOS[a]))];
                }
                w.attrs[a] += 1;
                w.pontos -= 1;
                wizard_guardar(uuid, w.clone());
                return mostrar_passo(&w);
            }
            Some("pronto") => {
                if w.passo < 2 || w.classe.is_none() || w.origem.is_none() {
                    wizard_guardar(uuid, w.clone());
                    return vec![Msg::erro("Termine os passos antes de confirmar.")];
                }
                if w.pontos > 0 {
                    wizard_guardar(uuid, w.clone());
                    return vec![Msg::erro(format!(
                        "Ainda restam {} ponto(s) para distribuir.",
                        w.pontos
                    ))];
                }
                return aplicar_ficha(uuid, &w);
            }
            Some("cancelar") => {
                WIZARDS
                    .lock()
                    .unwrap_or_else(|e| e.into_inner())
                    .get_or_insert_with(HashMap::new)
                    .remove(uuid);
                return vec![Msg::info("Assistente fechado. Sua ficha continua como estava.")];
            }
            _ => {}
        }
        wizard_guardar(uuid, w.clone());
        mostrar_passo(&w)
    }

    fn mostrar_passo(w: &Wizard) -> Vec<Msg> {
        let mut v = vec![Msg::novo(format!(
            "ASSISTENTE DE FICHA — passo {} de 3",
            (w.passo + 1).min(3)
        ))
        .cor(0xFFAA00)];
        match w.passo {
            0 => {
                v.push(Msg::novo("Passo 1 — Escolha sua classe:"));
                for (slug, nome, descr) in [
                    ("combatente", "Combatente", "PV e armas: a linha de frente"),
                    ("especialista", "Especialista", "perícias e versatilidade"),
                    ("ocultista", "Ocultista", "rituais e o Outro Lado"),
                ] {
                    v.push(
                        Msg::novo(format!("  [{}]", nome)).cor(0x55FF55).botao(
                            format!("/ordem criar classe {}", slug),
                            format!("{} — {}", nome, descr),
                        ),
                    );
                }
            }
            1 => {
                v.push(Msg::novo(format!(
                    "Passo 2 — Origem (classe: {}):",
                    w.classe.map(nome_classe).unwrap_or("?")
                )));
                for o in ORIGENS {
                    v.push(
                        Msg::novo(format!(
                            "  [{}] ({}, {})",
                            o.nome,
                            PERICIAS[o.pericias[0]],
                            PERICIAS[o.pericias[1]]
                        ))
                        .cor(0x55FF55)
                        .botao(
                            format!("/ordem criar origem {}", o.slug),
                            format!(
                                "Treina {} e {} — {}",
                                PERICIAS[o.pericias[0]],
                                PERICIAS[o.pericias[1]],
                                o.beneficio
                            ),
                        ),
                    );
                }
            }
            _ => {
                v.push(Msg::novo(format!(
                    "Passo 3 — Distribua os pontos de atributo (restam {}):",
                    w.pontos
                )));
                for (i, a) in ATRIBUTOS.iter().enumerate() {
                    v.push(
                        Msg::novo(format!("  {} = {}", NOMES_ATRIBUTOS[i], w.attrs[i])).botao(
                            format!("/ordem criar ponto {}", a),
                            format!("+1 em {} ({}/5)", NOMES_ATRIBUTOS[i], w.attrs[i]),
                        ),
                    );
                }
                if w.pontos == 0 {
                    v.push(
                        Msg::ok("  [CONFIRMAR FICHA]").botao(
                            "/ordem criar pronto",
                            "Salva a ficha e entra na Ordem",
                        ),
                    );
                }
            }
        }
        v.push(
            Msg::dica("Fechar assistente:").botao("/ordem criar cancelar", "Fecha sem alterar a ficha"),
        );
        v
    }

    fn aplicar_ficha(uuid: &str, w: &Wizard) -> Vec<Msg> {
        let classe = w.classe.expect("validado antes");
        let oi = w.origem.expect("validado antes");
        let origem = &ORIGENS[oi];
        com_estado(uuid, None, |e| {
            e.ficha.classe = classe;
            e.ficha.attrs = w.attrs;
            for p in origem.pericias {
                if e.ficha.pericias[p] < 1 {
                    e.ficha.pericias[p] = 1;
                }
            }
            e.origem = origem.nome.to_string();
            e.ficha_criada = true;
            e.revalidar();
            e.pv = e.ficha.pv_max();
            e.pe = e.ficha.pe_max();
            e.san = e.san_max_atual();
            WIZARDS
                .lock()
                .unwrap_or_else(|e2| e2.into_inner())
                .get_or_insert_with(HashMap::new)
                .remove(uuid);
            vec![
                Msg::ok(format!(
                    "Ficha criada! {} — origem {}. {}",
                    nome_classe(classe),
                    origem.nome,
                    e.linha_status()
                )),
                Msg::novo("Veja a ficha completa:").botao("/ordem ficha", "Mostra a ficha"),
                Msg::dica("K alterna o HUD de status; /ordem grimorio abre seus rituais."),
            ]
        })
    }
    // ----- Grimório e rituais -----

    /// Menu clicável de rituais (grimório). Mestre vê e pode conjurar tudo.
    pub fn menu_grimorio(uuid: &str) -> Vec<Msg> {
        let e = estado_de(uuid);
        let mestre = mestre_ligado();
        let mut v = vec![
            Msg::novo("GRIMÓRIO — Rituais do Outro Lado").cor(0xAA00AA),
            Msg::dica(format!(
                "PE {}/{} • clique em [Conjurar] para executar{}",
                e.pe,
                e.ficha.pe_max(),
                if mestre { " — modo mestre: sem custos" } else { "" }
            )),
        ];
        for elemento in ["SANGUE", "MORTE", "CONHECIMENTO", "ENERGIA", "MEDO"] {
            let cor = rituais::cor_elemento(elemento);
            let do_elemento: Vec<_> = rituais::RITUAIS
                .iter()
                .filter(|r| r.elemento == elemento)
                .collect();
            if do_elemento.is_empty() {
                continue;
            }
            v.push(Msg::novo(elemento).cor(cor));
            for r in do_elemento {
                let conhece = e.conhecidos.iter().any(|c| c == r.id) || mestre;
                let hover = format!(
                    "{} • custo {} PE • alcance {} • execução {}",
                    r.descricao, r.custo, r.alcance, r.execucao
                );
                if conhece {
                    v.push(
                        Msg::novo(format!("  {} ({} PE) ", r.nome, r.custo))
                            .cor(cor)
                            .botao(format!("/ordem conjurar {}", r.id), hover),
                    );
                } else {
                    v.push(Msg::dica(format!(
                        "  {} ({} PE) — não conhecido",
                        r.nome, r.custo
                    )));
                }
            }
        }
        v.push(Msg::dica(
            "Custo do Paranormal: todo ritual rola Ocultismo contra DT 20 + custo; a falha queima SAN.",
        ));
        v
    }

    /// Resultado de um ritual para o helper injetado aplicar no mundo.
    #[derive(Clone, Debug, PartialEq)]
    pub enum Efeito {
        /// Dano elemental já rolado, no alvo da mira.
        Dano { valor: i32, elemento: String },
        /// Cura já rolada no conjurador.
        Cura { valor: i32 },
        /// Dano no alvo; metade vira cura do conjurador.
        Vampiro { valor: i32 },
        /// Partículas do elemento em círculo no conjurador.
        Particulas { elemento: String },
    }

    #[derive(Clone, Debug, Default, PartialEq)]
    pub struct Conjuro {
        pub msgs: Vec<Msg>,
        pub efeitos: Vec<Efeito>,
    }

    /// `/ordem conjurar <id>`: valida, cobra o Custo do Paranormal e devolve os efeitos.
    pub fn conjurar(uuid: &str, id: &str) -> Conjuro {
        let Some(r) = rituais::por_id(id) else {
            return Conjuro {
                msgs: vec![Msg::erro(format!(
                    "Ritual '{}' desconhecido. /ordem grimorio lista os seus.",
                    id
                ))],
                efeitos: vec![],
            };
        };
        let mestre = mestre_ligado();
        let mut out = Conjuro::default();
        let mut rng = rng_da_rodada();
        com_estado(uuid, None, |e| {
            if !mestre && !e.conhecidos.iter().any(|c| c == r.id) {
                out.msgs.push(Msg::erro(format!(
                    "Você não conhece {}. Aprenda com /ordem aprender {}.",
                    r.nome, r.id
                )));
                return;
            }
            if !mestre {
                // PE primeiro: sem ele, nem se tenta.
                if super::gastar_pe(e.pe, r.custo, e.condicoes.alquebrado).is_none() {
                    out.msgs.push(Msg::erro(format!(
                        "PE insuficiente: {} precisa de {} PE e você tem {}.",
                        r.nome, r.custo, e.pe
                    )));
                    return;
                }
                // Custo do Paranormal (Regra v0.2): Ocultismo DT 20 + custo.
                let dt = 20 + r.custo;
                let p = indice_pericia("ocultismo").expect("ocultismo existe");
                let (msg_teste, total) = rolar_pericia_resultado(e, &mut rng, p, 0);
                let critico = msg_teste.texto.contains("CRITICO");
                out.msgs.push(Msg::info(format!(
                    "Custo do Paranormal: {} vs DT {}",
                    msg_teste.texto.rsplit_once("= ").map(|(_, t)| t).unwrap_or("?"),
                    dt
                )));
                if total < dt && !critico {
                    let margem = dt - total;
                    e.san = (e.san - r.custo).max(0);
                    e.suja = true;
                    if margem >= 5 {
                        e.san_perdida += 1;
                        out.msgs.push(Msg::erro(format!(
                            "O Outro Lado te olhou de volta! Falha por {} — {} de SAN queimados e 1 de SAN máxima perdida.",
                            margem, r.custo
                        )));
                    } else {
                        out.msgs.push(Msg::erro(format!(
                            "O ritual falha — o Custo do Paranormal queima {} de SAN.",
                            r.custo
                        )));
                    }
                    return;
                }
                e.pe = super::gastar_pe(e.pe, r.custo, e.condicoes.alquebrado).unwrap_or(e.pe);
                out.msgs.push(Msg::dica(format!("{} de PE gastos ({} restantes).", r.custo, e.pe)));
            }
            e.suja = true;
            // Executa a ação do ritual.
            match r.parse_acao() {
                Some(Acao::Dano { dados, elemento }) => {
                    let valor = rolar_dados(&mut rng, dados.0, dados.1);
                    out.efeitos.push(Efeito::Dano { valor, elemento: elemento.clone() });
                    out.efeitos.push(Efeito::Particulas { elemento });
                    out.msgs.push(Msg::ok(format!(
                        "{}: {} de dano elemental!",
                        r.nome, valor
                    )));
                }
                Some(Acao::Cura { dados }) => {
                    let valor = rolar_dados(&mut rng, dados.0, dados.1);
                    e.pv = (e.pv + valor).min(e.ficha.pv_max());
                    out.efeitos.push(Efeito::Cura { valor });
                    out.msgs.push(Msg::ok(format!(
                        "{} restaura {} PV (agora {}/{}).",
                        r.nome, valor, e.pv, e.ficha.pv_max()
                    )));
                }
                Some(Acao::Vampiro { dados }) => {
                    let valor = rolar_dados(&mut rng, dados.0, dados.1);
                    let cura = (valor / 2).min(e.ficha.pv_max() - e.pv);
                    e.pv += cura;
                    out.efeitos.push(Efeito::Vampiro { valor });
                    out.efeitos.push(Efeito::Particulas { elemento: "MORTE".to_string() });
                    out.msgs.push(Msg::ok(format!(
                        "{} drena {} de vida do alvo (você recupera {}).",
                        r.nome, valor, cura
                    )));
                }
                Some(Acao::Buff { alvo, valor, ticks }) => {
                    e.buffs.push(Buff {
                        alvo: alvo.clone(),
                        valor,
                        ticks_restantes: ticks,
                    });
                    out.efeitos.push(Efeito::Particulas {
                        elemento: r.elemento.to_string(),
                    });
                    out.msgs.push(Msg::ok(format!(
                        "{}: +{} {} por {}s (Defesa agora {}).",
                        r.nome,
                        valor,
                        alvo,
                        ticks / 20,
                        e.defesa_total()
                    )));
                }
                Some(Acao::Debuff { condicao, ticks }) => {
                    match condicao.as_str() {
                        "abalado" => e.condicoes.abalado = true,
                        "apavorado" => e.condicoes.apavorado = true,
                        "sangrando" => e.condicoes.sangrando = true,
                        "desprevenido" => e.condicoes.desprevenido = true,
                        _ => {}
                    }
                    out.efeitos.push(Efeito::Particulas {
                        elemento: r.elemento.to_string(),
                    });
                    out.msgs.push(Msg::ok(format!(
                        "{} aplica {} no alvo por {}s.",
                        r.nome,
                        condicao,
                        ticks / 20
                    )));
                }
                None => {
                    out.msgs.push(Msg::erro(format!(
                        "Acao do ritual '{}' malformada: {}",
                        r.id, r.acao
                    )));
                }
            }
        });
        out
    }

    fn rolar_dados(rng: &mut Rng, quantidade: i32, faces: i32) -> i32 {
        (0..quantidade.max(1))
            .map(|_| {
                let f = faces.max(1) as u64;
                (rng.proximo() % f) as i32 + 1
            })
            .sum()
    }

    /// `/ordem aprender <id>`: 10 PP (de graça com o modo mestre).
    pub fn aprender(uuid: &str, id: &str) -> Vec<Msg> {
        let Some(r) = rituais::por_id(id) else {
            return vec![Msg::erro(format!("Ritual '{}' desconhecido.", id))];
        };
        com_estado(uuid, None, |e| {
            if e.conhecidos.iter().any(|c| c == r.id) {
                return vec![Msg::info(format!("Você já conhece {}.", r.nome))];
            }
            if !mestre_ligado() {
                if e.pp < 10 {
                    return vec![Msg::erro(format!(
                        "Aprender {} custa 10 PP e você tem {}. (Mestres: /ordem mestre)",
                        r.nome, e.pp
                    ))];
                }
                e.pp -= 10;
            }
            e.conhecidos.push(r.id.to_string());
            e.suja = true;
            vec![Msg::ok(format!(
                "{} aprendido!{} (PP {})",
                r.nome,
                if mestre_ligado() { " [mestre]" } else { " por 10 PP" },
                e.pp
            ))]
        })
    }

    // ----- Uso de itens (botão direito) -----

    /// `(consumir, curar_pv_minecraft, msgs)`; linhas vazias e sem consumo = não é nosso.
    pub fn usar_item_msgs(uuid: &str, item: &str, _pv_atual: f32) -> (bool, f32, Vec<Msg>) {
        let mut rng = rng_da_rodada();
        let mut rolar_d4 =
            |n: i32| -> i32 { (0..n).map(|_| (rng.proximo() % 4) as i32 + 1).sum() };
        match item {
            "ordemparanormal:bandagem" => {
                let cura = rolar_d4(2);
                com_estado(uuid, None, |e| {
                    e.condicoes.sangrando = false;
                    e.suja = true;
                    (
                        true,
                        cura as f32,
                        vec![Msg::ok(format!(
                            "Bandagem aplicada: cura {} PV (Minecraft {}). Sangramento estancado.",
                            cura, cura
                        ))],
                    )
                })
            }
            "ordemparanormal:cicatrizante" => {
                let cura = rolar_d4(4);
                (
                    true,
                    cura as f32,
                    vec![Msg::ok(format!("Kit cicatrizante: cura {} PV.", cura))],
                )
            }
            "ordemparanormal:frasco_elemental_sangue"
            | "ordemparanormal:frasco_elemental_morte"
            | "ordemparanormal:frasco_elemental_conhecimento"
            | "ordemparanormal:frasco_elemental_energia" => {
                let elemento = item.trim_start_matches("ordemparanormal:frasco_elemental_");
                com_estado(uuid, None, |e| {
                    let max = e.ficha.pe_max();
                    if e.pe >= max {
                        (false, 0.0, vec![Msg::info("Seus PEs estão cheios — guarde o frasco.")])
                    } else {
                        e.pe = (e.pe + 2).min(max);
                        e.suja = true;
                        (
                            true,
                            0.0,
                            vec![Msg::ok(format!(
                                "Frasco elemental de {} consumido: +2 PE ({}/{}).",
                                elemento, e.pe, max
                            ))],
                        )
                    }
                })
            }
            "ordemparanormal:manual_agente" => {
                let mut v = vec![Msg::novo("MANUAL DO AGENTE").cor(0xFFAA00)];
                v.extend(criar_msgs(uuid, &[]));
                (false, 0.0, v)
            }
            "ordemparanormal:grimorio" => (false, 0.0, menu_grimorio(uuid)),
            "ordemparanormal:dossie" => {
                let e = estado_de(uuid);
                (
                    false,
                    0.0,
                    vec![
                        Msg::novo("Dossiê do agente — caso em andamento.").cor(0xAAAAAA),
                        Msg::novo(e.linha_status()),
                    ],
                )
            }
            _ => (false, 0.0, vec![]),
        }
    }

    // ----- Tick 1×/segundo (maldições, condições, auto-save) -----

    /// Eventos que o helper injetado aplica no jogo (hook `tick`, a cada 20 ticks).
    #[derive(Clone, Debug, PartialEq)]
    pub enum EventoTick {
        Chat(Msg),
        Actionbar(Msg),
        /// Dano direto no jogador (Minecraft) e na ficha: (quantidade, motivo).
        DanoJogador(i32, String),
    }

    /// Um passo de 20 ticks (1 s) do jogador ativo.
    pub fn passo_segundo(uuid: &str) -> Vec<EventoTick> {
        let mut eventos = Vec::new();
        let mut rng = rng_da_rodada();
        com_estado(uuid, None, |e| {
            // Maldições: cada uma dispara no fim do seu período.
            let ids_disparados: Vec<String> = {
                let mut disparados = Vec::new();
                for m in e.maldicoes.iter_mut() {
                    if m.passo(20) {
                        disparados.push(m.id.clone());
                    }
                }
                disparados
            };
            for id in ids_disparados {
                match id.as_str() {
                    "ardente" => {
                        if e.pe > 0 {
                            e.pe -= 1;
                            eventos.push(EventoTick::Chat(Msg::info(
                                "A Maldição Ardente queima 1 PE pelo toque do Elemento Sangue.",
                            )));
                        } else {
                            e.pv = (e.pv - 1).max(0);
                            eventos.push(EventoTick::DanoJogador(1, "ardente".to_string()));
                            eventos.push(EventoTick::Actionbar(Msg::erro(
                                "A Maldição Ardente te queima por dentro (1 de dano).",
                            )));
                        }
                    }
                    "lodoso" => {
                        eventos.push(EventoTick::Actionbar(Msg::info(
                            "A lama do Lodoso gruda em você (-2 em Acrobacia e Atletismo).",
                        )));
                    }
                    "insone" => {
                        eventos.push(EventoTick::Actionbar(Msg::info(
                            "O Insone não deixa você dormir (+2 em Percepção e Iniciativa).",
                        )));
                    }
                    "sortuda" => {
                        if rolar_dados(&mut rng, 1, 4) == 1 && e.pe < e.ficha.pe_max() {
                            e.pe += 1;
                            eventos.push(EventoTick::Chat(Msg::ok("A Sortuda te sorri: +1 PE.")));
                        }
                    }
                    _ => {}
                }
            }
            // Sangrando: 1d6 a cada 6 s (120 ticks).
            if e.condicoes.sangrando {
                e.sangue_timer += 20;
                if e.sangue_timer >= 120 {
                    e.sangue_timer = 0;
                    let dano = rolar_dados(&mut rng, 1, 6);
                    e.pv = (e.pv - dano).max(0);
                    eventos.push(EventoTick::DanoJogador(dano, "sangrando".to_string()));
                    eventos.push(EventoTick::Actionbar(Msg::erro(format!(
                        "Você está sangrando: {} de dano (PV {}/{}).",
                        dano,
                        e.pv,
                        e.ficha.pv_max()
                    ))));
                }
            }
            // Buffs vencem.
            let antes = e.buffs.len();
            for b in e.buffs.iter_mut() {
                b.ticks_restantes -= 20;
            }
            e.buffs.retain(|b| b.ticks_restantes > 0);
            if e.buffs.len() != antes {
                eventos.push(EventoTick::Chat(Msg::dica("Um efeito de ritual se desvanece.")));
            }
            // A ficha pode ter mudado (maldições/Sangrando): marca para o auto-save.
            e.suja = true;
            marcar_suja(uuid);
        });
        // Auto-save periódico: a cada 60 segundos.
        let n = SEGUNDOS.fetch_add(1, Ordering::Relaxed) + 1;
        if n % 60 == 0 {
            let _ = salvar_sujas();
        }
        eventos
    }

    // ----- Bloco de pista (investigação) e bancada de modificações -----

    /// Teste de Investigação numa pista.
    /// `-5` sem kit de investigação; `+2` com a lupa de perito. `dt` é a dificuldade.
    pub fn investigar_pista(uuid: &str, tem_kit: bool, tem_lupa: bool, dt: i32) -> Vec<Msg> {
        let mut rng = rng_da_rodada();
        let extra = if tem_kit { 0 } else { -5 } + if tem_lupa { 2 } else { 0 };
        let p = indice_pericia("investigacao").expect("investigacao existe");
        com_estado(uuid, None, |e| {
            let (msg, total) = rolar_pericia_resultado(e, &mut rng, p, extra);
            let critico = msg.texto.contains("CRITICO");
            let mut v = vec![msg];
            if critico || total >= dt {
                v.push(Msg::ok(
                    "Você descobre o que a pista esconde! O mestre confirma os detalhes.",
                ));
            } else {
                v.push(Msg::erro(format!(
                    "A pista guarda seus segredos por enquanto (DT {}).{}",
                    dt,
                    if tem_kit {
                        "".to_string()
                    } else {
                        " Um kit de investigação ajudaria (-5 sem ele).".to_string()
                    }
                )));
            }
            v
        })
    }

    /// Aplica uma modificação de arma na bancada de modificações.
    /// `arma` é o item na mão principal, `item_mod` o da offhand.
    pub fn aplicar_mod_bancada(uuid: &str, arma: &str, item_mod: &str) -> Vec<Msg> {
        let Some(info) = armas::arma_fogo(arma) else {
            return vec![Msg::erro(
                "Segure uma arma de fogo do mod na mão principal para modificá-la.",
            )];
        };
        let Some(id_mod) = armas::mod_de_item(item_mod) else {
            return vec![Msg::erro("Segure a modificação na mão secundária (offhand).")];
        };
        com_estado(uuid, None, |e| {
            if !armas::mod_compativel(&info.id, id_mod) {
                return vec![Msg::erro(format!(
                    "{} não se encaixa em {}.",
                    armas::nome_mod(id_mod),
                    info.nome
                ))];
            }
            let lista = e.mods_arma.entry(info.id.to_string()).or_default();
            if lista.contains(&id_mod.to_string()) {
                return vec![Msg::info(format!(
                    "{} já tem {}.",
                    info.nome,
                    armas::nome_mod(id_mod)
                ))];
            }
            if lista.len() >= 2 {
                return vec![Msg::erro(
                    "A arma já carrega 2 modificações — a Categoria dela não aguenta mais.",
                )];
            }
            lista.push(id_mod.to_string());
            e.suja = true;
            let efeitos = armas::resumo_mods(lista);
            vec![Msg::ok(format!(
                "Bancada: {} aplicada em {}.{}",
                armas::nome_mod(id_mod),
                info.nome,
                if efeitos.is_empty() {
                    String::new()
                } else {
                    format!(" ({})", efeitos.join(", "))
                }
            ))]
        })
    }

    /// As modificações instaladas numa arma (para o disparo).
    pub fn mods_da_arma(uuid: &str, arma: &str) -> Vec<String> {
        let Some(info) = armas::arma_fogo(arma) else { return vec![] };
        com_estado(uuid, None, |e| {
            e.mods_arma.get(info.id).cloned().unwrap_or_default()
        })
    }

    /// Bônus de dano corpo a corpo do mod: FOR + a arma (o d4 rola o helper).
    pub fn dano_melee_bonus(uuid: &str, item: &str) -> i32 {
        let forca = com_estado(uuid, None, |e| e.ficha.attrs[1]);
        forca + armas::bonus_melee(item)
    }

    /// `/ordem invocar <id>`: valida e devolve a ameaça + as msgs (a summon é do helper).
    pub fn invocar_ameaca(uuid: &str, id: &str) -> (Option<super::ameacas::Ameaca>, Vec<Msg>) {
        if !mestre_ligado() {
            let e = estado_de(uuid);
            let patente_ok = e.pp >= 20 || e.ficha.nex >= 40;
            if !patente_ok {
                return (
                    None,
                    vec![Msg::erro(
                        "Só agentes de patente Operador+ (ou NEX 40%) podem puxar algo do Outro Lado — ou use /ordem mestre.",
                    )],
                );
            }
        }
        match super::ameacas::por_id(id) {
            Some(a) => {
                let mut rng = rng_da_rodada();
                let mut msgs = vec![Msg::info(format!(
                    "Presença Perturbadora: {} (VD {}, PV {}, Defesa {}) emerge!",
                    a.nome, a.vd, a.pv, a.defesa
                ))];
                // Teste de Vontade contra DT 10 + VD.
                let p = indice_pericia("vontade").expect("vontade existe");
                com_estado(uuid, None, |e| {
                    let (_msg, total) = rolar_pericia_resultado(e, &mut rng, p, 0);
                    if total < 10 + a.vd {
                        e.condicoes.abalado = true;
                        e.suja = true;
                        msgs.push(Msg::erro(
                            "Você treme diante da Presença Perturbadora (Abalado).",
                        ));
                    } else {
                        msgs.push(Msg::ok("Você resiste à Presença Perturbadora."));
                    }
                });
                (Some(*a), msgs)
            }
            None => (
                None,
                vec![Msg::erro(format!(
                    "Ameaça '{}' desconhecida. Conhecidas: {}.",
                    id,
                    super::ameacas::lista_ids().join(", ")
                ))],
            ),
        }
    }

    /// Executa `/ordem ...` (sem a barra) de um jogador; devolve as linhas de resposta.
    /// Os subcomandos com efeito no mundo (`conjurar`, `invocar`) são interceptados
    /// antes pelo helper injetado; este braço fica para testes e mensagens de uso.
    pub fn comando_msgs(uuid: &str, nome: &str, linha: &str) -> Vec<Msg> {
        let parts: Vec<&str> = linha.split_whitespace().collect();
        if parts.is_empty() || parts[0] != "ordem" {
            return vec![];
        }
        let args: &[&str] = parts.get(2..).unwrap_or(&[]);
        match parts.get(1).copied().unwrap_or("ajuda") {
            "ajuda" | "help" => ajuda(),
            "ficha" => com_estado(uuid, Some(nome), |e| ficha_texto(e)),
            "criar" => criar_msgs(uuid, args),
            "classe" => {
                let Some(c) = args.first().copied().and_then(classe_de) else {
                    return vec![Msg::erro(
                        "Uso: /ordem classe <combatente|especialista|ocultista>",
                    )];
                };
                com_estado(uuid, Some(nome), |e| {
                    e.ficha.classe = c;
                    e.ficha_criada = true;
                    e.revalidar();
                    vec![Msg::ok(format!(
                        "Classe alterada para {}. {}",
                        nome_classe(c),
                        e.linha_status()
                    ))]
                })
            }
            "atributo" => {
                let Some(valor) = args.get(1).and_then(|v| v.parse::<i32>().ok()) else {
                    return vec![Msg::erro("Uso: /ordem atributo <agi|for|int|pre|vig> <0 a 5>")];
                };
                let Some(attr) = args.first().copied().and_then(indice_atributo) else {
                    return vec![Msg::erro(
                        "Atributo desconhecido: use agi, for, int, pre ou vig.",
                    )];
                };
                if !(0..=5).contains(&valor) {
                    return vec![Msg::erro("O atributo vai de 0 a 5.")];
                }
                com_estado(uuid, Some(nome), |e| {
                    e.ficha.attrs[attr] = valor;
                    e.ficha_criada = true;
                    e.suja = true;
                    e.revalidar();
                    vec![Msg::ok(format!(
                        "{} = {}. {}",
                        NOMES_ATRIBUTOS[attr],
                        valor,
                        e.linha_status()
                    ))]
                })
            }
            "nex" => {
                let Some(v) = args.first().and_then(|v| v.parse::<i32>().ok()) else {
                    return vec![Msg::erro("Uso: /ordem nex <5 a 99>")];
                };
                if !(5..=99).contains(&v) {
                    return vec![Msg::erro("O NEX vai de 5% a 99%.")];
                }
                com_estado(uuid, Some(nome), |e| {
                    e.ficha.nex = v;
                    e.ficha_criada = true;
                    e.suja = true;
                    e.revalidar();
                    vec![Msg::ok(format!("NEX {}%. {}", v, e.linha_status()))]
                })
            }
            "pericia" => {
                let Some(grau) = args.get(1).and_then(|v| v.parse::<i32>().ok()) else {
                    return vec![Msg::erro(
                        "Uso: /ordem pericia <nome> <0=destreinado 1=treinado 2=veterano 3=expert>",
                    )];
                };
                let Some(p) = args.first().copied().and_then(indice_pericia) else {
                    return vec![Msg::erro(format!(
                        "Perícia desconhecida. Lista: {}",
                        PERICIAS.join(", ")
                    ))];
                };
                if !(0..=3).contains(&grau) {
                    return vec![Msg::erro("O grau vai de 0 a 3.")];
                }
                if grau == 0 && PERICIA_SOMENTE_TREINADA[p] {
                    return vec![Msg::erro(format!("{} é somente treinada.", PERICIAS[p]))];
                }
                com_estado(uuid, Some(nome), |e| {
                    e.ficha.pericias[p] = grau;
                    e.ficha_criada = true;
                    e.suja = true;
                    vec![Msg::ok(format!(
                        "{} = {} ({:+}). {}",
                        PERICIAS[p],
                        ["Destreinado", "Treinado", "Veterano", "Expert"][grau as usize],
                        e.ficha.bonus_pericia(p),
                        e.linha_status()
                    ))]
                })
            }
            "protecao" => {
                let Some(v) = args.first().and_then(|v| v.parse::<i32>().ok()) else {
                    return vec![Msg::erro("Uso: /ordem protecao <valor>")];
                };
                com_estado(uuid, Some(nome), |e| {
                    e.ficha.protecao = v;
                    e.suja = true;
                    vec![Msg::ok(format!("Proteção {}. Defesa {}.", v, e.ficha.defesa()))]
                })
            }
            "pp" => {
                let Some(v) = args.first().and_then(|v| v.parse::<i32>().ok()) else {
                    return vec![Msg::erro("Uso: /ordem pp <valor>")];
                };
                com_estado(uuid, Some(nome), |e| {
                    e.pp = v.max(0);
                    e.suja = true;
                    vec![Msg::ok(format!(
                        "PP {}. Patente: {}.",
                        e.pp,
                        Ficha::patente(e.pp)
                    ))]
                })
            }
            "rolar" => {
                let Some(p) = args.first().copied().and_then(indice_pericia) else {
                    return vec![Msg::erro(format!(
                        "Uso: /ordem rolar <perícia>. Lista: {}",
                        PERICIAS.join(", ")
                    ))];
                };
                com_estado(uuid, Some(nome), |e| {
                    let mut rng = rng_da_rodada();
                    vec![rolar_pericia_msgs(e, &mut rng, p, 0)]
                })
            }
            "condicao" => {
                let Some(c) = args.first().copied() else {
                    return vec![Msg::erro(
                        "Uso: /ordem condicao <abalado|apavorado|alquebrado|desprevenido|indefeso|sangrando>",
                    )];
                };
                com_estado(uuid, Some(nome), |e| {
                    let ligado = match c.to_ascii_lowercase().as_str() {
                        "abalado" => {
                            e.condicoes.abalado = !e.condicoes.abalado;
                            true
                        }
                        "apavorado" => {
                            e.condicoes.apavorado = !e.condicoes.apavorado;
                            true
                        }
                        "alquebrado" => {
                            e.condicoes.alquebrado = !e.condicoes.alquebrado;
                            true
                        }
                        "desprevenido" => {
                            e.condicoes.desprevenido = !e.condicoes.desprevenido;
                            true
                        }
                        "indefeso" => {
                            e.condicoes.indefeso = !e.condicoes.indefeso;
                            true
                        }
                        "sangrando" => {
                            e.condicoes.sangrando = !e.condicoes.sangrando;
                            true
                        }
                        _ => false,
                    };
                    if !ligado {
                        return vec![Msg::erro("Condição desconhecida.")];
                    }
                    e.suja = true;
                    if e.condicoes == Default::default() {
                        vec![Msg::info("Condições: nenhuma.")]
                    } else {
                        vec![Msg::info(format!(
                            "Condições: {}",
                            descrever_condicoes(&e.condicoes)
                        ))]
                    }
                })
            }
            "maldicao" => match args.first().copied() {
                Some("listar") => com_estado(uuid, Some(nome), |e| {
                    if e.maldicoes.is_empty() {
                        vec![Msg::info("Nenhuma maldição ativa.")]
                    } else {
                        e.maldicoes
                            .iter()
                            .map(|m| {
                                Msg::novo(format!(
                                    "{} (período {}s)",
                                    m.nome,
                                    m.periodo_ticks / 20
                                ))
                                .cor(0xAA00AA)
                            })
                            .collect()
                    }
                }),
                Some("remover") => {
                    let alvo = args.get(1).copied().unwrap_or("");
                    com_estado(uuid, Some(nome), |e| {
                        let antes = e.maldicoes.len();
                        e.maldicoes.retain(|m| m.id != alvo);
                        if e.maldicoes.len() == antes {
                            vec![Msg::info(format!("Você não tem a maldição '{}'.", alvo))]
                        } else {
                            e.suja = true;
                            vec![Msg::ok(format!("Maldição '{}' removida.", alvo))]
                        }
                    })
                }
                Some(id) => match maldicao_padrao(id) {
                    Some(m) => com_estado(uuid, Some(nome), |e| {
                        if e.maldicoes.iter().any(|x| x.id == m.id) {
                            vec![Msg::info(format!("Você já tem a {}.", m.nome))]
                        } else {
                            let nome_m = m.nome.clone();
                            e.maldicoes.push(m);
                            e.suja = true;
                            vec![Msg::erro(format!("{} contraída!", nome_m))]
                        }
                    }),
                    None => vec![Msg::erro(
                        "Maldição desconhecida. Use: ardente, lodoso, insone ou sortuda.",
                    )],
                },
                None => vec![Msg::erro(
                    "Uso: /ordem maldicao <ardente|lodoso|insone|sortuda> | remover <id> | listar",
                )],
            },
            "descanso" => com_estado(uuid, Some(nome), |e| {
                e.pv = e.ficha.pv_max();
                e.pe = e.ficha.pe_max();
                // Insone: dormir é difícil — recupera só metade da SAN.
                let insone = e.maldicoes.iter().any(|m| m.id == "insone");
                let san_max = e.san_max_atual();
                e.san = if insone { san_max / 2 } else { san_max };
                e.condicoes = Default::default();
                e.suja = true;
                let mut v = vec![Msg::ok(format!(
                    "Descanso completo! {}",
                    e.linha_status()
                ))];
                if insone {
                    v.push(Msg::dica(
                        "A maldição do Insone rouba metade da sua recuperação de SAN.",
                    ));
                }
                v
            }),
            "grimorio" => menu_grimorio(uuid),
            "rituais" => {
                let e = estado_de(uuid);
                let mut v = vec![Msg::novo("Rituais conhecidos:").cor(0xAA00AA)];
                if e.conhecidos.is_empty() {
                    v.push(Msg::dica("Nenhum — aprenda com /ordem aprender <ritual>."));
                }
                for id in &e.conhecidos {
                    if let Some(r) = rituais::por_id(id) {
                        v.push(
                            Msg::novo(format!("  {} ({} PE)", r.nome, r.custo))
                                .botao(format!("/ordem conjurar {}", r.id), r.descricao),
                        );
                    }
                }
                v
            }
            "conjurar" => {
                let Some(id) = args.first().copied() else {
                    return vec![Msg::erro(
                        "Uso: /ordem conjurar <ritual> — /ordem grimorio abre o menu.",
                    )];
                };
                conjurar(uuid, id).msgs
            }
            "aprender" => {
                let Some(id) = args.first().copied() else {
                    return vec![Msg::erro("Uso: /ordem aprender <ritual> — /ordem grimorio lista.")];
                };
                aprender(uuid, id)
            }
            "invocar" => {
                let Some(id) = args.first().copied() else {
                    return vec![Msg::erro(format!(
                        "Uso: /ordem invocar <ameaça>. Conhecidas: {}.",
                        super::ameacas::lista_ids().join(", ")
                    ))];
                };
                invocar_ameaca(uuid, id).1
            }
            "mestre" => {
                let novo = !MESTRE.load(Ordering::Relaxed);
                MESTRE.store(novo, Ordering::Relaxed);
                vec![Msg::info(if novo {
                    "Modo mestre LIGADO: custos de PE e testes de ritual ignorados; todos os rituais disponíveis."
                } else {
                    "Modo mestre desligado — as regras valem de novo."
                })]
            }
            outra => vec![Msg::erro(format!(
                "Subcomando '{}' desconhecido. Use /ordem ajuda.",
                outra
            ))],
        }
    }

    /// Compat: só os textos das mensagens.
    pub fn comando(uuid: &str, nome: &str, linha: &str) -> Vec<String> {
        comando_msgs(uuid, nome, linha)
            .into_iter()
            .map(|m| m.texto)
            .collect()
    }

    #[cfg(test)]
    mod testes {
        use super::*;

        fn uuid(n: &str) -> String {
            format!("test-uuid-{}", n)
        }

        /// Serializa testes que leem/alteram estáticos globais (MESTRE, DIRETORIO),
        /// pois o harness roda os testes em paralelo.
        static GLOBAL_LOCK: Mutex<()> = Mutex::new(());

        #[test]
        fn ficha_padrao_e_comandos_basicos() {
            let u = uuid("ana");
            let linhas = comando(&u, "Ana", "ordem ficha");
            assert!(linhas[0].contains("NEX 20%"));
            assert!(linhas[0].contains("PV "));
            assert!(comando(&u, "Ana", "ordem").len() > 5); // ajuda
            assert!(comando(&u, "Ana", "ordem xyz")[0].contains("desconhecido"));
        }

        #[test]
        fn classe_e_nex_revalidam() {
            let u = uuid("bia");
            comando(&u, "Bia", "ordem classe ocultista");
            comando(&u, "Bia", "ordem nex 99");
            let e = estado_de(&u);
            assert_eq!(e.ficha.nex, 99);
            assert!(e.pe <= e.ficha.pe_max());
            assert_eq!(e.ficha.pv_max(), 12 + e.ficha.vig() + 2 * e.ficha.niveis_nex());
        }

        #[test]
        fn rolar_usa_pericia_e_condicao() {
            let u = uuid("cris");
            comando(&u, "Cris", "ordem pericia fortitude 3");
            let linhas = comando(&u, "Cris", "ordem rolar fortitude");
            assert!(linhas[0].contains("fortitude"));
            assert!(linhas[0].contains("+15")); // expert
            comando(&u, "Cris", "ordem condicao apavorado");
            let linhas = comando(&u, "Cris", "ordem rolar pontaria"); // sem treino
            assert!(linhas[0].contains("pontaria"));
            assert!(linhas[0].contains("-5")); // penalidade do Apavorado
        }

        #[test]
        fn maldicoes_e_descanso() {
            let u = uuid("dan");
            assert!(comando(&u, "Dan", "ordem maldicao ardente")[0].contains("contraída"));
            assert!(comando(&u, "Dan", "ordem maldicao ardente")[0].contains("já tem"));
            comando(&u, "Dan", "ordem maldicao remover ardente");
            assert!(comando(&u, "Dan", "ordem maldicao listar")[0].contains("Nenhuma"));
            comando(&u, "Dan", "ordem condicao indefeso");
            assert!(comando(&u, "Dan", "ordem descanso")[0].contains("Descanso completo"));
            assert_eq!(estado_de(&u).condicoes, Default::default());
        }

        #[test]
        fn hud_mostra_a_ficha_do_ultimo_comando() {
            let u = uuid("fernanda");
            hud_alternar();
            assert!(hud_ligado());
            comando(&u, "Fernanda", "ordem ficha");
            let linhas = hud_linhas();
            assert!(linhas[0].contains("Fernanda"));
            assert!(linhas[1].contains("PV"));
        }

        #[test]
        fn itens_consumem_e_curam() {
            let u = uuid("eva");
            let (consumir, _cura, linhas) = usar_item_msgs(&u, "ordemparanormal:bandagem", 10.0);
            assert!(consumir);
            assert!(linhas[0].texto.contains("Bandagem"));
            // Frasco com PE cheio não consome; com PE gasto, consome.
            comando(&u, "Eva", "ordem classe combatente");
            let e = estado_de(&u);
            assert_eq!(e.pe, e.ficha.pe_max());
            let (consumir, _, _) =
                usar_item_msgs(&u, "ordemparanormal:frasco_elemental_energia", 20.0);
            assert!(!consumir);
            com_estado(&u, None, |e| e.pe = 0);
            let (consumir, _, linhas) =
                usar_item_msgs(&u, "ordemparanormal:frasco_elemental_energia", 20.0);
            assert!(consumir);
            assert!(linhas[0].texto.contains("+2 PE"));
            // Item estranho: não é nosso.
            let (consumir, cura, linhas) = usar_item_msgs(&u, "minecraft:diamond", 10.0);
            assert!(!consumir && cura == 0.0 && linhas.is_empty());
        }

        #[test]
        fn persistencia_salva_e_carrega() {
            let _guard = GLOBAL_LOCK.lock().unwrap_or_else(|e| e.into_inner());
            let tmp = std::env::temp_dir().join(format!("op-test-{}", std::process::id()));
            definir_diretorio(tmp.clone());
            let u = uuid("persist");
            comando(&u, "Persist", "ordem classe ocultista");
            comando(&u, "Persist", "ordem nex 55");
            assert!(salvar_jogador(&u));
            assert!(ficha_existe_em_disco(&u));
            // Outro "processo": esquece a ficha e recarrega do disco.
            esquecer(&u);
            let e = estado_de(&u);
            assert_eq!(e.ficha.classe, Classe::Ocultista);
            assert_eq!(e.ficha.nex, 55);
            assert_eq!(e.nome, "Persist");
            // JSON antigo/incompleto carrega com defaults.
            let parcial: Estado = serde_json::from_str("{\"nome\":\"Velha\"}").unwrap();
            assert_eq!(parcial.nome, "Velha");
            assert_eq!(parcial.ficha.nex, 20);
            assert_eq!(parcial.ficha.pericias.len(), 28);
            let _ = std::fs::remove_dir_all(&tmp);
        }

        #[test]
        fn auto_salva_sujas() {
            let _guard = GLOBAL_LOCK.lock().unwrap_or_else(|e| e.into_inner());
            let tmp = std::env::temp_dir().join(format!("op-sujas-{}", std::process::id()));
            definir_diretorio(tmp.clone());
            let u = uuid("suja");
            comando(&u, "Suja", "ordem pp 30");
            marcar_suja(&u);
            assert!(salvar_sujas() >= 1);
            esquecer(&u);
            assert_eq!(estado_de(&u).pp, 30);
            let _ = std::fs::remove_dir_all(&tmp);
        }

        #[test]
        fn jogador_entra_e_sai_com_ficha() {
            let _guard = GLOBAL_LOCK.lock().unwrap_or_else(|e| e.into_inner());
            let tmp = std::env::temp_dir().join(format!("op-join-{}", std::process::id()));
            definir_diretorio(tmp.clone());
            let u = uuid("joao");
            let msgs = jogador_entrou(&u, "João");
            // Novo: recebe o assistente.
            assert!(msgs.iter().any(|m| m.texto.contains("Bem-vindo à Ordem")));
            assert!(msgs.iter().any(|m| m.clicar.is_some()));
            comando(&u, "João", "ordem classe combatente");
            assert!(jogador_saiu(&u));
            esquecer(&u);
            // Volta: ficha carregada, sem o aviso de nova.
            let msgs = jogador_entrou(&u, "João");
            assert!(msgs.iter().any(|m| m.texto.contains("Bem-vindo de volta")));
            assert_eq!(estado_de(&u).ficha.classe, Classe::Combatente);
            let _ = std::fs::remove_dir_all(&tmp);
        }

        #[test]
        fn assistente_cria_ficha_em_passos() {
            let u = uuid("wizard");
            let v = criar_msgs(&u, &[]);
            assert!(v[0].texto.contains("passo 1"));
            // Passo 1: classe
            let v = criar_msgs(&u, &["classe", "ocultista"]);
            assert!(v[0].texto.contains("passo 2"));
            // Passo 2: origem (botões)
            let v = criar_msgs(&u, &["origem", "teorico"]);
            assert!(v[0].texto.contains("passo 3"));
            // Passo 3: distribui 4 pontos
            for a in ["agi", "for", "int", "pre"] {
                let v = criar_msgs(&u, &["ponto", a]);
                assert!(v.iter().any(|m| m.texto.contains("restam") || m.texto.contains("CONFIRMAR")));
            }
            // Confirma
            let v = criar_msgs(&u, &["pronto"]);
            assert!(v[0].texto.contains("Ficha criada"));
            let e = estado_de(&u);
            assert!(e.ficha_criada);
            assert_eq!(e.ficha.classe, Classe::Ocultista);
            assert_eq!(e.ficha.attrs, [3, 2, 4, 2, 2]);
            assert_eq!(e.ficha.pericias[17], 1); // ocultismo treinado pela origem Teórico
            assert_eq!(e.ficha.pericias[5], 1); // ciências
            assert_eq!(e.origem, "Teórico");
            // Cancelar depois de criado não estraga a ficha.
            let v = criar_msgs(&u, &["cancelar"]);
            assert!(v[0].texto.contains("fechado"));
            assert_eq!(estado_de(&u).ficha.classe, Classe::Ocultista);
        }

        #[test]
        fn grimorio_tem_botoes_e_conjurar_cobra() {
            let _guard = GLOBAL_LOCK.lock().unwrap_or_else(|e| e.into_inner());
            let u = uuid("rit");
            let menu = menu_grimorio(&u);
            let botoes = menu.iter().filter(|m| m.clicar.is_some()).count();
            assert!(botoes >= 2, "ficha padrão conhece ao menos 2 rituais");
            // Conjura um ritual conhecido (ficha padrão: grito_paranormal).
            let r = conjurar(&u, "grito_paranormal");
            assert!(r.msgs.iter().any(|m| m.texto.contains("Custo do Paranormal")));
            // Desconhecido falha.
            let r = conjurar(&u, "relampago");
            assert!(r.msgs[0].texto.contains("não conhece"));
            // Mestre ignora custos e conhece tudo.
            comando(&u, "Rit", "ordem mestre");
            let r = conjurar(&u, "relampago");
            assert!(r.efeitos.iter().any(|e| matches!(e, Efeito::Dano { .. })));
            assert!(r.efeitos.iter().any(|e| matches!(e, Efeito::Particulas { .. })));
            comando(&u, "Rit", "ordem mestre"); // desliga de volta
        }

        #[test]
        fn custo_paranormal_queima_san_na_falha() {
            let _guard = GLOBAL_LOCK.lock().unwrap_or_else(|e| e.into_inner());
            let u = uuid("falha");
            // Combatente destreinado em Ocultismo: DT 22, quase sempre falha.
            comando(&u, "Falha", "ordem classe combatente");
            for _ in 0..40 {
                let _ = conjurar(&u, "grito_paranormal"); // custo 2
                let e = estado_de(&u);
                if e.san < e.ficha.san_max() || e.san_perdida > 0 {
                    break;
                }
            }
            let e = estado_de(&u);
            assert!(
                e.san < e.ficha.san_max() || e.san_perdida > 0,
                "esperava alguma falha em 40 conjuros"
            );
        }

        #[test]
        fn tick_sangra_e_maldicoes_disparam() {
            let u = uuid("tick");
            comando(&u, "Tick", "ordem condicao sangrando");
            comando(&u, "Tick", "ordem maldicao ardente");
            comando(&u, "Tick", "ordem classe ocultista");
            com_estado(&u, None, |e| e.pe = 0);
            // 6 segundos: o Sangrando dispara 1 vez (timer 120 ticks).
            let mut dano = 0;
            for _ in 0..6 {
                for ev in passo_segundo(&u) {
                    if let EventoTick::DanoJogador(q, motivo) = ev {
                        dano += q;
                        assert_eq!(motivo, "sangrando");
                    }
                }
            }
            assert!(dano >= 1 && dano <= 6, "sangramento 1d6, veio {}", dano);
            // Ardente (período 600 ticks = 30 s): sem PE, aplica 1 de dano.
            let mut ardente_dano = 0;
            for _ in 0..30 {
                for ev in passo_segundo(&u) {
                    if let EventoTick::DanoJogador(q, motivo) = ev {
                        if motivo == "ardente" {
                            ardente_dano += q;
                        }
                    }
                }
            }
            assert_eq!(ardente_dano, 1);
            // Auto-save a cada 60 s não explode.
            for _ in 0..60 {
                let _ = passo_segundo(&u);
            }
        }

        #[test]
        fn buffs_vencem_no_tick_e_defesa_soma() {
            let _guard = GLOBAL_LOCK.lock().unwrap_or_else(|e| e.into_inner());
            let u = uuid("buff");
            comando(&u, "Buff", "ordem protecao 0");
            let antes = estado_de(&u).defesa_total();
            // Mestre conjura armadura de sangue (+5 defesa por 30 s).
            comando(&u, "Buff", "ordem mestre");
            conjurar(&u, "armadura_de_sangue");
            let com_buff = estado_de(&u).defesa_total();
            assert_eq!(com_buff, antes + 5);
            // 30 s depois, o buff vence.
            for _ in 0..30 {
                let _ = passo_segundo(&u);
            }
            assert_eq!(estado_de(&u).defesa_total(), antes);
            comando(&u, "Buff", "ordem mestre");
        }

        #[test]
        fn insone_afeta_descanso_e_rolagens() {
            let u = uuid("insone");
            comando(&u, "Insone", "ordem maldicao insone");
            com_estado(&u, None, |e| e.san = 0);
            let linhas = comando(&u, "Insone", "ordem descanso");
            assert!(linhas.iter().any(|m| m.contains("Insone")));
            assert_eq!(estado_de(&u).san, estado_de(&u).san_max_atual() / 2);
            // +2 em Percepção e Iniciativa, nada em Pontaria.
            assert_eq!(estado_de(&u).bonus_maldicoes(18), 2);
            assert_eq!(estado_de(&u).bonus_maldicoes(11), 2);
            assert_eq!(estado_de(&u).bonus_maldicoes(20), 0);
        }

        #[test]
        fn bancada_aplica_e_limita_mods() {
            let u = uuid("mod");
            // Sem arma na mão: erro.
            let v = aplicar_mod_bancada(&u, "minecraft:stick", "ordemparanormal:mod_silenciador");
            assert!(v[0].texto.contains("arma de fogo"));
            // Arma + mod: aplica.
            let v = aplicar_mod_bancada(
                &u,
                "ordemparanormal:pistola",
                "ordemparanormal:mod_silenciador",
            );
            assert!(v[0].texto.contains("aplicada"));
            assert!(mods_da_arma(&u, "ordemparanormal:pistola").contains(&"silenciador".to_string()));
            // Duplicado: avisa.
            let v = aplicar_mod_bancada(
                &u,
                "ordemparanormal:pistola",
                "ordemparanormal:mod_silenciador",
            );
            assert!(v[0].texto.contains("já tem"));
            // Segundo mod entra; terceiro não.
            let v = aplicar_mod_bancada(&u, "ordemparanormal:pistola", "ordemparanormal:mod_certeira");
            assert!(v[0].texto.contains("aplicada"));
            let v = aplicar_mod_bancada(&u, "ordemparanormal:pistola", "ordemparanormal:mod_cruel");
            assert!(v[0].texto.contains("2 modificações"));
            // Granada não é arma.
            let v = aplicar_mod_bancada(
                &u,
                "ordemparanormal:granada_fumaca",
                "ordemparanormal:mod_cruel",
            );
            assert!(v[0].texto.contains("arma de fogo"));
        }

        #[test]
        fn dano_melee_soma_forca_e_arma() {
            let u = uuid("melee");
            comando(&u, "Melee", "ordem atributo for 3");
            assert_eq!(dano_melee_bonus(&u, "ordemparanormal:katana"), 3 + 3);
            assert_eq!(dano_melee_bonus(&u, "ordemparanormal:punhal"), 3);
            assert_eq!(dano_melee_bonus(&u, "minecraft:sword"), 3);
        }

        #[test]
        fn investigacao_na_pista_usa_kit_e_lupa() {
            let u = uuid("pista");
            comando(&u, "Pista", "ordem pericia investigacao 3"); // +15
            // Com kit e lupa: DT 15 quase sempre passa.
            let mut achou = 0;
            for _ in 0..10 {
                let v = investigar_pista(&u, true, true, 15);
                if v.iter().any(|m| m.texto.contains("descobre")) {
                    achou += 1;
                }
            }
            assert!(achou >= 5, "expert +15 com kit/lupa vs DT 15, passou {}/10", achou);
            // Sem kit, o aviso vem.
            let v = investigar_pista(&u, false, false, 40);
            assert!(v.iter().any(|m| m.texto.contains("kit de investigação")));
        }

        #[test]
        fn invocar_exige_patente_ou_mestre() {
            let _guard = GLOBAL_LOCK.lock().unwrap_or_else(|e| e.into_inner());
            let u = uuid("inv");
            let (a, msgs) = invocar_ameaca(&u, "zumbi_sangrento");
            assert!(a.is_none());
            assert!(msgs[0].texto.contains("patente"));
            comando(&u, "Inv", "ordem mestre");
            let (a, msgs) = invocar_ameaca(&u, "zumbi_sangrento");
            assert!(a.is_some());
            assert!(msgs[0].texto.contains("Presença Perturbadora"));
            let (a, _) = invocar_ameaca(&u, "inexistente");
            assert!(a.is_none());
            comando(&u, "Inv", "ordem mestre");
        }

        #[test]
        fn mensagem_com_botao_tem_comando_e_dica() {
            let u = uuid("btn");
            let v = comando_msgs(&u, "Btn", "ordem ajuda");
            assert!(v.iter().any(|m| m.clicar.is_none()));
            let v = menu_grimorio(&u);
            let btn = v.iter().find(|m| m.clicar.is_some()).unwrap();
            assert!(btn.clicar.as_ref().unwrap().0.starts_with("/ordem conjurar "));
            assert!(!btn.clicar.as_ref().unwrap().1.is_empty());
        }

        #[test]
        fn mestre_alternar() {
            let _guard = GLOBAL_LOCK.lock().unwrap_or_else(|e| e.into_inner());
            let antes = mestre_ligado();
            let u = uuid("mst");
            let v = comando(&u, "Mst", "ordem mestre");
            assert!(v[0].contains("LIGADO") || v[0].contains("desligado"));
            assert_ne!(mestre_ligado(), antes);
            comando(&u, "Mst", "ordem mestre");
            assert_eq!(mestre_ligado(), antes);
        }
    }
}


// ---------- Rituais: tabela de dados + parser de acao_script ----------

pub mod rituais {
    /// A ação executável de um ritual, parseada de `acao_script`.
    #[derive(Clone, Debug, PartialEq)]
    pub enum Acao {
        /// `dano:<dados>:<ELEMENTO>` — dano elemental no alvo da mira.
        Dano { dados: (i32, i32), elemento: String },
        /// `cura:<dados>` — restaura PV.
        Cura { dados: (i32, i32) },
        /// `vampiro:<dados>` — dano no alvo; metade vira PV.
        Vampiro { dados: (i32, i32) },
        /// `buff:<alvo>:<valor>:<ticks>` — bônus temporário na ficha.
        Buff { alvo: String, valor: i32, ticks: i32 },
        /// `debuff:<condicao>:<ticks>` — condição temporária no alvo.
        Debuff { condicao: String, ticks: i32 },
    }

    /// Um ritual: os dados espelham `data/ordemparanormal/rituais/*.json` do .hmod.
    pub struct Ritual {
        pub id: &'static str,
        pub nome: &'static str,
        pub elemento: &'static str,
        pub circulo: i32,
        pub custo: i32,
        pub alcance: &'static str,
        pub execucao: &'static str,
        pub descricao: &'static str,
        pub acao: &'static str,
    }

    pub const RITUAIS: &[Ritual] = &[
        Ritual {
            id: "grito_paranormal",
            nome: "Grito Paranormal",
            elemento: "MEDO",
            circulo: 1,
            custo: 2,
            alcance: "6 blocos",
            execucao: "padrão",
            descricao: "Onda de medo que atordoa o alvo",
            acao: "debuff:abalado:400",
        },
        Ritual {
            id: "escudo_de_energia",
            nome: "Escudo de Energia",
            elemento: "ENERGIA",
            circulo: 1,
            custo: 2,
            alcance: "pessoal",
            execucao: "padrão",
            descricao: "Véu de energia: +3 Defesa por 1 min",
            acao: "buff:defesa:3:1200",
        },
        Ritual {
            id: "lamina_sangrenta",
            nome: "Lâmina Sangrenta",
            elemento: "SANGUE",
            circulo: 1,
            custo: 3,
            alcance: "12 blocos",
            execucao: "padrão",
            descricao: "Corta o alvo com sangue condensado",
            acao: "dano:1d8:SANGUE",
        },
        Ritual {
            id: "armadura_de_sangue",
            nome: "Armadura de Sangue",
            elemento: "SANGUE",
            circulo: 2,
            custo: 4,
            alcance: "pessoal",
            execucao: "padrão",
            descricao: "Carne endurecida: +5 Defesa por 30 s",
            acao: "buff:defesa:5:600",
        },
        Ritual {
            id: "olho_da_mente",
            nome: "Olho da Mente",
            elemento: "CONHECIMENTO",
            circulo: 1,
            custo: 2,
            alcance: "pessoal",
            execucao: "padrão",
            descricao: "Visão expandida: +5 em Investigação por 2 min",
            acao: "buff:investigacao:5:2400",
        },
        Ritual {
            id: "relampago",
            nome: "Relâmpago",
            elemento: "ENERGIA",
            circulo: 2,
            custo: 5,
            alcance: "12 blocos",
            execucao: "padrão",
            descricao: "Descarga elétrica no alvo",
            acao: "dano:2d6:ENERGIA",
        },
        Ritual {
            id: "toque_mortal",
            nome: "Toque Mortal",
            elemento: "MORTE",
            circulo: 2,
            custo: 5,
            alcance: "2 blocos",
            execucao: "padrão",
            descricao: "Drena a vida do alvo para si",
            acao: "vampiro:2d6",
        },
        Ritual {
            id: "sopro_curativo",
            nome: "Sopro Curativo",
            elemento: "ENERGIA",
            circulo: 1,
            custo: 3,
            alcance: "pessoal",
            execucao: "padrão",
            descricao: "Energia vital restaura seus PV",
            acao: "cura:2d4",
        },
        Ritual {
            id: "sombra_sussurrante",
            nome: "Sombra Sussurrante",
            elemento: "MEDO",
            circulo: 2,
            custo: 4,
            alcance: "12 blocos",
            execucao: "padrão",
            descricao: "Aparições aterrorizam o alvo",
            acao: "debuff:apavorado:400",
        },
        Ritual {
            id: "marcha_persistente",
            nome: "Marcha Persistente",
            elemento: "SANGUE",
            circulo: 1,
            custo: 2,
            alcance: "pessoal",
            execucao: "padrão",
            descricao: "Sangue fervendo: +5 em Atletismo por 2 min",
            acao: "buff:atletismo:5:2400",
        },
        Ritual {
            id: "visao_além",
            nome: "Visão Além-Véu",
            elemento: "CONHECIMENTO",
            circulo: 2,
            custo: 4,
            alcance: "pessoal",
            execucao: "padrão",
            descricao: "Percebe o Outro Lado: +5 em Ocultismo por 2 min",
            acao: "buff:ocultismo:5:2400",
        },
    ];

    impl Ritual {
        /// A ação executável deste ritual (parseia `acao_script`).
        pub fn parse_acao(&self) -> Option<Acao> {
            parse_acao(self.acao)
        }
    }

    pub fn por_id(id: &str) -> Option<&'static Ritual> {
        RITUAIS.iter().find(|r| r.id == id)
    }

    /// Rituais que o agente conhece ao criar a ficha (regra v0.2 simplificada).
    pub fn conhecidos_padrao(classe: super::Classe) -> Vec<String> {
        let mut v = vec!["grito_paranormal".to_string(), "escudo_de_energia".to_string()];
        match classe {
            super::Classe::Ocultista => {
                v.push("lamina_sangrenta".to_string());
                v.push("olho_da_mente".to_string());
            }
            _ => {}
        }
        v
    }

    /// Cor de chat (ARGB) de cada elemento.
    pub fn cor_elemento(elemento: &str) -> u32 {
        match elemento {
            "SANGUE" => 0xFF5555,
            "MORTE" => 0xAA00AA,
            "CONHECIMENTO" => 0x5555FF,
            "ENERGIA" => 0xFFFF55,
            "MEDO" => 0x55FF55,
            _ => 0xFFFFFF,
        }
    }

    /// Parseia `acao_script`: `dano:2d6:SANGUE`, `cura:2d4`, `vampiro:2d6`,
    /// `buff:defesa:5:600`, `debuff:abalado:400`.
    pub fn parse_acao(script: &str) -> Option<Acao> {
        let p: Vec<&str> = script.trim().split(':').collect();
        let parse_dados = |s: &str| -> Option<(i32, i32)> {
            let (qtd, faces) = s.split_once('d')?;
            Some((qtd.parse().ok()?, faces.parse().ok()?))
        };
        match p.first().copied()? {
            "dano" => Some(Acao::Dano {
                dados: parse_dados(*p.get(1)?)?,
                elemento: p.get(2)?.to_ascii_uppercase(),
            }),
            "cura" => Some(Acao::Cura { dados: parse_dados(*p.get(1)?)? }),
            "vampiro" => Some(Acao::Vampiro { dados: parse_dados(*p.get(1)?)? }),
            "buff" => Some(Acao::Buff {
                alvo: (*p.get(1)?).to_string(),
                valor: p.get(2)?.parse().ok()?,
                ticks: p.get(3)?.parse().ok()?,
            }),
            "debuff" => Some(Acao::Debuff {
                condicao: (*p.get(1)?).to_string(),
                ticks: p.get(2)?.parse().ok()?,
            }),
            _ => None,
        }
    }

    #[cfg(test)]
    mod testes {
        use super::*;

        #[test]
        fn parser_de_acao_script() {
            assert_eq!(
                parse_acao("dano:2d6:SANGUE"),
                Some(Acao::Dano { dados: (2, 6), elemento: "SANGUE".into() })
            );
            // Elemento em minúscula vira maiúscula.
            assert_eq!(
                parse_acao("dano:1d8:sangue"),
                Some(Acao::Dano { dados: (1, 8), elemento: "SANGUE".into() })
            );
            assert_eq!(parse_acao("cura:2d4"), Some(Acao::Cura { dados: (2, 4) }));
            assert_eq!(parse_acao("vampiro:2d6"), Some(Acao::Vampiro { dados: (2, 6) }));
            assert_eq!(
                parse_acao("buff:defesa:5:600"),
                Some(Acao::Buff { alvo: "defesa".into(), valor: 5, ticks: 600 })
            );
            assert_eq!(
                parse_acao("debuff:abalado:400"),
                Some(Acao::Debuff { condicao: "abalado".into(), ticks: 400 })
            );
            // Malformadas: None.
            assert_eq!(parse_acao("dano:2d6"), None);
            assert_eq!(parse_acao("dano:2x6:SANGUE"), None);
            assert_eq!(parse_acao("teleporte:10"), None);
            assert_eq!(parse_acao(""), None);
        }

        #[test]
        fn tabela_de_rituais_e_valida() {
            assert!(RITUAIS.len() >= 10);
            for r in RITUAIS {
                assert!(r.circulo >= 1 && r.circulo <= 5, "{}: círculo", r.id);
                assert!(r.custo >= 1, "{}: custo", r.id);
                assert!(
                    ["SANGUE", "MORTE", "CONHECIMENTO", "ENERGIA", "MEDO"]
                        .contains(&r.elemento),
                    "{}: elemento",
                    r.id
                );
                assert!(parse_acao(r.acao).is_some(), "{}: acao {}", r.id, r.acao);
            }
            // Ids únicos.
            let mut ids: Vec<_> = RITUAIS.iter().map(|r| r.id).collect();
            ids.sort_unstable();
            ids.dedup();
            assert_eq!(ids.len(), RITUAIS.len());
            assert_eq!(por_id("relampago").map(|r| r.elemento), Some("ENERGIA"));
        }

        #[test]
        fn padrao_por_classe() {
            let esp = conhecidos_padrao(super::super::Classe::Especialista);
            assert!(esp.contains(&"grito_paranormal".to_string()));
            let ocl = conhecidos_padrao(super::super::Classe::Ocultista);
            assert!(ocl.len() > esp.len());
            assert!(ocl.contains(&"lamina_sangrenta".to_string()));
        }

        #[test]
        fn cor_por_elemento() {
            assert_eq!(cor_elemento("SANGUE"), 0xFF5555);
            assert_eq!(cor_elemento("MEDO"), 0x55FF55);
            assert_eq!(cor_elemento("qualquer"), 0xFFFFFF);
        }
    }
}

// ---------- Arsenal: armas de fogo, granadas, modificações e armas brancas ----------

pub mod armas {
    pub struct ArmaFogo {
        pub id: &'static str,
        pub nome: &'static str,
        pub item: &'static str,
        pub dano: &'static str,  // "1d12", "2d10", "4d6"...
        pub qtd: i32,
        pub faces: i32,
        pub alcance: i32, // em blocos
        pub municao: &'static str,
    }

    pub const ARMAS_FOGO: &[ArmaFogo] = &[
        ArmaFogo { id: "pistola", nome: "Pistola", item: "ordemparanormal:pistola", dano: "1d12", qtd: 1, faces: 12, alcance: 30, municao: "balas_leves" },
        ArmaFogo { id: "revolver", nome: "Revólver", item: "ordemparanormal:revolver", dano: "1d12+2", qtd: 1, faces: 12, alcance: 30, municao: "balas_pesadas" },
        ArmaFogo { id: "submetralhadora", nome: "Submetralhadora", item: "ordemparanormal:submetralhadora", dano: "2d8", qtd: 2, faces: 8, alcance: 40, municao: "balas_leves" },
        ArmaFogo { id: "fuzil_assalto", nome: "Fuzil de Assalto", item: "ordemparanormal:fuzil_assalto", dano: "2d10", qtd: 2, faces: 10, alcance: 50, municao: "balas_pesadas" },
        ArmaFogo { id: "fuzil_caca", nome: "Fuzil de Caça", item: "ordemparanormal:fuzil_caca", dano: "2d12", qtd: 2, faces: 12, alcance: 60, municao: "balas_pesadas" },
        ArmaFogo { id: "espingarda", nome: "Espingarda", item: "ordemparanormal:espingarda", dano: "4d6", qtd: 4, faces: 6, alcance: 30, municao: "cartuchos" },
    ];

    pub struct Granada {
        pub id: &'static str,
        pub nome: &'static str,
        pub item: &'static str,
        pub dano: &'static str,
        pub qtd: i32,
        pub faces: i32,
        pub raio: i32,
    }

    pub const GRANADAS: &[Granada] = &[
        Granada { id: "fragmentacao", nome: "Granada de Fragmentação", item: "ordemparanormal:granada_fragmentacao", dano: "6d6", qtd: 6, faces: 6, raio: 4 },
        Granada { id: "incendiaria", nome: "Granada Incendiária", item: "ordemparanormal:granada_incendiaria", dano: "4d6", qtd: 4, faces: 6, raio: 4 },
        Granada { id: "fumaca", nome: "Granada de Fumaça", item: "ordemparanormal:granada_fumaca", dano: "", qtd: 0, faces: 0, raio: 4 },
        Granada { id: "atordoamento", nome: "Granada de Atordoamento", item: "ordemparanormal:granada_atordoamento", dano: "", qtd: 0, faces: 0, raio: 4 },
    ];

    /// Uma modificação de arma (bancada de modificações).
    pub struct ModArma {
        pub id: &'static str,
        pub nome: &'static str,
        pub item: &'static str,
        /// Armas compatíveis: vazio = todas as de fogo.
        pub compativel: &'static [&'static str],
    }

    pub const MODS: &[ModArma] = &[
        ModArma { id: "silenciador", nome: "Silenciador", item: "ordemparanormal:mod_silenciador", compativel: &[] },
        ModArma { id: "calibre_grosso", nome: "Calibre Grosso", item: "ordemparanormal:mod_calibre_grosso", compativel: &[] },
        ModArma { id: "cruel", nome: "Cruel", item: "ordemparanormal:mod_cruel", compativel: &[] },
        ModArma { id: "certeira", nome: "Certeira", item: "ordemparanormal:mod_certeira", compativel: &[] },
        ModArma { id: "mira_laser", nome: "Mira Laser", item: "ordemparanormal:mod_mira_laser", compativel: &[] },
        ModArma { id: "pente_estendido", nome: "Pente Estendido", item: "ordemparanormal:mod_pente_estendido", compativel: &["submetralhadora", "fuzil_assalto", "fuzil_caca"] },
        ModArma { id: "coronha_tatica", nome: "Coronha Tática", item: "ordemparanormal:mod_coronha_tatica", compativel: &["submetralhadora", "fuzil_assalto", "fuzil_caca"] },
        ModArma { id: "cano_serrado", nome: "Cano Serrado", item: "ordemparanormal:mod_cano_serrado", compativel: &["espingarda", "revolver"] },
    ];

    pub fn arma_fogo(item: &str) -> Option<&'static ArmaFogo> {
        ARMAS_FOGO.iter().find(|a| a.item == item)
    }

    pub fn granada(item: &str) -> Option<&'static Granada> {
        GRANADAS.iter().find(|g| g.item == item)
    }

    pub fn mod_de_item(item: &str) -> Option<&'static str> {
        MODS.iter().find(|m| m.item == item).map(|m| m.id)
    }

    pub fn nome_mod(id: &str) -> &'static str {
        MODS
            .iter()
            .find(|m| m.id == id)
            .map(|m| m.nome)
            .unwrap_or("Modificação desconhecida")
    }

    pub fn mod_compativel(arma_id: &str, mod_id: &str) -> bool {
        match MODS.iter().find(|m| m.id == mod_id) {
            Some(m) => m.compativel.is_empty() || m.compativel.contains(&arma_id),
            None => false,
        }
    }

    /// Efeitos acumulados das modificações numa arma:
    /// (dado extra, dano fixo extra, bônus de ataque, silenciada).
    pub fn efeitos_mods(mods: &[String]) -> (i32, i32, i32, bool) {
        let mut extra_dado = 0; // Calibre Grosso: +1 dado
        let mut extra_fixo = 0; // Cruel: +2 dano
        let mut ataque = 0; // Certeira/Mira Laser: +2 ataque
        let mut silenciada = false; // Silenciador: sem som
        for m in mods {
            match m.as_str() {
                "calibre_grosso" => extra_dado += 1,
                "cruel" => extra_fixo += 2,
                "certeira" | "mira_laser" => ataque += 2,
                "silenciador" => silenciada = true,
                _ => {}
            }
        }
        (extra_dado, extra_fixo, ataque, silenciada)
    }

    /// Resumo legível dos efeitos (para o chat).
    pub fn resumo_mods(mods: &[String]) -> Vec<String> {
        let (d, f, a, s) = efeitos_mods(mods);
        let mut v = Vec::new();
        if d > 0 {
            v.push(format!("+{} dado de dano", d));
        }
        if f > 0 {
            v.push(format!("+{} de dano", f));
        }
        if a > 0 {
            v.push(format!("+{} no ataque", a));
        }
        if s {
            v.push("tiro silenciado".to_string());
        }
        v
    }

    /// Bônus de dano corpo a corpo por arma (soma com FOR; o d4 é do atacante).
    pub fn bonus_melee(item: &str) -> i32 {
        match item {
            "ordemparanormal:punhal" => 0,
            "ordemparanormal:faca" | "ordemparanormal:machete" | "ordemparanormal:bastao"
            | "ordemparanormal:cajado" => 1,
            "ordemparanormal:lanca" | "ordemparanormal:machado" => 2,
            "ordemparanormal:martelo" | "ordemparanormal:katana" => 3,
            "ordemparanormal:montante" => 4,
            "ordemparanormal:motosserra" => 5,
            _ => 0,
        }
    }

    #[cfg(test)]
    mod testes {
        use super::*;

        #[test]
        fn tabela_de_armas_de_fogo() {
            assert_eq!(ARMAS_FOGO.len(), 6);
            for a in ARMAS_FOGO {
                assert!(a.qtd >= 1 && a.faces >= 2, "{}: dados", a.id);
                assert!(a.alcance >= 30, "{}: alcance", a.id);
            }
            // Dano oficial.
            assert_eq!(arma_fogo("ordemparanormal:pistola").unwrap().faces, 12);
            assert_eq!(arma_fogo("ordemparanormal:espingarda").unwrap().qtd, 4);
            assert_eq!(arma_fogo("ordemparanormal:fuzil_caca").unwrap().alcance, 60);
            // Munições corretas.
            assert_eq!(arma_fogo("ordemparanormal:pistola").unwrap().municao, "balas_leves");
            assert_eq!(arma_fogo("ordemparanormal:espingarda").unwrap().municao, "cartuchos");
            assert!(arma_fogo("minecraft:stick").is_none());
        }

        #[test]
        fn tabela_de_granadas() {
            assert_eq!(GRANADAS.len(), 4);
            let frag = granada("ordemparanormal:granada_fragmentacao").unwrap();
            assert_eq!((frag.qtd, frag.faces, frag.raio), (6, 6, 4));
            assert!(granada("ordemparanormal:granada_fumaca").unwrap().qtd == 0);
            assert!(granada("ordemparanormal:pistola").is_none());
        }

        #[test]
        fn modificacoes_e_compatibilidade() {
            assert_eq!(mod_de_item("ordemparanormal:mod_silenciador"), Some("silenciador"));
            assert_eq!(mod_de_item("ordemparanormal:pistola"), None);
            // Genéricas servem em qualquer arma.
            assert!(mod_compativel("pistola", "silenciador"));
            assert!(mod_compativel("espingarda", "cruel"));
            // Específicas só nas suas.
            assert!(!mod_compativel("pistola", "pente_estendido"));
            assert!(mod_compativel("fuzil_assalto", "pente_estendido"));
            assert!(!mod_compativel("pistola", "cano_serrado"));
            assert!(mod_compativel("revolver", "cano_serrado"));
            assert!(!mod_compativel("pistola", "mod_inexistente"));
        }

        #[test]
        fn efeitos_das_modificacoes() {
            let vazio: Vec<String> = vec![];
            assert_eq!(efeitos_mods(&vazio), (0, 0, 0, false));
            let calibre = vec!["calibre_grosso".to_string()];
            assert_eq!(efeitos_mods(&calibre), (1, 0, 0, false));
            let duplo = vec!["calibre_grosso".to_string(), "calibre_grosso".to_string()];
            assert_eq!(efeitos_mods(&duplo), (2, 0, 0, false));
            let tudo = vec![
                "calibre_grosso".to_string(),
                "cruel".to_string(),
                "certeira".to_string(),
                "silenciador".to_string(),
            ];
            assert_eq!(efeitos_mods(&tudo), (1, 2, 2, true));
            let laser = vec!["mira_laser".to_string()];
            assert_eq!(efeitos_mods(&laser), (0, 0, 2, false));
            let resumo = resumo_mods(&tudo);
            assert_eq!(resumo.len(), 4);
        }

        #[test]
        fn bonus_de_armas_brancas() {
            assert_eq!(bonus_melee("ordemparanormal:punhal"), 0);
            assert_eq!(bonus_melee("ordemparanormal:katana"), 3);
            assert_eq!(bonus_melee("ordemparanormal:montante"), 4);
            assert_eq!(bonus_melee("ordemparanormal:motosserra"), 5);
            assert_eq!(bonus_melee("minecraft:iron_sword"), 0);
        }
    }
}

// ---------- Ameaças: bestiário invocável ----------

pub mod ameacas {
    /// Uma ameaça do bestiário (espelha `data/ordemparanormal/ameacas/*.json`).
    #[derive(Clone, Copy, Debug, PartialEq)]
    pub struct Ameaca {
        pub id: &'static str,
        pub nome: &'static str,
        /// Entidade base do Minecraft usada como corpo.
        pub entidade: &'static str,
        pub pv: i32,
        pub defesa: i32,
        /// Valor de Dado — escala a Presença Perturbadora (DT 10 + VD).
        pub vd: i32,
    }

    pub const AMEACAS: &[Ameaca] = &[
        Ameaca { id: "zumbi_sangrento", nome: "Zumbi Sangrento", entidade: "minecraft:zombie", pv: 20, defesa: 14, vd: 2 },
        Ameaca { id: "esqueleto_marcado", nome: "Esqueleto Marcado", entidade: "minecraft:skeleton", pv: 16, defesa: 13, vd: 3 },
        Ameaca { id: "devorador_de_fosso", nome: "Devorador de Fosso", entidade: "minecraft:spider", pv: 24, defesa: 15, vd: 4 },
        Ameaca { id: "sentinela_iluminada", nome: "Sentinela Iluminada", entidade: "minecraft:wither_skeleton", pv: 40, defesa: 18, vd: 8 },
        Ameaca { id: "sombra_sussurrante", nome: "Sombra Sussurrante", entidade: "minecraft:phantom", pv: 30, defesa: 16, vd: 6 },
    ];

    pub fn por_id(id: &str) -> Option<&'static Ameaca> {
        AMEACAS.iter().find(|a| a.id == id)
    }

    pub fn lista_ids() -> Vec<&'static str> {
        AMEACAS.iter().map(|a| a.id).collect()
    }

    #[cfg(test)]
    mod testes {
        use super::*;

        #[test]
        fn tabela_de_ameacas() {
            assert_eq!(AMEACAS.len(), 5);
            for a in AMEACAS {
                assert!(a.pv > 0 && a.defesa >= 10 && a.vd >= 1, "{}: dados", a.id);
                assert!(a.entidade.starts_with("minecraft:"), "{}: entidade", a.id);
            }
            assert_eq!(por_id("zumbi_sangrento").unwrap().pv, 20);
            assert_eq!(por_id("inexistente"), None);
            assert_eq!(lista_ids().len(), 5);
        }
    }
}


#[cfg(test)]
mod tests {
    use super::*;

    fn ficha_padrao() -> Ficha {
        Ficha::novo(Classe::Combatente, [2, 2, 1, 1, 3], 5, {
            let mut p = [0i32; 28];
            p[0] = 1;
            p[3] = 1;
            p
        }, 5)
    }

    #[test]
    fn pv_pe_san_nex_5_combatente() {
        let f = ficha_padrao();
        assert_eq!(f.pv_max(), 20 + 3);        // 20 + VIG 3
        assert_eq!(f.pe_max(), 2 + 1);         // 2 + PRE 1
        assert_eq!(f.san_max(), 12);
        assert_eq!(f.defesa(), 10 + 2 + 5);    // 10 + AGI + leve
        assert_eq!(f.carga_max(), 10);         // 5 × FOR 2
    }

    #[test]
    fn nex_escala_recursos() {
        let mut f = ficha_padrao();
        f.nex = 55; // 10 níveis
        assert_eq!(f.pv_max(), 20 + 3 + 4 * 10);
        assert_eq!(f.pe_max(), 2 + 1 + 2 * 10);
        assert_eq!(f.san_max(), 12 + 3 * 10);
    }

    #[test]
    fn ocultista_e_especialista_diferem() {
        let o = Ficha::novo(Classe::Ocultista, [1, 1, 1, 1, 1], 5, [0i32; 28], 0);
        let e = Ficha::novo(Classe::Especialista, [1, 1, 1, 1, 1], 5, [0i32; 28], 0);
        assert_eq!(o.pv_max(), 13);
        assert_eq!(e.pv_max(), 17);
        assert_eq!(o.san_max(), 20);
        assert_eq!(e.san_max(), 16);
    }

    #[test]
    fn pool_maior_e_menor() {
        // Atributo 2: dois d20, vale o MAIOR.
        let (t, _, _, _) = resolver_pool(&[3, 17], 2, 5);
        assert_eq!(t, 22);
        // Atributo 0: dois d20, vale o MENOR.
        let (t, _, _, _) = resolver_pool(&[3, 17], 0, 5);
        assert_eq!(t, 8);
        // Desastre no 1 usado, crítico no 20 usado (um dado: atributo 1).
        let (_, _, desastre, _) = resolver_pool(&[1], 1, 0);
        assert!(desastre);
        let (_, _, _, critico) = resolver_pool(&[20], 1, 0);
        assert!(critico);
    }

    #[test]
    fn treinamento_e_dt() {
        let mut f = ficha_padrao();
        f.pericias[0] = 2; // Veterano
        assert_eq!(f.bonus_pericia(0), 10);
        // DT padrão = 10 + limite/2 + atributo
        let limite = f.limite_pe_por_rodada();
        assert_eq!(f.dt_padrao(4), 10 + limite / 2 + 3);
    }

    #[test]
    fn dano_massivo_e_patentes() {
        let f = ficha_padrao(); // PV 23 → metade 11
        assert_eq!(f.dt_dano_massivo(11), 15);
        assert_eq!(f.dt_dano_massivo(21), 17); // 10 acima → +2
        assert_eq!(f.dt_dano_massivo(31), 19); // 20 acima → +4
        assert_eq!(Ficha::patente(0), "Recruta");
        assert_eq!(Ficha::patente(20), "Operador");
        assert_eq!(Ficha::patente(55), "Agente Especial");
        assert_eq!(Ficha::patente(150), "Oficial de Operações");
        assert_eq!(Ficha::patente(300), "Agente de Elite");
    }

    #[test]
    fn alquebrado_aumenta_custo() {
        assert_eq!(gastar_pe(5, 2, false), Some(3));
        assert_eq!(gastar_pe(5, 2, true), Some(2)); // 2 + 1
        assert_eq!(gastar_pe(2, 2, true), None);    // 3 > 2
    }

    #[test]
    fn rng_deterministico_e_d20_valido() {
        let mut a = Rng::nova(42);
        let mut b = Rng::nova(42);
        for _ in 0..100 {
            let x = a.d20();
            assert!((1..=20).contains(&x));
            assert_eq!(x, b.d20());
        }
    }

    #[test]
    fn condicoes_penalizam_testes_e_defesa() {
        let mut c = Condicoes::default();
        assert_eq!(c.penalidade_teste(), 0);
        assert_eq!(c.mod_defesa(), 0);
        c.abalado = true;
        assert_eq!(c.penalidade_teste(), -2);
        c.apavorado = true; // substitui Abalado
        assert_eq!(c.penalidade_teste(), -5);
        c.desprevenido = true;
        assert_eq!(c.mod_defesa(), -5);
        c.indefeso = true;
        assert_eq!(c.mod_defesa(), -15);
        // Total do teste = maior dado + bônus − penalidade
        let (t, _, _, _) = resolver_pool_cond(&[17, 3], 2, 5, &c);
        assert_eq!(t, 17 + 5 - 5);
    }

    #[test]
    fn dano_elemental_resistencia_vulnerabilidade_imunidade() {
        let res = [(Elemento::Energia, 5)];
        // Resistido: 12 - 5 = 7
        assert_eq!(
            dano_elemental(12, Elemento::Energia, &res, &[], &[]),
            DanoFinal { valor: 7, resistido: true, vulneravel: false, imune: false }
        );
        // Resistido a 2: fica com no mínimo 1
        assert_eq!(
            dano_elemental(2, Elemento::Energia, &res, &[], &[]).valor,
            1
        );
        // Vulnerável: dobra
        assert_eq!(
            dano_elemental(8, Elemento::Medo, &[], &[Elemento::Medo], &[]).valor,
            16
        );
        // Imune: zera
        let d = dano_elemental(20, Elemento::Morte, &[], &[], &[Elemento::Morte]);
        assert!(d.imune && d.valor == 0);
        // Elemento físico sem modificações passa reto
        assert_eq!(
            dano_elemental(9, Elemento::Fisico, &res, &[], &[]).valor,
            9
        );
        // Parse de texto dos JSONs
        assert_eq!(Elemento::de_texto("sangue"), Elemento::Sangue);
        assert_eq!(Elemento::de_texto("QUALQUER_COISA"), Elemento::Fisico);
    }

    #[test]
    fn nex_escala_por_vd() {
        assert_eq!(nex_por_vd(1), 5);
        assert_eq!(nex_por_vd(4), 5);
        assert_eq!(nex_por_vd(6), 20);
        assert_eq!(nex_por_vd(9), 40);
        assert_eq!(nex_por_vd(12), 65);
        assert_eq!(nex_por_vd(14), 99);
        assert_eq!(nex_por_vd(20), 99);
    }

    #[test]
    fn maldicoes_disparam_por_periodo() {
        let mut m = maldicao_padrao("ardente").unwrap();
        assert_eq!(m.periodo_ticks, 600);
        assert!(!m.passo(599));
        assert!(m.passo(1)); // 600 → dispara e zera
        assert_eq!(m.timer, 0);
        assert!(!m.passo(300));
        assert!(m.passo(600)); // 900 ≥ 600 → dispara
        assert_eq!(maldicao_padrao("insone").unwrap().periodo_ticks, 1200);
        assert!(maldicao_padrao("desconhecida").is_none());
    }
}
