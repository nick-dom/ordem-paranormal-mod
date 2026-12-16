package br.com.ordemparanormal.common;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Ações de Interlúdio (regra K — Capítulo 4): escolhidas ao interagir com cama ou
 * fogueira (ou via comando). Dormir/Relaxar recuperam valores proporcionais ao
 * Limite de PE por rodada (qualidade do abrigo multiplicadora).
 */
public final class Interlude {
    private Interlude() {}

    public static void execute(ServerPlayer player, String acao, int qualidade) {
        RpgData d = RpgData.get(player);
        if (!d.isCreated()) return;
        int limPE = Formulas.limitePe(d.nex());
        int ganho = Math.max(1, (int) (limPE * qualidade));
        switch (acao) {
            case "dormir" -> {
                d.setCurrentPv(Math.min(d.pvMax(), d.currentPv() + ganho));
                d.setCurrentPe(Math.min(d.peMax(), d.currentPe() + ganho));
                player.sendSystemMessage(Component.literal("§7[OP] §aDormir: +" + ganho + " PV e PE (limite de PE x" + qualidade + ")."));
            }
            case "alimentar" -> {
                d.setSkillBuff(2, 0, "", null); // +2 no próximo teste (bônus de refeição, simplificado)
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
                player.sendSystemMessage(Component.literal("§7[OP] §aRefeição: +2 no próximo teste físico e regeneração."));
            }
            case "relaxar" -> {
                d.setCurrentSan(Math.min(d.sanMax(), d.currentSan() + ganho));
                player.sendSystemMessage(Component.literal("§7[OP] §dRelaxar: +" + ganho + " SAN."));
            }
            case "revisar" -> {
                d.setSkillBuff(5, 0, "INTELECTO", null);
                player.sendSystemMessage(Component.literal("§7[OP] §aRevisar Caso: +5 no próximo teste de investigação/INT."));
            }
            case "manutencao" -> {
                var held = player.getMainHandItem();
                if (held.isDamageableItem()) {
                    held.setDamageValue(0);
                    player.sendSystemMessage(Component.literal("§7[OP] §aManutenção: item reparado."));
                } else {
                    player.sendSystemMessage(Component.literal("§7[OP] Segure o item a reparar na mão principal."));
                }
            }
            case "cena" -> {
                d.clearSceneBuffs();
                d.removeCondition(Condition.DESPREVENIDO);
                d.removeCondition(Condition.CAIDO);
                d.applyAndSync(player);
                player.sendSystemMessage(Component.literal("§7[OP] Nova cena — habilidades 1/cena reativadas."));
            }
            default -> player.sendSystemMessage(Component.literal("§c[OP] Ação de interlúdio inválida."));
        }
        d.applyAndSync(player);
    }
}
