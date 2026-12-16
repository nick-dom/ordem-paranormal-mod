package br.com.ordemparanormal.common.entity;

import br.com.ordemparanormal.OrdemParanormal;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Entidades do mod (regra M / visual 100% offline).
 * Uma única EntityType paramétrica: o arquétipo visual (BESTIAL, ESGUIO,
 * FLUTUANTE, COLOSSAL) vem do JSON da ameaça e é gravado no persistentData.
 */
public final class OPEntities {
    private OPEntities() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, OrdemParanormal.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<ParanormalEntity>> PARANORMAL =
            ENTITIES.register("paranormal", () -> EntityType.Builder
                    .<ParanormalEntity>of(ParanormalEntity::new, MobCategory.MONSTER)
                    .sized(1.2f, 2.6f)
                    .clientTrackingRange(10)
                    .build("paranormal"));

    @EventBusSubscriber(modid = OrdemParanormal.MODID, bus = EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        @SubscribeEvent
        public static void onAttributes(EntityAttributeCreationEvent event) {
            event.put(PARANORMAL.get(), ParanormalEntity.createAttributes().build());
        }
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
    }
}
