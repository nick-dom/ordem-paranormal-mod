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
}
