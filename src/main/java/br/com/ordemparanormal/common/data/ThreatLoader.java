package br.com.ordemparanormal.common.data;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.HashMap;
import java.util.Map;

/**
 * Carregador data-driven de AMEAÇAS/CRATURAS PARANORMAIS (regra M).
 * Arquivos: data/&lt;namespace&gt;/ameacas/*.json — o livro v0.2 não tem bestiário,
 * então nada é inventado: templates são criados pelo usuário.
 *
 * Schema: { "vd": 1, "elemento": "MEDO", "pv": 30, "defesa": 16, "deslocamento": 9,
 *           "resistencias_dano": {"CORTE":5}, "vulnerabilidade": "CONHECIMENTO",
 *           "presenca_perturbadora": { "dt_vontade": 15, "dano_sanidade": "1d6" },
 *           "enigma_de_medo": true }
 */
public class ThreatLoader extends SimpleJsonResourceReloadListener {
    public static final Map<ResourceLocation, JsonObject> AMEACAS = new HashMap<>();

    public ThreatLoader() {
        super(new Gson(), "ameacas");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager rm, ProfilerFiller profiler) {
        AMEACAS.clear();
        for (var e : files.entrySet()) {
            try {
                JsonObject obj = e.getValue().getAsJsonObject();
                GsonHelper.getAsString(obj, "elemento");
                AMEACAS.put(e.getKey(), obj);
            } catch (Exception ignored) {
            }
        }
    }
}
