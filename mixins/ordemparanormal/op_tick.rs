// Tick do servidor (hook `tick` v1), 20 ticks = 1 segundo — v1.0 multi-jogador:
// - Registra entity id → uuid de TODOS os jogadores conectados (host e LAN),
//   para o hook de dano recebido resolver a ficha certa.
// - Roda o passo de segundo (maldições, condições, Morrendo/Enlouquecendo,
//   reação, alucinações por SAN, pendentes) para cada jogador online.
// - Aura das ameaças invocadas (ataques especiais por elemento, a cada 2 s).
// - Granada incendiária: dano de fogo contínuo nos mobs em chamas.
// - Lanterna UV sobre blocos de pista (jogador local).
// - Auto-save a cada 60 s.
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

    // ----- Registro de entidades e lista de jogadores conectados -----
    let jogadores = game.native_server_players();
    for p in &jogadores {
        jogo::registrar_entidade(p.entity_id as u32, &ordemparanormal_util::op_uuid_de(p.uuid));
    }
    let uuids: Vec<(u128, String)> = jogadores
        .iter()
        .map(|p| (p.uuid, ordemparanormal_util::op_uuid_de(p.uuid)))
        .collect();
    let pos_locais: Vec<(u128, [f64; 3])> = jogadores
        .iter()
        .map(|p| (p.uuid, p.position))
        .collect();

    // ----- Podar ameaças mortas e aplicar a aura (a cada 2 s) -----
    let dim = game.dim.id().to_string();
    let mobs = game.native_mobs(&dim);
    let vivos: Vec<u32> = mobs.iter().map(|m| m.id as u32).collect();
    jogo::ameacas_podar(&vivos);
    if (n / 20) % 2 == 0 {
        let ameacas: Vec<(u32, [f64; 3])> = mobs
            .iter()
            .filter(|m| jogo::ameaca_por_mob(m.id as u32).is_some())
            .map(|m| (m.id as u32, m.pos))
            .collect();
        for (mob_id, mpos) in &ameacas {
            if let Some((elem, vd)) = jogo::ameaca_por_mob(*mob_id) {
                for (puuid, ppos) in &pos_locais {
                    let dx = ppos[0] - mpos[0];
                    let dy = ppos[1] - mpos[1];
                    let dz = ppos[2] - mpos[2];
                    if dx * dx + dy * dy + dz * dz <= 9.0 {
                        let uuid_str = ordemparanormal_util::op_uuid_de(*puuid);
                        for ev in jogo::ameaca_ataca(&uuid_str, &elem, vd) {
                            let local = pos_locais.iter().find(|(u, _)| u == puuid).map(|(_, p)| *p);
                            ordemparanormal_util::aplicar_evento(game, *puuid, ev, local);
                        }
                        ordemparanormal_util::op_particulas(
                            game,
                            *puuid,
                            ordemparanormal_util::op_particula_elemento(&elem),
                            [mpos[0], mpos[1] + 1.0, mpos[2]],
                            10,
                            0.3,
                        );
                    }
                }
            }
        }
    }

    // ----- Granada incendiária: 1 de dano por segundo em quem queima -----
    for mob_id in jogo::queimar_passo() {
        if let Some(m) = mobs.iter().find(|m| m.id as u32 == mob_id) {
            let _ = game.native_set_mob_health(&dim, m.id, (m.health - 1.0).max(0.0));
            ordemparanormal_util::op_particulas(
                game,
                0,
                ParticleType::Flame,
                [m.pos[0], m.pos[1] + 1.0, m.pos[2]],
                8,
                0.2,
            );
        }
    }

    // ----- Passo de segundo do motor RPG para cada jogador online -----
    for (uuid, uuid_str) in &uuids {
        for ev in jogo::passo_segundo(uuid_str) {
            let local = pos_locais.iter().find(|(u, _)| u == uuid).map(|(_, p)| *p);
            ordemparanormal_util::aplicar_evento(game, *uuid, ev, local);
        }
    }
    if (n / 20) % 60 == 0 {
        for (_, uuid_str) in &uuids {
            let _ = jogo::salvar_jogador(uuid_str);
        }
    }

    // ----- Lanterna UV sobre as pistas (jogador local) -----
    let segurando = game
        .inventory
        .get(game.selected)
        .and_then(|s| s.as_ref())
        .map(|s| s.item.to_string())
        .unwrap_or_default();
    if segurando == "ordemparanormal:lanterna_uv" {
        if let Some(p) = game.player.as_ref() {
            let meu_uuid = uuids
                .iter()
                .find(|(_, u)| {
                    jogo::jogador_ativo()
                        .map(|(a, _)| *u == a)
                        .unwrap_or(false)
                })
                .map(|(u, _)| *u)
                .unwrap_or(0);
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
                                    meu_uuid,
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
            if achou > 0 && meu_uuid != 0 {
                let _ = game.native_action_bar(
                    meu_uuid,
                    Text::literal(format!(
                        "A lanterna UV revela {} pista(s) próximas!",
                        achou
                    )),
                );
            }
        }
    }
}
