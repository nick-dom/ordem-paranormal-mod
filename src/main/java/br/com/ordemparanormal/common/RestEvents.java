package br.com.ordemparanormal.common;

import br.com.ordemparanormal.OrdemParanormal;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;

/**
 * Descanso natural (pedido do usuário): dormir na cama e comer recuperam os
 * recursos do agente, complementando os interlúdios oficiais da v0.2.
 * - Dormir: PV e PE cheios + SAN igual a 2x o Limite de PE.
 * - Comer: +2 PE e +2 SAN por refeição.
 */
@EventBusSubscriber(modid = OrdemParanormal.MODID)
public final class RestEvents {
    private RestEvents() {}

    @SubscribeEvent
    public static void onSleepFinish(SleepFinishedTimeEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        for (var p : level.players()) {
            if (!(p instanceof ServerPlayer sp) || !sp.isSleeping()) continue;
            RpgData d = RpgData.get(sp);
            if (!d.isCreated()) continue;
            int san = Math.min(d.sanMax(), d.currentSan() + 2 * Formulas.limitePe(d.nex()));
            d.setCurrents(d.pvMax(), d.peMax(), san);
            d.applyAndSync(sp);
            sp.sendSystemMessage(Component.literal(
                    "§6[OP]§r Boa noite, agente. PV e PE restaurados, §5+" + (2 * Formulas.limitePe(d.nex())) + " SAN§r."));
        }
    }

    @SubscribeEvent
    public static void onEat(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        ItemStack stack = event.getItem();
        // Qualquer item com valor nutricional conta como refeição
        if (!stack.has(net.minecraft.core.component.DataComponents.FOOD)) return;
        RpgData d = RpgData.get(sp);
        if (!d.isCreated() || d.isMestre()) return;
        d.setCurrentPe(Math.min(d.peMax(), d.currentPe() + 2));
        d.setCurrentSan(Math.min(d.sanMax(), d.currentSan() + 2));
        d.applyAndSync(sp);
    }
}
