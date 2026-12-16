package br.com.ordemparanormal.common;

import br.com.ordemparanormal.common.data.RitualExecutor;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Integração de combate (regras O e P):
 * - Cena de combate inicia com dano recebido/causado.
 * - Dano Massivo: dano >= PV máx/2 → Fortitude DT 15+2 a cada 10 acima; falha = 0 PV + Morrendo.
 * - Morrendo (PV 0): 3 rodadas (360 ticks) para ser estabilizado; senão, morte real.
 * - Sneak attack (Infiltrador) e marcação de Desprevenido.
 */
public final class CombatEvents {
    private CombatEvents() {}

    private static final Map<UUID, Boolean> DYING_HANDLED = new HashMap<>();

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity().level() instanceof net.minecraft.server.level.ServerLevel level)) return;

        // Cena de combate: atacante e vítima entram em cena
        if (event.getEntity() instanceof ServerPlayer victim) {
            Scene.markCombat(victim);
        }
        if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
            Scene.markCombat(attacker);
        }

        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        RpgData data = RpgData.get(player);
        if (!data.isCreated()) return;

        float dano = event.getAmount();

        // Multiplicador de dano de mobs vanilla (config: Survival vs Mesa)
        if (event.getSource().getEntity() instanceof net.minecraft.world.entity.LivingEntity
                && !(event.getSource().getEntity() instanceof ServerPlayer)) {
            double mult = OPConfig.MOB_DAMAGE_MULTIPLIER.get();
            if (mult != 1.0) dano = (float) (dano * mult);
        }

        // Reação Defensiva (tecla G): Bloqueio (melee) ou Esquiva (projétil)
        if (data.reacaoTicks() > 0 && !event.getSource().getEntity().equals(player)) {
            boolean projétil = event.getSource().getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile;
            int reducao = data.consumirReacao(projétil);
            if (reducao > 0) {
                dano = Math.max(0, dano - reducao);
                player.displayClientMessage(Component.literal(
                        "§b[OP] " + (projétil ? "ESQUIVA" : "BLOQUEIO") + "! §7-" + reducao + " de dano (Reação)."), true);
                level.playSound(null, player.blockPosition(),
                        net.minecraft.sounds.SoundEvents.SHIELD_BLOCK, net.minecraft.sounds.SoundSource.PLAYERS, 0.7f, 1.1f);
                event.setAmount(dano);
                if (dano <= 0) {
                    event.setCanceled(true);
                    return;
                }
            }
        }

        // Sneak attack do Infiltrador (ataque furtivo +1d6, escala: +1d6 a cada 20% NEX)
        if (event.getSource().getEntity() instanceof ServerPlayer attacker && !player.equals(attacker)) {
            RpgData aData = RpgData.get(attacker);
            if (aData.trailIs(Trail.INFILTRADOR) && attacker.isCrouching()) {
                int extraDice = 1 + (Formulas.nexIndex(aData.nex()) / 4);
                int extra = Dice.rollExpr(new Random(), extraDice, 6, 0);
                event.setAmount(dano + extra);
                attacker.sendSystemMessage(Component.literal("§5[OP] Ataque Furtivo: §c+" + extra + "§5 dano!"));
            }
        }

        // Dano Massivo (regra P)
        event.setAmount(dano);
        float metade = data.pvMax() / 2f;
        if (dano >= metade && dano < data.currentPv()) {
            int acima = (int) ((dano - metade) / 10);
            int dt = OPConfig.MASSIVE_DAMAGE_FORT_DT.get() + 2 * acima;
            var fort = data.rollSkill(Skill.FORTITUDE, new Random());
            player.sendSystemMessage(Component.literal("§4[OP] DANO MASSIVO! Fortitude "
                    + fort.total() + " vs DT " + dt));
            if (fort.total() < dt) {
                event.setAmount(data.currentPv()); // cai a 0 PV
                player.sendSystemMessage(Component.literal("§4[OP] Falha — você cai a 0 PV e está §4MORRENDO§4."));
            }
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        // NEX automático por derrotar ameaças paranormais (config)
        if (event.getEntity().getPersistentData().contains("op_ameaca")
                && event.getSource().getEntity() instanceof ServerPlayer matador) {
            RpgData dm = RpgData.get(matador);
            if (dm.isCreated() && OPConfig.AUTO_NEX_KILLS.get()) {
                dm.addAutoNexPoint(matador, "ameaça derrotada");
            }
        }

        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        RpgData data = RpgData.get(player);
        if (!data.isCreated()) return;

        // Morrendo: primeira "morte" com ficha → entra no estado, 3 rodadas
        if (!DYING_HANDLED.getOrDefault(player.getUUID(), false)
                && !data.has(Condition.MORRENDO)) {
            event.setCanceled(true);
            data.addCondition(Condition.MORRENDO, OPConfig.DYING_TICKS.get());
            data.setCurrentPv(0);
            data.addCondition(Condition.INCONSCIENTE, -1);
            data.addCondition(Condition.CAIDO, -1);
            player.setHealth(1e-3f);
            DYING_HANDLED.put(player.getUUID(), true);
            player.sendSystemMessage(Component.literal(
                    "§4[OP] Você está MORRENDO! Um aliado pode estabilizar com Medicina DT 20 (§e/op estabilizar§4)."));
            data.applyAndSync(player);
        } else {
            DYING_HANDLED.remove(player.getUUID());
        }
    }

    /** Tick do servidor: cena, condições e auras de ameaça. */
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        Scene.tick(event.getServer());
        var server = event.getServer();
        // Throttling: condições e auras rodam a cada 10 ticks (delta=10 preserva durações reais)
        if (server.getTickCount() % 10 == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                tickConditions(p, 10);
                tickThreatAuras(p);
            }
        }
    }

    private static void tickConditions(ServerPlayer player, int delta) {
        RpgData data = RpgData.get(player);
        if (!data.isCreated()) return;
        data.tickReacao(delta);

        // Machucado automático: PV <= 50% do máximo
        if (data.currentPv() > 0 && data.currentPv() <= data.pvMax() / 2) {
            if (!data.has(Condition.MACHUCADO)) data.addCondition(Condition.MACHUCADO, -1);
        } else if (data.currentPv() > data.pvMax() / 2) {
            data.removeCondition(Condition.MACHUCADO);
        }

        // Sangrando: 1d6 por rodada até Vigor DT 20
        if (data.has(Condition.SANGRANDO)) {
            int ticks = data.conditionTicks(Condition.SANGRANDO);
            if (ticks <= 0) ticks = OPConfig.ROUND_TICKS.get();
            ticks -= delta;
            if (ticks <= 0) {
                var vig = data.rollSkill(Skill.FORTITUDE, new Random());
                int dano = Dice.rollExpr(new Random(), 1, OPConfig.BLEED_DAMAGE_SIDES.get(), 0);
                if (vig.total() >= OPConfig.BLEED_DT.get()) {
                    data.removeCondition(Condition.SANGRANDO);
                    player.sendSystemMessage(Component.literal("§7[OP] Você estanca o §csangramento§7 (Vigor "
                            + vig.total() + " vs DT " + OPConfig.BLEED_DT.get() + ")."));
                } else {
                    data.setCurrentPv(Math.max(0, data.currentPv() - dano));
                    player.sendSystemMessage(Component.literal("§c[OP] Sangramento: -" + dano + " PV (Vigor "
                            + vig.total() + " vs DT " + OPConfig.BLEED_DT.get() + ")."));
                    ticks = OPConfig.ROUND_TICKS.get();
                    // Efeito visual: gotas de sangue
                    if (player.level() instanceof net.minecraft.server.level.ServerLevel sl) {
                        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.DAMAGE_INDICATOR,
                                player.getX(), player.getY() + 1, player.getZ(), 8, 0.3, 0.4, 0.3, 0.1);
                    }
                }
            }
            data.setConditionTicks(Condition.SANGRANDO, ticks);
        }

        // Morrendo: contagem regressiva
        if (data.has(Condition.MORRENDO)) {
            int ticks = data.conditionTicks(Condition.MORRENDO);
            ticks -= delta;
            if (ticks <= 0) {
                data.removeCondition(Condition.MORRENDO);
                data.removeCondition(Condition.INCONSCIENTE);
                DYING_HANDLED.remove(player.getUUID());
                player.sendSystemMessage(Component.literal("§4[OP] O tempo se esgotou…"));
                player.kill(); // morte real
                return;
            } else if (ticks % OPConfig.ROUND_TICKS.get() == 0) {
                player.sendSystemMessage(Component.literal(
                        "§4[OP] MORRENDO — " + (ticks / OPConfig.ROUND_TICKS.get()) + " rodada(s)."));
            }
            data.setConditionTicks(Condition.MORRENDO, ticks);
        }

        // Enlouquecendo: contagem regressiva com pânico (não se aproxima do medo)
        if (data.has(Condition.ENLOUQUECENDO)) {
            int ticks = data.conditionTicks(Condition.ENLOUQUECENDO);
            ticks -= delta;
            if (ticks <= 0) {
                data.removeCondition(Condition.ENLOUQUECENDO);
                RitualExecutor.applySanDamage(player, 0); // apenas sincroniza
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 400, 2));
                player.sendSystemMessage(Component.literal("§5[OP] A mente cede… §d(Perturbado: -2 PRE/INT, +1 PE nas habilidades)"));
                data.addCondition(Condition.PERTURBADO, -1);
            }
            data.setConditionTicks(Condition.ENLOUQUECENDO, ticks);
        }
    }

    /** Presença Perturbadora das ameaças (regra M): aura de dano de SAN por proximidade. */
    private static void tickThreatAuras(ServerPlayer player) {
        RpgData data = RpgData.get(player);
        if (!data.isCreated()) return;
        var level = player.serverLevel();
        for (var e : level.getEntities(player, player.getBoundingBox().inflate(6),
                t -> t.getPersistentData().contains("op_ameaca") && t.isAlive())) {
            var threat = e.getPersistentData().getCompound("op_ameaca");
            int dtVontade = threat.contains("dt_vontade") ? threat.getInt("dt_vontade") : 15;
            int longo = player.getPersistentData().getLong("op_aura_cooldown") > level.getGameTime() ? 1 : 0;
            if (longo == 1) return;
            player.getPersistentData().putLong("op_aura_cooldown", level.getGameTime() + OPConfig.ROUND_TICKS.get());
            var vontade = data.rollSkill(Skill.VONTADE, new Random());
            if (vontade.total() >= dtVontade) {
                player.sendSystemMessage(Component.literal("§5[OP] Você resiste à presença perturbadora (Vontade "
                        + vontade.total() + " vs DT " + dtVontade + ")."));
            } else {
                int[] ds = RitualExecutor.parseDice(threat.getString("dano_sanidade").isEmpty()
                        ? "1d6" : threat.getString("dano_sanidade"));
                int danoSan = Dice.rollExpr(new Random(), ds[0], ds[1], 0);
                RitualExecutor.applySanDamage(player, danoSan);
                player.sendSystemMessage(Component.literal("§5[OP] A presença da criatura fere sua mente: §d-"
                        + danoSan + " SAN§7 (Vontade " + vontade.total() + " vs DT " + dtVontade + ")."));
                level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1f, 1f);
            }
        }
    }
}
