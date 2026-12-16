package br.com.ordemparanormal.common;

import br.com.ordemparanormal.network.OPNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Persistência e sincronização da ficha:
 * - Clone (morte/dimensão): copia o NBT da ficha para o novo jogador.
 * - Login / Respawn / Troca de dimensão: reaplica efeitos e sincroniza com o cliente.
 */
public final class OPEvents {

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        // persistentData não é copiado automaticamente; a ficha sobrevive à morte.
        var originalTag = event.getOriginal().getPersistentData();
        if (originalTag.contains(RpgData.KEY)) {
            event.getEntity().getPersistentData().put(RpgData.KEY, originalTag.getCompound(RpgData.KEY).copy());
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            RpgData.get(player).applyAndSync(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            RpgData data = RpgData.get(player);
            data.restoreAll(); // volta cheio no respawn (ajustável na fase de combate)
            data.applyAndSync(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            RpgData.get(player).applyAndSync(player);
        }
    }
}
