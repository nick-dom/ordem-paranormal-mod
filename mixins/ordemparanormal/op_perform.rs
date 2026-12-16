// Executa /op ... do jogador e responde no chat (API 8).
// Injetado no início de Game::native_perform_command.
fn executar_comando(
    game: &mut Game,
    player: &NativeServerPlayer,
    command: &str,
    ran: &mut bool,
) {
    let primeiro = command.split_whitespace().next().unwrap_or("");
    if primeiro != "op" {
        return;
    }
    let uuid = player.uuid;
    let nome = player.name.clone();
    for linha in crate::game::ordemparanormal::jogo::comando(&nome, command) {
        game.native_tell(uuid, Text::literal(linha));
    }
    *ran = true;
}
