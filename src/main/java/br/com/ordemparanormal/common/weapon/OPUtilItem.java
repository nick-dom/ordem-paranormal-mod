package br.com.ordemparanormal.common.weapon;

import br.com.ordemparanormal.common.Dice;
import br.com.ordemparanormal.common.RpgData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Random;

/** Itens utilitários do Capítulo 3 com efeito real no sistema OP. */
public class OPUtilItem extends Item {
    public enum Kind { CICATRIZANTE, BANDAGEM, GRANADA_FRAG, GRANADA_FUMACA, GRANADA_INCENDIARIA, GRANADA_ATORDOAMENTO }

    private final Kind kind;

    public OPUtilItem(Kind kind, Properties props) {
        super(props);
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            RpgData data = RpgData.get(player);
            Random rng = new Random();
            switch (kind) {
                case CICATRIZANTE -> {
                    // Cap. 3: cura 2d8 + 2 PV; Agente de Saúde soma INT (Técnica Medicinal)
                    int cura = Dice.rollExpr(rng, 2, 8, 2);
                    if (data.originIs("agente_de_saude")) cura += data.attribute(br.com.ordemparanormal.common.RpgAttribute.INTELECTO);
                    int antes = data.currentPv();
                    data.setCurrentPv(Math.min(data.pvMax(), antes + cura));
                    player.sendSystemMessage(Component.literal("§7[OP] §a+" + (data.currentPv() - antes) + " PV (Cicatrizante)."));
                    data.applyAndSync((ServerPlayer) player);
                    server.playSound(null, player.blockPosition(), SoundEvents.PLAYER_BREATH, SoundSource.PLAYERS, 1f, 1f);
                    stack.shrink(1);
                }
                case BANDAGEM -> {
                    // Cap. 3: bandagem estanca Sangrando e cura 1d4+1 PV
                    int cura = Dice.rollExpr(rng, 1, 4, 1);
                    int antes = data.currentPv();
                    data.setCurrentPv(Math.min(data.pvMax(), antes + cura));
                    if (data.has(br.com.ordemparanormal.common.Condition.SANGRANDO)) {
                        data.removeCondition(br.com.ordemparanormal.common.Condition.SANGRANDO);
                        player.sendSystemMessage(Component.literal("§7[OP] §aSangramento estancado."));
                    }
                    player.sendSystemMessage(Component.literal("§7[OP] §a+" + (data.currentPv() - antes)
                            + " PV (Bandagem)."));
                    data.applyAndSync((ServerPlayer) player);
                    server.playSound(null, player.blockPosition(), SoundEvents.WOOL_BREAK, SoundSource.PLAYERS, 1f, 1f);
                    stack.shrink(1);
                }
                case GRANADA_FRAG -> {
                    throwGrenade(server, player, 6, 6, 3.0f, false, false);
                    stack.shrink(1);
                }
                case GRANADA_INCENDIARIA -> {
                    throwGrenade(server, player, 4, 6, 2.5f, true, false);
                    stack.shrink(1);
                }
                case GRANADA_ATORDOAMENTO -> {
                    throwGrenade(server, player, 0, 0, 4.0f, false, true);
                    stack.shrink(1);
                }
                case GRANADA_FUMACA -> {
                    // nuvem de fumaça: partículas + cegueira em quem está dentro
                    throwGrenade(server, player, 0, 0, 3.5f, false, false);
                    stack.shrink(1);
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private void throwGrenade(ServerLevel level, Player player, int dice, int sides, float radius, boolean fire, boolean stun) {
        var center = player.getEyePosition().add(player.getViewVector(1f).scale(6));
        var src = level.damageSources().playerAttack(player);
        for (var e : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                player.getBoundingBox().inflate(radius + 4), t -> t != player && t.isAlive())) {
            if (e.position().distanceTo(center) <= radius) {
                if (dice > 0) {
                    e.hurt(src, Dice.rollExpr(new Random(), dice, sides, 0));
                }
                if (fire) e.igniteForSeconds(4);
                if (stun) {
                    e.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.CONFUSION, 200, 1));
                    e.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 200, 2));
                }
            }
        }
        // Fumaça: cegueira em área + partículas
        if (dice == 0 && !stun) {
            for (var e : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                    player.getBoundingBox().inflate(radius), t -> t != player)) {
                e.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.BLINDNESS, 100, 0));
            }
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    center.x, center.y, center.z, 120, radius / 2, radius / 2, radius / 2, 0.02);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1f, 1f);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION,
                center.x, center.y, center.z, 6, 0.5, 0.5, 0.5, 0.1);
    }
}
