package br.com.ordemparanormal.common.invest;

import br.com.ordemparanormal.network.OPNetwork;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Dossiê / Diário de Caso: abre a interface com as pistas descobertas pela
 * equipe (sincronizado via pacote — todos veem as descobertas em tempo real).
 */
public class DossieItem extends Item {

    public DossieItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            OPNetwork.sendToServer(new OPNetwork.RequestJournalPayload());
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
