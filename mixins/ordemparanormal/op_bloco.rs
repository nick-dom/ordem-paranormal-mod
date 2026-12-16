// Clique direito em bloco (hook `right_click_block` v1):
// - Pista: roda o teste de Investigação (−5 sem kit, +2 com lupa).
// - Bancada de Modificações: arma na mão principal + mod na offhand.
fn clique_bloco(game: &mut Game, pos: [i32; 3], face: [i32; 3], canceled: &mut bool) {
    use crate::game::ordemparanormal::jogo;

    let bloco = game.native_block(pos);
    if !bloco.starts_with("ordemparanormal:") {
        return;
    }
    let Some(player) = game.native_acting_player() else {
        return;
    };
    let uuid = player.uuid;
    let uuid_str = ordemparanormal_util::op_uuid_de(uuid);
    ordemparanormal_util::op_diretorio();
    jogo::definir_ativo(&uuid_str, &player.name);

    match bloco.as_str() {
        // ----- Pista: teste de Investigação (DT 15) -----
        "ordemparanormal:pista" => {
            let tem_kit = ordemparanormal_util::op_tem_item(game, "ordemparanormal:kit_investigacao");
            let segurando = ordemparanormal_util::op_item_na_mao(game);
            let tem_lupa = segurando == "ordemparanormal:lupa_perito";
            for m in jogo::investigar_pista(&uuid_str, tem_kit, tem_lupa, 15) {
                game.native_tell(uuid, ordemparanormal_util::op_msg_text(&m));
            }
            let _ = jogo::salvar_jogador(&uuid_str);
            *canceled = true;
        }
        // ----- Bancada de Modificações -----
        "ordemparanormal:bancada_modificacoes" => {
            let arma = ordemparanormal_util::op_item_na_mao(game);
            let item_mod = game
                .offhand
                .as_ref()
                .map(|s| s.item.to_string())
                .unwrap_or_default();
            if arma.is_empty() || item_mod.is_empty() {
                return; // deixa o jogo agir (abrir, colocar bloco...)
            }
            let linhas = jogo::aplicar_mod_bancada(&uuid_str, &arma, &item_mod);
            let aplicou = linhas
                .first()
                .map(|m| m.texto.contains("aplicada"))
                .unwrap_or(false);
            for m in &linhas {
                game.native_tell(uuid, ordemparanormal_util::op_msg_text(m));
            }
            if aplicou {
                game.native_take_items(&item_mod, 1);
            }
            let _ = jogo::salvar_jogador(&uuid_str);
            *canceled = true;
        }
        _ => {}
    }
}
