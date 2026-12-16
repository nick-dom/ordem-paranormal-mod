package br.com.ordemparanormal.common.data;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Assinaturas visuais dos 5 elementos do Outro Lado (regra Q).
 * Sangue: vermelho viscoso · Morte: fumaça negra/cinzas · Conhecimento: runas âmbar
 * Energia: faíscas roxas/ciano · Medo: névoa fria translúcida.
 */
public final class ElementFX {
    private ElementFX() {}

    public static void spawn(ServerLevel level, Vec3 pos, String elemento, int count) {
        for (ParticleOptions p : particles(elemento)) {
            level.sendParticles(p, pos.x, pos.y + 1, pos.z, count / Math.max(1, count > 20 ? 2 : 1),
                    0.6, 0.8, 0.6, 0.05);
        }
    }

    public static ParticleOptions[] particles(String elemento) {
        return switch (elemento == null ? "" : elemento.toUpperCase()) {
            case "SANGUE" -> new ParticleOptions[]{
                    new DustParticleOptions(new Vector3f(0.45f, 0.02f, 0.02f), 1.6f),
                    ParticleTypes.FALLING_DRIPSTONE_WATER
            };
            case "MORTE" -> new ParticleOptions[]{
                    ParticleTypes.SMOKE, ParticleTypes.ASH, ParticleTypes.SCULK_SOUL
            };
            case "CONHECIMENTO" -> new ParticleOptions[]{
                    ParticleTypes.ENCHANT, ParticleTypes.END_ROD
            };
            case "ENERGIA" -> new ParticleOptions[]{
                    ParticleTypes.ELECTRIC_SPARK, ParticleTypes.WITCH
            };
            case "MEDO" -> new ParticleOptions[]{
                    ParticleTypes.WHITE_ASH, ParticleTypes.CLOUD
            };
            default -> new ParticleOptions[]{ParticleTypes.SMOKE};
        };
    }
}
