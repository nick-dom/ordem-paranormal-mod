// Executa ANTES do método nativo. Retornar unit preserva o corpo original.
fn before_break(pos: [i32; 3]) {
    crate::game::ordemparanormal::before_break(pos);
}
