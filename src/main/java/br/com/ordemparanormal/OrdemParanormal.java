package br.com.ordemparanormal;

import br.com.ordemparanormal.common.OPCommands;
import br.com.ordemparanormal.common.OPConfig;
import br.com.ordemparanormal.common.OPEvents;
import br.com.ordemparanormal.common.OrdemCommands;
import br.com.ordemparanormal.common.CombatEvents;
import br.com.ordemparanormal.common.RestEvents;
import br.com.ordemparanormal.common.invest.InvestigationEvents;
import br.com.ordemparanormal.common.data.RitualLoader;
import br.com.ordemparanormal.common.data.ThreatLoader;
import br.com.ordemparanormal.common.weapon.OPItems;
import br.com.ordemparanormal.network.OPNetwork;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

/**
 * Ordem Paranormal RPG — adaptação do sistema v0.2 Beta (Capítulos 1 a 4) para o Minecraft.
 * Alvo: NeoForge 1.21.1.
 */
@Mod(OrdemParanormal.MODID)
public final class OrdemParanormal {
    public static final String MODID = "ordemparanormal";
    /** 1 rodada do RPG = 6 segundos = 120 ticks (configurável em config/ordemparanormal-common.toml). */
    public static final int ROUND_TICKS = 120;

    public OrdemParanormal(IEventBus modBus, ModContainer container) {
        OPNetwork.register(modBus);
        OPItems.register(modBus);
        br.com.ordemparanormal.common.entity.OPEntities.register(modBus);
        container.registerConfig(ModConfig.Type.COMMON, OPConfig.SPEC);

        NeoForge.EVENT_BUS.register(OPEvents.class);
        NeoForge.EVENT_BUS.register(OPCommands.class);
        NeoForge.EVENT_BUS.register(OrdemCommands.class);
        NeoForge.EVENT_BUS.register(CombatEvents.class);
        NeoForge.EVENT_BUS.register(RestEvents.class);
        NeoForge.EVENT_BUS.register(InvestigationEvents.class);
        NeoForge.EVENT_BUS.register(ReloadListeners.class);
    }

    /** Carrega os dados data-driven (rituais e ameaças) a cada /reload. */
    @EventBusSubscriber(modid = OrdemParanormal.MODID)
    public static final class ReloadListeners {
        @SubscribeEvent
        public static void onAddReloadListeners(AddReloadListenerEvent event) {
            event.addListener(new RitualLoader());
            event.addListener(new ThreatLoader());
            event.addListener(new br.com.ordemparanormal.common.data.MaldicaoLoader());
        }
    }
}
