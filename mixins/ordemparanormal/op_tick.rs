// Tick do servidor (hook `tick` v1), com divisão por 20 ticks = 1 segundo:
// - Lanterna UV: partículas sobre blocos de pista num raio de 6 blocos.
// - Maldições, Sangrando, vencimento de buffs e auto-save a cada 60 s.
//
// O tick não tem um "jogador agindo": o motor atende `jogador_ativo()`,
// definido no login (`op_join.rs`) e em cada comando/item (uuid + nome).
fn tick_do_servidor(game: &mut Game) {
    use crate::game::ordemparanormal::jogo;
    use horizon_client::particles::ParticleType;
    use std::sync::atomic::{AtomicU64, Ordering};

    static OP_TICKS: AtomicU64 = AtomicU64::new(0);
    let n = OP_TICKS.fetch_add(1, Ordering::Relaxed) + 1;
    if n % 20 != 0 {
        return;
    }

    ordemparanormal_util::op_diretorio();
    let Some((uuid_str, _nome)) = jogo::jogador_ativo() else { return };
    // O uuid em hex de 32 dígitos volta para u128 (mesmo formato das fichas).
    let Ok(uuid) = u128::from_str_radix(&uuid_str, 16) else { return };

    // ----- Lanterna UV sobre as pistas -----
    let segurando = game
        .inventory
        .get(game.selected)
        .and_then(|s| s.as_ref())
        .map(|s| s.item.to_string())
        .unwrap_or_default();
    if segurando == "ordemparanormal:lanterna_uv" {
        if let Some(p) = game.player.as_ref() {
            let (px, py, pz) = (p.position.x, p.position.y, p.position.z);
            let mut achou = 0;
            for dx in -6..=6 {
                for dy in -3..=3 {
                    for dz in -6..=6 {
                        let pos = [px as i32 + dx, py as i32 + dy, pz as i32 + dz];
                        if game.native_block(pos) == "ordemparanormal:pista" {
                            achou += 1;
                            if achou <= 14 {
                                ordemparanormal_util::op_particulas(
                                    game,
                                    uuid,
                                    ParticleType::Glow,
                                    [
                                        pos[0] as f64 + 0.5,
                                        pos[1] as f64 + 1.1,
                                        pos[2] as f64 + 0.5,
                                    ],
                                    1,
                                    0.0,
                                );
                            }
                        }
                    }
                }
            }
            if achou > 0 {
                let _ = game.native_action_bar(
                    uuid,
                    Text::literal(format!(
                        "A lanterna UV revela {} pista(s) próximas!",
                        achou
                    )),
                );
            }
        }
    }

    // ----- Passo de segundo do motor RPG -----
    for ev in jogo::passo_segundo(&uuid_str) {
        use crate::game::ordemparanormal::jogo::EventoTick;
        match ev {
            EventoTick::Chat(m) => {
                game.native_tell(uuid, ordemparanormal_util::op_msg_text(&m));
            }
            EventoTick::Actionbar(m) => {
                let _ = game.native_action_bar(uuid, ordemparanormal_util::op_msg_text(&m));
            }
            EventoTick::DanoJogador(q, _motivo) => {
                if let Some(p) = game.player.as_mut() {
                    let novo = (p.health.health() - q as f32).max(0.0);
                    let _ = p.set_health(novo, false);
                }
            }
        }
    }
}
