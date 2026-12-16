package br.com.ordemparanormal.client.render;

import br.com.ordemparanormal.OrdemParanormal;
import br.com.ordemparanormal.common.entity.ParanormalEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Renderer das criaturas paranormais (100% offline, APIs nativas):
 * texturas por arquétipo em textures/entity/ + camada emissiva (RenderType.eyes)
 * usando a textura _glow.png — olhos e veias brilham no escuro. COLOSSAL escala 2.2x.
 */
public class ParanormalRenderer extends MobRenderer<ParanormalEntity, ParanormalModel> {
    private static final ResourceLocation TEX_BESTIAL = rl("paranormal_bestial");
    private static final ResourceLocation TEX_ESGUIO = rl("paranormal_esguio");
    private static final ResourceLocation TEX_FLUTUANTE = rl("paranormal_flutuante");
    private static final ResourceLocation GLOW_BESTIAL = rl("paranormal_bestial_glow");
    private static final ResourceLocation GLOW_ESGUIO = rl("paranormal_esguio_glow");
    private static final ResourceLocation GLOW_FLUTUANTE = rl("paranormal_flutuante_glow");

    private static ResourceLocation rl(String s) {
        return ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, "textures/entity/" + s + ".png");
    }

    public ParanormalRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new ParanormalModel(ctx.bakeLayer(ParanormalModel.LAYER)), 0.9f);
        this.addLayer(new GlowLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(ParanormalEntity entity) {
        return texFor(entity, false);
    }

    @Override
    protected void scale(ParanormalEntity entity, PoseStack ps, float partialTick) {
        if (entity.modelo().equals("COLOSSAL")) ps.scale(2.2f, 2.2f, 2.2f);
    }

    private static ResourceLocation texFor(ParanormalEntity e, boolean glow) {
        return switch (e.modelo()) {
            case "ESGUIO" -> glow ? GLOW_ESGUIO : TEX_ESGUIO;
            case "FLUTUANTE" -> glow ? GLOW_FLUTUANTE : TEX_FLUTUANTE;
            default -> glow ? GLOW_BESTIAL : TEX_BESTIAL;
        };
    }

    /** Camada emissiva: desenha o modelo inteiro com a textura _glow em fullbright. */
    static final class GlowLayer extends RenderLayer<ParanormalEntity, ParanormalModel> {
        GlowLayer(RenderLayerParent<ParanormalEntity, ParanormalModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack ps, MultiBufferSource buf, int light, ParanormalEntity entity,
                           float limbSwing, float limbSwingAmount, float partialTick,
                           float ageInTicks, float netHeadYaw, float headPitch) {
            VertexConsumer vc = buf.getBuffer(RenderType.eyes(texFor(entity, true)));
            this.getParentModel().root().render(ps, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, -1);
        }
    }
}
