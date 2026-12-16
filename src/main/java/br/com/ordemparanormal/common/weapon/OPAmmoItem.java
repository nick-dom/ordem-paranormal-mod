package br.com.ordemparanormal.common.weapon;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Munição do Capítulo 3 (balas leves/pesadas, cartuchos, flechas). */
public class OPAmmoItem extends Item {
    private final String id;
    private final String nome;

    public OPAmmoItem(String id, String nome, Properties props) {
        super(props);
        this.id = id;
        this.nome = nome;
    }

    public String id() {
        return id;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7Munição: " + nome));
        super.appendHoverText(stack, ctx, tooltip, flag);
    }
}
