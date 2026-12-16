package br.com.ordemparanormal.common;

import br.com.ordemparanormal.OrdemParanormal;
import br.com.ordemparanormal.network.OPNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Dados persistentes do agente (ficha). Armazenados no persistentData do jogador
 * (NBT), copiados na morte via PlayerEvent.Clone e sincronizados ao cliente (S2C).
 *
 * Regras S2/S3 do projeto: escrita exclusivamente server-side; sync por pacote.
 */
public final class RpgData {
    public static final String KEY = OrdemParanormal.MODID + "_data";

    private final CompoundTag tag;

    private RpgData(CompoundTag tag) {
        this.tag = tag;
    }

    public static RpgData get(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(KEY)) {
            root.put(KEY, new CompoundTag());
        }
        return new RpgData(root.getCompound(KEY));
    }

    public boolean isCreated() {
        return tag.contains("clazz");
    }

    // ================= Modo Mestre =================

    /** Modo Mestre: sem custo de PE, todos os rituais liberados, kit completo. */
    public boolean isMestre() {
        return tag.getBoolean("mestre");
    }

    public void setMestre(boolean v) {
        tag.putBoolean("mestre", v);
    }

    // ================= Atributos / Perícias =================

    public int attribute(RpgAttribute a) {
        int[] attrs = tag.getIntArray("attrs");
        return attrs.length == 5 ? attrs[a.ordinal()] : RpgAttribute.START_VALUE;
    }

    public void setAttribute(RpgAttribute a, int value) {
        int[] attrs = tag.contains("attrs") ? tag.getIntArray("attrs") : new int[5];
        attrs[a.ordinal()] = Math.clamp(value, 0, RpgAttribute.MAX);
        tag.put("attrs", new IntArrayTag(attrs));
    }

    public int skillTraining(Skill s) {
        int[] skills = tag.getIntArray("skills");
        return skills.length == Skill.values().length ? skills[s.ordinal()] : 0;
    }

    public void setSkillTraining(Skill s, int degree) {
        int[] skills = tag.contains("skills") ? tag.getIntArray("skills") : new int[Skill.values().length];
        skills[s.ordinal()] = Math.clamp(degree, 0, Skill.EXPERT);
        tag.put("skills", new IntArrayTag(skills));
    }

    // ================= Progressão =================

    public int nex() {
        return tag.contains("nex") ? tag.getInt("nex") : 5;
    }

    public int prestige() {
        return tag.getInt("pp");
    }

    public String className() {
        return tag.getString("clazz");
    }

    public RpgClass clazz() {
        return RpgClass.byName(tag.getString("clazz"));
    }

    public String originId() {
        return tag.getString("origin");
    }

    public Origin origin() {
        return Origin.byId(tag.getString("origin"));
    }

    public String trilha() {
        return tag.getString("trilha");
    }

    public Trail trail() {
        return Trail.byName(tag.getString("trilha"));
    }

    public void setTrilha(String id) {
        tag.putString("trilha", id == null ? "" : id);
    }

    // ================= Recursos =================

    public int currentPv() { return current(0); }
    public int currentPe() { return current(1); }
    public int currentSan() { return current(2); }

    private int current(int idx) {
        int[] cur = tag.getIntArray("cur");
        return cur.length == 3 ? cur[idx] : 0;
    }

    public void setCurrentPv(int v) { setCurrents(v, currentPe(), currentSan()); }
    public void setCurrentPe(int v) { setCurrents(currentPv(), v, currentSan()); }
    public void setCurrentSan(int v) { setCurrents(currentPv(), currentPe(), v); }

    public void setCurrents(int pv, int pe, int san) {
        tag.put("cur", new IntArrayTag(new int[]{Math.max(0, pv), Math.max(0, pe), Math.max(0, san)}));
    }

    // ================= Fórmulas (com passivas de origem/trilha) =================

    public int pvMax() {
        RpgClass c = clazz();
        if (c == null) return 0;
        int pv = Formulas.pvMax(c, attribute(RpgAttribute.VIGOR), nex());
        if (originIs("desgarrado")) pv += 5;                       // Desgarrado: Calejado +5 PV
        return pv;
    }

    public int peMax() {
        RpgClass c = clazz();
        return c == null ? 0 : Formulas.peMax(c, attribute(RpgAttribute.PRESENCA), nex());
    }

    public int sanMax() {
        RpgClass c = clazz();
        return c == null ? 0 : Formulas.sanMax(c, nex());
    }

    public int defesa() {
        int d = Formulas.defesa(attribute(RpgAttribute.AGILIDADE), 0, 0);
        if (originIs("policial")) d += 1;                          // Policial: Patrulha +1
        return d + getMiscDefense();
    }

    public int capacidadeCarga() {
        int cap = Formulas.capacidadeCarga(attribute(RpgAttribute.FORCA));
        if (trailIs(Trail.TECNICO)) cap += attribute(RpgAttribute.INTELECTO); // Técnico: +INT
        return cap;
    }

    public int meleeDamageBonus() {
        int b = 0;
        if (originIs("lutador")) b += 1;                           // Lutador: Mão Pesada
        return b + tag.getInt("miscMeleeDmg");
    }

    public int firearmDamageBonus() {
        int b = 0;
        if (originIs("militar")) b += 1;                           // Militar: Para Bellum
        return b + tag.getInt("miscFirearmDmg");
    }

    private int getMiscDefense() {
        int d = tag.getInt("miscDef");
        // Condições (Apêndice): Indefeso -10; Desprevenido -5; Caído -5 (vs corpo a corpo)
        if (has(Condition.INDEFESO)) d -= 10;
        else if (has(Condition.DESPREVENIDO) || has(Condition.CAIDO)) d -= 5;
        return d;
    }

    public boolean originIs(String id) {
        return id.equals(originId());
    }

    public boolean trailIs(Trail t) {
        return t.name().toLowerCase().equals(trilha());
    }

    // ================= Condições =================

    public boolean has(Condition c) {
        return tag.getCompound("conds").contains(c.name());
    }

    /** Adiciona condição; ticks = -1 para permanente; sobrescreve se já existir. */
    public void addCondition(Condition c, int ticks) {
        CompoundTag conds = tag.contains("conds") ? tag.getCompound("conds") : new CompoundTag();
        conds.put(c.name(), IntTag.valueOf(ticks));
        tag.put("conds", conds);
    }

    public void removeCondition(Condition c) {
        CompoundTag conds = tag.contains("conds") ? tag.getCompound("conds") : new CompoundTag();
        conds.remove(c.name());
        tag.put("conds", conds);
    }

    public Map<String, Integer> conditions() {
        CompoundTag conds = tag.getCompound("conds");
        Map<String, Integer> out = new java.util.LinkedHashMap<>();
        for (String k : conds.getAllKeys()) out.put(k, conds.getInt(k));
        return out;
    }

    public int conditionTicks(Condition c) {
        return tag.getCompound("conds").getInt(c.name());
    }

    public void setConditionTicks(Condition c, int ticks) {
        if (!has(c)) return;
        CompoundTag conds = tag.getCompound("conds");
        conds.put(c.name(), IntTag.valueOf(ticks));
        tag.put("conds", conds);
    }

    // ================= Buffs de cena / próxima rolagem =================

    public void setSkillBuff(int bonus, int bonusDie, String attrFilter, String subSkill) {
        CompoundTag b = new CompoundTag();
        b.putInt("bonus", bonus);
        b.putInt("bonusDie", bonusDie);
        b.putString("attrFilter", attrFilter == null ? "" : attrFilter);
        b.putString("subSkill", subSkill == null ? "" : subSkill);
        tag.put("skillBuff", b);
    }

    public CompoundTag skillBuff() {
        return tag.contains("skillBuff") ? tag.getCompound("skillBuff") : null;
    }

    public void clearSkillBuff() {
        tag.remove("skillBuff");
    }

    public void setSanImmuneScene(boolean v) {
        tag.putBoolean("sanImmune", v);
    }

    public boolean sanImmuneScene() {
        return tag.getBoolean("sanImmune");
    }

    public void setHelpBonus(int v) {
        if (v <= 0) tag.remove("helpBonus");
        else tag.putInt("helpBonus", v);
    }

    public int helpBonus() {
        return tag.getInt("helpBonus");
    }

    /** Marcações usadas 1/cena (ex.: Faro para Pistas, Vislumbres do Passado). */
    public boolean usedThisScene(String flag) {
        return tag.getCompound("sceneUse").getBoolean(flag);
    }

    public void markUsedScene(String flag) {
        CompoundTag su = tag.contains("sceneUse") ? tag.getCompound("sceneUse") : new CompoundTag();
        su.putBoolean(flag, true);
        tag.put("sceneUse", su);
    }

    public void clearSceneBuffs() {
        clearSkillBuff();
        setSanImmuneScene(false);
        setHelpBonus(0);
        tag.remove("sceneUse");
    }

    // ================= Baú da Ordem (controle de categoria por missão) =================

    public int requisitedCount(int category) {
        return tag.getCompound("requisited").getInt("cat" + category);
    }

    public void addRequisited(int category, int delta) {
        CompoundTag r = tag.contains("requisited") ? tag.getCompound("requisited") : new CompoundTag();
        String k = "cat" + category;
        r.putInt(k, Math.max(0, r.getInt(k) + delta));
        tag.put("requisited", r);
    }

    public void resetMissionItems() {
        tag.remove("requisited");
    }

    // ================= Criação / progressão =================

    public void create(int[] attrs, String clazz, String origin, int[] skills, int nex) {
        tag.put("attrs", new IntArrayTag(attrs));
        tag.putString("clazz", clazz);
        tag.putString("origin", origin);
        tag.put("skills", new IntArrayTag(skills));
        tag.putInt("nex", nex);
        tag.putInt("pp", 0);
        restoreAll();
    }

    public void setNex(int nex) {
        tag.putInt("nex", Formulas.nexIndex(nex) >= 0 ? nex : 5);
        restoreAll();
    }

    public void addPrestige(int delta) {
        tag.putInt("pp", Math.max(0, prestige() + delta));
    }

    /** Gasto de PE considerando Alquebrado (+1) e Flagelador (pagar com PV, 2 PV por 1 PE). */
    public boolean trySpendPe(int amount) {
        if (!isCreated()) return false;
        if (isMestre()) return true; // Modo Mestre não consome PE
        int total = amount;
        if (has(Condition.ALQUEBRADO) || has(Condition.PERTURBADO)) total += 1; // Alquebrado
        if (currentPe() >= total) {
            setCurrentPe(currentPe() - total);
            return true;
        }
        // Flagelador: completa com PV (2 PV por 1 PE)
        if (trailIs(Trail.FLAGELADOR)) {
            int falta = total - currentPe();
            int custoPv = falta * 2;
            if (currentPv() > custoPv) {
                setCurrentPv(currentPv() - custoPv);
                setCurrentPe(0);
                return true;
            }
        }
        return false;
    }

    public void restoreAll() {
        tag.put("cur", new IntArrayTag(new int[]{pvMax(), peMax(), sanMax()}));
    }

    // ================= Sincronização / integração vanilla =================

    public void applyAndSync(ServerPlayer player) {
        applyVanillaEffects(player);
        OPNetwork.sendToPlayer(player, new OPNetwork.SyncRpgDataPayload(tag.copy()));
    }

    /** Delta networking: manda só PV/PE/SAN (alta frequência) — ficha completa só em eventos raros. */
    public void syncVitals(ServerPlayer player) {
        applyVanillaEffects(player);
        OPNetwork.sendToPlayer(player, new OPNetwork.SyncVitalsPayload(currentPv(), currentPe(), currentSan()));
    }

    // ================= Reação Defensiva (tecla G) =================

    /** Rodadas restantes da postura de reação (30 ticks = 1.5s). */
    public int reacaoTicks() {
        return tag.getInt("reacao");
    }

    public int reacaoCooldown() {
        return tag.getInt("reacaoCd");
    }

    /** Ativa a postura: 30 ticks de duração, cooldown de 1 rodada. */
    public boolean ativarReacao(ServerPlayer player) {
        if (!isCreated()) return false;
        if (reacaoCooldown() > 0 || reacaoTicks() > 0) return false;
        tag.putInt("reacao", 30);
        tag.putInt("reacaoCd", OPConfig.ROUND_TICKS.get());
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "§b[OP] Postura de Reação! §7Próximo ataque sofrido sofre §fBloqueio (Fortitude) §7ou §fEsquiva (Reflexos)§7."));
        return true;
    }

    /** Consome a reação no próximo ataque: bloqueia dano igual ao bônus de Fortitude (melee) ou Reflexos (projétil). */
    public int consumirReacao(boolean projétil) {
        if (reacaoTicks() <= 0) return 0;
        tag.putInt("reacao", 0);
        Skill s = projétil ? Skill.REFLEXOS : Skill.FORTITUDE;
        return Skill.bonusFor(skillTraining(s));
    }

    /** Avança cooldown/duração (chamado no tick throttled). */
    public void tickReacao(int delta) {
        if (tag.getInt("reacao") > 0) tag.putInt("reacao", Math.max(0, tag.getInt("reacao") - delta));
        if (tag.getInt("reacaoCd") > 0) tag.putInt("reacaoCd", Math.max(0, tag.getInt("reacaoCd") - delta));
    }

    // ================= Ataque Especial / Eclético (menu radial) =================

    /** Bônus pendente de Ataque Especial para o próximo ataque (5/10/15). */
    public int consumeAtaqueEspecial() {
        if (!tag.contains("atkEsp")) return 0;
        int v = tag.getInt("atkEsp");
        tag.remove("atkEsp");
        return v;
    }

    // ================= NEX automático (config) =================

    /** Soma 1 ponto de progressão; a cada N pontos (config) sobe +5% de NEX. */
    public void addAutoNexPoint(ServerPlayer player, String fonte) {
        int pts = tag.getInt("autoNex") + 1;
        int porNivel = OPConfig.AUTO_NEX_PTS_PER_LEVEL.get();
        if (pts < porNivel) {
            tag.putInt("autoNex", pts);
            return;
        }
        tag.putInt("autoNex", 0);
        if (nex() >= 99) return;
        int novo = Math.min(99, nex() + 5);
        setNex(novo);
        restoreAll();
        applyAndSync(player);
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "§6[OP]§r §dNEX aumentou para " + novo + "%§r (" + fonte + ")! PV/PE/SAN recalculados."));
    }

    /** Mapeia PV máximos do RPG para a vida vanilla (1 PV = 1 ponto de vida = meio coração). */
    public void applyVanillaEffects(ServerPlayer player) {
        RpgClass c = clazz();
        if (c == null) return;
        var maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(pvMax());
            player.setHealth(Math.min(player.getHealth(), (float) pvMax()));
        }
    }

    // ================= Rolagem de perícia (server) =================

    /**
     * Regra v0.2 + bônus de origens (Saber é Poder, 110%, Empenho), ajuda
     * (Prestar Ajuda) e penalidades de condição (Abalado/Apavorado/Perturbado).
     * Consome (e limpa) os buffs "próximo teste".
     */
    public Dice.RollResult rollSkill(Skill skill, java.util.Random rng) {
        int attr = attribute(skill.baseAttribute);
        int bonus = Skill.bonusFor(skillTraining(skill));

        // Eclético (Especialista): trata uma perícia destreinada como treinada (1 uso)
        if (skillTraining(skill) == Skill.DESTREINADO && tag.getBoolean("ecletico")) {
            tag.putBoolean("ecletico", false);
            bonus = Math.max(bonus, Skill.bonusFor(Skill.TREINADO));
        }

        // Condições
        if (has(Condition.ABALADO)) bonus -= 2;
        if (has(Condition.APAVORADO)) bonus -= 5;
        if (has(Condition.PERTURBADO) && (skill.baseAttribute == RpgAttribute.PRESENCA
                || skill.baseAttribute == RpgAttribute.INTELECTO)) bonus -= 2;

        // Ajuda
        bonus += helpBonus();
        setHelpBonus(0);

        // Buffs "próximo teste" (origens ativas)
        CompoundTag buff = skillBuff();
        int bonusDie = 0;
        if (buff != null) {
            String filter = buff.getString("attrFilter");
            if (filter.isEmpty() || filter.equalsIgnoreCase(skill.baseAttribute.name())) {
                bonus += buff.getInt("bonus");
                bonusDie = buff.getInt("bonusDie");
                clearSkillBuff();
            }
        }

        Dice.RollResult r = Dice.skillTest(rng, attr, bonus);
        if (bonusDie > 0) r = Dice.withBonusDie(rng, r, bonusDie);
        return r;
    }

    public Dice.RollResult rollSkill(Skill skill) {
        return rollSkill(skill, new java.util.Random());
    }

    // ================= Utilitários =================

    public List<String> skillSummary() {
        List<String> out = new ArrayList<>();
        for (Skill s : Skill.values()) {
            int t = skillTraining(s);
            if (t > 0) out.add(s.name() + " (+" + Skill.bonusFor(t) + ")");
        }
        return out;
    }

    public CompoundTag rawTag() {
        return tag;
    }
}
