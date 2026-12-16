package br.com.ordemparanormal.client;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import br.com.ordemparanormal.OrdemParanormal;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * Círculo ritualístico 3D emissivo no chão (regra Q / visual offline):
 * quad com o símbolo 64x64 do elemento girando sob o conjurador por 30 ticks.
 */
@EventBusSubscriber(modid = OrdemParanormal.MODID, value = Dist.CLIENT)
public final class RitualCircleFX {
    private RitualCircleFX() {}

    public static final int DURACAO = 30; // 30 ticks = 1.5s

    public record Circle(String elemento, double x, double y, double z, long startGameTime) {}

    private static final List<Circle> ATIVOS = new ArrayList<>();

    public static void add(String elemento, double x, double y, double z) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        ATIVOS.add(new Circle(elemento == null ? "ENERGIA" : elemento, x, y, z, level.getGameTime()));
    }

    public static void tick() {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        long now = level.getGameTime();
        ATIVOS.removeIf(c -> now - c.startGameTime() > DURACAO);
    }

    private static ResourceLocation simbolo(String elemento) {
        String el = elemento == null ? "ENERGIA" : elemento.toUpperCase(Locale.ROOT);
        return ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID,
                "textures/ritual/simbolo_" + el.toLowerCase(Locale.ROOT) + ".png");
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ATIVOS.isEmpty()) return;
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null) return;

        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        PoseStack ps = event.getPoseStack();
        Vec3 cam = event.getCamera().getPosition();
        float pt = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        long now = level.getGameTime();

        List<ResourceLocation> usadas = new ArrayList<>();
        Iterator<Circle> it = ATIVOS.iterator();
        while (it.hasNext()) {
            Circle c = it.next();
            if (now - c.startGameTime() > DURACAO) { it.remove(); continue; }
            float frac = (now + pt - c.startGameTime()) / (float) DURACAO; // 0..1
            float alpha = frac > 0.8f ? (1f - frac) / 0.2f : Math.min(1f, frac * 6f + 0.3f);
            float size = 1.3f + 0.5f * frac;
            ResourceLocation tex = simbolo(c.elemento());
            if (!usadas.contains(tex)) usadas.add(tex);

            ps.pushPose();
            ps.translate(c.x() - cam.x, c.y() - cam.y + 0.06, c.z() - cam.z);
            ps.mulPose(Axis.YP.rotationDegrees((now + pt) * 1.2f));
            VertexConsumer vc = buf.getBuffer(RenderType.text(tex));
            org.joml.Matrix4f mat = ps.last().pose();
            int argb = ((int) (Mth.clamp(alpha, 0f, 1f) * 255f) << 24) | 0xFFFFFF;
            // Duas faces (frente e verso) para não sumir dependendo do ângulo
            quad(vc, mat, size, argb, true);
            quad(vc, mat, size, argb, false);
            ps.popPose();
        }
        for (ResourceLocation tex : usadas) buf.endBatch(RenderType.text(tex));
    }

    private static void quad(VertexConsumer vc, org.joml.Matrix4f mat, float s, int argb, boolean frente) {
        float a = frente ? -s : s, b = frente ? s : -s;
        vc.addVertex(mat, a, 0, a).setUv(0, 0).setColor(argb).setLight(0xF000F0);
        vc.addVertex(mat, a, 0, b).setUv(0, 1).setColor(argb).setLight(0xF000F0);
        vc.addVertex(mat, b, 0, b).setUv(1, 1).setColor(argb).setLight(0xF000F0);
        vc.addVertex(mat, b, 0, a).setUv(1, 0).setColor(argb).setLight(0xF000F0);
    }
}
