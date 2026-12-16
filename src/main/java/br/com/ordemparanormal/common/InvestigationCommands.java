package br.com.ordemparanormal.common;

import br.com.ordemparanormal.common.invest.ClueManager;
import br.com.ordemparanormal.common.invest.InvestigationSceneManager;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Handlers dos comandos de investigação do Modo Mestre:
 * /op pista (criar|remover|listar), /op estendido (criar|remover), /op cena.
 */
public final class InvestigationCommands {
    private InvestigationCommands() {}

    /** Permite operador de servidor OU jogador com Modo Mestre ativo. */
    public static boolean mestreOuOp(CommandSourceStack src) {
        if (src.hasPermission(2)) return true;
        try {
            ServerPlayer p = src.getPlayerOrException();
            return RpgData.get(p).isMestre();
        } catch (CommandSyntaxException e) {
            return false;
        }
    }

    private static BlockPos mire(ServerPlayer p) {
        var hit = p.pick(6, 1f, false);
        return hit instanceof BlockHitResult bhr ? bhr.getBlockPos() : null;
    }

    // ---------- Pistas ----------

    public static int criarPista(CommandSourceStack src, CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        BlockPos pos = mire(p);
        if (pos == null) {
            src.sendFailure(Component.literal("Mire em um bloco (6 blocos) para vincular a pista."));
            return 0;
        }
        String pericia = StringArgumentType.getString(ctx, "pericia");
        if (Skill.byName(pericia) == null) {
            src.sendFailure(Component.literal("Perícia inválida (ex.: INVESTIGACAO, PERCEPCAO, OCULTISMO, MEDICINA, TECNOLOGIA, CRIME)."));
            return 0;
        }
        String bruto = StringArgumentType.getString(ctx, "titulo_texto");
        int sep = bruto.indexOf('|');
        if (sep < 0) {
            src.sendFailure(Component.literal("Formato: <titulo> | <texto>"));
            return 0;
        }
        ClueManager.Clue c = new ClueManager.Clue();
        c.id = StringArgumentType.getString(ctx, "id");
        c.pericia = pericia;
        c.dt = IntegerArgumentType.getInteger(ctx, "dt");
        c.oculta = Boolean.parseBoolean(StringArgumentType.getString(ctx, "oculta"));
        c.titulo = bruto.substring(0, sep).trim();
        c.texto = bruto.substring(sep + 1).trim();
        ClueManager.get((net.minecraft.server.level.ServerLevel) p.level()).put(pos, c);
        src.sendSuccess(() -> Component.literal("§9[OP] Pista §e" + c.id + "§9 criada em §f"
                + pos.getX() + "," + pos.getY() + "," + pos.getZ()
                + "§9 (" + pericia + " DT " + c.dt + (c.oculta ? ", §doculta§9" : "") + ")."), false);
        return 1;
    }

    public static int removerPista(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        BlockPos pos = mire(p);
        if (pos == null) {
            src.sendFailure(Component.literal("Mire no bloco com a pista."));
            return 0;
        }
        var m = ClueManager.get((net.minecraft.server.level.ServerLevel) p.level());
        boolean removeu = m.remove(pos) != null;
        removeu |= m.removeExt(pos) != null;
        if (removeu) {
            src.sendSuccess(() -> Component.literal("§9[OP] Pista/teste estendido removido de §f"
                    + pos.getX() + "," + pos.getY() + "," + pos.getZ() + "§9."), false);
            return 1;
        }
        src.sendFailure(Component.literal("Nenhuma pista nesse bloco."));
        return 0;
    }

    public static int listarPistas(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        var m = ClueManager.get((net.minecraft.server.level.ServerLevel) p.level());
        var lista = m.near((net.minecraft.server.level.ServerLevel) p.level(), p.blockPosition(), 64);
        if (lista.isEmpty()) {
            src.sendSuccess(() -> Component.literal("§9[OP] Nenhuma pista num raio de 64 blocos."), false);
            return 0;
        }
        src.sendSuccess(() -> Component.literal("§9[OP] §bPistas próximas:"), false);
        for (var e : lista) {
            var c = e.getValue();
            src.sendSuccess(() -> Component.literal(
                    "  §e" + c.id + " §7(" + c.pericia + " DT " + c.dt + (c.oculta ? " §doculta§7" : "")
                            + (c.descoberta ? " §a✓descoberta" : "") + ") §f"
                            + e.getKey().getX() + "," + e.getKey().getY() + "," + e.getKey().getZ()
                            + " §8- " + c.titulo), false);
        }
        return 1;
    }

    /** Define o requisito de uma pista (opcional): /op pista requisito <id> <requisito_pista_id>. */
    public static int criarEstendido(CommandSourceStack src, CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        BlockPos pos = mire(p);
        if (pos == null) {
            src.sendFailure(Component.literal("Mire em um bloco (6 blocos) para vincular o teste estendido."));
            return 0;
        }
        String pericia = StringArgumentType.getString(ctx, "pericia");
        if (Skill.byName(pericia) == null) {
            src.sendFailure(Component.literal("Perícia inválida."));
            return 0;
        }
        ClueManager.ExtTest t = new ClueManager.ExtTest();
        t.pericia = pericia;
        t.dt = IntegerArgumentType.getInteger(ctx, "dt");
        t.meta = IntegerArgumentType.getInteger(ctx, "sucessos_meta");
        t.textoSucesso = StringArgumentType.getString(ctx, "texto_sucesso");
        ClueManager.get((net.minecraft.server.level.ServerLevel) p.level()).putExt(pos, t);
        src.sendSuccess(() -> Component.literal("§9[OP] Teste Estendido criado em §f"
                + pos.getX() + "," + pos.getY() + "," + pos.getZ()
                + "§9 (" + pericia + " DT " + t.dt + ", meta " + t.meta + " sucessos, 3 falhas = falha total)."), false);
        return 1;
    }

    public static int removerEstendido(CommandSourceStack src) throws CommandSyntaxException {
        return removerPista(src);
    }

    /** Utilitário para leitura de NBT em comandos futuros. */
    private static CompoundTag nada() {
        return new CompoundTag();
    }
}
