package br.com.ordemparanormal.client;

import br.com.ordemparanormal.OrdemParanormal;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * HUD de urgência da Cena de Investigação (topo da tela): título da cena e
 * barra de rodadas restantes. Renderiza apenas quando a cena está ativa.
 */
@EventBusSubscriber(modid = OrdemParanormal.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class InvestigationHud {
    private InvestigationHud() {}

    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, "investigation_hud"),
                InvestigationHud::render);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        if (!ClientInvestigation.cenaAtiva) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;

        int w = g.guiWidth();
        int cx = w / 2;

        g.drawCenteredString(mc.font, Component.literal("§d§lCENA DE INVESTIGAÇÃO").getVisualOrderText(), cx, 4, 0xFFFFFF);
        g.drawCenteredString(mc.font, Component.literal(
                "§7Rodadas restantes: §e" + ClientInvestigation.rodadasRestantes
                        + "§7/" + ClientInvestigation.totalRodadas).getVisualOrderText(), cx, 16, 0xFFFFFF);

        // Barra de urgência
        int bw = 120, bh = 4, x = cx - bw / 2, y = 27;
        g.fill(x - 1, y - 1, x + bw + 1, y + bh + 1, 0xFF2A0F3A);
        g.fill(x, y, x + bw, y + bh, 0xFF3A2A4A);
        double frac = ClientInvestigation.totalRodadas > 0
                ? ClientInvestigation.rodadasRestantes / (double) ClientInvestigation.totalRodadas : 0;
        int fill = (int) Math.round(bw * Math.clamp(frac, 0, 1));
        int cor = frac > 0.5 ? 0xFFAA44DD : (frac > 0.25 ? 0xFFDD8833 : 0xFFCC2222);
        if (fill > 0) g.fill(x, y, x + fill, y + bh, cor);
    }
}
