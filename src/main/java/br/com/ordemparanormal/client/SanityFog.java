package br.com.ordemparanormal.client;

import br.com.ordemparanormal.OrdemParanormal;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * Névoa de Sanidade (regra Q, lado do mundo): conforme a SAN cai abaixo de 50%,
 * o ambiente escurece e uma névoa paranormal fecha a visão do agente.
 * Complementa a vinheta do SanityOverlay (que só desenha na GUI).
 *
 * Idéia adotada do modpack "Ecos do Outro Lado" (névoa ambiente ligada à sanidade).
 */
@EventBusSubscriber(modid = OrdemParanormal.MODID, value = Dist.CLIENT)
public final class SanityFog {
    private SanityFog() {}

    /** Corrente suavizada (0 = sem névoa, 1 = névoa máxima) para não "piscar". */
    private static float intensidade = 0f;

    @SubscribeEvent
    public static void onFogColors(ViewportEvent.ComputeFogColor event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !ClientRpgData.isCreated()) return;
        float alvo = intensidadeAlvo();
        if (alvo <= 0f && intensidade <= 0.01f) return;

        // Interpolação suave (corre para dentro e para fora)
        intensidade += (alvo - intensidade) * 0.05f;
        intensidade = Mth.clamp(intensidade, 0f, 1f);

        // Escurece o céu/cor da névoa proporcionalmente
        float escurece = 1f - 0.65f * intensidade;
        event.setRed(event.getRed() * escurece);
        event.setGreen(event.getGreen() * escurece);
        event.setBlue(event.getBlue() * escurece);
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !ClientRpgData.isCreated() || intensidade <= 0.01f) return;
        if (!(mc.level instanceof ClientLevel)) return;

        // Encurta a distância de renderização da névoa: começo e fim escalam com (1 - intensidade)
        float near = event.getNearPlaneDistance();
        float far = event.getFarPlaneDistance();
        float fator = 1f - 0.55f * intensidade; // no máximo 55% mais perto
        float novoFar = Math.max(16f, far * fator);
        float novoNear = near * fator;
        event.setNearPlaneDistance(novoNear);
        event.setFarPlaneDistance(novoFar);
        event.setCanceled(false);
    }

    /** 0 abaixo de 50% de SAN; cresce até 1 conforme se aproxima de 0. */
    private static float intensidadeAlvo() {
        int max = ClientRpgData.sanMax();
        if (max <= 0) return 0f;
        int san = Mth.clamp(ClientRpgData.currentSan(), 0, max);
        if (san >= max / 2) return 0f;
        return 1f - (san / (max * 0.5f)); // 0 → 0.5 SAN = 0..1
    }
}
