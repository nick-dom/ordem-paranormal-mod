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

/**
 * Atmosfera de Sanidade (regra Q): vinheta escura progressiva conforme a SAN cai
 * abaixo de 50% / 25% / 10%. Renderiza por cima de tudo, sem bloquear a visão.
 */
@EventBusSubscriber(modid = OrdemParanormal.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class SanityOverlay {
    private SanityOverlay() {}

    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, "sanity_overlay"),
                SanityOverlay::render);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        if (!ClientRpgData.isCreated()) return;

        int max = ClientRpgData.sanMax();
        if (max <= 0) return;
        int san = Math.clamp(ClientRpgData.currentSan(), 0, max);
        if (san >= max / 2) return;

        double fracao = san / (double) max; // < 0.5 aqui
        int alpha;
        if (fracao < 0.10) alpha = 110;
        else if (fracao < 0.25) alpha = 80;
        else alpha = 50;

        int w = g.guiWidth(), h = g.guiHeight();
        int borda = Math.max(24, Math.min(w, h) / 5);
        // Vinheta nas quatro bordas (faixas com alpha decrescente).
        for (int i = 0; i < 4; i++) {
            int a = (alpha >> i);
            if (a <= 0) continue;
            int off = borda - i * (borda / 4);
            int col = (a << 24); // preto
            g.fill(0, 0, w, off, col);                    // topo
            g.fill(0, h - off, w, h, col);                // base
            g.fill(0, 0, off, h, col);                    // esquerda
            g.fill(w - off, 0, w, h, col);                // direita
        }
    }
}
