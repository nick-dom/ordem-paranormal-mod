package br.com.ordemparanormal.common;

import br.com.ordemparanormal.OrdemParanormal;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Gerenciador de Cena (Capítulo 4) — regra K.
 * Cena de combate inicia quando um jogador causa/sofre dano; encerra após
 * SCENE_END_TICKS fora de combate (padrão 300 ticks = 15s). Habilidades
 * "1/cena" (buffs e usos) são limpas no fim da cena.
 */
public final class Scene {
    private Scene() {}

    private static final Map<UUID, Long> LAST_COMBAT = new HashMap<>();
    private static final Map<UUID, Boolean> IN_COMBAT = new HashMap<>();

    public static boolean inCombat(ServerPlayer p) {
        return IN_COMBAT.getOrDefault(p.getUUID(), false);
    }

    public static void markCombat(ServerPlayer p) {
        LAST_COMBAT.put(p.getUUID(), p.serverLevel().getGameTime());
        if (!IN_COMBAT.getOrDefault(p.getUUID(), false)) {
            IN_COMBAT.put(p.getUUID(), true);
        }
    }

    /** Chamado a cada tick do servidor. */
    public static void tick(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        var it = IN_COMBAT.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            Long last = LAST_COMBAT.get(e.getKey());
            if (last != null && now - last > OPConfig.SCENE_END_TICKS.get()) {
                it.remove();
                ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
                if (p != null) endScene(p);
            }
        }
    }

    /** Fim de cena: limpa buffs e usos por cena. */
    public static void endScene(ServerPlayer p) {
        RpgData d = RpgData.get(p);
        d.clearSceneBuffs();
        d.applyAndSync(p);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, path);
    }
}
