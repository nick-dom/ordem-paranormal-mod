package br.com.ordemparanormal.client;

import br.com.ordemparanormal.network.OPNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

/** Cache client-side da cena de investigação (HUD) e do Diário de Caso. */
public final class ClientInvestigation {
    private ClientInvestigation() {}

    // ---- Cena / urgência ----
    public static boolean cenaAtiva = false;
    public static int rodadasRestantes = 0;
    public static int totalRodadas = 0;

    public static void acceptScene(OPNetwork.SyncInvestigationPayload p) {
        cenaAtiva = p.ativa();
        rodadasRestantes = p.rodadasRestantes();
        totalRodadas = p.total();
    }

    // ---- Diário de Caso ----
    public record ClueView(String id, String titulo, String pericia, String texto, String por) {}

    public static final List<ClueView> JOURNAL = new ArrayList<>();

    public static void acceptJournal(CompoundTag tag) {
        JOURNAL.clear();
        ListTag list = tag.getList("pistas", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            JOURNAL.add(new ClueView(t.getString("id"), t.getString("titulo"),
                    t.getString("pericia"), t.getString("texto"), t.getString("por")));
        }
        if (tag.getBoolean("abrir")) {
            Minecraft.getInstance().setScreen(new CaseJournalScreen());
        }
    }

    /** Abre o Diário de Caso (pedido pelo Dossiê). */
    public static void openJournal() {
        if (!JOURNAL.isEmpty()) {
            Minecraft.getInstance().setScreen(new CaseJournalScreen());
        }
    }
}
