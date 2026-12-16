package br.com.ordemparanormal.common.weapon;

import br.com.ordemparanormal.common.Dice;
import br.com.ordemparanormal.common.RpgAttribute;
import net.minecraft.nbt.CompoundTag;
import br.com.ordemparanormal.common.RpgData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;

import java.util.Random;

/**
 * Arma corpo a corpo (Capítulo 3): dano da arma + FOR (+ Mão Pesada, + Cruel).
 * O dano extra do RPG é aplicado em hurtEnemy como dano adicional verdadeiro.
 */
public class OPMeleeWeaponItem extends SwordItem {
    private final WeaponStats.Stat stat;

    public OPMeleeWeaponItem(WeaponStats.Stat stat, Properties props) {
        super(tierFor(stat), props);
        this.stat = stat;
    }

    public WeaponStats.Stat stat() {
        return stat;
    }

    private static Tier tierFor(WeaponStats.Stat s) {
        return switch (s.categoria()) {
            case 4, 3 -> Tiers.NETHERITE;
            case 2 -> Tiers.DIAMOND;
            case 1 -> Tiers.IRON;
            default -> Tiers.STONE;
        };
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean ok = super.hurtEnemy(stack, target, attacker);
        if (attacker.level() instanceof ServerLevel server && attacker instanceof Player player) {
            RpgData data = RpgData.get(player);
            if (data.isCreated()) {
                java.util.Random rng = new Random();
                int dano = Dice.rollExpr(rng, stat.diceCount(), stat.diceSides(), 0);
                dano += data.attribute(RpgAttribute.FORCA);
                dano += data.meleeDamageBonus();
                CompoundTag mods = OPGunItem.readMods(stack);
                dano += mods.getInt("cruel") * 2;
                dano += data.consumeAtaqueEspecial(); // Ataque Especial (menu radial)
                if (dano > stat.diceCount()) {
                    // dano "verdadeiro" do sistema OP (parcialmente embutido no vanilla)
                    float extra = Math.max(0, dano - stat.diceCount() - 2);
                    if (extra > 0) {
                        target.hurt(server.damageSources().playerAttack(player), extra);
                    }
                    // Efeito visual: faíscas de impacto no golpe
                    server.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT,
                            target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                            10, 0.3, 0.3, 0.3, 0.15);
                }
            }
        }
        return ok;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.literal(stack.getItem().toString().contains("ordemparanormal") ? super.getName(stack).getString() : super.getName(stack).getString());
    }
}
