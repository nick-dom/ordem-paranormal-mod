package br.com.ordemparanormal.client;

import br.com.ordemparanormal.OrdemParanormal;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

/** Cache client-side dos rituais recebidos do servidor (Grimório). */
public final class ClientRituals {
    private ClientRituals() {}

    public record Ritual(String id, String nome, String elemento, int custo, String script) {}
    public record Ameaca(String id, String nome, String elemento, int vd, String modelo) {}

    public static final List<Ritual> RITUAIS = new ArrayList<>();
    public static final List<Ameaca> AMEACAS = new ArrayList<>();
    public static boolean mestre = false;

    /** Recebe o sync S2C e abre o Grimório. Chamado somente no cliente. */
    public static void accept(CompoundTag tag) {
        mestre = tag.getBoolean("mestre");
        RITUAIS.clear();
        ListTag list = tag.getList("rituais", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            RITUAIS.add(new Ritual(t.getString("id"), t.getString("nome"),
                    t.getString("elemento"), t.getInt("custo"), t.getString("script")));
        }
        RITUAIS.sort((a, b) -> a.elemento().compareToIgnoreCase(b.elemento()));
        // Ameaças carregadas (aba de invocação do Modo Mestre)
        AMEACAS.clear();
        ListTag am = tag.getList("ameacas", Tag.TAG_COMPOUND);
        for (int i = 0; i < am.size(); i++) {
            CompoundTag t = am.getCompound(i);
            AMEACAS.add(new Ameaca(t.getString("id"), t.getString("nome"),
                    t.getString("elemento"), t.getInt("vd"), t.getString("modelo")));
        }
        AMEACAS.sort((a, b) -> a.elemento().compareToIgnoreCase(b.elemento()));
        net.minecraft.client.Minecraft.getInstance().setScreen(new GrimoireScreen());
    }
}
