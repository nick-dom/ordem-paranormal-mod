// HUD de status da ficha no canto superior direito (hook `hud`).
// K alterna; a caixa só aparece em jogo, num canto livre.
fn desenhar_hud(game: &mut Game, batch: &mut HudBatch, corners: &mut Corners) {
    if !crate::game::ordemparanormal::jogo::hud_ligado() || !game.native_playing() {
        return;
    }
    let mut linhas = crate::game::ordemparanormal::jogo::hud_linhas();
    // v1.0: carga atual/máx, munição da arma equipada e cena/membrana.
    {
        use crate::game::ordemparanormal::{armas, jogo};
        let held = game
            .inventory
            .get(game.selected)
            .and_then(|s| s.as_ref())
            .map(|s| s.item.to_string())
            .unwrap_or_default();
        let usados: u32 = game
            .native_carried_items()
            .iter()
            .map(|(_, q)| *q)
            .sum();
        let (uuid_str, _) = jogo::jogador_ativo().unwrap_or_default();
        let max = jogo::carga_max_de(&uuid_str).unwrap_or(10);
        linhas.push(format!("Carga {}/{}", usados, max));
        if let Some(arma) = armas::arma_fogo(&held) {
            let municao = format!("ordemparanormal:{}", arma.municao);
            linhas.push(format!("{}: {} munição", arma.nome, game.native_count_items(&municao)));
        }
        let cena = jogo::cena_atual();
        if !cena.is_empty() && cena != "fim" {
            linhas.push(format!("Cena: {} | Membrana: {}", cena, jogo::membrana_atual()));
        }
        if let Some(uuid_str) = jogo::jogador_ativo().map(|(u, _)| u) {
            let e = jogo::estado_publico(&uuid_str);
            if e.morrendo > 0 {
                linhas.push(format!("MORRENDO: {}s", e.morrendo));
            } else if e.enlouquecendo > 0 {
                linhas.push(format!("ENLOUQUECENDO: {}s", e.enlouquecendo));
            } else if !e.reacao.is_empty() {
                linhas.push(format!("Reação: {}", e.reacao));
            }
        }
    }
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
