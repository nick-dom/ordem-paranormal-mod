package br.com.ordemparanormal.client;

import br.com.ordemparanormal.OrdemParanormal;
import br.com.ordemparanormal.network.OPNetwork;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Keybinds do cliente:
 * K = ficha · R = recarregar · G = reação defensiva · V = menu radial de habilidades.
 */
@EventBusSubscriber(modid = OrdemParanormal.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class OPClientEvents {
    private OPClientEvents() {}

    public static final KeyMapping OPEN_FICHA = new KeyMapping(
            "key.ordemparanormal.ficha", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.ordemparanormal");
    public static final KeyMapping RECARREGAR = new KeyMapping(
            "key.ordemparanormal.recarregar", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.ordemparanormal");
    public static final KeyMapping REACAO = new KeyMapping(
            "key.ordemparanormal.reacao", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.ordemparanormal");
    public static final KeyMapping RADIAL = new KeyMapping(
            "key.ordemparanormal.radial", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.ordemparanormal");

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN_FICHA);
        event.register(RECARREGAR);
        event.register(REACAO);
        event.register(RADIAL);
    }

    @EventBusSubscriber(modid = OrdemParanormal.MODID, value = Dist.CLIENT)
    public static final class GameEvents {
        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            while (OPEN_FICHA.consumeClick()) {
                if (mc.player != null && mc.screen == null) {
                    mc.setScreen(new CharacterScreen());
                }
            }
            while (RECARREGAR.consumeClick()) {
                if (mc.player != null) {
                    PacketDistributor.sendToServer(new OPNetwork.ReloadPayload());
                }
            }
            while (REACAO.consumeClick()) {
                if (mc.player != null) {
                    PacketDistributor.sendToServer(new OPNetwork.ReactionPayload());
                }
            }
            while (RADIAL.consumeClick()) {
                if (mc.player != null && mc.screen == null) {
                    mc.setScreen(new RadialMenuScreen());
                }
            }
            // Círculos ritualísticos expirados (30 ticks)
            RitualCircleFX.tick();
        }
    }
}
