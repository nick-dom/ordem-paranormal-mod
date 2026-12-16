// Executa /ordem ... do jogador e responde no chat (hook `perform_command` v1).
// Intercepta `conjurar` e `invocar` (efeitos no mundo) e delega o resto ao
// motor de dados (comando_msgs), sempre com chat rico (cor/click/hover).
fn executar_comando(
    game: &mut Game,
    player: &NativeServerPlayer,
    command: &str,
    ran: &mut bool,
) {
    use crate::game::native_mobs::NativeSpawn;
    use crate::game::ordemparanormal::jogo;

    let primeiro = command.split_whitespace().next().unwrap_or("");
    if primeiro != "ordem" {
        return;
    }
    ordemparanormal_util::op_diretorio();
    let uuid_str = ordemparanormal_util::op_uuid_de(player.uuid);
    jogo::definir_ativo(&uuid_str, &player.name);

    let parts: Vec<&str> = command.split_whitespace().collect();
    let sub = parts.get(1).copied().unwrap_or("");
    let alvo = parts.get(2).copied();

    // /ordem conjurar <ritual> — cobra PE/Custo do Paranormal e aplica no mundo.
    if sub == "conjurar" {
        let Some(id) = alvo else {
            game.native_tell(
                player.uuid,
                Text::literal("Uso: /ordem conjurar <ritual> — /ordem grimorio abre o menu."),
            );
            *ran = true;
            return;
        };
        let c = jogo::conjurar(&uuid_str, id);
        for m in &c.msgs {
            game.native_tell(player.uuid, ordemparanormal_util::op_msg_text(m));
        }
        ordemparanormal_util::op_aplicar_efeitos(game, player.uuid, &c.efeitos);
        let _ = jogo::salvar_jogador(&uuid_str);
        *ran = true;
        return;
    }

    // /ordem invocar <ameaca> — traz uma ameaça do Outro Lado à frente do jogador.
    if sub == "invocar" {
        let Some(id) = alvo else {
            game.native_tell(
                player.uuid,
                Text::literal(format!(
                    "Uso: /ordem invocar <ameaça>. Conhecidas: {}.",
                    crate::game::ordemparanormal::ameacas::lista_ids().join(", ")
                )),
            );
            *ran = true;
            return;
        };
        let (ameaca, msgs) = jogo::invocar_ameaca(&uuid_str, id);
        for m in &msgs {
            game.native_tell(player.uuid, ordemparanormal_util::op_msg_text(m));
        }
        if let Some(a) = ameaca {
            let pos = ordemparanormal_util::op_pos_frente(game, 4.0);
            let spawn = NativeSpawn {
                name: Some(a.nome.to_string()),
                health: Some(a.pv as f32),
                ..Default::default()
            };
            let dim = game.dim.id().to_string();
            if game.native_spawn_mob(&dim, a.entidade, pos, &spawn).is_none() {
                game.native_tell(
                    player.uuid,
                    Text::literal(
                        "O Outro Lado recusou a invocação aqui (chunk não carregado ou dificuldade pacífica).",
                    ),
                );
            } else {
                ordemparanormal_util::op_som(
                    game,
                    player.uuid,
                    "minecraft:entity.wither.spawn",
                    pos,
                    0.6,
                    1.4,
                );
            }
        }
        let _ = jogo::salvar_jogador(&uuid_str);
        *ran = true;
        return;
    }

    // Demais subcomandos: só chat.
    for m in jogo::comando_msgs(&uuid_str, &player.name, command) {
        game.native_tell(player.uuid, ordemparanormal_util::op_msg_text(&m));
    }
    let _ = jogo::salvar_jogador(&uuid_str);
    *ran = true;
}
