// Módulo compartilhado dos helpers do mod Ordem Paranormal.
// Injetado como `mod ordemparanormal_util` dentro de crates/horizon-client/
// src/game/native_hooks.rs ([[module]] no horizon-mixin.toml); os helpers dos
// hooks chamam `ordemparanormal_util::op_*(...)`.
//
// Caminhos: o módulo de dados é `crate::game::ordemparanormal` (o runtime.rs,
// injetado em game.rs); tipos do jogo vêm de `crate::game` e `horizon_client`.

use crate::game::ordemparanormal::jogo::Msg;
use crate::game::Game;
use horizon_client::particles::{ParticleOptions, ParticleType};
use horizon_client::text::{ClickEvent, Style, Text};

/// UUID u128 → string hex de 32 dígitos (o mesmo formato das fichas em disco).
pub fn op_uuid_de(u: u128) -> String {
    format!("{:032x}", u)
}

/// UUID u128 → string curta para logs.
pub fn op_uuid_curto(u: u128) -> String {
    format!("{:08x}", (u >> 96) as u32)
}

/// Converte uma linha de chat do mod em `Text` do jogo
/// (cor + botão clicável run_command + hover).
pub fn op_msg_text(m: &Msg) -> Text {
    let mut style = Style::default();
    if let Some(c) = m.cor {
        style.color = Some(c);
    }
    if let Some((cmd, dica)) = &m.clicar {
        style.click = Some(ClickEvent::RunCommand(cmd.clone()));
        style.hover = Some(Box::new(Text::literal(dica.clone())));
    }
    Text::styled(m.texto.clone(), style)
}

/// Define a pasta de dados (`config/`) uma vez; idempotente.
pub fn op_diretorio() {
    if let Ok(dir) = Game::native_config_dir() {
        crate::game::ordemparanormal::jogo::definir_diretorio(dir);
    }
}

/// Onde o olhar aponta: (origem dos olhos, direção).
pub fn op_olhar(game: &Game<'_>) -> Option<([f64; 3], [f64; 3])> {
    game.aim()
}

/// Posição `dist` blocos à frente do olhar.
pub fn op_pos_frente(game: &Game<'_>, dist: f64) -> [f64; 3] {
    game.aim()
        .map(|(eye, dir)| {
            [
                eye[0] + dir[0] * dist,
                eye[1] + dir[1] * dist,
                eye[2] + dir[2] * dist,
            ]
        })
        .unwrap_or([0.0; 3])
}

/// Raycast do olhar contra o centro dos mobs (`raio` de tolerância).
/// Devolve (id, centro, distância) do mob mais próximo na mira.
pub fn op_mira_mob(game: &Game<'_>, alcance: f64, raio: f64) -> Option<(u32, [f64; 3], f64)> {
    let (eye, dir) = game.aim()?;
    let dim = game.dim.id().to_string();
    let mut melhor: Option<(u32, [f64; 3], f64)> = None;
    for m in game.native_mobs(&dim) {
        let c = [m.pos[0], m.pos[1] + 0.9, m.pos[2]];
        let v = [c[0] - eye[0], c[1] - eye[1], c[2] - eye[2]];
        let t = v[0] * dir[0] + v[1] * dir[1] + v[2] * dir[2];
        if t < 0.5 || t > alcance {
            continue;
        }
        let px = v[0] - t * dir[0];
        let py = v[1] - t * dir[1];
        let pz = v[2] - t * dir[2];
        if px * px + py * py + pz * pz > raio * raio {
            continue;
        }
        if melhor.as_ref().map(|(_, _, dt)| t < *dt).unwrap_or(true) {
            melhor = Some((m.id, c, t));
        }
    }
    melhor
}

/// Aplica dano no mob `id` (mata quando a vida zera). True quando aplicou.
pub fn op_dano_mob(game: &mut Game<'_>, id: u32, dano: f32) -> bool {
    if !(dano.is_finite() && dano > 0.0) {
        return false;
    }
    let dim = game.dim.id().to_string();
    let Some(m) = game.native_mobs(&dim).into_iter().find(|m| m.id == id) else {
        return false;
    };
    let novo = m.health - dano;
    if novo <= 0.0 {
        game.native_kill_mob(&dim, id)
    } else {
        game.native_set_mob_health(&dim, id, novo)
    }
}

/// Partículas só para o jogador `uuid` (funciona de qualquer hook de servidor).
pub fn op_particulas(
    game: &mut Game<'_>,
    uuid: u128,
    ty: ParticleType,
    at: [f64; 3],
    count: i32,
    spread: f64,
) {
    let opts = ParticleOptions::simple(ty);
    let _ = game.native_send_particles_to(
        uuid, &opts, None, at, [spread, spread, spread], 0.05, count, false,
    );
}

/// Som só para o jogador `uuid`.
pub fn op_som(game: &mut Game<'_>, uuid: u128, sound: &str, at: [f64; 3], volume: f32, pitch: f32) {
    let _ = game.native_play_sound_to(uuid, sound, "neutral", Some(at), volume, pitch);
}

/// Partícula de cada elemento (o mesmo mapeamento do chat).
pub fn op_particula_elemento(elemento: &str) -> ParticleType {
    match elemento {
        "SANGUE" => ParticleType::Flame,
        "MORTE" => ParticleType::SoulFireFlame,
        "CONHECIMENTO" => ParticleType::Enchant,
        "ENERGIA" => ParticleType::EndRod,
        "MEDO" => ParticleType::Witch,
        _ => ParticleType::Smoke,
    }
}

/// PRNG dos helpers (xorshift64*, semeado pelo relógio).
pub fn op_rng() -> crate::game::ordemparanormal::Rng {
    let nanos = std::time::SystemTime::now()
        .duration_since(std::time::UNIX_EPOCH)
        .map(|d| d.subsec_nanos() as u64 ^ d.as_secs())
        .unwrap_or(0x5EED);
    crate::game::ordemparanormal::Rng::nova(nanos | 1)
}

/// O id do item na mão principal (vazio quando nada).
pub fn op_item_na_mao(game: &Game<'_>) -> String {
    game.inventory
        .get(game.selected)
        .and_then(|s| s.as_ref())
        .map(|s| s.item.to_string())
        .unwrap_or_default()
}

/// Se o jogador tem o item em qualquer slot (inventário + offhand).
pub fn op_tem_item(game: &Game<'_>, item: &str) -> bool {
    game.inventory
        .iter()
        .flatten()
        .chain(game.offhand.iter())
        .any(|s| s.item.as_ref() == item)
}

/// Rola `qtd` dados de `faces` faces.
pub fn op_rolar_dados(rng: &mut crate::game::ordemparanormal::Rng, qtd: i32, faces: i32) -> i32 {
    (0..qtd.max(1))
        .map(|_| {
            let f = faces.max(1) as u64;
            (rng.proximo() % f) as i32 + 1
        })
        .sum()
}

/// Aplica os efeitos de um ritual no mundo (chamado pelo hook de comando).
pub fn op_aplicar_efeitos(
    game: &mut Game<'_>,
    uuid: u128,
    efeitos: &[crate::game::ordemparanormal::jogo::Efeito],
) {
    use crate::game::ordemparanormal::jogo::Efeito;
    for e in efeitos {
        match e {
            Efeito::Dano { valor, elemento } => {
                if let Some((id, at, _)) = op_mira_mob(game, 12.0, 0.9) {
                    // Ciclo de elementos: dano do elemento opressor é DOBRADO
                    // na ameaça (com partículas críticas).
                    let mut dano = *valor as f32;
                    if let Some((alvo_elem, _vd)) =
                        crate::game::ordemparanormal::jogo::ameaca_por_mob(id)
                    {
                        if crate::game::ordemparanormal::jogo::multiplicador_elemental(
                            elemento, &alvo_elem,
                        ) > 1.0
                        {
                            dano *= 2.0;
                            op_particulas(game, uuid, ParticleType::Crit, at, 20, 0.6);
                        }
                    }
                    let aplicou = op_dano_mob(game, id, dano);
                    op_particulas(game, uuid, op_particula_elemento(elemento), at, 24, 0.4);
                    op_som(
                        game,
                        uuid,
                        "minecraft:entity.player.attack.sweep",
                        at,
                        1.0,
                        0.9,
                    );
                    let _ = aplicou;
                }
            }
            Efeito::Cura { valor } => {
                if let Some(p) = game.player.as_mut() {
                    let max = p.attribute("minecraft:max_health").unwrap_or(20.0) as f32;
                    let alvo = (p.health.health() + *valor as f32).min(max);
                    let _ = p.set_health(alvo, false);
                }
            }
            Efeito::Vampiro { valor } => {
                if let Some((id, at, _)) = op_mira_mob(game, 12.0, 0.9) {
                    let _ = op_dano_mob(game, id, *valor as f32);
                    op_particulas(game, uuid, ParticleType::SoulFireFlame, at, 24, 0.4);
                    let cura = (*valor / 2) as f32;
                    if let Some(p) = game.player.as_mut() {
                        let max = p.attribute("minecraft:max_health").unwrap_or(20.0) as f32;
                        let alvo = (p.health.health() + cura).min(max);
                        let _ = p.set_health(alvo, false);
                    }
                }
            }
            Efeito::Particulas { elemento } => {
                // Círculo de partículas ao redor do conjurador.
                if let Some(p) = game.player.as_ref() {
                    let centro = [p.position.x, p.position.y + 1.0, p.position.z];
                    let ty = op_particula_elemento(elemento);
                    for i in 0..8 {
                        let ang = i as f64 * std::f64::consts::PI / 4.0;
                        op_particulas(
                            game,
                            uuid,
                            ty,
                            [
                                centro[0] + ang.cos() * 1.5,
                                centro[1],
                                centro[2] + ang.sin() * 1.5,
                            ],
                            2,
                            0.02,
                        );
                    }
                }
            }
        }
    }
}

/// Aplica um `EventoTick` do motor RPG no mundo para o jogador `uuid`.
/// Dano nativo só no jogador local (identificado pela posição, que bate com
/// `game.player`); os demais recebem o dano na ficha e o aviso no chat.
pub fn aplicar_evento(
    game: &mut Game<'_>,
    uuid: u128,
    ev: crate::game::ordemparanormal::jogo::EventoTick,
    local: Option<[f64; 3]>,
) {
    use crate::game::ordemparanormal::jogo::EventoTick;
    match ev {
        EventoTick::Chat(m) => {
            let _ = game.native_tell(uuid, op_msg_text(&m));
        }
        EventoTick::Actionbar(m) => {
            let _ = game.native_action_bar(uuid, op_msg_text(&m));
        }
        EventoTick::DanoJogador(q, _motivo) => {
            let Some(alvo) = local else { return };
            if let Some(p) = game.player.as_mut() {
                let d = (p.position.x - alvo[0]).abs()
                    + (p.position.y - alvo[1]).abs()
                    + (p.position.z - alvo[2]).abs();
                if d < 0.5 {
                    let novo = (p.health.health() - q as f32).max(0.0);
                    let _ = p.set_health(novo, false);
                }
            }
        }
        EventoTick::Som(som, volume, pitch) => {
            // Som privado: na posição do jogador alvo, se conhecida.
            let at = local.unwrap_or([0.0, 64.0, 0.0]);
            let _ = game.native_play_sound_to(
                uuid,
                &som,
                "neutral",
                Some(at),
                volume,
                pitch,
            );
        }
    }
}
