package br.com.ordemparanormal.client;

import br.com.ordemparanormal.network.OPNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Menu radial/barra rápida (tecla V): ativa habilidades de Classe/Origem sem
 * abrir menus. Cada entrada envia um payload C2S (validação e custo no server).
 */
public class RadialMenuScreen extends Screen {
    private record Entry(String label, String hint, Runnable action) {}

    private final List<Entry> entries = List.of(
            new Entry("Poder de Origem", "Usa o poder da sua origem (1/cena)",
                    () -> PacketDistributor.sendToServer(new OPNetwork.UsePowerPayload())),
            new Entry("Ataque Especial", "Combatente · 2 PE: +5 no próximo ataque (escala com NEX)",
                    () -> PacketDistributor.sendToServer(new OPNetwork.UseAbilityPayload("ataque_especial"))),
            new Entry("Perito", "Especialista · 2 PE: +1d6 na próxima perícia",
                    () -> PacketDistributor.sendToServer(new OPNetwork.UseAbilityPayload("perito"))),
            new Entry("Eclético", "Especialista · 2 PE: próxima perícia destreinada conta como treinada",
                    () -> PacketDistributor.sendToServer(new OPNetwork.UseAbilityPayload("ecletico"))),
            new Entry("Abrir Grimório", "Conjura rituais (precisa do item Grimório)",
                    () -> PacketDistributor.sendToServer(new OPNetwork.UseAbilityPayload("grimorio"))));

    public RadialMenuScreen() {
        super(Component.literal("§6Habilidades — Menu Rápido"));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        renderBackground(g, mouseX, mouseY, delta);
        g.drawCenteredString(this.font, this.title, this.width / 2, 10, 0xFFFFCC66);

        int bw = 300, bh = 20;
        int x = this.width / 2 - bw / 2;
        int y = 34;
        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            boolean hover = mouseX >= x && mouseX <= x + bw && mouseY >= y && mouseY <= y + bh;
            if (hover) g.fill(x - 3, y - 2, x + bw + 3, y + bh + 2, 0x50AA88DD);
            g.fill(x, y, x + bw, y + bh, 0x88301F3F);
            g.drawString(this.font, "§e" + e.label(), x + 6, y + 6, 0xFFFFFF, false);
            if (hover) {
                g.drawCenteredString(this.font, "§7" + e.hint(), this.width / 2, this.height - 20, 0xFFFFFF);
            }
            y += bh + 4;
        }
        g.drawCenteredString(this.font, "§8Clique para ativar · ESC para fechar", this.width / 2, this.height - 32, 0xFFFFFF);
        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int bw = 300, bh = 20;
        int x = this.width / 2 - bw / 2;
        int y = 34;
        for (Entry e : entries) {
            if (mouseX >= x && mouseX <= x + bw && mouseY >= y && mouseY <= y + bh) {
                e.action();
                onClose();
                return true;
            }
            y += bh + 4;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
