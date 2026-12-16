package br.com.ordemparanormal.common.weapon;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Proteções do Capítulo 3: Leve (+5 Defesa, 2 espaços), Pesada (+10 Defesa, 5 espaços,
 * penalidade), Escudo (+2 Defesa, 2 espaços). O bônus de Defesa vale para o sistema OP
 * (combinado com RpgData.defesa quando equipado — ver CombatEvents).
 */
public class ProtecaoItem extends Item {
    public final int bonusDefesa;
    public final int espacos;

    public ProtecaoItem(int bonusDefesa, int espacos, Properties props) {
        super(props);
        this.bonusDefesa = bonusDefesa;
        this.espacos = espacos;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§b+" + bonusDefesa + " Defesa§7 · " + espacos + " espaço(s)").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, ctx, tooltip, flag);
    }
}
