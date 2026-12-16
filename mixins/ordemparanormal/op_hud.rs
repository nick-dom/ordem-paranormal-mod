// HUD de status da ficha no canto superior direito (hook `hud`).
// K alterna; a caixa só aparece em jogo, num canto livre.
fn desenhar_hud(game: &mut Game, batch: &mut HudBatch, corners: &mut Corners) {
    if !crate::game::ordemparanormal::jogo::hud_ligado() || !game.native_playing() {
        return;
    }
    let linhas = crate::game::ordemparanormal::jogo::hud_linhas();
    let largura = linhas
        .iter()
        .map(|l| game.native_text_width(l))
        .fold(0.0_f32, f32::max)
        + 12.0;
    let altura = linhas.len() as f32 * 12.0 + 8.0;
    if !game.native_corner_shown(Corner::TopRight) {
        return;
    }
    let (x, y) = corners.place(Corner::TopRight, largura, altura);
    game.native_fill(batch, [x, y, largura, altura], 0x78000000);
    for (i, linha) in linhas.iter().enumerate() {
        game.native_text(
            batch,
            linha,
            [x + 6.0, y + 4.0 + i as f32 * 12.0],
            0xFFFFFF,
            true,
        );
    }
}
