package br.com.ordemparanormal.common.invest;

import br.com.ordemparanormal.common.OPConfig;
import br.com.ordemparanormal.network.OPNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Gerenciador da Cena de Investigação (Cap. 4 — regra J):
 * contador de urgência em rodadas (1 rodada = roundTicks), sincronizado
 * com a HUD dos clientes. Falha por 5+ em uma pista consome 1 rodada.
 */
public final class InvestigationSceneManager {
    private InvestigationSceneManager() {}

    private static int ticksLeft = -1;   // -1 = cena inativa
    private static int totalRounds = 0;
    /** Jogadores bloqueados de tentar uma pista específica após falha por 5+. */
    private static final Set<String> locked = new HashSet<>();

    public static boolean ativa() {
        return ticksLeft > 0;
    }

    public static int roundsLeft() {
        if (ticksLeft <= 0) return 0;
        return (ticksLeft + OPConfig.ROUND_TICKS.get() - 1) / OPConfig.ROUND_TICKS.get();
    }

    public static int totalRounds() {
        return totalRounds;
    }

    public static void iniciar(MinecraftServer server, int rodadas) {
        totalRounds = Math.max(1, rodadas);
        ticksLeft = totalRounds * OPConfig.ROUND_TICKS.get();
        locked.clear();
        broadcast(server);
        server.getPlayerList().broadcastSystemMessage(Component.literal(
                "§9[OP] §dCENA DE INVESTIGAÇÃO INICIADA — §e" + totalRounds + " rodadas§d de urgência!"), false);
    }

    public static void encerrar(MinecraftServer server) {
        if (ticksLeft < 0) return;
        ticksLeft = -1;
        totalRounds = 0;
        locked.clear();
        broadcast(server);
        server.getPlayerList().broadcastSystemMessage(Component.literal(
                "§9[OP] §dCena de investigação encerrada."), false);
    }

    /** Consome 1 rodada de urgência (falha por 5+ em pista). */
    public static void consumirRodada(MinecraftServer server) {
        if (!ativa()) return;
        ticksLeft -= OPConfig.ROUND_TICKS.get();
        if (ticksLeft <= 0) {
            ticksLeft = -1;
            broadcast(server);
            server.getPlayerList().broadcastSystemMessage(Component.literal(
                    "§9[OP] §cO tempo da investigação acabou!"), false);
        } else {
            broadcast(server);
            server.getPlayerList().broadcastSystemMessage(Component.literal(
                    "§9[OP] §cFalha crítica! §7-1 rodada de urgência (restam " + roundsLeft() + ")."), false);
        }
    }

    public static void tick(MinecraftServer server) {
        if (!ativa()) return;
        ticksLeft--;
        if (ticksLeft <= 0) {
            ticksLeft = -1;
            broadcast(server);
            server.getPlayerList().broadcastSystemMessage(Component.literal(
                    "§9[OP] §cO tempo da investigação acabou!"), false);
            return;
        }
        // Sincroniza a cada rodada completa
        if (ticksLeft % OPConfig.ROUND_TICKS.get() == 0) broadcast(server);
    }

    public static void lockPlayer(BlockPosRef pos, UUID player) {
        locked.add(pos.key() + "|" + player);
    }

    public static boolean isLocked(BlockPosRef pos, UUID player) {
        return locked.contains(pos.key() + "|" + player);
    }

    private static void broadcast(MinecraftServer server) {
        OPNetwork.SyncInvestigationPayload p = new OPNetwork.SyncInvestigationPayload(ativa(), roundsLeft(), totalRounds);
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            OPNetwork.sendToPlayer(sp, p);
        }
    }

    /** Referência leve de posição para o sistema de bloqueio. */
    public record BlockPosRef(String key) {
        public static BlockPosRef of(net.minecraft.core.BlockPos pos) {
            return new BlockPosRef(pos.getX() + "," + pos.getY() + "," + pos.getZ());
        }
    }
}
