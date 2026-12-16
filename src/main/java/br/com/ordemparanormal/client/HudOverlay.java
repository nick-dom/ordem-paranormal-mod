package br.com.ordemparanormal.client;

import br.com.ordemparanormal.OrdemParanormal;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * HUD de PV (vermelho), PE (azul) e SAN (roxo) — recuros do agente, no canto superior esquerdo.
 * Renderiza somente quando a ficha foi criada.
 */
@EventBusSubscriber(modid = OrdemParanormal.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class HudOverlay {
    private HudOverlay() {}

    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, "rpg_hud"),
                HudOverlay::render);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        if (!ClientRpgData.isCreated()) return;

        int x = 6, y = 6, w = 110, h = 11, gap = 15;

        // PV
        bar(g, x, y, w, h, ClientRpgData.currentPv(), ClientRpgData.pvMax(), 0xFFC62828, 0xFF4A0F0F, "PV");
        // PE
        bar(g, x, y + (h + gap), w, h, ClientRpgData.currentPe(), ClientRpgData.peMax(), 0xFF1565C0, 0xFF0A2140, "PE");
        // SAN
        bar(g, x, y + 2 * (h + gap), w, h, ClientRpgData.currentSan(), ClientRpgData.sanMax(), 0xFF6A1B9A, 0xFF2A0F3A, "SAN");
    }

    private static void bar(GuiGraphics g, int x, int y, int w, int h, int cur, int max, int fg, int bg, String label) {
        if (max <= 0) return;
        cur = Math.clamp(cur, 0, max);
        g.fill(x, y, x + w, y + h, bg);
        int fill = (int) Math.round(w * (cur / (double) max));
        if (fill > 0) g.fill(x, y, x + fill, y + h, fg);
        String text = label + " " + cur + "/" + max;
        g.drawString(Minecraft.getInstance().font, text, x + 2, y + (h - 8) / 2 + 1, 0xFFFFFFFF, true);
    }
}
