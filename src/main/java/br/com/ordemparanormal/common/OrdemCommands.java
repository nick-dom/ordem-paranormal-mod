package br.com.ordemparanormal.common;

import br.com.ordemparanormal.OrdemParanormal;
import br.com.ordemparanormal.common.data.ThreatLoader;
import br.com.ordemparanormal.common.weapon.WeaponStats;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Map;

/**
 * Comandos administrativos do Mestre (regra N): árvore /ordem.
 * Requer permissão de operador (nível 2).
 */
public final class OrdemCommands {

    /** Categoria de patente dos itens sem entrada em WeaponStats (proteções, munições e utilitários). */
    private static final Map<String, Integer> CATEGORIAS_FIXAS = Map.ofEntries(
            Map.entry("protecao_leve", 1), Map.entry("protecao_pesada", 2), Map.entry("escudo_op", 1),
            Map.entry("balas_leves", 1), Map.entry("balas_pesadas", 2),
            Map.entry("cartuchos", 1), Map.entry("flechas", 1),
            Map.entry("cicatrizante", 1),
            Map.entry("granada_fragmentacao", 2), Map.entry("granada_fumaca", 1),
            Map.entry("granada_incendiaria", 2), Map.entry("granada_atordoamento", 1),
            Map.entry("mod_certeira", 1), Map.entry("mod_cruel", 1), Map.entry("mod_perigosa", 1),
            Map.entry("mod_discreta", 1), Map.entry("mod_mira_laser", 1), Map.entry("mod_silenciador", 1),
            Map.entry("mod_calibre_grosso", 1), Map.entry("mod_reforcada", 1));

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("ordem")
                .requires(src -> src.hasPermission(2));

        // /ordem ficha <jogador>
        root.then(Commands.literal("ficha")
                .then(Commands.argument("jogador", EntityArgument.player()).executes(ctx -> {
                    ServerPlayer alvo = EntityArgument.getPlayer(ctx, "jogador");
                    RpgData d = RpgData.get(alvo);
                    if (!d.isCreated()) {
                        ctx.getSource().sendFailure(Component.literal("Ficha não criada."));
                        return 0;
                    }
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "§4[FICHA] §e" + alvo.getName().getString() + "§r — " + d.origin().nome()
                                    + " · " + d.clazz().displayName + " · " + Formulas.patente(d.prestige())
                                    + " (NEX " + d.nex() + "%)"
                                    + (d.trilha().isEmpty() ? "" : " · Trilha: " + d.trilha())), false);
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "§cPV " + d.currentPv() + "/" + d.pvMax() + " §9PE " + d.currentPe() + "/" + d.peMax()
                                    + " §5SAN " + d.currentSan() + "/" + d.sanMax() + " §fDefesa " + d.defesa()), false);
                    ctx.getSource().sendSuccess(() -> Component.literal(String.join(", ", d.skillSummary())), false);
                    return 1;
                })));

        // /ordem nex <jogador> <valor>
        root.then(Commands.literal("nex")
                .then(Commands.argument("jogador", EntityArgument.player())
                        .then(Commands.argument("valor", IntegerArgumentType.integer(5, 99)).executes(ctx -> {
                            ServerPlayer alvo = EntityArgument.getPlayer(ctx, "jogador");
                            RpgData d = RpgData.get(alvo);
                            d.setNex(IntegerArgumentType.getInteger(ctx, "valor"));
                            d.applyAndSync(alvo);
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "§4[OP] NEX de §e" + alvo.getName().getString() + "§r = §e" + d.nex()
                                            + "%§r (LimPE " + Formulas.limitePe(d.nex()) + ")."), false);
                            return 1;
                        }))));

        // /ordem prestigio <jogador> <adicionar|definir> <valor>
        root.then(Commands.literal("prestigio")
                .then(Commands.argument("jogador", EntityArgument.player())
                        .then(Commands.literal("adicionar")
                                .then(Commands.argument("valor", IntegerArgumentType.integer()).executes(ctx -> {
                                    ServerPlayer alvo = EntityArgument.getPlayer(ctx, "jogador");
                                    RpgData d = RpgData.get(alvo);
                                    d.addPrestige(IntegerArgumentType.getInteger(ctx, "valor"));
                                    d.applyAndSync(alvo);
                                    return feedbackPp(ctx.getSource(), alvo, d);
                                })))
                        .then(Commands.literal("definir")
                                .then(Commands.argument("valor", IntegerArgumentType.integer(0)).executes(ctx -> {
                                    ServerPlayer alvo = EntityArgument.getPlayer(ctx, "jogador");
                                    RpgData d = RpgData.get(alvo);
                                    d.addPrestige(IntegerArgumentType.getInteger(ctx, "valor") - d.prestige());
                                    d.applyAndSync(alvo);
                                    return feedbackPp(ctx.getSource(), alvo, d);
                                })))));

        // /ordem cena <combate|investigacao|interludio>
        root.then(Commands.literal("cena")
                .then(Commands.literal("combate").executes(ctx -> {
                    for (ServerPlayer p : ctx.getSource().getServer().getPlayerList().getPlayers()) {
                        Scene.markCombat(p);
                    }
                    ctx.getSource().sendSuccess(() -> Component.literal("§4[OP] §cCENA DE COMBATE iniciada."), true);
                    return 1;
                }))
                .then(Commands.literal("investigacao").executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "§4[OP] §9CENA DE INVESTIGAÇÃO — configure pistas com /ordem pista."), true);
                    return 1;
                }))
                .then(Commands.literal("interludio").executes(ctx -> {
                    for (ServerPlayer p : ctx.getSource().getServer().getPlayerList().getPlayers()) {
                        RpgData d = RpgData.get(p);
                        d.clearSceneBuffs();
                        d.resetMissionItems();
                        d.applyAndSync(p);
                    }
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "§4[OP] §aINTERLÚDIO — cenas encerradas, poderes 1/cena liberados e itens por missão zerados."), true);
                    return 1;
                })));

        // /ordem pista <pericia> <dt> <texto...> — configura o Bloco de Pista mirado
        root.then(Commands.literal("pista")
                .then(Commands.argument("pericia", StringArgumentType.word())
                        .then(Commands.argument("dt", IntegerArgumentType.integer(5, 40))
                                .then(Commands.argument("texto", StringArgumentType.greedyString()).executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    var hit = p.pick(6, 1f, false);
                                    if (hit instanceof net.minecraft.world.phys.BlockHitResult bhr
                                            && p.level().getBlockEntity(bhr.getBlockPos())
                                            instanceof br.com.ordemparanormal.common.blocks.PistaBlockEntity be) {
                                        CompoundTag c = new CompoundTag();
                                        c.putString("skill", StringArgumentType.getString(ctx, "pericia"));
                                        c.putInt("dt", IntegerArgumentType.getInteger(ctx, "dt"));
                                        c.putString("texto", StringArgumentType.getString(ctx, "texto"));
                                        be.setCfg(c);
                                        ctx.getSource().sendSuccess(() -> Component.literal("§4[OP] Pista configurada."), false);
                                        return 1;
                                    }
                                    ctx.getSource().sendFailure(Component.literal("Mire no Bloco de Pista (a 6 blocos)."));
                                    return 0;
                                })))));

        // /ordem ameaca <id> — aplica o template data-driven na entidade viva mirada
        root.then(Commands.literal("ameaca")
                .then(Commands.argument("id", StringArgumentType.word()).executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    var alvo = getLookedEntity(p);
                    String bruto = StringArgumentType.getString(ctx, "id");
                    ResourceLocation rl = ResourceLocation.tryParse(bruto.contains(":")
                            ? bruto : OrdemParanormal.MODID + ":" + bruto);
                    var cfg = rl == null ? null : ThreatLoader.AMEACAS.get(rl);
                    if (alvo == null || cfg == null) {
                        ctx.getSource().sendFailure(Component.literal(
                                "Mire numa entidade com uma ameaça carregada (data/<ns>/ameacas/" + bruto + ".json)."));
                        return 0;
                    }
                    CompoundTag t = new CompoundTag();
                    if (cfg.has("presenca_perturbadora")) {
                        var pp = cfg.getAsJsonObject("presenca_perturbadora");
                        t.putInt("dt_vontade", pp.get("dt_vontade").getAsInt());
                        t.putString("dano_sanidade",
                                pp.has("dano_sanidade") ? pp.get("dano_sanidade").getAsString() : "1d6");
                    }
                    t.putBoolean("enigma_de_medo",
                            cfg.has("enigma_de_medo") && cfg.get("enigma_de_medo").getAsBoolean());
                    t.putString("elemento", cfg.get("elemento").getAsString());
                    alvo.getPersistentData().put("op_ameaca", t);
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "§4[OP] Ameaça §e" + rl.getPath() + "§4 aplicada (elemento " + t.getString("elemento") + ")."), false);
                    return 1;
                })));

        event.getDispatcher().register(root);

        // /bau <item|resetar> — requisição de equipamentos (regra G, limites por Patente)
        LiteralArgumentBuilder<CommandSourceStack> bau = Commands.literal("bau");
        bau.then(Commands.literal("resetar").executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            RpgData.get(p).resetMissionItems();
            ctx.getSource().sendSuccess(() -> Component.literal("§4[OP] Itens por missão zerados."), false);
            return 1;
        }));
        bau.then(Commands.argument("item", StringArgumentType.word()).executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            String id = StringArgumentType.getString(ctx, "item");
            Item item = categoriaItem(id);
            if (item == null) {
                ctx.getSource().sendFailure(Component.literal("Item desconhecido no Baú da Ordem."));
                return 0;
            }
            int cat = categoriaDe(id);
            RpgData d = RpgData.get(p);
            int pp = d.prestige();
            int lim1 = 2, lim2 = 0, lim3 = 0;
            if (pp >= 20) { lim1 = 3; lim2 = 1; }
            if (pp >= 50) { lim2 = 2; lim3 = 1; }
            if (pp >= 100) { lim2 = 3; lim3 = 2; }
            if (pp >= 200) { lim3 = 3; }
            if (d.trailIs(Trail.NEGOCIADOR)) lim3 += 1;
            int usado = d.requisitedCount(cat);
            int limite = switch (cat) { case 2 -> lim2; case 3 -> lim3; default -> lim1; };
            if (usado >= limite) {
                ctx.getSource().sendFailure(Component.literal(
                        "§cLimite de itens Cat " + cat + " atingido (" + usado + "/" + limite
                                + ") — Patente: " + Formulas.patente(pp) + "."));
                return 0;
            }
            d.addRequisited(cat, 1);
            p.getInventory().add(new ItemStack(item));
            ctx.getSource().sendSuccess(() -> Component.literal(
                    "§4[OP] Requisitado: §e" + id + "§7 (Cat " + cat + ": " + (usado + 1) + "/" + limite + ")."), false);
            return 1;
        }));
        event.getDispatcher().register(bau);
    }

    private static int feedbackPp(CommandSourceStack src, ServerPlayer alvo, RpgData d) {
        src.sendSuccess(() -> Component.literal("§4[OP] PP de §e" + alvo.getName().getString()
                + "§r = §e" + d.prestige() + "§r — Patente: §e" + Formulas.patente(d.prestige())), false);
        return 1;
    }

    private static Item categoriaItem(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(OrdemParanormal.MODID + ":" + id);
        Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(rl);
        return item == null || net.minecraft.world.item.Items.AIR.equals(item)
                || CATEGORIAS_FIXAS.get(id) == null && WeaponStats.get(id) == null ? null : item;
    }

    private static int categoriaDe(String id) {
        Integer fixa = CATEGORIAS_FIXAS.get(id);
        if (fixa != null) return fixa;
        WeaponStats.Stat s = WeaponStats.get(id);
        return s == null ? 1 : s.categoria();
    }

    private static net.minecraft.world.entity.Entity getLookedEntity(ServerPlayer p) {
        var hit = p.pick(16, 1f, false);
        return p.level().getEntities(p, p.getBoundingBox().inflate(16),
                        e -> e.isAlive() && e.position().distanceTo(hit.getLocation()) < 2.5)
                .stream().findFirst().orElse(null);
    }
}
