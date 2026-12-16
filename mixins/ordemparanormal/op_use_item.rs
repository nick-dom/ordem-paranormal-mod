// Efeitos dos itens do mod no botão direito (hook `use_item` v1):
// - Armas de fogo: consome a munição compatível, rola o dano oficial
//   (+ modificações da bancada) e aplica no mob na mira.
// - Granadas: detonação em área com dano/partículas por tipo.
// - Bandagem/cicatrizante curam; frascos dão PE; manual e grimório abrem menus.
fn usar_item(game: &mut Game, stack: &ItemStack, claimed: &mut bool) {
    use crate::game::ordemparanormal::{armas, jogo};

    let item = stack.item.to_string();
    if !item.starts_with("ordemparanormal:") {
        return;
    }
    let Some(player) = game.native_acting_player() else {
        return;
    };
    let uuid = player.uuid;
    let uuid_str = ordemparanormal_util::op_uuid_de(uuid);
    ordemparanormal_util::op_diretorio();
    jogo::definir_ativo(&uuid_str, &player.name);
    let (olho, dir) = ordemparanormal_util::op_olhar(game).unwrap_or(([0.0; 3], [0.0, 0.0, 1.0]));

    // ----- Armas de fogo -----
    if let Some(arma) = armas::arma_fogo(&item) {
        let mods = jogo::mods_da_arma(&uuid_str, &item);
        let (dado_extra, fixo_extra, _ataque, silenciada) = armas::efeitos_mods(&mods);
        let municao = format!("ordemparanormal:{}", arma.municao);
        if game.native_take_items(&municao, 1) == 0 {
            // Sem munição: clique seco e aviso na action bar.
            ordemparanormal_util::op_som(
                game,
                uuid,
                "minecraft:ui.button.click",
                olho,
                1.0,
                0.6,
            );
            let _ = game
                .native_action_bar(uuid, Text::literal(format!("Sem munição: {}!", arma.municao)));
            *claimed = true;
            return;
        }
        // Fumaça no cano e o estouro do tiro.
        ordemparanormal_util::op_particulas(
            game, uuid,
            horizon_client::particles::ParticleType::Smoke,
            [olho[0] + dir[0] * 1.2, olho[1] + dir[1] * 1.2, olho[2] + dir[2] * 1.2],
            6, 0.15,
        );
        if !silenciada {
            ordemparanormal_util::op_som(
                game,
                uuid,
                "minecraft:entity.arrow.shoot",
                olho,
                1.2,
                0.6,
            );
        }
        let mut rng = ordemparanormal_util::op_rng();
        let dano = ordemparanormal_util::op_rolar_dados(&mut rng, arma.qtd + dado_extra, arma.faces)
            + fixo_extra;
        match ordemparanormal_util::op_mira_mob(game, arma.alcance as f64, 0.9) {
            Some((id, centro, _)) => {
                let aplicou = ordemparanormal_util::op_dano_mob(game, id, dano as f32);
                ordemparanormal_util::op_particulas(
                    game, uuid,
                    horizon_client::particles::ParticleType::Crit,
                    centro, 12, 0.3,
                );
                let msg = if aplicou {
                    format!("{}: {} de dano!", arma.nome, dano)
                } else {
                    format!("{} disparou (alvo escapou).", arma.nome)
                };
                let _ = game.native_action_bar(uuid, Text::literal(msg));
            }
            None => {
                let _ = game.native_action_bar(
                    uuid,
                    Text::literal(format!("{}: tiro perdido.", arma.nome)),
                );
            }
        }
        *claimed = true;
        return;
    }

    // ----- Granadas -----
    if let Some(g) = armas::granada(&item) {
        let centro = [
            olho[0] + dir[0] * 6.0,
            olho[1] + dir[1] * 6.0,
            olho[2] + dir[2] * 6.0,
        ];
        let mut rng = ordemparanormal_util::op_rng();
        let dano = if g.qtd > 0 {
            ordemparanormal_util::op_rolar_dados(&mut rng, g.qtd, g.faces)
        } else {
            0
        };
        let dim = game.dim.id().to_string();
        let raio = g.raio as f64;
        let mut atingidos = 0;
        for m in game.native_mobs(&dim) {
            let dx = m.pos[0] - centro[0];
            let dy = m.pos[1] - centro[1];
            let dz = m.pos[2] - centro[2];
            if dx * dx + dy * dy + dz * dz <= raio * raio {
                if ordemparanormal_util::op_dano_mob(game, m.id, dano as f32) {
                    atingidos += 1;
                }
            }
        }
        if g.id == "incendiaria" {
            let dim2 = game.dim.id().to_string();
            let em_chamas: Vec<u32> = game
                .native_mobs(&dim2)
                .iter()
                .filter(|m| {
                    let dx = m.pos[0] - centro[0];
                    let dy = m.pos[1] - centro[1];
                    let dz = m.pos[2] - centro[2];
                    dx * dx + dy * dy + dz * dz <= raio * raio
                })
                .map(|m| m.id as u32)
                .collect();
            jogo::queimar_iniciar(&em_chamas);
        }
        let particula = match g.id {
            "incendiaria" => horizon_client::particles::ParticleType::Flame,
            "fumaca" => horizon_client::particles::ParticleType::LargeSmoke,
            "atordoamento" => horizon_client::particles::ParticleType::WhiteSmoke,
            _ => horizon_client::particles::ParticleType::LargeSmoke,
        };
        for i in 0..12 {
            let ang = i as f64 * std::f64::consts::PI / 6.0;
            ordemparanormal_util::op_particulas(
                game, uuid, particula,
                [centro[0] + ang.cos() * 2.0, centro[1] + 0.5, centro[2] + ang.sin() * 2.0],
                6, 0.3,
            );
        }
        ordemparanormal_util::op_som(
            game,
            uuid,
            "minecraft:entity.generic.explode",
            centro,
            1.0,
            1.0,
        );
        let msg = if dano > 0 {
            format!("{}: {} de dano em {} alvo(s)!", g.nome, dano, atingidos)
        } else if g.id == "atordoamento" {
            format!("{}: estourou — cegueira e Atordoado na área!", g.nome)
        } else {
            format!("{}: nuvem de fumaça densa na área.", g.nome)
        };
        let _ = game.native_action_bar(uuid, Text::literal(msg));
        game.native_take_items(&item, 1);
        *claimed = true;
        return;
    }

    // ----- Rádio Comunicador: transmite para toda a mesa -----
    if item == "ordemparanormal:radio_comunicador" {
        let msg = ordemparanormal_util::op_msg_text(
            &jogo::Msg::novo(format!(
                "[RÁDIO] {} chamou a Ordem: situação da missão transmitida à central.",
                player.name
            ))
            .cor(0xFFAA00),
        );
        for p in game.native_server_players() {
            game.native_tell(p.uuid, msg.clone());
        }
        ordemparanormal_util::op_som(
            game,
            uuid,
            "minecraft:block.note_block.pling",
            olho,
            1.0,
            1.8,
        );
        *claimed = true;
        return;
    }

    // ----- Livro do Mestre: Painel do Mestre (com todos os conectados) -----
    if item == "ordemparanormal:livro_mestre" {
        if !jogo::mestre_ligado() {
            game.native_tell(
                uuid,
                Text::literal("O Livro do Mestre exige o modo mestre: /ordem mestre."),
            );
            *claimed = true;
            return;
        }
        for m in jogo::painel_mestre_intro() {
            game.native_tell(uuid, ordemparanormal_util::op_msg_text(&m));
        }
        for p in game.native_server_players() {
            let us = ordemparanormal_util::op_uuid_de(p.uuid);
            let estado = jogo::estado_publico(&us);
            game.native_tell(
                uuid,
                ordemparanormal_util::op_msg_text(&jogo::painel_agente(&p.name, &estado)),
            );
        }
        *claimed = true;
        return;
    }

    // ----- Manual do Agente: tutorial navegável (página 1) -----
    if item == "ordemparanormal:manual_agente" {
        for m in jogo::manual_pagina(1) {
            game.native_tell(uuid, ordemparanormal_util::op_msg_text(&m));
        }
        *claimed = true;
        return;
    }

    // ----- Demais itens (chat + cura) -----
    let (consumir, curar, linhas) =
        jogo::usar_item_msgs(&uuid_str, &item, player.health);
    if !consumir && linhas.is_empty() {
        return; // não é item nosso com uso: deixa o jogo agir
    }
    if curar > 0.0 {
        if let Some(p) = game.player.as_mut() {
            let max = p.attribute("minecraft:max_health").unwrap_or(20.0) as f32;
            let alvo = (p.health.health() + curar).min(max);
            let _ = p.set_health(alvo, false);
        }
    }
    for m in &linhas {
        game.native_tell(uuid, ordemparanormal_util::op_msg_text(m));
    }
    if consumir {
        game.native_take_items(&item, 1);
    }
    *claimed = true;
}
