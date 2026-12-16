package br.com.ordemparanormal.client;

import br.com.ordemparanormal.OrdemParanormal;
import br.com.ordemparanormal.client.render.ParanormalModel;
import br.com.ordemparanormal.client.render.ParanormalRenderer;
import br.com.ordemparanormal.common.entity.OPEntities;
import br.com.ordemparanormal.common.weapon.OPGunItem;
import br.com.ordemparanormal.common.weapon.OPItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

import java.util.List;

/**
 * Setup do cliente (visual offline):
 * - Predicados de modelo: armas mudam de aparência com Silenciador/Mira Laser;
 * - Camada e renderer das criaturas paranormais;
 * - Validador de texturas: garante que os assets críticos estão empacotados no jar
 *   (zero textura rosa/preta — qualquer JSON custom que faltar textura cai no
 *   fallback do renderer/símbolo padrão).
 */
@EventBusSubscriber(modid = OrdemParanormal.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class OPClientSetup {
    private OPClientSetup() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            // Predicados das armas de fogo (leem as modificações gravadas no item)
            List<Item> armasDeFogo = List.of(
                    OPItems.PISTOLA.get(), OPItems.REVOLVER.get(), OPItems.SUBMETRALHADORA.get(),
                    OPItems.ESPINGARDA.get(), OPItems.FUZIL_DE_CACA.get(), OPItems.FUZIL_DE_ASSALTO.get());
            for (Item arma : armasDeFogo) {
                registrarPredicados(arma);
            }
            validarTexturas();
        });
    }

    private static void registrarPredicados(Item arma) {
        ResourceLocation sil = ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, "silenciado");
        ResourceLocation laser = ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, "laser");
        ItemProperties.register(arma, sil, (stack, level, entity, seed) ->
                OPGunItem.readMods(stack).getBoolean("silenciador") ? 1f : 0f);
        ItemProperties.register(arma, laser, (stack, level, entity, seed) ->
                OPGunItem.readMods(stack).getBoolean("mira_laser") ? 1f : 0f);
    }

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ParanormalModel.LAYER, ParanormalModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(OPEntities.PARANORMAL.get(), ParanormalRenderer::new);
    }

    /** Texturas críticas do jar: avisa no log se alguma não estiver empacotada. */
    private static void validarTexturas() {
        String[] criticas = {
                "textures/entity/paranormal_bestial.png",
                "textures/entity/paranormal_esguio.png",
                "textures/entity/paranormal_flutuante.png",
                "textures/entity/paranormal_bestial_glow.png",
                "textures/entity/paranormal_esguio_glow.png",
                "textures/entity/paranormal_flutuante_glow.png",
                "textures/ritual/simbolo_sangue.png",
                "textures/ritual/simbolo_morte.png",
                "textures/ritual/simbolo_conhecimento.png",
                "textures/ritual/simbolo_energia.png",
                "textures/ritual/simbolo_medo.png",
        };
        var rm = net.minecraft.client.Minecraft.getInstance().getResourceManager();
        for (String caminho : criticas) {
            ResourceLocation rl = ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID, caminho);
            if (!rm.getResource(rl).isPresent()) {
                com.mojang.logging.LogUtils.getLogger().warn(
                        "[Ordem Paranormal] Textura critica ausente no jar: {} — fallback aplicado.", caminho);
            }
        }
    }
}
