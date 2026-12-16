// Ordem Paranormal RPG v0.2 Beta — motor de dados em Rust puro (Horizon native mod).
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

pub const TREINAMENTO_BONUS: [i32; 4] = [0, 5, 10, 15]; // Destreinado/Treinado/Veterano/Expert

#[derive(Clone, Copy, PartialEq, Eq, Debug)]
pub enum Classe {
    Combatente,
    Especialista,
    Ocultista,
}

/// Atributos na ordem: AGI, FOR, INT, PRE, VIG (0 a 5).
#[derive(Clone, Copy, Debug)]
pub struct Ficha {
    pub classe: Classe,
    /// [Agilidade, Força, Intelecto, Presença, Vigor]
    pub attrs: [i32; 5],
    /// NEX em percentual: 5 a 99.
    pub nex: i32,
    /// Graus de treinamento por perícia (0..=3), na ordem de Skill do mod Java (28).
    pub pericias: [i32; 28],
    /// Bônus de Proteção de equipamento (leve +5, pesada +10, escudo +2).
    pub protecao: i32,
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
#[derive(Clone, Copy, Default, Debug, PartialEq, Eq)]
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
#[derive(Clone, Debug, PartialEq, Eq)]
pub struct Maldicao {
    pub id: &'static str,
    pub nome: &'static str,
    pub periodo_ticks: i32,
    pub timer: i32,
}

impl Maldicao {
    pub fn nova(id: &'static str, nome: &'static str, periodo_ticks: i32) -> Self {
        Maldicao { id, nome, periodo_ticks, timer: 0 }
    }

    /// Passo de `step` ticks; dispara os efeitos quando completa o período.
    /// Retorna true quando disparou neste passo.
    #[allow(dead_code, reason = "usado pelos testes e por passos futuros de tick")]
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
    Some(Maldicao::nova(
        match id {
            "ardente" => "ardente",
            "lodoso" => "lodoso",
            "insone" => "insone",
            _ => "sortuda",
        },
        nome,
        periodo,
    ))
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

// ---------- Horizon: estado por jogador, comandos /op e uso de itens ----------
// Tudo aqui é puro (std apenas, sem tipos do jogo): os helpers injetados
// (op_register.rs, op_perform.rs, op_use_item.rs) chamam estas funções.

pub mod jogo {
    use super::{Classe, Condicoes, Ficha, Maldicao, Rng, maldicao_padrao};
    use std::collections::HashMap;
    use std::sync::Mutex;
    use std::sync::atomic::{AtomicU64, Ordering};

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

    /// Estado de um agente no Horizon (espelho da Ficha do mod Java).
    #[derive(Clone, Debug)]
    pub struct Estado {
        pub ficha: Ficha,
        pub pv: i32,
        pub pe: i32,
        pub san: i32,
        pub pp: i32,
        pub condicoes: Condicoes,
        pub maldicoes: Vec<Maldicao>,
    }

    impl Estado {
        /// Ficha padrão de um agente recém-recrutado (NEX 20%, Especialista).
        pub fn nova() -> Self {
            let mut pericias = [0i32; 28];
            pericias[0] = 1; // Acrobacia
            pericias[2] = 2; // Artes
            pericias[4] = 1; // Atualidades
            pericias[7] = 1; // Diplomacia
            let ficha = Ficha::novo(Classe::Especialista, [2, 1, 3, 1, 2], 20, pericias, 5);
            let e = Estado {
                pv: ficha.pv_max(),
                pe: ficha.pe_max(),
                san: ficha.san_max(),
                pp: 0,
                condicoes: Condicoes::default(),
                maldicoes: Vec::new(),
                ficha,
            };
            e
        }

        /// Recalcula PV/PE/SAN atuais após mudança de classe/NEX, mantendo a proporção.
        pub fn revalidar(&mut self) {
            let (pv_max, pe_max, san_max) =
                (self.ficha.pv_max(), self.ficha.pe_max(), self.ficha.san_max());
            self.pv = self.pv.clamp(0, pv_max);
            self.pe = self.pe.clamp(0, pe_max);
            self.san = self.san.clamp(0, san_max);
        }

        fn linha_status(&self) -> String {
            format!(
                "{} | NEX {}% | PV {}/{} | PE {}/{} | SAN {}/{} | Defesa {} | PP {} ({})",
                nome_classe(self.ficha.classe),
                self.ficha.nex,
                self.pv,
                self.ficha.pv_max(),
                self.pe,
                self.ficha.pe_max(),
                self.san,
                self.ficha.san_max(),
                self.ficha.defesa(),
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

    static ESTADOS: Mutex<Option<HashMap<String, Estado>>> = Mutex::new(None);
    static SEMENTE: AtomicU64 = AtomicU64::new(0x04D3_0001);

    fn com_estado<R>(nome: &str, f: impl FnOnce(&mut Estado) -> R) -> R {
        let mut guard = ESTADOS
            .lock()
            .unwrap_or_else(|e| e.into_inner());
        let map = guard.get_or_insert_with(HashMap::new);
        ULTIMO
            .lock()
            .unwrap_or_else(|e| e.into_inner())
            .get_or_insert_with(|| nome.to_string())
            .clone_from(&nome.to_string());
        let entry = map
            .entry(nome.to_string())
            .or_insert_with(Estado::nova);
        f(entry)
    }

    fn estado_de(nome: &str) -> Estado {
        com_estado(nome, |e| e.clone())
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
        let n: String = nome
            .chars()
            .map(|c| c.to_ascii_lowercase())
            .collect();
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

    fn ajuda() -> Vec<String> {
        vec![
            "Ordem Paranormal RPG — comandos /op".to_string(),
            "/op ficha — mostra sua ficha".to_string(),
            "/op classe <combatente|especialista|ocultista>".to_string(),
            "/op atributo <agi|for|int|pre|vig> <0 a 5>".to_string(),
            "/op nex <5 a 99> — NEX em percentual".to_string(),
            "/op pericia <nome> <0=destreinado 1=treinado 2=veterano 3=expert>".to_string(),
            "/op protecao <valor> — bonus de protecao (defesa = 10 + AGI + protecao)".to_string(),
            "/op rolar <pericia> — teste com pool de d20".to_string(),
            "/op condicao <abalado|apavorado|alquebrado|desprevenido|indefeso|sangrando>".to_string(),
            "/op maldicao <ardente|lodoso|insone|sortuda> — contrai; `remover` tira; `listar` lista".to_string(),
            "/op pp <valor> — pontos de patente".to_string(),
            "/op descanso — descanso completo (restaura PV, PE e SAN)".to_string(),
            "Itens: bandagem e cicatrizante curam; frascos elementais restauram 2 PE; manual e grimorio mostram a ficha.".to_string(),
        ]
    }

    fn ficha_texto(e: &Estado) -> Vec<String> {
        let mut linhas = vec![format!("FICHA — {}", e.linha_status())];
        let attrs: Vec<String> = ATRIBUTOS
            .iter()
            .enumerate()
            .map(|(i, _)| format!("{} {}", NOMES_ATRIBUTOS[i], e.ficha.attrs[i]))
            .collect();
        linhas.push(format!("Atributos: {}", attrs.join(", ")));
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
        linhas.push(format!(
            "Pericias treinadas: {}",
            if treinadas.is_empty() { "nenhuma".to_string() } else { treinadas.join(", ") }
        ));
        if e.condicoes != Default::default() {
            linhas.push(format!("Condicoes: {}", descrever_condicoes(&e.condicoes)));
        }
        for m in &e.maldicoes {
            linhas.push(format!("Maldicao ativa: {} (periodo {}s)", m.nome, m.periodo_ticks / 20));
        }
        linhas
    }

    fn descrever_condicoes(c: &Condicoes) -> String {
        let mut v: Vec<&str> = Vec::new();
        if c.apavorado { v.push("Apavorado"); }
        else if c.abalado { v.push("Abalado"); }
        if c.alquebrado { v.push("Alquebrado"); }
        if c.desprevenido { v.push("Desprevenido"); }
        if c.indefeso { v.push("Indefeso"); }
        if c.sangrando { v.push("Sangrando"); }
        v.join(", ")
    }

    // ----- HUD de status (tecla K alterna; desenhado pelo hook `hud`) -----

    static HUD_LIGADO: std::sync::atomic::AtomicBool = std::sync::atomic::AtomicBool::new(false);
    /// O estado mostrado no HUD: o último que executou um comando /op.
    static ULTIMO: Mutex<Option<String>> = Mutex::new(None);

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
        let alvo = ULTIMO
            .lock()
            .unwrap_or_else(|e| e.into_inner())
            .clone();
        let Some(nome) = alvo else {
            return vec![
                "Ordem Paranormal RPG".to_string(),
                "Use /op ficha para criar sua ficha".to_string(),
                "Use /op ajuda para ver os comandos".to_string(),
            ];
        };
        let e = estado_de(&nome);
        let mut linhas = vec![format!("{} — NEX {}%", nome, e.ficha.nex)];
        linhas.push(format!(
            "PV {}/{}  PE {}/{}  SAN {}/{}",
            e.pv, e.ficha.pv_max(), e.pe, e.ficha.pe_max(), e.san, e.ficha.san_max()
        ));
        linhas.push(format!(
            "Defesa {} | Protecao +{} | PP {} ({})",
            e.ficha.defesa(),
            e.ficha.protecao,
            e.pp,
            Ficha::patente(e.pp)
        ));
        if e.condicoes != Default::default() {
            linhas.push(descrever_condicoes(&e.condicoes));
        }
        for m in &e.maldicoes {
            linhas.push(m.nome.to_string());
        }
        linhas
    }

    /// Executa `/op ...` (sem a barra) de um jogador; devolve as linhas de resposta.
    pub fn comando(nome: &str, linha: &str) -> Vec<String> {
        let parts: Vec<&str> = linha.split_whitespace().collect();
        if parts.is_empty() || parts[0] != "op" {
            return vec![];
        }
        match parts.get(1).copied().unwrap_or("ajuda") {
            "ajuda" | "help" => ajuda(),
            "ficha" => com_estado(nome, |e| ficha_texto(e)),
            "classe" => {
                let Some(c) = parts.get(2).copied().and_then(classe_de) else {
                    return vec!["Uso: /op classe <combatente|especialista|ocultista>".into()];
                };
                com_estado(nome, |e| {
                    e.ficha.classe = c;
                    e.revalidar();
                    vec![format!("Classe alterada para {}. {}", nome_classe(c), e.linha_status())]
                })
            }
            "atributo" => {
                let Some(valor) = parts.get(3).and_then(|v| v.parse::<i32>().ok()) else {
                    return vec!["Uso: /op atributo <agi|for|int|pre|vig> <0 a 5>".into()];
                };
                let Some(attr) = parts.get(2).copied().and_then(indice_atributo) else {
                    return vec!["Atributo desconhecido: use agi, for, int, pre ou vig.".into()];
                };
                if !(0..=5).contains(&valor) {
                    return vec!["O atributo vai de 0 a 5.".into()];
                }
                com_estado(nome, |e| {
                    e.ficha.attrs[attr] = valor;
                    e.revalidar();
                    vec![format!(
                        "{} = {}. {}",
                        NOMES_ATRIBUTOS[attr], valor, e.linha_status()
                    )]
                })
            }
            "nex" => {
                let Some(v) = parts.get(2).and_then(|v| v.parse::<i32>().ok()) else {
                    return vec!["Uso: /op nex <5 a 99>".into()];
                };
                if !(5..=99).contains(&v) {
                    return vec!["O NEX vai de 5% a 99%.".into()];
                }
                com_estado(nome, |e| {
                    e.ficha.nex = v;
                    e.revalidar();
                    vec![format!("NEX {}%. {}", v, e.linha_status())]
                })
            }
            "pericia" => {
                let Some(grau) = parts.get(3).and_then(|v| v.parse::<i32>().ok()) else {
                    return vec![
                        "Uso: /op pericia <nome> <0=destreinado 1=treinado 2=veterano 3=expert>"
                            .into(),
                    ];
                };
                let Some(p) = parts.get(2).copied().and_then(indice_pericia) else {
                    return vec![format!(
                        "Pericia desconhecida. Lista: {}",
                        PERICIAS.join(", ")
                    )];
                };
                if !(0..=3).contains(&grau) {
                    return vec!["O grau vai de 0 a 3.".into()];
                }
                if grau == 0 && PERICIA_SOMENTE_TREINADA[p] {
                    return vec![format!("{} e somente treinada.", PERICIAS[p])];
                }
                com_estado(nome, |e| {
                    e.ficha.pericias[p] = grau;
                    vec![format!(
                        "{} = {} ({:+}). {}",
                        PERICIAS[p],
                        ["Destreinado", "Treinado", "Veterano", "Expert"][grau as usize],
                        e.ficha.bonus_pericia(p),
                        e.linha_status()
                    )]
                })
            }
            "protecao" => {
                let Some(v) = parts.get(2).and_then(|v| v.parse::<i32>().ok()) else {
                    return vec!["Uso: /op protecao <valor>".into()];
                };
                com_estado(nome, |e| {
                    e.ficha.protecao = v;
                    vec![format!("Protecao {}. Defesa {}.", v, e.ficha.defesa())]
                })
            }
            "pp" => {
                let Some(v) = parts.get(2).and_then(|v| v.parse::<i32>().ok()) else {
                    return vec!["Uso: /op pp <valor>".into()];
                };
                com_estado(nome, |e| {
                    e.pp = v.max(0);
                    vec![format!("PP {}. Patente: {}.", e.pp, Ficha::patente(e.pp))]
                })
            }
            "rolar" => {
                let Some(p) = parts.get(2).copied().and_then(indice_pericia) else {
                    return vec![format!(
                        "Uso: /op rolar <pericia>. Lista: {}",
                        PERICIAS.join(", ")
                    )];
                };
                com_estado(nome, |e| {
                    let mut rng = rng_da_rodada();
                    let (total, dado, desastre, critico) =
                        super::testar_pericia(&e.ficha, &mut rng, PERICIA_ATRIBUTO[p], p);
                    let linhas = vec![format!(
                        "Teste de {} ({}): d20 {} {} + {} = {}{}{}",
                        PERICIAS[p],
                        NOMES_ATRIBUTOS[PERICIA_ATRIBUTO[p]],
                        dado,
                        if e.ficha.attrs[PERICIA_ATRIBUTO[p]] > 0 { "(maior)" } else { "(menor)" },
                        e.ficha.bonus_pericia(p) + e.condicoes.penalidade_teste(),
                        total,
                        if critico { " — CRITICO!" } else { "" },
                        if desastre { " — DESASTRE!" } else { "" },
                    )];
                    linhas
                })
            }
            "condicao" => {
                let Some(c) = parts.get(2).copied() else {
                    return vec!["Uso: /op condicao <abalado|apavorado|alquebrado|desprevenido|indefeso|sangrando>".into()];
                };
                com_estado(nome, |e| {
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
                        return vec!["Condicao desconhecida.".into()];
                    }
                    if e.condicoes == Default::default() {
                        vec!["Condicoes: nenhuma.".into()]
                    } else {
                        vec![format!("Condicoes: {}", descrever_condicoes(&e.condicoes))]
                    }
                })
            }
            "maldicao" => match parts.get(2).copied() {
                Some("listar") => com_estado(nome, |e| {
                    if e.maldicoes.is_empty() {
                        vec!["Nenhuma maldicao ativa.".into()]
                    } else {
                        e.maldicoes
                            .iter()
                            .map(|m| format!("{} (periodo {}s)", m.nome, m.periodo_ticks / 20))
                            .collect()
                    }
                }),
                Some("remover") => {
                    let alvo = parts.get(3).copied().unwrap_or("");
                    com_estado(nome, |e| {
                        let antes = e.maldicoes.len();
                        e.maldicoes.retain(|m| m.id != alvo);
                        if e.maldicoes.len() == antes {
                            vec![format!("Voce nao tem a maldicao '{}'.", alvo)]
                        } else {
                            vec![format!("Maldicao '{}' removida.", alvo)]
                        }
                    })
                }
                Some(id) => match maldicao_padrao(id) {
                    Some(m) => com_estado(nome, |e| {
                        if e.maldicoes.iter().any(|x| x.id == m.id) {
                            vec![format!("Voce ja tem a {}.", m.nome)]
                        } else {
                            let nome_m = m.nome;
                            e.maldicoes.push(m);
                            vec![format!("{} contraida!", nome_m)]
                        }
                    }),
                    None => vec![
                        "Maldicao desconhecida. Use: ardente, lodoso, insone ou sortuda.".into(),
                    ],
                },
                None => vec!["Uso: /op maldicao <ardente|lodoso|insone|sortuda> | remover <id> | listar".into()],
            },
            "descanso" => com_estado(nome, |e| {
                e.pv = e.ficha.pv_max();
                e.pe = e.ficha.pe_max();
                e.san = e.ficha.san_max();
                e.condicoes = Default::default();
                vec![format!("Descanso completo! {}", e.linha_status())]
            }),
            outra => vec![format!(
                "Subcomando '{}' desconhecido. Use /op ajuda.",
                outra
            )],
        }
    }

    /// Resultado de usar um item do mod (botão direito, no Horizon).
    /// `(consumir, curar_pv_minecraft, linhas)`; linhas vazias e sem consumo = não é nosso.
    pub fn usar_item(nome: &str, item: &str, _pv_atual: f32, _pv_max: f32) -> (bool, f32, Vec<String>) {
        let mut rng = rng_da_rodada();
        let mut rolar_d4 = |n: i32| -> i32 { (0..n).map(|_| (rng.proximo() % 4) as i32 + 1).sum() };
        match item {
            "ordemparanormal:bandagem" => {
                let cura = rolar_d4(2);
                com_estado(nome, |e| {
                    e.condicoes.sangrando = false;
                    (
                        true,
                        cura as f32,
                        vec![format!(
                            "Bandagem aplicada: cura {} PV (Minecraft {}). Sangramento estancado.",
                            cura, cura
                        )],
                    )
                })
            }
            "ordemparanormal:cicatrizante" => {
                let cura = rolar_d4(4);
                (
                    true,
                    cura as f32,
                    vec![format!("Kit cicatrizante: cura {} PV.", cura)],
                )
            }
            "ordemparanormal:frasco_elemental_sangue"
            | "ordemparanormal:frasco_elemental_morte"
            | "ordemparanormal:frasco_elemental_conhecimento"
            | "ordemparanormal:frasco_elemental_energia" => {
                let elemento = item.trim_start_matches("ordemparanormal:frasco_elemental_");
                com_estado(nome, |e| {
                    let max = e.ficha.pe_max();
                    if e.pe >= max {
                        (false, 0.0, vec!["Seus PEs estao cheios — guarde o frasco.".into()])
                    } else {
                        e.pe = (e.pe + 2).min(max);
                        (
                            true,
                            0.0,
                            vec![format!(
                                "Fasco elemental de {} consumido: +2 PE ({}/{}).",
                                elemento, e.pe, max
                            )],
                        )
                    }
                })
            }
            "ordemparanormal:manual_agente" => {
                let e = estado_de(nome);
                (false, 0.0, ficha_texto(&e))
            }
            "ordemparanormal:grimorio" => {
                let e = estado_de(nome);
                let mut linhas = vec!["Grimorio — voce folheia suas anotacoes...".to_string()];
                linhas.extend(ficha_texto(&e));
                if e.maldicoes.is_empty() {
                    linhas.push("Nenhuma maldicao ativa.".to_string());
                }
                (false, 0.0, linhas)
            }
            "ordemparanormal:dossie" => {
                let e = estado_de(nome);
                (
                    false,
                    0.0,
                    vec![
                        "Dossie do agente — caso em andamento.".to_string(),
                        e.linha_status(),
                    ],
                )
            }
            _ => (false, 0.0, vec![]),
        }
    }

    #[cfg(test)]
    mod testes {
        use super::*;

        #[test]
        fn ficha_padrao_e_comandos_basicos() {
            let linhas = comando("Ana", "op ficha");
            assert!(linhas[0].contains("NEX 20%"));
            assert!(linhas[0].contains("PV "));
            assert!(comando("Ana", "op").len() > 5); // ajuda
            assert!(comando("Ana", "op xyz")[0].contains("desconhecido"));
        }

        #[test]
        fn classe_e_nex_revalidam() {
            comando("Bia", "op classe ocultista");
            comando("Bia", "op nex 99");
            let e = estado_de("Bia");
            assert_eq!(e.ficha.nex, 99);
            assert!(e.pe <= e.ficha.pe_max());
            assert_eq!(e.ficha.pv_max(), 12 + e.ficha.vig() + 2 * e.ficha.niveis_nex());
        }

        #[test]
        fn rolar_usa_pericia_e_condicao() {
            comando("Cris", "op pericia fortitude 3");
            let linhas = comando("Cris", "op rolar fortitude");
            assert!(linhas[0].contains("fortitude"));
            assert!(linhas[0].contains("+ 15")); // expert
            comando("Cris", "op condicao apavorado");
            let linhas = comando("Cris", "op rolar pontaria"); // sem treino
            assert!(linhas[0].contains("pontaria"));
            assert!(linhas[0].contains("-5")); // penalidade do Apavorado
        }

        #[test]
        fn maldicoes_e_descanso() {
            assert!(comando("Dan", "op maldicao ardente")[0].contains("contraida"));
            assert!(comando("Dan", "op maldicao ardente")[0].contains("ja tem"));
            comando("Dan", "op maldicao remover ardente");
            assert!(comando("Dan", "op maldicao listar")[0].contains("Nenhuma"));
            comando("Dan", "op condicao indefeso");
            assert!(comando("Dan", "op descanso")[0].contains("Descanso completo"));
            assert_eq!(estado_de("Dan").condicoes, Default::default());
        }

        #[test]
        fn hud_mostra_a_ficha_do_ultimo_comando() {
            hud_alternar();
            assert!(hud_ligado());
            comando("Fernanda", "op ficha");
            let linhas = hud_linhas();
            assert!(linhas[0].contains("Fernanda"));
            assert!(linhas[1].contains("PV"));
        }

        #[test]
        fn itens_consumem_e_curam() {
            let (consumir, _cura, linhas) = usar_item("Eva", "ordemparanormal:bandagem", 10.0, 20.0);
            assert!(consumir);
            assert!(linhas[0].contains("Bandagem"));
            // Frasco com PE cheio não consome; com PE gasto, consome.
            comando("Eva", "op classe combatente");
            let e = estado_de("Eva");
            assert_eq!(e.pe, e.ficha.pe_max());
            let (consumir, _, _) = usar_item("Eva", "ordemparanormal:frasco_elemental_energia", 20.0, 20.0);
            assert!(!consumir);
            com_estado("Eva", |e| e.pe = 0);
            let (consumir, _, linhas) = usar_item("Eva", "ordemparanormal:frasco_elemental_energia", 20.0, 20.0);
            assert!(consumir);
            assert!(linhas[0].contains("+2 PE"));
            // Item estranho: não é nosso.
            let (consumir, cura, linhas) = usar_item("Eva", "minecraft:diamond", 10.0, 20.0);
            assert!(!consumir && cura == 0.0 && linhas.is_empty());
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
