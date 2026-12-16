package br.com.ordemparanormal.common.blocks;

import br.com.ordemparanormal.OrdemParanormal;
import br.com.ordemparanormal.common.weapon.OPItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class OPBlockEntities {
    private OPBlockEntities() {}

    public static final DeferredRegister<BlockEntityType<?>> BETYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, OrdemParanormal.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PistaBlockEntity>> PISTA =
            BETYPES.register("pista", () -> BlockEntityType.Builder.of(PistaBlockEntity::new,
                    OPItems.PISTA.get()).build(null));

    public static void register(IEventBus modBus) {
        BETYPES.register(modBus);
    }
}
