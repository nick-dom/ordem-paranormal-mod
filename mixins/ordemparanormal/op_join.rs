// Login (hook `player_logged_in` v1): carrega a ficha do disco (ou cria a
// padrão) e dá as boas-vindas clicáveis.
fn jogador_entrou(game: &mut Game, player: u128, name: &str) {
    use crate::game::ordemparanormal::jogo;

    ordemparanormal_util::op_diretorio();
    let uuid_str = ordemparanormal_util::op_uuid_de(player);
    jogo::definir_ativo(&uuid_str, name);
    for m in jogo::jogador_entrou(&uuid_str, name) {
        game.native_tell(player, ordemparanormal_util::op_msg_text(&m));
    }
}
