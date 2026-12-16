// Efeitos dos itens do mod no botão direito (API 13): bandagem e cicatrizante
// curam a vida do Minecraft, frascos elementais dão PE de RPG, manual e
// grimório mostram a ficha. Injetado no início de Game::native_use_item.
fn usar_item(game: &mut Game, stack: &ItemStack, claimed: &mut bool) {
    let item = stack.item.to_string();
    if !item.starts_with("ordemparanormal:") {
        return;
    }
    let Some(player) = game.native_acting_player() else {
        return;
    };
    let (consumir, curar, linhas) = crate::game::ordemparanormal::jogo::usar_item(
        &player.name,
        &item,
        player.health,
        20.0,
    );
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
    for linha in linhas {
        game.native_tell(player.uuid, Text::literal(linha));
    }
    if consumir {
        game.native_take_items(&item, 1);
    }
    *claimed = true;
}
