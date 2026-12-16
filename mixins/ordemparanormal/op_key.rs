// Tecla no mundo (API client): K alterna o HUD de status da ficha.
// Injetado no início de Game::native_key.
fn tecla(key: &str, pressed: bool) {
    if pressed && key == "key.keyboard.k" {
        crate::game::ordemparanormal::jogo::hud_alternar();
    }
}
