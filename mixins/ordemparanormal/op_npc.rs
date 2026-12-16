// Clique direito em entidade (hook `interact_entity` v1): conversa com
// testemunhas/NPCs criadas por /ordem npc criar — fala base + botão de
// interrogar (rola a perícia e revela o segredo se passar).
fn interagir(game: &mut Game, entity: i32, kind: &str, stack: Option<&ItemStack>, claimed: &mut bool) {
    use crate::game::ordemparanormal::jogo;

    if entity <= 0 || entity > u32::MAX as i32 {
        return;
    }
    let Some(npc) = jogo::npc_por_id(entity as u32) else {
        return;
    };
    let _ = kind;
    let _ = stack;
    let Some(player) = game.native_acting_player() else {
        return;
    };
    let uuid_str = ordemparanormal_util::op_uuid_de(player.uuid);
    ordemparanormal_util::op_diretorio();
    jogo::definir_ativo(&uuid_str, &player.name);
    for m in jogo::npc_falar(entity as u32) {
        game.native_tell(player.uuid, ordemparanormal_util::op_msg_text(&m));
    }
    *claimed = true;
}
