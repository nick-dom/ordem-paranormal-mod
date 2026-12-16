package br.com.ordemparanormal.client;

import br.com.ordemparanormal.OrdemParanormal;
import br.com.ordemparanormal.network.OPNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Locale;

/**
 * Grimório (regra H + aba de Ameaças do Modo Mestre):
 * - Rituais: clique conjura (validação/custo server-side);
 * - Ameaças: exibe ícone do elemento, nome, VD e arquétipo; botão Invocar
 *   (disponível no Modo Mestre; server valida permissão).
 */
public class GrimoireScreen extends Screen {
    private static final int ROW = 16;
    private int scroll = 0;
    /** aba ativa: 0 = rituais, 1 = ameaças */
    private int aba = 0;

    public GrimoireScreen() {
        super(Component.literal("§5Grimório — O Outro Lado"));
    }

    private static ResourceLocation simbolo(String elemento) {
        String el = (elemento == null ? "ENERGIA" : elemento).toLowerCase(Locale.ROOT);
        return ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID,
                "textures/ritual/simbolo_" + el + ".png");
    }

    /** Ícone 16x16 do elemento (arte dos mods de referência — ver CREDITS.md). */
    private static ResourceLocation iconeRitual(String elemento) {
        String el = (elemento == null ? "ENERGIA" : elemento).toLowerCase(Locale.ROOT);
        return ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID,
                "textures/ritual/icone_" + el + ".png");
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        renderBackground(g, mouseX, mouseY, delta);
        g.drawCenteredString(this.font, this.title, this.width / 2, 10, 0xFFAA66FF);

        // ---- Abas ----
        int tabY = 24;
        int tabX = this.width / 2 - 110;
        String tabR = (aba == 0 ? "§d[Rituais]" : "§8[Rituais]");
        String tabA = (aba == 1 ? "§4[Ameaças]" : "§8[Ameaças]");
        g.drawString(this.font, tabR, tabX, tabY, 0xFFFFFF, false);
        g.drawString(this.font, tabA, tabX + 80, tabY, 0xFFFFFF, false);
        if (ClientRituals.mestre) {
            g.drawCenteredString(this.font, Component.literal("§6[MODO MESTRE — rituais sem custo]").getString(),
                    this.width / 2, tabY + 10, 0xFFD9A0FF);
        }

        if (aba == 0) {
            renderRituais(g, mouseX, mouseY);
        } else {
            renderAmeacas(g, mouseX, mouseY);
        }
        super.render(g, mouseX, mouseY, delta);
    }

    private void renderRituais(GuiGraphics g, int mouseX, int mouseY) {
        if (ClientRituals.RITUAIS.isEmpty()) {
            g.drawCenteredString(this.font, "§7Nenhum ritual carregado. Adicione JSONs em", this.width / 2, 60, 0xFFFFFF);
            g.drawCenteredString(this.font, "§7data/<namespace>/rituais/ e use §f/reload§7.", this.width / 2, 72, 0xFFFFFF);
            return;
        }
        int visiveis = (this.height - 60) / ROW;
        scroll = Math.clamp(scroll, 0, Math.max(0, ClientRituals.RITUAIS.size() - visiveis));
        int x = this.width / 2 - 110;
        for (int i = scroll; i < ClientRituals.RITUAIS.size() && (i - scroll) < visiveis; i++) {
            ClientRituals.Ritual r = ClientRituals.RITUAIS.get(i);
            int y = 44 + (i - scroll) * ROW;
            boolean hover = mouseX >= x && mouseX <= x + 220 && mouseY >= y - 2 && mouseY <= y + 10;
            if (hover) g.fill(x - 4, y - 2, x + 224, y + 10, 0x409966CC);
            g.blit(iconeRitual(r.elemento()), x, y - 2, 0, 0, 0, 10, 10, 16, 16);
            String custo = ClientRituals.mestre ? "grátis" : r.custo() + " PE";
            String linha = "§d" + r.nome() + " §7[" + corElemento(r.elemento()) + r.elemento().toLowerCase(Locale.ROOT)
                    + "§7 · " + custo + "]";
            g.drawString(this.font, linha, x + 14, y, 0xFFFFFF, false);
        }
        g.drawCenteredString(this.font, "§8Clique para conjurar · " + ClientRituals.RITUAIS.size() + " ritual(is)",
                this.width / 2, this.height - 18, 0xFFFFFF);
    }

    private void renderAmeacas(GuiGraphics g, int mouseX, int mouseY) {
        if (ClientRituals.AMEACAS.isEmpty()) {
            g.drawCenteredString(this.font, "§7Nenhuma ameaça carregada. Adicione JSONs em", this.width / 2, 60, 0xFFFFFF);
            g.drawCenteredString(this.font, "§7data/<namespace>/ameacas/ e use §f/reload§7.", this.width / 2, 72, 0xFFFFFF);
            return;
        }
        int visiveis = (this.height - 60) / ROW;
        scroll = Math.clamp(scroll, 0, Math.max(0, ClientRituals.AMEACAS.size() - visiveis));
        int x = this.width / 2 - 110;
        for (int i = scroll; i < ClientRituals.AMEACAS.size() && (i - scroll) < visiveis; i++) {
            ClientRituals.Ameaca a = ClientRituals.AMEACAS.get(i);
            int y = 44 + (i - scroll) * ROW;
            boolean hover = mouseX >= x && mouseX <= x + 220 && mouseY >= y - 2 && mouseY <= y + 10;
            if (hover) g.fill(x - 4, y - 2, x + 224, y + 10, 0x40CC4444);
            // Ícone do elemento (símbolo ritualístico 64x64 do mod)
            g.blit(simbolo(a.elemento()), x, y - 2, 0, 0, 0, 12, 12, 64, 64);
            String linha = "§e" + a.nome() + " §7[VD " + a.vd() + " · "
                    + corElemento(a.elemento()) + a.elemento().toLowerCase(Locale.ROOT)
                    + "§7 · " + a.modelo() + "]";
            g.drawString(this.font, linha, x + 16, y, 0xFFFFFF, false);
        }
        g.drawCenteredString(this.font, "§8Clique para invocar (Modo Mestre) · " + ClientRituals.AMEACAS.size() + " ameaça(s)",
                this.width / 2, this.height - 18, 0xFFFFFF);
    }

    private String corElemento(String elemento) {
        return switch (elemento.toUpperCase(Locale.ROOT)) {
            case "SANGUE" -> "§c";
            case "MORTE" -> "§8";
            case "CONHECIMENTO" -> "§6";
            case "MEDO" -> "§f";
            default -> "§d"; // ENERGIA
        };
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int visiveis = (this.height - 60) / ROW;
        int x = this.width / 2 - 110;
        // Troca de abas
        if (mouseY >= 24 && mouseY <= 36) {
            if (mouseX >= x && mouseX <= x + 78) { aba = 0; scroll = 0; return true; }
            if (mouseX >= x + 80 && mouseX <= x + 160) { aba = 1; scroll = 0; return true; }
        }
        int rowY = 44;
        if (mouseX >= x && mouseX <= x + 220 && mouseY >= rowY - 2) {
            int idx = scroll + (int) ((mouseY - rowY + 2) / ROW);
            if (idx - scroll < visiveis && idx >= 0) {
                if (aba == 0 && idx < ClientRituals.RITUAIS.size()) {
                    ClientRituals.Ritual r = ClientRituals.RITUAIS.get(idx);
                    PacketDistributor.sendToServer(new OPNetwork.CastRitualPayload(r.id()));
                    this.onClose();
                    return true;
                }
                if (aba == 1 && idx < ClientRituals.AMEACAS.size() && ClientRituals.mestre) {
                    ClientRituals.Ameaca a = ClientRituals.AMEACAS.get(idx);
                    PacketDistributor.sendToServer(new OPNetwork.InvokeThreatPayload(a.id()));
                    this.onClose();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double dx, double dy) {
        scroll -= (int) Math.signum(dy);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
