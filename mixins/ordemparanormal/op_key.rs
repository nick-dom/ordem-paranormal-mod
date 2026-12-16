// Teclas no mundo (hook `key` v1):
// - K alterna o HUD de status da ficha.
// - C abre a Ficha Interativa (perícias clicáveis, habilidades, co-op).
// - G arma a Reação Defensiva em ciclo (bloqueio → esquiva), 1,5 s de postura.
fn tecla(game: &mut Game, key: &str, pressed: bool) {
    use crate::game::ordemparanormal::jogo;

    if !pressed {
        return;
    }
    if key == "key.keyboard.k" {
        jogo::hud_alternar();
        return;
    }
    // C e G precisam de um jogador agindo (no mundo, não em menus).
    let Some(p) = game.native_acting_player() else {
        return;
    };
    let uuid = p.uuid;
    let uuid_str = ordemparanormal_util::op_uuid_de(uuid);
    ordemparanormal_util::op_diretorio();
    jogo::definir_ativo(&uuid_str, &p.name);
    if key == "key.keyboard.c" {
        for m in jogo::ficha_interativa(&uuid_str, &p.name) {
            game.native_tell(uuid, ordemparanormal_util::op_msg_text(&m));
        }
    } else if key == "key.keyboard.g" {
        // Ciclo entre as duas reações a cada toque.
        static CICLO: std::sync::atomic::AtomicUsize = std::sync::atomic::AtomicUsize::new(0);
        let i = CICLO.fetch_add(1, std::sync::atomic::Ordering::Relaxed) % 2;
        let tipo = if i == 0 { "bloqueio" } else { "esquiva" };
        for m in jogo::definir_reacao(&uuid_str, tipo) {
            game.native_tell(uuid, ordemparanormal_util::op_msg_text(&m));
        }
    }
}
