// Dano recebido (hook `living_incoming_damage` v1 — estático, sem Game):
// - Jogador: aplica a Reação Defensiva preparada (G) e a regra de
//   Dano Massivo (dano único ≥ 50% dos PV máximos → Fortitude; falha
//   derruba a 0 PV/Morrendo). As mensagens chegam pelo próximo tick.
// - Ameaça invocada: Resistência Paranormal (dano físico comum - VD).
// O mapa entity id → uuid/ficha vem do tick (`registrar_entidade`).
fn dano_recebido(
    entity: i32,
    kind: &str,
    damage_type: &str,
    causing: i32,
    direct: i32,
    amount: &mut f32,
    canceled: &mut bool,
) {
    use crate::game::ordemparanormal::jogo;

    let _ = causing;
    let _ = direct;
    if entity <= 0 {
        return;
    }
    let fisico =
        damage_type == "minecraft:player_attack" || damage_type == "minecraft:arrow" || damage_type == "minecraft:mob_attack";

    // ----- Jogador: reação + dano massivo -----
    if kind == "minecraft:player" {
        if let Some(uuid) = jogo::uuid_da_entidade(entity as u32) {
            // Reação defensiva (Bloqueio/Esquiva) sobre o dano bruto.
            let reduzido = jogo::aplicar_reacao(&uuid, *amount);
            if reduzido < *amount {
                *amount = reduzido;
            }
            // Dano Massivo: só quando o dano aplicável passa da metade dos PV máximos.
            let dano = *amount as i32;
            let (derrubou, _, _) = jogo::dano_massivo_aplicar(&uuid, dano);
            if derrubou {
                // A ficha já está a 0 PV/Morrendo; o golpe nativo é cancelado
                // (a vida do jogador é sincronizada pelo tick seguinte).
                *canceled = true;
            }
        }
        return;
    }

    // ----- Ameaça invocada: reduz dano físico comum conforme o VD -----
    if fisico {
        if let Some((_, vd)) = jogo::ameaca_por_mob(entity as u32) {
            if vd > 0 {
                *amount = (*amount - vd as f32).max(1.0);
            }
        }
    }
}
