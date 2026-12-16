package br.com.ordemparanormal.network;

import br.com.ordemparanormal.OrdemParanormal;
import com.google.gson.JsonObject;
import br.com.ordemparanormal.common.RpgData;
import br.com.ordemparanormal.common.RpgAttribute;
import br.com.ordemparanormal.common.Origin;
import br.com.ordemparanormal.common.RpgClass;
import br.com.ordemparanormal.common.Skill;
import br.com.ordemparanormal.common.Formulas;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Camada de rede: sincroniza a ficha (S2C) e recebe criação de ficha / gasto de PE (C2S).
 * Protocolo "1".
 */
public final class OPNetwork {
    private OPNetwork() {}

    // ================= Payload S2C: ficha completa =================
    public record SyncRpgDataPayload(CompoundTag tag) implements CustomPacketPayload {
        public static final Type<SyncRpgDataPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, "sync_rpg_data"));
        public static final StreamCodec<FriendlyByteBuf, SyncRpgDataPayload> STREAM_CODEC =
                CustomPacketPayload.codec(SyncRpgDataPayload::write, SyncRpgDataPayload::new);

        private void write(FriendlyByteBuf buf) {
            buf.writeNbt(tag);
        }

        private SyncRpgDataPayload(FriendlyByteBuf buf) {
            this(buf.readNbt());
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ================= Payload C2S: criação da ficha =================
    public record UpdateFichaPayload(CompoundTag tag) implements CustomPacketPayload {
        public static final Type<UpdateFichaPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, "update_ficha"));
        public static final StreamCodec<FriendlyByteBuf, UpdateFichaPayload> STREAM_CODEC =
                CustomPacketPayload.codec(UpdateFichaPayload::write, UpdateFichaPayload::new);

        private void write(FriendlyByteBuf buf) {
            buf.writeNbt(tag);
        }

        private UpdateFichaPayload(FriendlyByteBuf buf) {
            this(buf.readNbt());
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ================= Payload C2S: gasto de PE =================
    public record SpendPePayload(int amount) implements CustomPacketPayload {
        public static final Type<SpendPePayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, "spend_pe"));
        public static final StreamCodec<FriendlyByteBuf, SpendPePayload> STREAM_CODEC =
                CustomPacketPayload.codec(SpendPePayload::write, SpendPePayload::new);

        private void write(FriendlyByteBuf buf) {
            buf.writeVarInt(amount);
        }

        private SpendPePayload(FriendlyByteBuf buf) {
            this(buf.readVarInt());
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ================= Payload C2S: uso do poder de origem (tecla R) =================
    public record UsePowerPayload() implements CustomPacketPayload {
        public static final Type<UsePowerPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, "use_power"));
        public static final StreamCodec<FriendlyByteBuf, UsePowerPayload> STREAM_CODEC =
                CustomPacketPayload.codec(UsePowerPayload::write, UsePowerPayload::new);

        private void write(FriendlyByteBuf buf) {}

        private UsePowerPayload(FriendlyByteBuf buf) {
            this();
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ================= Payload S2C: lista de rituais para o Grimório =================
    public record SyncRituaisPayload(CompoundTag tag) implements CustomPacketPayload {
        public static final Type<SyncRituaisPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, "sync_rituais"));
        public static final StreamCodec<FriendlyByteBuf, SyncRituaisPayload> STREAM_CODEC =
                CustomPacketPayload.codec(SyncRituaisPayload::write, SyncRituaisPayload::new);

        private void write(FriendlyByteBuf buf) {
            buf.writeNbt(tag);
        }

        private SyncRituaisPayload(FriendlyByteBuf buf) {
            this(buf.readNbt());
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ================= Payload C2S: conjurar ritual pelo Grimório =================
    public record CastRitualPayload(String id) implements CustomPacketPayload {
        public static final Type<CastRitualPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, "cast_ritual"));
        public static final StreamCodec<FriendlyByteBuf, CastRitualPayload> STREAM_CODEC =
                CustomPacketPayload.codec(CastRitualPayload::write, CastRitualPayload::new);

        private void write(FriendlyByteBuf buf) {
            buf.writeUtf(id, 256);
        }

        private CastRitualPayload(FriendlyByteBuf buf) {
            this(buf.readUtf(256));
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Monta o pacote com todos os rituais carregados (Grimório). */
    public static SyncRituaisPayload buildSyncRituais(boolean mestre) {
        CompoundTag root = new CompoundTag();
        root.putBoolean("mestre", mestre);
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (var e : br.com.ordemparanormal.common.data.RitualLoader.RITUAIS.entrySet()) {
            JsonObject r = e.getValue();
            CompoundTag t = new CompoundTag();
            t.putString("id", e.getKey().toString());
            t.putString("nome", r.has("nome") ? r.get("nome").getAsString() : e.getKey().getPath());
            t.putString("elemento", r.has("elemento") ? r.get("elemento").getAsString() : "ENERGIA");
            t.putInt("custo", r.has("custo_pe") ? r.get("custo_pe").getAsInt() : 1);
            t.putString("script", r.has("acao_script") ? r.get("acao_script").getAsString() : "");
            list.add(t);
        }
        root.put("rituais", list);

        // Ameaças para a aba de invocação do Grimório (regra M)
        net.minecraft.nbt.ListTag ameacas = new net.minecraft.nbt.ListTag();
        for (var e : br.com.ordemparanormal.common.data.ThreatLoader.AMEACAS.entrySet()) {
            JsonObject a = e.getValue();
            CompoundTag t = new CompoundTag();
            t.putString("id", e.getKey().toString());
            t.putString("nome", a.has("nome") ? a.get("nome").getAsString() : e.getKey().getPath());
            t.putString("elemento", a.has("elemento") ? a.get("elemento").getAsString() : "ENERGIA");
            t.putInt("vd", a.has("vd") ? a.get("vd").getAsInt() : 0);
            t.putString("modelo", br.com.ordemparanormal.common.ThreatSpawner.modeloDe(a));
            ameacas.add(t);
        }
        root.put("ameacas", ameacas);
        return new SyncRituaisPayload(root);
    }

    // ================= Payload S2C: urgência da cena de investigação =================
    public record SyncInvestigationPayload(boolean ativa, int rodadasRestantes, int total)
            implements CustomPacketPayload {
        public static final Type<SyncInvestigationPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, "sync_investigacao"));
        public static final StreamCodec<FriendlyByteBuf, SyncInvestigationPayload> STREAM_CODEC =
                CustomPacketPayload.codec(SyncInvestigationPayload::write, SyncInvestigationPayload::new);

        private void write(FriendlyByteBuf buf) {
            buf.writeBoolean(ativa);
            buf.writeVarInt(rodadasRestantes);
            buf.writeVarInt(total);
        }

        private SyncInvestigationPayload(FriendlyByteBuf buf) {
            this(buf.readBoolean(), buf.readVarInt(), buf.readVarInt());
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ================= Payload S2C: Diário de Caso =================
    public record CaseJournalPayload(CompoundTag tag) implements CustomPacketPayload {
        public static final Type<CaseJournalPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, "case_journal"));
        public static final StreamCodec<FriendlyByteBuf, CaseJournalPayload> STREAM_CODEC =
                CustomPacketPayload.codec(CaseJournalPayload::write, CaseJournalPayload::new);

        private void write(FriendlyByteBuf buf) {
            buf.writeNbt(tag);
        }

        private CaseJournalPayload(FriendlyByteBuf buf) {
            this(buf.readNbt());
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ================= Payload C2S: abrir Diário de Caso (Dossiê) =================
    public record RequestJournalPayload() implements CustomPacketPayload {
        public static final Type<RequestJournalPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, "request_journal"));
        public static final StreamCodec<FriendlyByteBuf, RequestJournalPayload> STREAM_CODEC =
                CustomPacketPayload.codec(RequestJournalPayload::write, RequestJournalPayload::new);

        private void write(FriendlyByteBuf buf) {}

        private RequestJournalPayload(FriendlyByteBuf buf) {
            this();
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ================= Payload S2C: vitals (delta networking, 3 ints) =================
    public record SyncVitalsPayload(int pv, int pe, int san) implements CustomPacketPayload {
        public static final Type<SyncVitalsPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, "sync_vitals"));
        public static final StreamCodec<FriendlyByteBuf, SyncVitalsPayload> STREAM_CODEC =
                CustomPacketPayload.codec(SyncVitalsPayload::write, SyncVitalsPayload::new);

        private void write(FriendlyByteBuf buf) {
            buf.writeVarInt(pv);
            buf.writeVarInt(pe);
            buf.writeVarInt(san);
        }

        private SyncVitalsPayload(FriendlyByteBuf buf) {
            this(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ================= Payload C2S: recarregar arma (tecla R) =================
    public record ReloadPayload() implements CustomPacketPayload {
        public static final Type<ReloadPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, "reload"));
        public static final StreamCodec<FriendlyByteBuf, ReloadPayload> STREAM_CODEC =
                CustomPacketPayload.codec(ReloadPayload::write, ReloadPayload::new);

        private void write(FriendlyByteBuf buf) {}

        private ReloadPayload(FriendlyByteBuf buf) {
            this();
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ================= Payload C2S: reação defensiva (tecla G) =================
    public record ReactionPayload() implements CustomPacketPayload {
        public static final Type<ReactionPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, "reaction"));
        public static final StreamCodec<FriendlyByteBuf, ReactionPayload> STREAM_CODEC =
                CustomPacketPayload.codec(ReactionPayload::write, ReactionPayload::new);

        private void write(FriendlyByteBuf buf) {}

        private ReactionPayload(FriendlyByteBuf buf) {
            this();
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ================= Payload C2S: habilidade do menu radial (tecla V) =================
    public record UseAbilityPayload(String id) implements CustomPacketPayload {
        public static final Type<UseAbilityPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, "use_ability"));
        public static final StreamCodec<FriendlyByteBuf, UseAbilityPayload> STREAM_CODEC =
                CustomPacketPayload.codec(UseAbilityPayload::write, UseAbilityPayload::new);

        private void write(FriendlyByteBuf buf) {
            buf.writeUtf(id, 64);
        }

        private UseAbilityPayload(FriendlyByteBuf buf) {
            this(buf.readUtf(64));
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ================= Payload C2S: invocar ameaça (Grimório/Mestre) =================
    public record InvokeThreatPayload(String id) implements CustomPacketPayload {
        public static final Type<InvokeThreatPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, "invoke_threat"));
        public static final StreamCodec<FriendlyByteBuf, InvokeThreatPayload> STREAM_CODEC =
                CustomPacketPayload.codec(InvokeThreatPayload::write, InvokeThreatPayload::new);

        private void write(FriendlyByteBuf buf) {
            buf.writeUtf(id, 128);
        }

        private InvokeThreatPayload(FriendlyByteBuf buf) {
            this(buf.readUtf(128));
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ================= Payload S2C: círculo ritualístico no chão =================
    public record RitualCirclePayload(double x, double y, double z, String elemento) implements CustomPacketPayload {
        public static final Type<RitualCirclePayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, "ritual_circle"));
        public static final StreamCodec<FriendlyByteBuf, RitualCirclePayload> STREAM_CODEC =
                CustomPacketPayload.codec(RitualCirclePayload::write, RitualCirclePayload::new);

        private void write(FriendlyByteBuf buf) {
            buf.writeDouble(x);
            buf.writeDouble(y);
            buf.writeDouble(z);
            buf.writeUtf(elemento, 32);
        }

        private RitualCirclePayload(FriendlyByteBuf buf) {
            this(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readUtf(32));
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(OPNetwork::onRegisterPayloads);
    }

    private static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");

        registrar.playToServer(UpdateFichaPayload.TYPE, UpdateFichaPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> handleFicha(payload, (ServerPlayer) context.player())));

        registrar.playToServer(SpendPePayload.TYPE, SpendPePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> handleSpendPe(payload, (ServerPlayer) context.player())));

        registrar.playToServer(UsePowerPayload.TYPE, UsePowerPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        br.com.ordemparanormal.common.OriginPowers.activate((ServerPlayer) context.player())));

        registrar.playToServer(CastRitualPayload.TYPE, CastRitualPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> handleCastRitual(payload, (ServerPlayer) context.player())));

        registrar.playToServer(RequestJournalPayload.TYPE, RequestJournalPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    ServerPlayer p = (ServerPlayer) context.player();
                    if (p.level() instanceof net.minecraft.server.level.ServerLevel sl) {
                        var m = br.com.ordemparanormal.common.invest.ClueManager.get(sl);
                        CompoundTag tag = m.journalTag();
                        tag.putBoolean("abrir", true);
                        PacketDistributor.sendToPlayer(p, new CaseJournalPayload(tag));
                    }
                }));

        registrar.playToServer(ReloadPayload.TYPE, ReloadPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    ServerPlayer p = (ServerPlayer) context.player();
                    var gun = p.getMainHandItem();
                    if (!(gun.getItem() instanceof br.com.ordemparanormal.common.weapon.OPGunItem)) {
                        gun = p.getOffhandItem();
                    }
                    if (gun.getItem() instanceof br.com.ordemparanormal.common.weapon.OPGunItem g) {
                        g.reload(p, gun);
                    }
                }));

        registrar.playToServer(ReactionPayload.TYPE, ReactionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    ServerPlayer p = (ServerPlayer) context.player();
                    br.com.ordemparanormal.common.RpgData.get(p).ativarReacao(p);
                }));

        registrar.playToServer(UseAbilityPayload.TYPE, UseAbilityPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        br.com.ordemparanormal.common.OriginPowers.useAbility((ServerPlayer) context.player(), payload.id())));

        registrar.playToServer(InvokeThreatPayload.TYPE, InvokeThreatPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    ServerPlayer p = (ServerPlayer) context.player();
                    // Somente Modo Mestre ou operador pode invocar ameaças
                    if (RpgData.get(p).isMestre() || p.hasPermissions(2)) {
                        br.com.ordemparanormal.common.ThreatSpawner.spawn(p, payload.id());
                    }
                }));

        // Delta networking: vitals S2C (alta frequência)
        if (FMLEnvironment.dist == Dist.CLIENT) {
            registrar.playToClient(SyncVitalsPayload.TYPE, SyncVitalsPayload.STREAM_CODEC,
                    (payload, context) -> context.enqueueWork(() ->
                            br.com.ordemparanormal.client.ClientRpgData.acceptVitals(payload.pv(), payload.pe(), payload.san())));
        }

        // Handler de cliente só é registrado no cliente (a classe é client-only).
        if (FMLEnvironment.dist == Dist.CLIENT) {
            registrar.playToClient(SyncRpgDataPayload.TYPE, SyncRpgDataPayload.STREAM_CODEC,
                    (payload, context) -> context.enqueueWork(() ->
                            br.com.ordemparanormal.client.ClientRpgData.accept(payload.tag())));

            registrar.playToClient(SyncRituaisPayload.TYPE, SyncRituaisPayload.STREAM_CODEC,
                    (payload, context) -> context.enqueueWork(() ->
                            br.com.ordemparanormal.client.ClientRituals.accept(payload.tag())));

            registrar.playToClient(SyncInvestigationPayload.TYPE, SyncInvestigationPayload.STREAM_CODEC,
                    (payload, context) -> context.enqueueWork(() ->
                            br.com.ordemparanormal.client.ClientInvestigation.acceptScene(payload)));

            registrar.playToClient(CaseJournalPayload.TYPE, CaseJournalPayload.STREAM_CODEC,
                    (payload, context) -> context.enqueueWork(() ->
                            br.com.ordemparanormal.client.ClientInvestigation.acceptJournal(payload.tag())));

            registrar.playToClient(RitualCirclePayload.TYPE, RitualCirclePayload.STREAM_CODEC,
                    (payload, context) -> context.enqueueWork(() ->
                            br.com.ordemparanormal.client.RitualCircleFX.add(payload.elemento(),
                                    payload.x(), payload.y(), payload.z())));
        }
    }

    // ---------------- Handlers server-side ----------------

    private static void handleFicha(UpdateFichaPayload payload, ServerPlayer player) {
        RpgData data = RpgData.get(player);
        if (data.isCreated()) return; // ficha é criada uma única vez (por enquanto)

        CompoundTag t = payload.tag();
        int[] attrs = t.getIntArray("attrs");
        String clazzName = t.getString("clazz");
        String originId = t.getString("origin");
        int[] skills = t.getIntArray("skills");

        // ---- Validação server-side (autoritativa) ----
        if (attrs.length != 5 || skills.length != Skill.values().length) return;
        if (RpgClass.byName(clazzName) == null) return;
        Origin origin = Origin.byId(originId);
        if (origin == null) return;

        int total = 0;
        for (int i = 0; i < 5; i++) {
            attrs[i] = Math.clamp(attrs[i], RpgAttribute.START_VALUE, RpgAttribute.CREATION_MAX);
            total += attrs[i];
        }
        // 5 atributos iniciando em 1 + 4 pontos de distribuição = 9 pontos totais
        if (total != 5 * RpgAttribute.START_VALUE + RpgAttribute.CREATION_POINTS) return;
        for (int i = 0; i < skills.length; i++) {
            skills[i] = Math.clamp(skills[i], 0, Skill.EXPERT);
        }

        data.create(attrs, clazzName, origin.id(), skills, 5);

        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "§6[Ordem Paranormal]§r Ficha criada! §e" + origin.nome() + " · " + RpgClass.byName(clazzName).displayName
                        + " · Patente: Recruta (NEX 5%)"));
        data.applyAndSync(player);
    }

    private static void handleSpendPe(SpendPePayload payload, ServerPlayer player) {
        RpgData data = RpgData.get(player);
        if (!data.isCreated() || payload.amount() <= 0) return;
        data.trySpendPe(payload.amount());
        data.syncVitals(player); // delta: só PV/PE/SAN
    }

    private static void handleCastRitual(CastRitualPayload payload, ServerPlayer player) {
        RpgData data = RpgData.get(player);
        if (!data.isCreated()) return;
        String bruto = payload.id();
        ResourceLocation rl = ResourceLocation.tryParse(bruto.contains(":") ? bruto : OrdemParanormal.MODID + ":" + bruto);
        JsonObject r = rl == null ? null : br.com.ordemparanormal.common.data.RitualLoader.RITUAIS.get(rl);
        if (r == null) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    "§c[OP] Ritual desconhecido: " + bruto));
            return;
        }
        if (!data.isMestre()) {
            int custo = r.has("custo_pe") ? r.get("custo_pe").getAsInt() : 1;
            String elemento = r.has("elemento") && r.get("elemento").isJsonPrimitive()
                    ? r.get("elemento").getAsString().toUpperCase(java.util.Locale.ROOT) : "";

            // Catalisador Elemental (Cap. 3): ritual do mesmo elemento a até 4 blocos → -1 PE
            boolean catalisador = false;
            for (net.minecraft.core.BlockPos p : net.minecraft.core.BlockPos.withinManhattan(
                    player.blockPosition(), 4, 3, 4)) {
                if (player.level().getBlockState(p).getBlock()
                        instanceof br.com.ordemparanormal.common.blocks.CatalisadorElementalBlock cat
                        && cat.elemento().equals(elemento)) {
                    catalisador = true;
                    break;
                }
            }
            if (catalisador) {
                custo = Math.max(1, custo - 1);
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "§7[OP] Catalisador de §d" + elemento + "§7 reduz o custo para §e" + custo + " PE§7."));
            }

            // Frasco Elemental (consumível): elemento igual → -2 PE adicionais (mín. 1)
            if (!elemento.isEmpty()) {
                String frascoId = "frasco_elemental_" + elemento.toLowerCase(java.util.Locale.ROOT);
                for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                    ItemStack s = player.getInventory().getItem(slot);
                    if (!s.isEmpty() && net.minecraft.core.registries.BuiltInRegistries.ITEM
                            .getKey(s.getItem()).getPath().equals(frascoId)) {
                        s.shrink(1);
                        custo = Math.max(1, custo - 2);
                        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                                "§7[OP] Frasco Elemental de §d" + elemento + "§7 consumido — custo: §e"
                                        + custo + " PE§7."));
                        break;
                    }
                }
            }

            if (!data.trySpendPe(custo)) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "§c[OP] PE insuficiente (" + custo + ")."));
                return;
            }
            data.applyAndSync(player);
        }
        String script = r.has("acao_script") ? r.get("acao_script").getAsString() : "";
        String nome = r.has("nome") && r.get("nome").isJsonPrimitive() ? r.get("nome").getAsString() : rl.getPath();
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "§5[OP] Você conjura §d" + nome + "§5."));
        br.com.ordemparanormal.common.data.RitualExecutor.run(player,
                (net.minecraft.server.level.ServerLevel) player.level(), script);
    }

    // ---------------- Helpers de envio ----------------

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    public static void sendToServer(CustomPacketPayload payload) {
        PacketDistributor.sendToServer(payload);
    }
}
