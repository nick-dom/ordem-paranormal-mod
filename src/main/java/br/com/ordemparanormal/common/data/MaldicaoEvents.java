package br.com.ordemparanormal.common.data;

import br.com.ordemparanormal.OrdemParanormal;
import br.com.ordemparanormal.common.weapon.OPGunItem;
import com.google.gson.JsonObject;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Random;

/**
 * Eventos do sistema de maldições:
 * - passo de 1s aplicando os efeitos periódicos;
 * - armas amaldiçoadas (Bancada Amaldiçoada) têm 2% de chance por acerto de
 *   "corromper" o portador com uma maldição aleatória.
 */
@EventBusSubscriber(modid = OrdemParanormal.MODID)
public final class MaldicaoEvents {

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer sp
                && !sp.level().isClientSide() && sp.tickCount % 20 == 0) {
            MaldicaoManager.tick(sp);
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Pre event) {
        if (event.getSource().getEntity() instanceof ServerPlayer attacker
                && !attacker.level().isClientSide()) {
            CompoundTag mods = OPGunItem.readMods(attacker.getMainHandItem());
            if (mods.getBoolean("amaldicoada") && attacker.getRandom().nextFloat() < 0.02f
                    && !MaldicaoLoader.MALDICOES.isEmpty()) {
                ResourceLocation id = MaldicaoLoader.MALDICOES.keySet().toArray(ResourceLocation[]::new)[
                        new Random().nextInt(MaldicaoLoader.MALDICOES.size())];
                MaldicaoManager.aplicar(attacker, id.toString());
                JsonObject m = MaldicaoLoader.MALDICOES.get(id);
                String nome = m != null && m.has("nome") ? m.get("nome").getAsString() : id.getPath();
                attacker.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "§5[OP] A arma amaldiçoada cobra seu preço: §c" + nome + "§5."));
            }
        }
    }
}
