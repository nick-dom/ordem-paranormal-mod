package br.com.ordemparanormal.common;

import br.com.ordemparanormal.OrdemParanormal;
import br.com.ordemparanormal.common.data.ElementFX;
import br.com.ordemparanormal.common.data.ThreatLoader;
import br.com.ordemparanormal.common.entity.OPEntities;
import br.com.ordemparanormal.common.entity.ParanormalEntity;
import com.google.gson.JsonObject;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Invocação de ameaças (regra M): cria uma ParanormalEntity, aplica o template
 * data-driven (op_ameaca), define o arquétipo visual e o nome. Usada por
 * /op invocar e pelo botão Invocar do Grimório (Modo Mestre).
 */
public final class ThreatSpawner {
    private ThreatSpawner() {}

    public static boolean spawn(ServerPlayer p, String bruto) {
        if (!(p.level() instanceof ServerLevel level)) return false;
        ResourceLocation rl = ResourceLocation.tryParse(bruto.contains(":")
                ? bruto : OrdemParanormal.MODID + ":" + bruto);
        JsonObject cfg = rl == null ? null : ThreatLoader.AMEACAS.get(rl);
        if (rl == null || cfg == null) {
            p.sendSystemMessage(Component.literal("§c[OP] Ameaça desconhecida: " + bruto));
            return false;
        }
        ParanormalEntity e = OPEntities.PARANORMAL.get().create(level);
        if (e == null) return false;

        e.setModelo(modeloDe(cfg));
        e.setPos(p.getX() - p.getLookAngle().x * 3, p.getY() + 0.5, p.getZ() - p.getLookAngle().z * 3);

        String nome = cfg.has("nome") && cfg.get("nome").isJsonPrimitive()
                ? cfg.get("nome").getAsString() : rl.getPath();
        e.setCustomName(Component.literal(nome));

        // Template op_ameaca (mesmos campos de /ordem ameaca)
        CompoundTag t = new CompoundTag();
        if (cfg.has("presenca_perturbadora")) {
            var pp = cfg.getAsJsonObject("presenca_perturbadora");
            t.putInt("dt_vontade", pp.get("dt_vontade").getAsInt());
            t.putString("dano_sanidade",
                    pp.has("dano_sanidade") ? pp.get("dano_sanidade").getAsString() : "1d6");
        }
        t.putBoolean("enigma_de_medo",
                cfg.has("enigma_de_medo") && cfg.get("enigma_de_medo").getAsBoolean());
        String elemento = cfg.get("elemento").getAsString();
        t.putString("elemento", elemento);
        e.getPersistentData().put("op_ameaca", t);

        if (cfg.has("pv") && cfg.get("pv").isJsonPrimitive()) {
            var attr = e.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
            if (attr != null) {
                double pv = cfg.get("pv").getAsDouble();
                attr.setBaseValue(pv);
                e.setHealth((float) pv);
            }
        }
        if (cfg.has("defesa") && cfg.get("defesa").isJsonPrimitive()) {
            var attr = e.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
            if (attr != null) attr.setBaseValue(Math.max(0, cfg.get("defesa").getAsInt() - 10));
        }

        level.addFreshEntity(e);
        ElementFX.spawn(level, e.position(), elemento, 60);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, e.getX(), e.getY() + 1, e.getZ(), 20, 0.4, 0.6, 0.4, 0.05);
        level.playSound(null, e.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.8f, 1.4f);
        p.sendSystemMessage(Component.literal("§4[OP] §e" + nome + "§4 invocado (" + elemento
                + " · arquétipo " + e.modelo() + ")."));
        return true;
    }

    /** Arquétipo visual: campo "modelo" do JSON, ou inferido do elemento/VD. */
    public static String modeloDe(JsonObject cfg) {
        if (cfg.has("modelo") && cfg.get("modelo").isJsonPrimitive()) {
            String m = cfg.get("modelo").getAsString().toUpperCase(java.util.Locale.ROOT);
            if (m.equals("BESTIAL") || m.equals("ESGUIO") || m.equals("FLUTUANTE") || m.equals("COLOSSAL")) {
                return m;
            }
        }
        int vd = cfg.has("vd") && cfg.get("vd").isJsonPrimitive() ? cfg.get("vd").getAsInt() : 0;
        if (vd >= 7) return "COLOSSAL";
        return switch (cfg.has("elemento") ? cfg.get("elemento").getAsString() : "") {
            case "MORTE", "MEDO" -> "ESGUIO";
            case "CONHECIMENTO", "ENERGIA" -> "FLUTUANTE";
            default -> "BESTIAL"; // SANGUE e qualquer valor inválido
        };
    }
}
