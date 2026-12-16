// Golpe corpo a corpo (hook `attack_entity` v1): somas o FOR da ficha, o
// bônus da arma branca e um 1d4 ao golpe normal do Minecraft.
fn golpe_corpo_a_corpo(
    game: &mut Game,
    entity: i32,
    kind: &str,
    pos: [f64; 3],
    canceled: &mut bool,
) {
    use crate::game::ordemparanormal::{armas, jogo};

    if entity <= 0 || kind == "minecraft:player" || kind.starts_with("minecraft:item") {
        return;
    }
    let Some(player) = game.native_acting_player() else {
        return;
    };
    let uuid = player.uuid;
    let uuid_str = ordemparanormal_util::op_uuid_de(uuid);
    ordemparanormal_util::op_diretorio();
    jogo::definir_ativo(&uuid_str, &player.name);

    let arma = ordemparanormal_util::op_item_na_mao(game);
    // Só entra quando segura algo do mod (arma branca com bônus incluída).
    if !arma.starts_with("ordemparanormal:") {
        return;
    }
    let bonus_arma = armas::bonus_melee(&arma);
    let do_mod = armas::arma_fogo(&arma).is_none()
        && armas::granada(&arma).is_none()
        && armas::mod_de_item(&arma).is_none();
    if bonus_arma == 0 && !do_mod {
        return; // item do mod sem mecânica de golpe: deixa o vanilla agir
    }
    let forca_e_arma = jogo::dano_melee_bonus(&uuid_str, &arma);
    let mut rng = ordemparanormal_util::op_rng();
    let d4 = ordemparanormal_util::op_rolar_dados(&mut rng, 1, 4);
    let extra = (forca_e_arma + d4).max(0) as f32;
    if extra < 1.0 {
        return;
    }
    if ordemparanormal_util::op_dano_mob(game, entity as u32, extra) {
        let _ = game.native_action_bar(
            uuid,
            Text::literal(format!(
                "Golpe forte: +{} de dano (FOR + arma + {} d4)",
                forca_e_arma,
                d4
            )),
        );
    }
}
