package br.com.ordemparanormal.client;

import br.com.ordemparanormal.common.Formulas;
import br.com.ordemparanormal.common.Origin;
import br.com.ordemparanormal.common.RpgAttribute;
import br.com.ordemparanormal.common.RpgClass;
import br.com.ordemparanormal.common.Skill;
import net.minecraft.nbt.CompoundTag;

/** Cache client-side da ficha sincronizada pelo servidor (somente leitura). */
public final class ClientRpgData {
    private static volatile CompoundTag tag = null;

    private ClientRpgData() {}

    public static void accept(CompoundTag t) {
        tag = t;
    }

    /** Delta networking: recebe apenas PV/PE/SAN e atualiza o cache local. */
    public static void acceptVitals(int pv, int pe, int san) {
        CompoundTag t = tag;
        if (t == null) return;
        CompoundTag copia = t.copy();
        copia.put("cur", new net.minecraft.nbt.IntArrayTag(new int[]{pv, pe, san}));
        tag = copia;
    }

    public static boolean isCreated() {
        CompoundTag t = tag;
        return t != null && t.contains("clazz");
    }

    public static int attr(RpgAttribute a) {
        int[] attrs = ints("attrs");
        return attrs.length == 5 ? attrs[a.ordinal()] : 1;
    }

    public static int skillTraining(Skill s) {
        int[] skills = ints("skills");
        return skills.length == Skill.values().length ? skills[s.ordinal()] : 0;
    }

    public static int nex() {
        CompoundTag t = tag;
        return t != null && t.contains("nex") ? t.getInt("nex") : 5;
    }

    public static int prestige() {
        CompoundTag t = tag;
        return t == null ? 0 : t.getInt("pp");
    }

    public static String clazzName() {
        CompoundTag t = tag;
        return t == null ? "" : t.getString("clazz");
    }

    public static RpgClass clazz() {
        return RpgClass.byName(clazzName());
    }

    public static String originId() {
        CompoundTag t = tag;
        return t == null ? "" : t.getString("origin");
    }

    public static Origin origin() {
        return Origin.byId(originId());
    }

    public static int currentPv() {
        return cur(0);
    }

    public static int currentPe() {
        return cur(1);
    }

    public static int currentSan() {
        return cur(2);
    }

    public static int pvMax() {
        RpgClass c = clazz();
        return c == null ? 0 : Formulas.pvMax(c, attr(RpgAttribute.VIGOR), nex());
    }

    public static int peMax() {
        RpgClass c = clazz();
        return c == null ? 0 : Formulas.peMax(c, attr(RpgAttribute.PRESENCA), nex());
    }

    public static int sanMax() {
        RpgClass c = clazz();
        return c == null ? 0 : Formulas.sanMax(c, nex());
    }

    private static int cur(int idx) {
        int[] c = ints("cur");
        return c.length == 3 ? c[idx] : 0;
    }

    private static int[] ints(String key) {
        CompoundTag t = tag;
        return t == null ? new int[0] : t.getIntArray(key);
    }
}
