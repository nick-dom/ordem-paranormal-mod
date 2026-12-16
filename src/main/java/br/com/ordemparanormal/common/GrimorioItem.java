package br.com.ordemparanormal.common;

import br.com.ordemparanormal.network.OPNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Grimório (regra H — O Outro Lado): abre a interface com todos os rituais
 * carregados via Data Pack (data/<ns>/rituais/*.json). Clique em um ritual
 * conjura ele (gasta PE; livre no Modo Mestre).
 */
public class GrimorioItem extends Item {

    public GrimorioItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            RpgData d = RpgData.get(sp);
            if (!d.isCreated()) {
                sp.sendSystemMessage(Component.literal("§c[OP] Crie sua ficha primeiro (tecla K)."));
                return InteractionResultHolder.fail(stack);
            }
            OPNetwork.sendToPlayer(sp, OPNetwork.buildSyncRituais(d.isMestre()));
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
