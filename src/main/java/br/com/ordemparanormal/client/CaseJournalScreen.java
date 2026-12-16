package br.com.ordemparanormal.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Diário de Caso / Dossiê (regra J): lista rolável com todas as pistas
 * descobertas pela equipe. As linhas são pré-quebradas uma única vez no
 * init() (cache de UI) — o render() apenas desenha.
 */
public class CaseJournalScreen extends Screen {
    private record Line(String texto, boolean titulo) {}

    private final List<Line> linhas = new ArrayList<>();
    private int scroll = 0;

    public CaseJournalScreen() {
        super(Component.literal("§6Diário de Caso"));
    }

    @Override
    protected void init() {
        linhas.clear();
        int larguraTexto = this.width - 32;
        for (ClientInvestigation.ClueView c : ClientInvestigation.JOURNAL) {
            linhas.add(new Line("§e" + c.titulo() + " §7[" + c.pericia().toLowerCase(Locale.ROOT) + "]"
                    + " §8por " + c.por(), true));
            for (String l : quebrar(c.texto(), larguraTexto)) {
                linhas.add(new Line("§f  " + l, false));
            }
            linhas.add(new Line("", false)); // espaçamento
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        renderBackground(g, mouseX, mouseY, delta);
        g.drawCenteredString(this.font, this.title, this.width / 2, 8, 0xFFFFCC66);

        if (ClientInvestigation.JOURNAL.isEmpty()) {
            g.drawCenteredString(this.font, "§7Nenhuma pista descoberta ainda.", this.width / 2, 50, 0xFFFFFF);
            g.drawCenteredString(this.font, "§7Procure por blocos suspeitos na cena...", this.width / 2, 62, 0xFFFFFF);
        } else {
            int visiveis = (this.height - 46) / 10;
            scroll = Math.clamp(scroll, 0, Math.max(0, linhas.size() - visiveis));
            int y = 30;
            for (int i = scroll; i < linhas.size() && y < this.height - 24; i++, y += 10) {
                Line l = linhas.get(i);
                if (!l.texto().isEmpty()) {
                    g.drawString(this.font, l.texto(), 16, y, 0xFFFFFF, false);
                }
            }
            g.drawCenteredString(this.font, "§8" + ClientInvestigation.JOURNAL.size()
                    + " pista(s) · scroll para navegar", this.width / 2, this.height - 14, 0xFFFFFF);
        }
        super.render(g, mouseX, mouseY, delta);
    }

    private List<String> quebrar(String texto, int larguraPx) {
        List<String> out = new ArrayList<>();
        StringBuilder atual = new StringBuilder();
        for (String palavra : texto.split(" ")) {
            if (this.font.width(atual + " " + palavra) > larguraPx && atual.length() > 0) {
                out.add(atual.toString());
                atual = new StringBuilder();
            }
            if (atual.length() > 0) atual.append(" ");
            atual.append(palavra);
        }
        if (atual.length() > 0) out.add(atual.toString());
        return out;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double dx, double dy) {
        scroll -= (int) Math.signum(dy) * 2;
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
