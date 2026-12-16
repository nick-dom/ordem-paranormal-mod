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
        // Desastre no 1 usado, crítico no 20 usado.
        let (_, _, desastre, _) = resolver_pool(&[1, 12], 1, 0);
        assert!(desastre);
        let (_, _, _, critico) = resolver_pool(&[20, 4], 1, 0);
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
