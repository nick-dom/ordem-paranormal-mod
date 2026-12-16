package br.com.ordemparanormal.common.weapon;

import br.com.ordemparanormal.common.RpgData;
import br.com.ordemparanormal.common.RpgAttribute;
import br.com.ordemparanormal.common.Skill;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Arma de fogo (Capítulo 3): consome munição compatível, não soma atributo no dano
 * (exceto Arco Composto), usa Pontaria para o ataque.
 */
public class OPGunItem extends Item {
    private final WeaponStats.Stat stat;
    /** Capacidade do carregador (0 = sem recarga, consome munição direto, ex.: arco). */
    private final int magazine;

    public OPGunItem(WeaponStats.Stat stat, Properties props) {
        this(stat, props, 0);
    }

    public OPGunItem(WeaponStats.Stat stat, Properties props, int magazine) {
        super(props);
        this.stat = stat;
        this.magazine = magazine;
    }

    public int magazine() {
        return magazine;
    }

    public WeaponStats.Stat stat() {
        return stat;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return super.isFoil(stack) || !readMods(stack).isEmpty();
    }

    /** Lê as modificações aplicadas (DataComponents.CUSTOM_DATA). */
    public static CompoundTag readMods(ItemStack stack) {
        var custom = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        if (custom == null) return new CompoundTag();
        return custom.copyTag().getCompound("op_mods");
    }

    /** Grava modificações na arma (server-side). */
    public static void writeMods(ItemStack stack, CompoundTag mods) {
        var custom = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        CompoundTag root = custom == null ? new CompoundTag() : custom.copyTag();
        root.put("op_mods", mods);
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                net.minecraft.world.item.component.CustomData.of(root));
    }

    /** Disparo: clique direito. Consome 1 munição, rola Pontaria vs Defesa implícita e dano. */
    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gun = player.getItemInHand(hand);

        if (level instanceof ServerLevel server) {
            RpgData data = RpgData.get(player);
            if (!data.isCreated()) {
                player.displayClientMessage(Component.literal("§cCrie sua ficha primeiro (tecla K)."), true);
                return net.minecraft.world.InteractionResultHolder.fail(gun);
            }

            // Munição: com carregador, consome da munição carregada; senão, do inventário
            CompoundTag mods = readMods(gun);
            if (magazine > 0) {
                int carregador = mods.getInt("carregador");
                if (carregador <= 0) {
                    if (player.getAbilities().instabuild) mods.putInt("carregador", magazine);
                    else {
                        player.displayClientMessage(Component.literal("§cCarregador vazio! §7Pressione §eR§7 para recarregar."), true);
                        server.playSound(null, player.blockPosition(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.6f, 0.6f);
                        return net.minecraft.world.InteractionResultHolder.fail(gun);
                    }
                }
                mods.putInt("carregador", Math.max(0, mods.getInt("carregador") - 1));
                writeMods(gun, mods);
            } else if (!consumeAmmo(player, stat.municao())) {
                player.displayClientMessage(Component.literal("§cSem munição (" + stat.municao() + ")."), true);
                return net.minecraft.world.InteractionResultHolder.fail(gun);
            }

            // Ataque: Pontaria + margem de ameaça das modificações (crítico em 20+margem)
            int bonusAtaque = mods.getInt("certeira") * 2;
            var ataque = data.rollSkill(Skill.PONTARIA, new Random());
            int total = ataque.total() + bonusAtaque + data.consumeAtaqueEspecial();
            int ameaca = 20 + mods.getInt("perigosa") + mods.getInt("mira_laser") * 2;

            // Alvo: mira na entidade mais próxima na linha de visão (simples e funcional)
            LivingEntity target = raycastTarget(player, 40);
            String msg;
            if (target == null) {
                msg = "§7[OP] §e" + player.getName().getString() + "§r dispara e §cerrou§r. (" + total + " no teste)";
                if (ateacerto(total, ameaca)) msg += " §aCRÍTICO!";
            } else {
                int defesa = 12 + (int) (target.getArmorValue() / 2);
                boolean crit = ataque.chosen() >= ameaca;
                boolean hit = crit || total >= defesa || ateacerto(total, ameaca);
                if (hit) {
                    int dano = rollDamage(player, data, mods, crit);
                    target.hurt(server.damageSources().playerAttack(player), dano);
                    msg = "§7[OP] §e" + player.getName().getString() + "§r acerta §c" + target.getName().getString()
                            + "§r: " + (crit ? "§aCRÍTICO §c" : "§c") + dano + " de dano§7 (teste " + total + " vs Defesa " + defesa + ")";
                } else {
                    msg = "§7[OP] §e" + player.getName().getString() + "§r §cerra§r " + target.getName().getString()
                            + "§7 (teste " + total + " vs Defesa " + defesa + ")";
                }
                if (mods.getBoolean("silenciador")) {
                    // Silenciador: sem som de disparo (não alerta mobs)
                } else {
                    server.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8f, 1.4f);
                }
                // Efeito visual: fumaça de cano + partículas de impacto
                Vec3 cano = player.getEyePosition().add(player.getViewVector(1f).scale(1.2));
                server.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE,
                        cano.x, cano.y, cano.z, 6, 0.08, 0.08, 0.08, 0.01);
                if (hit && target != null) {
                    server.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT,
                            target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                            8, 0.25, 0.25, 0.25, 0.1);
                }
            }
            player.displayClientMessage(Component.literal(msg), true); // ActionBar: chat limpo
        }
        return net.minecraft.world.InteractionResultHolder.sidedSuccess(gun, level.isClientSide());
    }

    private boolean ateacerto(int total, int ameaca) {
        return total >= ameaca;
    }

    private int rollDamage(Player player, RpgData data, CompoundTag mods, boolean crit) {
        Random rng = new Random();
        int dadoExtra = mods.getInt("calibre_grosso"); // +1 dado do mesmo tipo
        int dados = stat.diceCount() + dadoExtra + (crit ? stat.diceCount() : 0);
        int dano = DiceRoll(rng, dados, stat.diceSides());
        dano += mods.getInt("cruel") * 2;
        if (stat.somaAtributo()) dano += data.attribute(RpgAttribute.FORCA); // Arco Composto
        dano += data.firearmDamageBonus();
        return dano;
    }

    private static int DiceRoll(Random rng, int count, int sides) {
        int t = 0;
        for (int i = 0; i < count; i++) t += 1 + rng.nextInt(sides);
        return t;
    }

    /**
     * Recarrega (tecla R): transfere munição compatível do inventário para o
     * carregador, com som mecânico e barra de progresso curta na actionbar.
     */
    public void reload(ServerPlayer player, ItemStack gun) {
        if (magazine <= 0 || player.getAbilities().instabuild) return;
        CompoundTag mods = readMods(gun);
        int atual = mods.getInt("carregador");
        int falta = magazine - atual;
        if (falta <= 0) {
            player.displayClientMessage(Component.literal("§7[OP] Carregador já está cheio (" + magazine + ")."), true);
            return;
        }
        int carregadas = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize() && carregadas < falta; i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && s.getItem() instanceof OPAmmoItem ammo && ammo.id().equals(stat.municao())) {
                int pegar = Math.min(falta - carregadas, s.getCount());
                s.shrink(pegar);
                carregadas += pegar;
            }
        }
        if (carregadas <= 0) {
            player.displayClientMessage(Component.literal("§cSem munição compatível (" + stat.municao() + ")."), true);
            return;
        }
        mods.putInt("carregador", atual + carregadas);
        writeMods(gun, mods);
        if (player.level() instanceof net.minecraft.server.level.ServerLevel sl) {
            sl.playSound(null, player.blockPosition(),
                    net.minecraft.sounds.SoundEvents.CROSSBOW_LOADING_END.value(), SoundSource.PLAYERS, 0.8f, 1.2f);
        }
        // Barra de progresso curta na actionbar
        int cheio = (int) Math.round(10.0 * (atual + carregadas) / magazine);
        StringBuilder barra = new StringBuilder("§a");
        for (int i = 0; i < 10; i++) barra.append(i < cheio ? "■" : "§8□");
        player.displayClientMessage(Component.literal(
                "§eRecarregando... §f" + (atual + carregadas) + "/" + magazine + " §7" + barra), true);
    }

    private boolean consumeAmmo(Player player, String municao) {
        if (player.getAbilities().instabuild) return true;
        String ammoId = "op_" + municao;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && s.getItem() instanceof OPAmmoItem ammo && ammo.id().equals(municao)) {
                s.shrink(1);
                return true;
            }
        }
        return false;
    }

    private LivingEntity raycastTarget(Player player, double range) {
        Vec3 from = player.getEyePosition();
        Vec3 dir = player.getViewVector(1.0f);
        AABB box = player.getBoundingBox().expandTowards(dir.scale(range)).inflate(1);
        List<LivingEntity> list = player.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && !e.isAlliedTo(player));
        LivingEntity best = null;
        double bestDot = 0.98;
        for (LivingEntity e : list) {
            Vec3 to = e.getEyePosition().subtract(from);
            double dist = to.length();
            if (dist > range) continue;
            double dot = to.normalize().dot(dir);
            if (dot > bestDot) { bestDot = dot; best = e; }
        }
        return best;
    }

    @SuppressWarnings("unused")
    private static ServerPlayer asServer(Player p) { return (ServerPlayer) p; }
}
