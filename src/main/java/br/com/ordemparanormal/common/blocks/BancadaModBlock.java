package br.com.ordemparanormal.common.blocks;

import br.com.ordemparanormal.common.weapon.OPGunItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Bancada de Modificações (regra F): segura a arma na mão principal e o item de
 * modificação na secundária; clique direito aplica (consome a mod, +1 categoria).
 */
public class BancadaModBlock extends Block {

    public BancadaModBlock(Properties props) {
        super(props);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof net.minecraft.server.level.ServerLevel && player instanceof net.minecraft.server.level.ServerPlayer sp) {
            ItemStack weapon = sp.getMainHandItem();
            ItemStack modItem = sp.getOffhandItem();

            if (weapon.isEmpty() || modItem.isEmpty()) {
                sp.sendSystemMessage(Component.literal("§7[OP] Segure a arma na mão principal e a modificação na secundária."));
                return InteractionResult.CONSUME;
            }
            if (!(weapon.getItem() instanceof OPGunItem) && !(weapon.getItem() instanceof OPGunItem)) {
                if (!(weapon.getItem() instanceof br.com.ordemparanormal.common.weapon.OPMeleeWeaponItem)) {
                    sp.sendSystemMessage(Component.literal("§cO item na mão principal não é uma arma do mod."));
                    return InteractionResult.CONSUME;
                }
            }

            String modId = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(modItem.getItem()).getPath();
            CompoundTag mods = OPGunItem.readMods(weapon);
            String key = switch (modId) {
                case "mod_certeira" -> "certeira";
                case "mod_cruel" -> "cruel";
                case "mod_perigosa" -> "perigosa";
                case "mod_discreta" -> "discreta";
                case "mod_mira_laser" -> "mira_laser";
                case "mod_silenciador" -> "silenciador";
                case "mod_calibre_grosso" -> "calibre_grosso";
                case "mod_reforcada" -> "reforcada";
                default -> null;
            };
            if (key == null) {
                sp.sendSystemMessage(Component.literal("§cIsso não é uma modificação válida."));
                return InteractionResult.CONSUME;
            }
            if (key.equals("silenciador") || key.equals("mira_laser")) {
                if (mods.getBoolean(key)) {
                    sp.sendSystemMessage(Component.literal("§cEsta arma já possui essa modificação."));
                    return InteractionResult.CONSUME;
                }
                mods.putBoolean(key, true);
            } else {
                mods.putInt(key, mods.getInt(key) + 1);
            }
            // Cada modificação aumenta a Categoria do item em +1 (regra do Cap. 3)
            mods.putInt("categoria_extra", mods.getInt("categoria_extra") + 1);
            OPGunItem.writeMods(weapon, mods);
            modItem.shrink(1);
            sp.sendSystemMessage(Component.literal("§a[OP] Modificação aplicada: §e" + key
                    + "§a (categoria do item +1)."));
            return InteractionResult.CONSUME;
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
