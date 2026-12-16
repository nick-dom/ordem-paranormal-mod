package br.com.ordemparanormal.common.invest;

import br.com.ordemparanormal.OrdemParanormal;
import br.com.ordemparanormal.common.weapon.OPItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Eventos do sistema de investigação: tick (cena + lanterna) e clique direito em pistas. */
@EventBusSubscriber(modid = OrdemParanormal.MODID)
public final class InvestigationEvents {
    private InvestigationEvents() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        InvestigationSceneManager.tick(event.getServer());
        // Throttling: lanterna UV consultada a cada 10 ticks
        if (event.getServer().getTickCount() % 10 != 0) return;
        for (ServerPlayer p : event.getServer().getPlayerList().getPlayers()) {
            boolean lanterna = p.getMainHandItem().is(OPItems.LANTERNA_UV.get())
                    || p.getOffhandItem().is(OPItems.LANTERNA_UV.get());
            if (lanterna && p.level() instanceof ServerLevel sl) {
                ClueManager.get(sl).tickLantern(sl, p);
            }
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        BlockPos pos = event.getPos();
        ClueManager m = ClueManager.get(level);
        ClueManager.Clue clue = m.at(pos);
        if (clue != null) {
            m.attemptClue(p, level, pos, clue);
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }
        ClueManager.ExtTest t = m.extAt(pos);
        if (t != null) {
            m.attemptExt(p, level, pos, t);
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }
}
