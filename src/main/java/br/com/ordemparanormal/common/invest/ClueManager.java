package br.com.ordemparanormal.common.invest;

import br.com.ordemparanormal.common.RpgData;
import br.com.ordemparanormal.common.Skill;
import br.com.ordemparanormal.common.weapon.OPItems;
import br.com.ordemparanormal.network.OPNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Sistema de Pistas em blocos arbitrários (Cap. 4): persistido no SavedData da
 * dimensão. Clique direito em um bloco com pista dispara o teste da perícia.
 * Pistas descobertas vão para o Diário de Caso sincronizado com a equipe.
 */
public class ClueManager extends SavedData {

    // ==================== Dados ====================

    public static class Clue {
        public String id = "", titulo = "", pericia = "INVESTIGACAO", texto = "";
        public int dt = 15;
        public boolean oculta = false;
        public String requisito = "";       // id de outra pista (descoberta => DT -5; não descoberta => bloqueada)
        public boolean descoberta = false;
        public final List<String> descobertoPor = new ArrayList<>();

        public CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putString("id", id); t.putString("titulo", titulo);
            t.putString("pericia", pericia); t.putInt("dt", dt);
            t.putString("texto", texto); t.putBoolean("oculta", oculta);
            t.putString("requisito", requisito); t.putBoolean("descoberta", descoberta);
            t.putString("descobertoPor", String.join(";", descobertoPor));
            return t;
        }

        public static Clue load(CompoundTag t) {
            Clue c = new Clue();
            c.id = t.getString("id"); c.titulo = t.getString("titulo");
            c.pericia = t.getString("pericia"); c.dt = t.getInt("dt");
            c.texto = t.getString("texto"); c.oculta = t.getBoolean("oculta");
            c.requisito = t.getString("requisito"); c.descoberta = t.getBoolean("descoberta");
            for (String s : t.getString("descobertoPor").split(";")) {
                if (!s.isBlank()) c.descobertoPor.add(s);
            }
            return c;
        }
    }

    /** Bloco de Teste Estendido (regra /op estendido). */
    public static class ExtTest {
        public String pericia = "INVESTIGACAO";
        public int dt = 15, meta = 3, sucessos = 0, falhas = 0;
        public String textoSucesso = "";
        public boolean completa = false;

        public CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putString("pericia", pericia); t.putInt("dt", dt);
            t.putInt("meta", meta); t.putInt("sucessos", sucessos);
            t.putInt("falhas", falhas); t.putString("textoSucesso", textoSucesso);
            t.putBoolean("completa", completa);
            return t;
        }

        public static ExtTest load(CompoundTag t) {
            ExtTest e = new ExtTest();
            e.pericia = t.getString("pericia"); e.dt = t.getInt("dt");
            e.meta = t.getInt("meta"); e.sucessos = t.getInt("sucessos");
            e.falhas = t.getInt("falhas"); e.textoSucesso = t.getString("textoSucesso");
            e.completa = t.getBoolean("completa");
            return e;
        }
    }

    private final Map<String, Clue> clues = new HashMap<>();       // key "x,y,z"
    private final Map<String, ExtTest> extTests = new HashMap<>();

    public static final String DATA_NAME = "ordemparanormal_clues";

    public static ClueManager get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new Factory<>(ClueManager::new, ClueManager::load, null), DATA_NAME);
    }

    @Override
    public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        CompoundTag c = new CompoundTag();
        clues.forEach((k, v) -> c.put(k, v.save()));
        tag.put("clues", c);
        CompoundTag e = new CompoundTag();
        extTests.forEach((k, v) -> e.put(k, v.save()));
        tag.put("ext", e);
        return tag;
    }

    private static ClueManager load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        ClueManager m = new ClueManager();
        CompoundTag c = tag.getCompound("clues");
        for (String k : c.getAllKeys()) m.clues.put(k, Clue.load(c.getCompound(k)));
        CompoundTag e = tag.getCompound("ext");
        for (String k : e.getAllKeys()) m.extTests.put(k, ExtTest.load(e.getCompound(k)));
        return m;
    }

    private static String key(BlockPos pos) {
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    public Clue at(BlockPos pos) {
        return clues.get(key(pos));
    }

    public void put(BlockPos pos, Clue clue) {
        clues.put(key(pos), clue);
        setDirty();
    }

    public Clue remove(BlockPos pos) {
        Clue c = clues.remove(key(pos));
        setDirty();
        return c;
    }

    public ExtTest extAt(BlockPos pos) {
        return extTests.get(key(pos));
    }

    public void putExt(BlockPos pos, ExtTest test) {
        extTests.put(key(pos), test);
        setDirty();
    }

    public ExtTest removeExt(BlockPos pos) {
        ExtTest t = extTests.remove(key(pos));
        setDirty();
        return t;
    }

    public Map<String, Clue> clues() {
        return clues;
    }

    public Clue byId(String id) {
        for (Clue c : clues.values()) if (c.id.equals(id)) return c;
        return null;
    }

    /** Pistas próximas a uma posição (para /op pista listar e a lanterna UV). */
    public List<Map.Entry<BlockPos, Clue>> near(ServerLevel level, BlockPos center, double radius) {
        List<Map.Entry<BlockPos, Clue>> out = new ArrayList<>();
        for (var e : clues.entrySet()) {
            String[] p = e.getKey().split(",");
            BlockPos pos = new BlockPos(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]));
            if (pos.distSqr(center) <= radius * radius) out.add(Map.entry(pos, e.getValue()));
        }
        return out;
    }

    // ==================== Journal (Diário de Caso) ====================

    public CompoundTag journalTag() {
        CompoundTag root = new CompoundTag();
        ListTag list = new ListTag();
        for (Clue c : clues.values()) {
            if (!c.descoberta) continue;
            CompoundTag t = new CompoundTag();
            t.putString("id", c.id);
            t.putString("titulo", c.titulo);
            t.putString("pericia", c.pericia);
            t.putString("texto", c.texto);
            t.putString("por", String.join(", ", c.descobertoPor));
            list.add(t);
        }
        root.put("pistas", list);
        return root;
    }

    public void broadcastJournal(ServerLevel level) {
        OPNetwork.CaseJournalPayload p = new OPNetwork.CaseJournalPayload(journalTag());
        for (ServerPlayer sp : level.players()) {
            if (sp instanceof ServerPlayer s) OPNetwork.sendToPlayer(s, p);
        }
    }

    // ==================== Teste de pista ====================

    private static final Vector3f GOLD = new Vector3f(1.0f, 0.84f, 0.2f);
    private static final Vector3f PURPLE = new Vector3f(0.6f, 0.25f, 1.0f);

    /** Perícias que exigem Kit de Investigação (sem ele: -5). */
    private static boolean precisaKit(Skill s) {
        return s == Skill.INVESTIGACAO || s == Skill.MEDICINA || s == Skill.TECNOLOGIA || s == Skill.CRIME;
    }

    private static boolean temKit(ServerPlayer p) {
        return p.getInventory().hasAnyOf(java.util.Set.of(OPItems.KIT_INVESTIGACAO.get()));
    }

    private static boolean segurandoLupa(ServerPlayer p) {
        return p.getMainHandItem().is(OPItems.LUPA_PERITO.get())
                || p.getOffhandItem().is(OPItems.LUPA_PERITO.get());
    }

    /** Interação com pista (chamado pelo evento de clique direito, server-side). */
    public void attemptClue(ServerPlayer p, ServerLevel level, BlockPos pos, Clue clue) {
        RpgData d = RpgData.get(p);
        if (!d.isCreated()) {
            p.sendSystemMessage(Component.literal("§c[OP] Crie sua ficha primeiro (tecla K)."));
            return;
        }
        if (clue.descoberta) {
            p.sendSystemMessage(Component.literal("§7[OP] Esta pista já foi documentada no Diário de Caso."));
            return;
        }
        var ref = InvestigationSceneManager.BlockPosRef.of(pos);
        if (InvestigationSceneManager.isLocked(ref, p.getUUID())) {
            p.sendSystemMessage(Component.literal("§c[OP] Você bagunçou essa evidência — não pode tentar de novo nesta cena."));
            return;
        }
        Skill s = Skill.byName(clue.pericia);
        if (s == null) {
            p.sendSystemMessage(Component.literal("§c[OP] Pista com perícia inválida: " + clue.pericia));
            return;
        }
        if (s.trainedOnly && d.skillTraining(s) == Skill.DESTREINADO) {
            p.sendSystemMessage(Component.literal("§c[OP] " + s.name() + " é somente para treinados."));
            return;
        }
        int dt = clue.dt;
        if (!clue.requisito.isEmpty()) {
            Clue req = byId(clue.requisito);
            if (req == null || !req.descoberta) {
                p.sendSystemMessage(Component.literal("§7[OP] Você sente que falta contexto aqui... §8(pista §f" + clue.requisito + "§8 necessária)"));
                return;
            }
            dt -= 5; // requisito descoberto: DT -5
        }
        int mod = 0;
        String extra = "";
        if (precisaKit(s) && !temKit(p)) {
            mod -= 5;
            extra = " §c(sem Kit de Investigação: -5)";
        }
        boolean lupa = segurandoLupa(p) && !d.usedThisScene("lupa")
                && (s == Skill.INVESTIGACAO || s == Skill.PERCEPCAO);
        if (lupa) {
            mod += 2;
            d.markUsedScene("lupa");
            extra = " §b(Lupa de Perito: +2, 1/cena)";
        }

        var r = d.rollSkill(s, new Random());
        int total = r.total() + mod;
        String modStr = (mod != 0 ? (mod > 0 ? " §a+" + mod : " §c" + mod) : "");
        boolean ok = total >= dt;
        String estilo = r.chosen() == 1 ? "§4DESASTRE" : (ok ? "§aSUCESSO" : "§cFALHA");
        p.sendSystemMessage(Component.literal(
                "§6[OP]§r §e" + p.getName().getString() + "§r investiga §b" + clue.titulo + "§r ("
                        + s.name() + ") §7» " + r.rollsString() + " → " + r.chosen() + modStr
                        + " §b= " + total + "§7 vs DT " + dt + " " + estilo + extra));

        if (ok) {
            clue.descoberta = true;
            clue.descobertoPor.add(p.getName().getString());
            setDirty();
            level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.5f);
            level.sendParticles(new DustParticleOptions(GOLD, 1.2f),
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 20, 0.4, 0.4, 0.4, 0.02);
            p.sendSystemMessage(Component.literal("§6[OP] §ePISTA DESCOBERTA: §f" + clue.titulo));
            p.sendSystemMessage(Component.literal("§7  \"" + clue.texto + "§7\""));
            broadcastJournal(level);
            if (br.com.ordemparanormal.common.OPConfig.AUTO_NEX_CLUES.get()) {
                d.addAutoNexPoint(p, "pista descoberta");
            }
        } else {
            int margem = dt - total;
            p.sendSystemMessage(Component.literal("§7[OP] Você não encontra nada de útil aqui..."));
            if (margem >= 5) {
                InvestigationSceneManager.lockPlayer(ref, p.getUUID());
                p.sendSystemMessage(Component.literal("§c[OP] Você danificou a evidência! §7Bloqueado nesta pista pela cena."));
                InvestigationSceneManager.consumirRodada(p.getServer());
            }
        }
        d.applyAndSync(p);
    }

    /** Interação com Teste Estendido (server-side). */
    public void attemptExt(ServerPlayer p, ServerLevel level, BlockPos pos, ExtTest t) {
        RpgData d = RpgData.get(p);
        if (!d.isCreated()) {
            p.sendSystemMessage(Component.literal("§c[OP] Crie sua ficha primeiro (tecla K)."));
            return;
        }
        if (t.completa) {
            p.sendSystemMessage(Component.literal("§7[OP] Este trabalho já foi concluído."));
            return;
        }
        Skill s = Skill.byName(t.pericia);
        if (s == null) {
            p.sendSystemMessage(Component.literal("§c[OP] Teste com perícia inválida: " + t.pericia));
            return;
        }
        if (s.trainedOnly && d.skillTraining(s) == Skill.DESTREINADO) {
            p.sendSystemMessage(Component.literal("§c[OP] " + s.name() + " é somente para treinados."));
            return;
        }
        var r = d.rollSkill(s, new Random());
        boolean ok = r.total() >= t.dt;
        if (ok) {
            t.sucessos++;
            level.sendParticles(new DustParticleOptions(GOLD, 1.0f),
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.02);
        } else {
            t.falhas++;
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE,
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 5, 0.2, 0.2, 0.2, 0.01);
        }
        p.displayClientMessage(Component.literal(
                "§9[OP] §fSucessos: §a" + t.sucessos + "§f/" + t.meta + " §8|§f Falhas: §c" + t.falhas + "§f/3"
                        + " §7(" + s.name() + " " + r.total() + " vs DT " + t.dt + (ok ? " §asuccess" : "§c fail") + "§7)"), true);

        if (t.sucessos >= t.meta) {
            t.completa = true;
            p.sendSystemMessage(Component.literal("§a[OP] TESTE ESTENDIDO CONCLUÍDO!"));
            p.sendSystemMessage(Component.literal("§f  " + t.textoSucesso));
            // Registra como pista no Diário de Caso
            Clue c = new Clue();
            c.id = "ext_" + key(pos);
            c.titulo = "Descoberta (Teste Estendido)";
            c.pericia = t.pericia;
            c.texto = t.textoSucesso;
            c.descoberta = true;
            c.descobertoPor.add(p.getName().getString());
            clues.put(key(pos) + "#ext", c);
            setDirty();
            broadcastJournal(level);
            level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.2f);
        } else if (t.falhas >= 3) {
            p.sendSystemMessage(Component.literal("§c[OP] O teste estendido falhou! §7A evidência foi destruída — tudo recomeça."));
            t.sucessos = 0;
            t.falhas = 0;
            InvestigationSceneManager.consumirRodada(p.getServer());
        }
        setDirty();
        d.applyAndSync(p);
    }

    // ==================== Lanterna UV (server tick) ====================

    /** Revela partículas sobre pistas perto de quem segura a Lanterna UV. */
    public void tickLantern(ServerLevel level, ServerPlayer p) {
        var manager = get(level);
        if (manager.clues.isEmpty()) return;
        var center = p.blockPosition();
        long now = level.getGameTime();
        if (now % 10 != 0) return;
        for (var e : manager.near(level, center, 6)) {
            if (e.getValue().descoberta) continue;
            Vector3f cor = e.getValue().oculta ? PURPLE : GOLD;
            BlockPos pos = e.getKey();
            level.sendParticles(new DustParticleOptions(cor, 0.8f),
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 4, 0.2, 0.2, 0.2, 0.0);
        }
    }
}
