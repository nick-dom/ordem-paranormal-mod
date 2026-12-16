// Executa ANTES do método nativo. Retornar unit preserva o corpo original.
// Alvo na Nightly 2026-11-18: Game::break_block_as_player(pos: [i32; 3]).
fn before_break_as_player(pos: [i32; 3]) {
    crate::game::ordemparanormal::before_break(pos);
}
