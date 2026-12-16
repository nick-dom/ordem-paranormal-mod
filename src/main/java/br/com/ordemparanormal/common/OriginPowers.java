package br.com.ordemparanormal.common;

import br.com.ordemparanormal.network.OPNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.Random;

/**
 * Poderes de Origem ativos (regra E) — executados no servidor quando o jogador
 * aperta R (payload C2S). Custos e durações conforme a v0.2 (1 vez por cena).
 */
public final class OriginPowers {
    private OriginPowers() {}

    public static void activate(ServerPlayer player) {
        RpgData data = RpgData.get(player);
        if (!data.isCreated()) {
            player.sendSystemMessage(Component.literal("§c[OP] Crie sua ficha primeiro (tecla K)."));
            return;
        }
        String id = data.originId();
        if (id == null || id.isEmpty()) {
            player.sendSystemMessage(Component.literal("§c[OP] Sua origem não possui poder ativo."));
            return;
        }
        if (data.usedThisScene("origin_" + id)) {
            player.sendSystemMessage(Component.literal("§7[OP] Poder de origem já usado nesta cena."));
            return;
        }

        int custo = switch (id) {
            case "academico", "atleta", "investigador", "ti", "trambiqueiro", "universitario" -> 2;
            case "mercenario" -> 2;
            case "teorico_da_conspiracao" -> 3;
            default -> -1; // origem sem poder ativo
        };
        if (custo < 0) {
            player.sendSystemMessage(Component.literal("§7[OP] §e" + originName(data)
                    + "§7 não tem poder ativo (use os poderes de trilha/classe)."));
            return;
        }
        if (!data.trySpendPe(custo)) {
            player.sendSystemMessage(Component.literal("§c[OP] PE insuficiente (custo " + custo + ")."));
            return;
        }

        switch (id) {
            case "academico" -> data.setSkillBuff(5, 0, "INTELECTO", null);          // Saber é Poder
            case "atleta" -> data.setSkillBuff(5, 0, "FORCA_OU_AGILIDADE", null);    // 110%
            case "investigador" -> data.setSkillBuff(5, 0, "INVESTIGACAO", null);    // Faro para Pistas
            case "mercenario" -> {                                                   // Posição de Combate
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1));
                player.sendSystemMessage(Component.literal("§5[OP] Posição de Combate! §bVelocidade II por 3s."));
            }
            case "teorico_da_conspiracao" -> {                                       // Eu Já Sabia
                data.setSanImmuneScene(true);
                player.sendSystemMessage(Component.literal("§5[OP] Eu Já Sabia: §bpróximo dano de SAN da cena é cancelado."));
            }
            case "ti" -> data.setSkillBuff(0, 0, "", "TECNOLOGIA");                  // Motor de Busca
            case "trambiqueiro" -> data.setSkillBuff(0, 0, "", "ENGANACAO");         // Impostor
            case "universitario" -> data.setSkillBuff(0, 6, "", null);               // Empenho (+1d6)
            default -> {
                player.sendSystemMessage(Component.literal("§c[OP] Poder não implementado para esta origem."));
                return;
            }
        }
        data.markUsedScene("origin_" + id);
        data.applyAndSync(player);
        player.sendSystemMessage(Component.literal("§5[OP] Poder de origem ativado §7(-" + custo + " PE)."));
    }

    private static String originName(RpgData data) {
        Origin o = data.origin();
        return o != null ? o.nome() : "?";
    }

    // ================= Menu Radial (tecla V): habilidades de Classe =================

    /**
     * Atalhos rápidos: ataque_especial (Combatente), perito e ecletico (Especialista).
     * Custos oficiais da v0.2, escalando com NEX.
     */
    public static void useAbility(ServerPlayer player, String id) {
        RpgData d = RpgData.get(player);
        if (!d.isCreated()) return;
        int idx = Formulas.nexIndex(d.nex());
        switch (id) {
            case "ataque_especial" -> {
                if (d.clazz() != RpgClass.COMBATENTE) {
                    player.sendSystemMessage(Component.literal("§c[OP] Ataque Especial é da classe Combatente."));
                    return;
                }
                int custo = 2, bonus = 5;
                if (idx >= 10) { custo = 4; bonus = 15; }      // NEX 55%+
                else if (idx >= 4) { custo = 3; bonus = 10; }  // NEX 25%+
                if (!d.trySpendPe(custo)) {
                    player.sendSystemMessage(Component.literal("§c[OP] PE insuficiente (" + custo + ")."));
                    return;
                }
                d.rawTag().putInt("atkEsp", bonus);
                d.syncVitals(player);
                player.displayClientMessage(Component.literal(
                        "§6[OP] §eATAQUE ESPECIAL! §a+" + bonus + "§e no próximo ataque §7(-" + custo + " PE)"), true);
            }
            case "perito" -> {
                if (d.clazz() != RpgClass.ESPECIALISTA) {
                    player.sendSystemMessage(Component.literal("§c[OP] Perito é da classe Especialista."));
                    return;
                }
                if (!d.trySpendPe(2)) {
                    player.sendSystemMessage(Component.literal("§c[OP] PE insuficiente (2)."));
                    return;
                }
                int lados = idx >= 15 ? 12 : (idx >= 10 ? 10 : (idx >= 4 ? 8 : 6)); // 85%/55%/25%
                d.setSkillBuff(0, lados, "", null);
                d.syncVitals(player);
                player.displayClientMessage(Component.literal(
                        "§6[OP] §ePERITO! §b+1d" + lados + "§e na próxima perícia §7(-2 PE)"), true);
            }
            case "ecletico" -> {
                if (d.clazz() != RpgClass.ESPECIALISTA) {
                    player.sendSystemMessage(Component.literal("§c[OP] Eclético é da classe Especialista."));
                    return;
                }
                if (!d.trySpendPe(2)) {
                    player.sendSystemMessage(Component.literal("§c[OP] PE insuficiente (2)."));
                    return;
                }
                d.rawTag().putBoolean("ecletico", true);
                d.syncVitals(player);
                player.displayClientMessage(Component.literal(
                        "§6[OP] §eECLÉTICO! §bPróxima perícia destreinada conta como treinada §7(-2 PE)"), true);
            }
            case "grimorio" -> OPNetwork.sendToPlayer(player, OPNetwork.buildSyncRituais(d.isMestre()));
            default -> player.sendSystemMessage(Component.literal("§c[OP] Habilidade desconhecida: " + id));
        }
    }
}
