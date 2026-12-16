// Logout (hook `player_logged_out` v1): salva a ficha em disco.
fn jogador_saiu(game: &mut Game, player: u128, name: &str) {
    use crate::game::ordemparanormal::jogo;

    let uuid_str = ordemparanormal_util::op_uuid_de(player);
    let _ = jogo::jogador_saiu(&uuid_str);
}
