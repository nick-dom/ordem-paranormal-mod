package br.com.ordemparanormal.common.weapon;

import br.com.ordemparanormal.client.ManualScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Manual do Agente — guia de bolso das regras (Capítulos 1 a 4 da v0.2).
 * Clique direito abre a tela de leitura in-game (sem dependência externa).
 */
public class ManualAgenteItem extends Item {

    public ManualAgenteItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            Minecraft.getInstance().setScreen(new ManualScreen());
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7Regras de bolso — clique direito para ler."));
        tooltip.add(Component.literal("§8Adaptação do Ordem Paranormal RPG v0.2."));
    }
}
