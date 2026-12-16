package br.com.ordemparanormal.common.data;

import br.com.ordemparanormal.common.RpgData;
import br.com.ordemparanormal.common.Dice;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Executor da linguagem de scripts dos rituais (acao_script), regra H.
 * Comandos separados por ';' e cada um com formato comando:args.
 */
public final class RitualExecutor {
    private RitualExecutor() {}

    public static void run(ServerPlayer caster, ServerLevel level, String script) {
        if (script == null || script.isBlank()) return;
        RpgData data = RpgData.get(caster);
        broadcastCirculo(caster, level, script);
        for (String cmd : script.split(";")) {
            String[] p = cmd.trim().split(":");
            if (p.length == 0) continue;
            switch (p[0].toLowerCase(Locale.ROOT)) {
                case "damage_entity" -> {
                    // damage_entity:<NdS>:<ELEMENTO>
                    int[] ds = parseDice(p.length > 1 ? p[1] : "1d6");
                    String elemento = p.length > 2 ? p[2] : "SANGUE";
                    LivingEntity alvo = lookTarget(caster, 16);
                    if (alvo != null) {
                        int dano = Dice.rollExpr(new Random(), ds[0], ds[1], 0);
                        alvo.hurt(level.damageSources().playerAttack(caster), dano);
                        ElementFX.spawn(level, alvo.position(), elemento, 24);
                        caster.sendSystemMessage(Component.literal("§5[OP] Ritual causa §c" + dano
                                + "§5 de dano em " + alvo.getName().getString() + " (" + elemento + ")."));
                    } else {
                        caster.sendSystemMessage(Component.literal("§c[OP] Nenhum alvo no alcance."));
                    }
                }
                case "heal" -> {
                    int[] ds = parseDice(p.length > 1 ? p[1] : "1d8");
                    int cura = Dice.rollExpr(new Random(), ds[0], ds[1], 0);
                    data.setCurrentPv(Math.min(data.pvMax(), data.currentPv() + cura));
                    data.syncVitals(caster); // delta networking
                    caster.sendSystemMessage(Component.literal("§5[OP] Ritual cura §a+" + cura + " PV."));
                }
                case "san_damage" -> {
                    int[] ds = parseDice(p.length > 1 ? p[1] : "1d6");
                    for (var e : nearbyPlayers(caster, 16)) {
                        if (e == caster) continue;
                        applySanDamage(e, Dice.rollExpr(new Random(), ds[0], ds[1], 0));
                    }
                }
                case "effect" -> {
                    // effect:<MOB_EFFECT>:<segundos>:<amplificador>
                    if (p.length > 1) {
                        var effect = net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT
                                .get(net.minecraft.resources.ResourceLocation.tryParse(p[1]));
                        int secs = p.length > 2 ? Integer.parseInt(p[2]) : 30;
                        int amp = p.length > 3 ? Integer.parseInt(p[3]) : 0;
                        if (effect != null) caster.addEffect(new MobEffectInstance(net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect), secs * 20, amp));
                    }
                }
                case "speed" -> caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1));
                case "particles" -> {
                    String elemento = p.length > 1 ? p[1] : "ENERGIA";
                    ElementFX.spawn(level, caster.position(), elemento, 40);
                }
                case "sound" -> {
                    level.playSound(null, caster.blockPosition(),
                            SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 0.7f);
                }
                default -> caster.sendSystemMessage(Component.literal(
                        "§7[OP] acao_script desconhecido: §e" + p[0]));
            }
        }
    }

    /** Dano de SAN (regra O): respeita SAN-imune de cena, RD do Intuitivo e Enlouquecendo. */
    public static void applySanDamage(ServerPlayer target, int amount) {
        RpgData d = RpgData.get(target);
        if (!d.isCreated() || d.sanImmuneScene()) return;
        if (d.trailIs(br.com.ordemparanormal.common.Trail.INTUITIVO)) amount = Math.max(0, amount - 5);
        d.setCurrentSan(Math.max(0, d.currentSan() - amount));
        if (d.currentSan() == 0 && !d.has(br.com.ordemparanormal.common.Condition.ENLOUQUECENDO)) {
            d.addCondition(br.com.ordemparanormal.common.Condition.ENLOUQUECENDO,
                    br.com.ordemparanormal.common.OPConfig.MADNESS_TICKS.get());
            target.sendSystemMessage(Component.literal("§5[OP] §dVocê está ENLOUQUECENDO! 3 rodadas até o colapso."));
        }
        d.syncVitals(target);
    }

    public static int[] parseDice(String expr) {
        try {
            String[] parts = expr.toLowerCase().split("d");
            int count = parts.length > 0 ? Integer.parseInt(parts[0].trim()) : 1;
            int sides = parts.length > 1 ? Integer.parseInt(parts[1].trim()) : 6;
            return new int[]{Math.max(1, count), Math.max(2, sides)};
        } catch (Exception e) {
            return new int[]{1, 6};
        }
    }

    public static LivingEntity lookTarget(ServerPlayer caster, double range) {
        var from = caster.getEyePosition();
        var dir = caster.getViewVector(1f);
        LivingEntity best = null;
        double bestDot = 0.97;
        for (var e : caster.level().getEntitiesOfClass(LivingEntity.class,
                caster.getBoundingBox().expandTowards(dir.scale(range)).inflate(1),
                t -> t != caster && t.isAlive())) {
            var to = e.getEyePosition().subtract(from);
            if (to.length() > range) continue;
            double dot = to.normalize().dot(dir);
            if (dot > bestDot) { bestDot = dot; best = e; }
        }
        return best;
    }

    public static List<ServerPlayer> nearbyPlayers(ServerPlayer center, double range) {
        return center.level().getEntitiesOfClass(ServerPlayer.class,
                center.getBoundingBox().inflate(range), p -> p.isAlive());
    }

    @SuppressWarnings("unused")
    private static void unused(AABB a) {}

    /**
     * Círculo ritualístico: extrai o primeiro elemento do script e envia S2C
     * para todos os jogadores rastreando o nível (30 ticks de renderização).
     */
    private static void broadcastCirculo(ServerPlayer caster, ServerLevel level, String script) {
        String elemento = "ENERGIA";
        for (String cmd : script.split(";")) {
            String[] p = cmd.trim().split(":");
            String ultimo = p[p.length - 1].trim().toUpperCase(java.util.Locale.ROOT);
            if (p.length > 2 && p[0].equalsIgnoreCase("damage_entity")
                    && (ultimo.equals("SANGUE") || ultimo.equals("MORTE") || ultimo.equals("CONHECIMENTO")
                    || ultimo.equals("ENERGIA") || ultimo.equals("MEDO"))) {
                elemento = ultimo;
                break;
            }
            if (p.length == 2 && p[0].equalsIgnoreCase("particles") && !ultimo.isBlank()) {
                elemento = ultimo;
                break;
            }
        }
        var payload = new br.com.ordemparanormal.network.OPNetwork.RitualCirclePayload(
                caster.getX(), caster.getY(), caster.getZ(), elemento);
        for (var sp : level.players()) {
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(sp, payload);
        }
    }
}
