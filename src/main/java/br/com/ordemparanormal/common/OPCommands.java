package br.com.ordemparanormal.common;

import br.com.ordemparanormal.OrdemParanormal;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Comandos: /op status, /op rolar <pericia> [dt], /op restaurar,
 *           /op nex <valor> (op), /op pp <delta> (op).
 */
public final class OPCommands {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("op");

        root.then(Commands.literal("ficha").executes(ctx -> {
            ctx.getSource().sendSuccess(() -> Component.literal(
                    "§6[Ordem Paranormal]§r Pressione §eK§r para abrir/ver sua ficha. §7(/op poder = tecla R)"), false);
            return 1;
        }));

        root.then(Commands.literal("status").executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            sendStatus(p);
            return 1;
        }));

        root.then(Commands.literal("rolar")
                .then(Commands.argument("pericia", StringArgumentType.word())
                        .executes(ctx -> roll(ctx.getSource(), StringArgumentType.getString(ctx, "pericia"), 0))
                        .then(Commands.argument("dt", IntegerArgumentType.integer(1))
                                .executes(ctx -> roll(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "pericia"),
                                        IntegerArgumentType.getInteger(ctx, "dt"))))));

        root.then(Commands.literal("restaurar").executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            RpgData data = RpgData.get(p);
            data.restoreAll();
            data.applyAndSync(p);
            ctx.getSource().sendSuccess(() -> Component.literal("§6[Ordem Paranormal]§r PV/PE/SAN restaurados (descanso)."), false);
            return 1;
        }));

        root.then(Commands.literal("nex")
                .requires(src -> src.hasPermission(2))
                .then(Commands.argument("valor", IntegerArgumentType.integer(5, 99)).executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    RpgData data = RpgData.get(p);
                    data.setNex(IntegerArgumentType.getInteger(ctx, "valor"));
                    data.applyAndSync(p);
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "§6[Ordem Paranormal]§r NEX alterado para §e" + data.nex() + "%§r (Limite de PE por rodada: "
                                    + Formulas.limitePe(data.nex()) + ")."), false);
                    return 1;
                })));

        root.then(Commands.literal("pp")
                .requires(src -> src.hasPermission(2))
                .then(Commands.argument("delta", IntegerArgumentType.integer(-1000, 1000)).executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    RpgData data = RpgData.get(p);
                    data.addPrestige(IntegerArgumentType.getInteger(ctx, "delta"));
                    data.applyAndSync(p);
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "§6[Ordem Paranormal]§r PP: §e" + data.prestige() + "§r — Patente: §e"
                                    + Formulas.patente(data.prestige()) + "§r."), false);
                    return 1;
                })));

        // ---- Comandos do jogador (Partes 2–4) ----

        // /op poder — ativa o poder de origem (mesma ação da tecla R)
        root.then(Commands.literal("poder").executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            OriginPowers.activate(p);
            return 1;
        }));

        // /op interludio <dormir|alimentar|relaxar|revisar|manutencao> [qualidade]
        root.then(Commands.literal("interludio")
                .then(Commands.argument("acao", StringArgumentType.word())
                        .executes(ctx -> interludio(ctx, 1))
                        .then(Commands.argument("qualidade", IntegerArgumentType.integer(1, 3))
                                .executes(ctx -> interludio(ctx, IntegerArgumentType.getInteger(ctx, "qualidade"))))));

        // /op trilha <id> — escolhe a trilha da classe (exigido a partir de NEX 10%)
        root.then(Commands.literal("trilha")
                .then(Commands.argument("trilha", StringArgumentType.word()).executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    RpgData d = RpgData.get(p);
                    Trail t = Trail.byName(StringArgumentType.getString(ctx, "trilha"));
                    if (t == null || !d.isCreated()) {
                        ctx.getSource().sendFailure(Component.literal(
                                "Trilha inválida. Use ids como aniquilador, infiltrador, conduite..."));
                        return 0;
                    }
                    if (t.clazz != d.clazz()) {
                        ctx.getSource().sendFailure(Component.literal(
                                "§cEssa trilha pertence à classe " + t.clazz.displayName + "."));
                        return 0;
                    }
                    if (d.nex() < 10) {
                        ctx.getSource().sendFailure(Component.literal("§cRequer NEX 10% ou mais."));
                        return 0;
                    }
                    if (!d.trilha().isEmpty()) {
                        ctx.getSource().sendFailure(Component.literal("§cTrilha já escolhida: " + d.trilha()));
                        return 0;
                    }
                    d.setTrilha(t.name().toLowerCase(java.util.Locale.ROOT));
                    d.applyAndSync(p);
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "§6[OP]§r Trilha escolhida: §e" + t.name() + "§7 — " + t.efeito), false);
                    return 1;
                })));

        // /op estabilizar <jogador> — Medicina DT 20 encerra Morrendo (regra O/S)
        root.then(Commands.literal("estabilizar")
                .then(Commands.argument("jogador", EntityArgument.player()).executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    ServerPlayer alvo = EntityArgument.getPlayer(ctx, "jogador");
                    RpgData d = RpgData.get(p);
                    RpgData da = RpgData.get(alvo);
                    if (!da.has(Condition.MORRENDO) && !da.has(Condition.ENLOUQUECENDO)) {
                        ctx.getSource().sendFailure(Component.literal("§cO alvo não está Morrendo/Enlouquecendo."));
                        return 0;
                    }
                    var r = d.rollSkill(Skill.MEDICINA);
                    if (r.total() >= 20) {
                        da.removeCondition(Condition.MORRENDO);
                        da.removeCondition(Condition.INCONSCIENTE);
                        da.removeCondition(Condition.CAIDO);
                        da.setCurrentPv(1);
                        da.applyAndSync(alvo);
                        p.getServer().getPlayerList().getPlayers().forEach(pl -> pl.sendSystemMessage(
                                Component.literal("§a[OP] §e" + p.getName().getString() + "§a estabilizou §e"
                                        + alvo.getName().getString() + "§a (" + r.total() + " vs DT 20).")));
                        return 1;
                    }
                    ctx.getSource().sendFailure(Component.literal(
                            "§cMedicina insuficiente (" + r.total() + " vs DT 20)."));
                    return 0;
                })));

        // /op curar <jogador> — Médico de Campo: 2 PE + Medicina => 2d10+INT
        root.then(Commands.literal("curar")
                .then(Commands.argument("jogador", EntityArgument.player()).executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    ServerPlayer alvo = EntityArgument.getPlayer(ctx, "jogador");
                    RpgData d = RpgData.get(p);
                    if (!d.trailIs(Trail.MEDICO_DE_CAMPO)) {
                        ctx.getSource().sendFailure(Component.literal("§cExige a trilha Médico de Campo."));
                        return 0;
                    }
                    if (!d.trySpendPe(2)) {
                        ctx.getSource().sendFailure(Component.literal("§cPE insuficiente (2)."));
                        return 0;
                    }
                    int cura = Dice.rollExpr(new java.util.Random(), 2, 10, d.attribute(RpgAttribute.INTELECTO));
                    RpgData da = RpgData.get(alvo);
                    da.setCurrentPv(Math.min(da.pvMax(), da.currentPv() + cura));
                    da.applyAndSync(alvo);
                    d.applyAndSync(p);
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "§a[OP] Medicina de Campo: +" + cura + " PV em §e" + alvo.getName().getString() + "§a."), false);
                    return 1;
                })));

        // /op ajuda <jogador> <pericia> — Prestar Ajuda (regra J): DT 10 => +1 (ou +3 Espírito Cívico)
        root.then(Commands.literal("ajuda")
                .then(Commands.argument("jogador", EntityArgument.player())
                        .then(Commands.argument("pericia", StringArgumentType.word()).executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            ServerPlayer alvo = EntityArgument.getPlayer(ctx, "jogador");
                            RpgData d = RpgData.get(p);
                            Skill s = Skill.byName(StringArgumentType.getString(ctx, "pericia"));
                            if (s == null || !d.isCreated() || !RpgData.get(alvo).isCreated()) {
                                ctx.getSource().sendFailure(Component.literal("Perícia/jogador inválido."));
                                return 0;
                            }
                            if (p.position().distanceTo(alvo.position()) > 4) {
                                ctx.getSource().sendFailure(Component.literal("§cAproxime-se (máx. 4 blocos)."));
                                return 0;
                            }
                            var r = d.rollSkill(s);
                            boolean civico = d.originIs("servidor_publico");
                            if (r.total() >= 10) {
                                int bonus = civico ? 3 : 1;
                                RpgData da = RpgData.get(alvo);
                                da.setHelpBonus(bonus);
                                da.applyAndSync(alvo);
                                ctx.getSource().sendSuccess(() -> Component.literal(
                                        "§a[OP] Ajuda bem-sucedida (" + r.total() + " vs DT 10): +" + bonus
                                                + " no próximo teste de " + s.name() + " de §e" + alvo.getName().getString() + "§a."), false);
                                return 1;
                            }
                            ctx.getSource().sendFailure(Component.literal("§cAjuda falhou (" + r.total() + " vs DT 10)."));
                            return 0;
                        }))));

        // /op mestre [on|off] — Modo Mestre: sem custos, todos os rituais, kit completo
        root.then(Commands.literal("mestre")
                .executes(ctx -> mestre(ctx.getSource(), true))
                .then(Commands.literal("on").executes(ctx -> mestre(ctx.getSource(), true)))
                .then(Commands.literal("off").executes(ctx -> mestre(ctx.getSource(), false))));

        // /op invocar <id_criatura> — spawn de ameaça data-driven (regra M / visual)
        root.then(Commands.literal("invocar")
                .requires(InvestigationCommands::mestreOuOp)
                .then(Commands.argument("criatura", StringArgumentType.word())
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            boolean ok = br.com.ordemparanormal.common.ThreatSpawner.spawn(p,
                                    StringArgumentType.getString(ctx, "criatura"));
                            return ok ? 1 : 0;
                        })));

        // ---- Sistema de Investigação e Mistério (Cap. 4) ----

        // /op cena investigacao <rodadas> | /op cena encerrar
        root.then(Commands.literal("cena")
                .requires(InvestigationCommands::mestreOuOp)
                .then(Commands.literal("investigacao")
                        .then(Commands.argument("rodadas", IntegerArgumentType.integer(1, 60)).executes(ctx -> {
                            br.com.ordemparanormal.common.invest.InvestigationSceneManager.iniciar(
                                    ctx.getSource().getServer(), IntegerArgumentType.getInteger(ctx, "rodadas"));
                            return 1;
                        })))
                .then(Commands.literal("encerrar").executes(ctx -> {
                    br.com.ordemparanormal.common.invest.InvestigationSceneManager.encerrar(ctx.getSource().getServer());
                    return 1;
                })));

        // /op pista criar|remover|listar
        root.then(Commands.literal("pista")
                .requires(InvestigationCommands::mestreOuOp)
                .then(Commands.literal("criar")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .then(Commands.argument("pericia", StringArgumentType.word())
                                        .then(Commands.argument("dt", IntegerArgumentType.integer(5, 40))
                                                .then(Commands.argument("oculta", StringArgumentType.word())
                                                        .then(Commands.argument("titulo_texto", StringArgumentType.greedyString())
                                                                .executes(ctx -> InvestigationCommands.criarPista(ctx.getSource(), ctx))))))))
                .then(Commands.literal("remover").executes(ctx -> InvestigationCommands.removerPista(ctx.getSource())))
                .then(Commands.literal("listar").executes(ctx -> InvestigationCommands.listarPistas(ctx.getSource()))));

        // /op estendido criar|remover
        root.then(Commands.literal("estendido")
                .requires(InvestigationCommands::mestreOuOp)
                .then(Commands.literal("criar")
                        .then(Commands.argument("pericia", StringArgumentType.word())
                                .then(Commands.argument("dt", IntegerArgumentType.integer(5, 40))
                                        .then(Commands.argument("sucessos_meta", IntegerArgumentType.integer(1, 10))
                                                .then(Commands.argument("texto_sucesso", StringArgumentType.greedyString())
                                                        .executes(ctx -> InvestigationCommands.criarEstendido(ctx.getSource(), ctx)))))))
                .then(Commands.literal("remover").executes(ctx -> InvestigationCommands.removerEstendido(ctx.getSource()))));

        // /op maldicao <jogador> listar | add <id> | remover <id> — Maldições (Cap. 4)
        root.then(Commands.literal("maldicao")
                .requires(InvestigationCommands::mestreOuOp)
                .then(Commands.argument("jogador", EntityArgument.player())
                        .then(Commands.literal("listar").executes(ctx -> {
                            ServerPlayer alvo = EntityArgument.getPlayer(ctx, "jogador");
                            java.util.List<String> ativas = br.com.ordemparanormal.common.data.MaldicaoManager.listar(alvo);
                            if (ativas.isEmpty()) {
                                ctx.getSource().sendSuccess(() -> Component.literal(
                                        "§5[OP] " + alvo.getName().getString() + " não possui maldições."), false);
                            } else {
                                for (String id : ativas) {
                                    var rl = net.minecraft.resources.ResourceLocation.tryParse(id);
                                    var m = rl == null ? null : br.com.ordemparanormal.common.data.MaldicaoLoader.MALDICOES.get(rl);
                                    String nome = m != null && m.has("nome") ? m.get("nome").getAsString() : id;
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "§5[OP] " + alvo.getName().getString() + ": §c" + nome + " §8(" + id + ")"), false);
                                }
                            }
                            return 1;
                        }))
                        .then(Commands.literal("add")
                                .then(Commands.argument("id", StringArgumentType.string()).executes(ctx -> {
                                    ServerPlayer alvo = EntityArgument.getPlayer(ctx, "jogador");
                                    String id = StringArgumentType.getString(ctx, "id");
                                    var rl = net.minecraft.resources.ResourceLocation.tryParse(
                                            id.contains(":") ? id : "ordemparanormal:" + id);
                                    if (rl == null || !br.com.ordemparanormal.common.data.MaldicaoLoader.MALDICOES.containsKey(rl)) {
                                        ctx.getSource().sendFailure(Component.literal(
                                                "§cMaldição desconhecida: " + id + " §7(/op maldicao <jogador> listar não mostra disponíveis; veja data/ordemparanormal/maldicoes/)"));
                                        return 0;
                                    }
                                    br.com.ordemparanormal.common.data.MaldicaoManager.aplicar(alvo, rl.toString());
                                    var m = br.com.ordemparanormal.common.data.MaldicaoLoader.MALDICOES.get(rl);
                                    String nome = m.has("nome") ? m.get("nome").getAsString() : rl.getPath();
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "§5[OP] Maldição §c" + nome + "§5 aplicada em §e" + alvo.getName().getString() + "§5."), true);
                                    alvo.sendSystemMessage(Component.literal("§5[OP] Você foi amaldiçoado: §c" + nome + "§5."));
                                    return 1;
                                })))
                        .then(Commands.literal("remover")
                                .then(Commands.argument("id", StringArgumentType.string()).executes(ctx -> {
                                    ServerPlayer alvo = EntityArgument.getPlayer(ctx, "jogador");
                                    String id = StringArgumentType.getString(ctx, "id");
                                    boolean ok = br.com.ordemparanormal.common.data.MaldicaoManager.remover(alvo,
                                            id.contains(":") ? id : "ordemparanormal:" + id);
                                    if (ok) {
                                        ctx.getSource().sendSuccess(() -> Component.literal(
                                                "§a[OP] Maldição removida de §e" + alvo.getName().getString() + "§a."), true);
                                    } else {
                                        ctx.getSource().sendFailure(Component.literal("§cJogador não possui essa maldição."));
                                    }
                                    return ok ? 1 : 0;
                                })))));

        event.getDispatcher().register(root);
    }

    private static int mestre(CommandSourceStack source, boolean on) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = source.getPlayerOrException();
        RpgData d = RpgData.get(p);
        d.setMestre(on);
        d.restoreAll();
        d.applyAndSync(p);
        if (on) {
            // Kit do Mestre: um de cada item registrado pelo mod
            br.com.ordemparanormal.common.weapon.OPItems.ITEMS.getEntries()
                    .forEach(e -> p.getInventory().add(new ItemStack(e.get())));
            p.sendSystemMessage(Component.literal(
                    "§6[OP]§r §eMODO MESTRE ATIVADO§r — PE grátis, todos os rituais no Grimório e Kit completo no inventário. §7(/op mestre off para sair)"));
        } else {
            p.sendSystemMessage(Component.literal("§6[OP]§r Modo Mestre desativado."));
        }
        return 1;
    }

    private static int interludio(com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx, int qualidade)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        Interlude.execute(p, StringArgumentType.getString(ctx, "acao"), qualidade);
        RpgData.get(p).applyAndSync(p);
        return 1;
    }

    private static int roll(CommandSourceStack source, String skillName, int dt) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = source.getPlayerOrException();
        RpgData data = RpgData.get(p);
        Skill skill = Skill.byName(skillName);
        if (skill == null || !data.isCreated()) {
            source.sendFailure(Component.literal("Perícia inválida ou ficha não criada."));
            return 0;
        }
        if (skill.trainedOnly && data.skillTraining(skill) == Skill.DESTREINADO) {
            source.sendFailure(Component.literal("§c" + skill.name() + " somente pode ser usada por personagens treinados."));
            return 0;
        }
        var result = data.rollSkill(skill);
        boolean ok = dt <= 0 || result.total() >= dt;
        String outcome = dt <= 0 ? "" : (ok ? " §aSUCESSO" : " §cFALHA");
        String bonusDie = result.bonusDieSides() > 0 ? " + d" + result.bonusDieSides() + "(" + result.bonusDiceValue() + ")" : "";
        source.sendSuccess(() -> Component.literal(
                "§6[OP]§r §e" + skill.name() + "§r " + skill.baseAttribute.abbr + " " + data.attribute(skill.baseAttribute)
                        + " (" + Skill.trainingName(data.skillTraining(skill)) + " +" + result.skillBonus() + ")"
                        + " §7» " + result.rollsString() + " → " + result.chosen()
                        + bonusDie + " §b= " + result.total()
                        + (dt > 0 ? "§7 vs DT " + dt : "") + outcome), false);
        return 1;
    }

    private static void sendStatus(ServerPlayer p) {
        RpgData d = RpgData.get(p);
        if (!d.isCreated()) {
            p.sendSystemMessage(Component.literal("§6[Ordem Paranormal]§r Você ainda não criou sua ficha. Pressione §eK§r."));
            return;
        }
        p.sendSystemMessage(Component.literal("§6===== FICHA DO AGENTE ====="));
        p.sendSystemMessage(Component.literal("§e" + d.origin().nome() + " · " + d.clazz().displayName
                + " · " + Formulas.patente(d.prestige()) + " (NEX " + d.nex() + "%)"));
        p.sendSystemMessage(Component.literal("§cPV§r " + d.currentPv() + "/" + d.pvMax()
                + "  §9PE§r " + d.currentPe() + "/" + d.peMax()
                + "  §5SAN§r " + d.currentSan() + "/" + d.sanMax()
                + "  §fDefesa§r " + d.defesa()));
        StringBuilder attrs = new StringBuilder();
        for (RpgAttribute a : RpgAttribute.values()) {
            if (attrs.length() > 0) attrs.append(", ");
            attrs.append(a.abbr).append(" ").append(d.attribute(a));
        }
        p.sendSystemMessage(Component.literal(attrs.toString() + "  §7Carga: " + d.capacidadeCarga()));
    }
}
