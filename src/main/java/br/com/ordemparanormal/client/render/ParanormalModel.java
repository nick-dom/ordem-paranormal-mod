package br.com.ordemparanormal.client.render;

import br.com.ordemparanormal.OrdemParanormal;
import br.com.ordemparanormal.common.entity.ParanormalEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Modelo 3D nativo (Java puro, sem GeckoLib) com 3 geometrias sob o mesmo root:
 * BESTIAL (tronco inclinado, garras nos 2 braços), ESGUIO (fino e alto, tique
 * nervoso) e FLUTUANTE (núcleo flutuante com satélites orbitais). COLOSSAL
 * reutiliza a geometria BESTIAL com escala do renderer e passos mais lentos.
 */
public class ParanormalModel extends HierarchicalModel<ParanormalEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, "paranormal"), "main");

    private final ModelPart root;
    private final ModelPart bestial, esguio, flutuante;
    private final ModelPart bHead, bBody, bArmL, bArmR, bLegL, bLegR;
    private final ModelPart eHead, eBody, eArmL, eArmR, eLegL, eLegR;
    private final ModelPart fCore, fOrbit;

    public ParanormalModel(ModelPart root) {
        this.root = root;
        this.bestial = root.getChild("bestial");
        this.esguio = root.getChild("esguio");
        this.flutuante = root.getChild("flutuante");
        this.bHead = bestial.getChild("cabeca");
        this.bBody = bestial.getChild("tronco");
        this.bArmL = bestial.getChild("braco_esq");
        this.bArmR = bestial.getChild("braco_dir");
        this.bLegL = bestial.getChild("perna_esq");
        this.bLegR = bestial.getChild("perna_dir");
        this.eHead = esguio.getChild("cabeca");
        this.eBody = esguio.getChild("tronco");
        this.eArmL = esguio.getChild("braco_esq");
        this.eArmR = esguio.getChild("braco_dir");
        this.eLegL = esguio.getChild("perna_esq");
        this.eLegR = esguio.getChild("perna_dir");
        this.fCore = flutuante.getChild("nucleo");
        this.fOrbit = flutuante.getChild("orbita");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // ---- BESTIAL: quadrúpede pesado, tronco inclinado, braços-garra ----
        PartDefinition b = root.addOrReplaceChild("bestial", CubeListBuilder.create(), PartPose.offset(0, 0, 0));
        b.addOrReplaceChild("cabeca", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-4f, -7f, -4f, 8, 8, 8), PartPose.offset(0, 5, -8));
        b.addOrReplaceChild("tronco", CubeListBuilder.create().texOffs(0, 16)
                        .addBox(-5f, -8f, -7f, 10, 14, 16), PartPose.offset(0, 12, 0));
        b.addOrReplaceChild("braco_esq", CubeListBuilder.create().texOffs(40, 16)
                        .addBox(-2f, 0f, -2f, 4, 14, 4), PartPose.offsetAndRotation(-7, 8, -6, -1.15f, 0f, 0.1f));
        b.addOrReplaceChild("braco_dir", CubeListBuilder.create().texOffs(56, 16)
                        .addBox(-2f, 0f, -2f, 4, 14, 4), PartPose.offsetAndRotation(7, 8, -6, -1.15f, 0f, -0.1f));
        b.addOrReplaceChild("perna_esq", CubeListBuilder.create().texOffs(0, 44)
                        .addBox(-2f, 0f, -2f, 4, 10, 4), PartPose.offset(-2.5f, 14, 4));
        b.addOrReplaceChild("perna_dir", CubeListBuilder.create().texOffs(0, 44)
                        .addBox(-2f, 0f, -2f, 4, 10, 4), PartPose.offset(2.5f, 14, 4));

        // ---- ESGUIO: alto, fino, braços caídos ----
        PartDefinition e = root.addOrReplaceChild("esguio", CubeListBuilder.create(), PartPose.offset(0, 0, 0));
        e.addOrReplaceChild("cabeca", CubeListBuilder.create().texOffs(24, 0)
                        .addBox(-3f, -6f, -3f, 6, 6, 6), PartPose.offset(0, 2, 0));
        e.addOrReplaceChild("tronco", CubeListBuilder.create().texOffs(0, 16)
                        .addBox(-3f, -16f, -1.5f, 6, 16, 3), PartPose.offset(0, 18, 0));
        e.addOrReplaceChild("braco_esq", CubeListBuilder.create().texOffs(48, 16)
                        .addBox(-1.5f, 0f, -1.5f, 3, 14, 3), PartPose.offsetAndRotation(-4.5f, 17, 0, 0.1f, 0f, 0.15f));
        e.addOrReplaceChild("braco_dir", CubeListBuilder.create().texOffs(48, 16)
                        .addBox(-1.5f, 0f, -1.5f, 3, 14, 3), PartPose.offsetAndRotation(4.5f, 17, 0, 0.1f, 0f, -0.15f));
        e.addOrReplaceChild("perna_esq", CubeListBuilder.create().texOffs(0, 44)
                        .addBox(-1.5f, 0f, -1.5f, 3, 6, 3), PartPose.offset(-1.5f, 18, 0));
        e.addOrReplaceChild("perna_dir", CubeListBuilder.create().texOffs(0, 44)
                        .addBox(-1.5f, 0f, -1.5f, 3, 6, 3), PartPose.offset(1.5f, 18, 0));

        // ---- FLUTUANTE: núcleo (UV de cabeça p/ os olhos emissivos) + satélites ----
        PartDefinition f = root.addOrReplaceChild("flutuante", CubeListBuilder.create(), PartPose.offset(0, 0, 0));
        f.addOrReplaceChild("nucleo", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4f, -4f, -4f, 8, 8, 8), PartPose.offset(0, 14, 0));
        PartDefinition orb = f.addOrReplaceChild("orbita", CubeListBuilder.create(), PartPose.offset(0, 14, 0));
        orb.addOrReplaceChild("sat1", CubeListBuilder.create().texOffs(32, 0)
                .addBox(-1.5f, -1.5f, -1.5f, 3, 3, 3), PartPose.offset(8, 0, 0));
        orb.addOrReplaceChild("sat2", CubeListBuilder.create().texOffs(32, 0)
                .addBox(-1.5f, -1.5f, -1.5f, 3, 3, 3), PartPose.offset(-8, 1, 0));
        orb.addOrReplaceChild("sat3", CubeListBuilder.create().texOffs(32, 0)
                .addBox(-1.5f, -1.5f, -1.5f, 3, 3, 3), PartPose.offset(0, -1, 8));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(ParanormalEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        String m = entity.modelo();
        boolean colossal = m.equals("COLOSSAL");
        String eff = colossal ? "BESTIAL" : m;
        this.bestial.visible = eff.equals("BESTIAL");
        this.esguio.visible = eff.equals("ESGUIO");
        this.flutuante.visible = eff.equals("FLUTUANTE");

        float vel = colossal ? 0.5f : 1f; // passos pesados no COLOSSAL
        float swing = limbSwing * 0.6662f * vel;

        // BESTIAL
        if (this.bestial.visible) {
            this.bBody.xRot = 0.35f; // tronco inclinado para frente
            this.bHead.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.7f;
            this.bHead.xRot = headPitch * Mth.DEG_TO_RAD * 0.7f + 0.25f;
            this.bLegL.xRot = Mth.cos(swing) * 1.1f * limbSwingAmount;
            this.bLegR.xRot = Mth.cos(swing + Mth.PI) * 1.1f * limbSwingAmount;
            // garras oscilam; ataque balança os dois braços
            float ataque = entity.getAttackAnim(0f);
            this.bArmL.xRot = -1.15f + Mth.sin(ageInTicks * 0.1f) * 0.08f - ataque * 1.4f;
            this.bArmR.xRot = -1.15f + Mth.sin(ageInTicks * 0.1f + 1f) * 0.08f - ataque * 1.4f;
        }
        // ESGUIO: movimento lento e espasmódico
        if (this.esguio.visible) {
            this.eHead.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5f + Mth.sin(ageInTicks * 0.17f) * 0.12f;
            this.eHead.xRot = headPitch * Mth.DEG_TO_RAD * 0.5f;
            this.eHead.zRot = Mth.sin(ageInTicks * 0.3f) * 0.12f; // tique nervoso
            this.eBody.xRot = 0.05f;
            this.eLegL.xRot = Mth.cos(swing) * 0.6f * limbSwingAmount;
            this.eLegR.xRot = Mth.cos(swing + Mth.PI) * 0.6f * limbSwingAmount;
            this.eArmL.xRot = 0.1f + Mth.sin(ageInTicks * 0.35f) * 0.05f;
            this.eArmR.xRot = 0.1f + Mth.sin(ageInTicks * 0.35f + 0.9f) * 0.05f;
        }
        // FLUTUANTE: levitação senoidal + satélites orbitais
        if (this.flutuante.visible) {
            this.fCore.y = 14f + Mth.sin(ageInTicks * 0.1f) * 1.6f;
            this.fCore.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6f;
            this.fOrbit.y = this.fCore.y;
            this.fOrbit.yRot = ageInTicks * 0.08f;
            this.fOrbit.xRot = ageInTicks * 0.05f;
        }
    }
}
