package br.com.ordemparanormal.common.blocks;

import br.com.ordemparanormal.common.data.MaldicaoLoader;
import br.com.ordemparanormal.common.data.MaldicaoManager;
import br.com.ordemparanormal.common.weapon.OPGunItem;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Bancada Amaldiçoada (Cap. 4 — maldições): clique direito com uma arma do mod
 * a marca como amaldiçoada (uma vez por arma). Armas marcadas ficam com brilho
 * sombrio; a marca tem 10% de chance de transferir uma maldição aleatória ao
 * portador quando a arma acerta (ver CombatEvents via MaldicaoManager).
 */
public class BancadaAmaldicoadaBlock extends Block {
    private static final String KEY = "amaldicoada";

    public BancadaAmaldicoadaBlock(Properties props) {
        super(props);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof net.minecraft.server.level.ServerLevel && player instanceof net.minecraft.server.level.ServerPlayer sp) {
            ItemStack weapon = sp.getMainHandItem();
            if (weapon.isEmpty()
                    || !(weapon.getItem() instanceof OPGunItem)
                    && !(weapon.getItem() instanceof br.com.ordemparanormal.common.weapon.OPMeleeWeaponItem)) {
                sp.sendSystemMessage(Component.literal("§7[OP] Segure uma arma do mod para amaldiçoá-la."));
                return InteractionResult.CONSUME;
            }
            CompoundTag mods = OPGunItem.readMods(weapon);
            if (mods.getBoolean(KEY)) {
                sp.sendSystemMessage(Component.literal("§8[OP] Esta arma já carrega uma marca do Outro Lado."));
                return InteractionResult.CONSUME;
            }
            mods.putBoolean(KEY, true);
            OPGunItem.writeMods(weapon, mods);
            sp.sendSystemMessage(Component.literal("§8[OP] A arma foi §5amaldiçoada§8. Algo a mais veio junto…"));
            level.playSound(null, pos, net.minecraft.sounds.SoundEvents.WITHER_SPAWN,
                    net.minecraft.sounds.SoundSource.BLOCKS, 0.4f, 1.6f);

            // 10% de chance de a maldição "vazar" para quem a forjou
            RandomSource rng = level.getRandom();
            if (rng.nextFloat() < 0.10f && !MaldicaoLoader.MALDICOES.isEmpty()) {
                ResourceLocation id = MaldicaoLoader.MALDICOES.keySet().toArray(ResourceLocation[]::new)[
                        rng.nextInt(MaldicaoLoader.MALDICOES.size())];
                JsonObject m = MaldicaoLoader.MALDICOES.get(id);
                String nome = m != null && m.has("nome") ? m.get("nome").getAsString() : id.getPath();
                MaldicaoManager.aplicar(sp, id.toString());
                sp.sendSystemMessage(Component.literal("§c[OP] A maldição §5" + nome + "§c vazou para você!"));
            }
            return InteractionResult.CONSUME;
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
