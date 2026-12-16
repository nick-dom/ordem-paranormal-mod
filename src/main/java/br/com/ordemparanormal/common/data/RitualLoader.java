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
 * Carregador data-driven de RITUAIS (regra H). Arquivos: data/&lt;namespace&gt;/rituais/*.json
 * O mod NUNCA inventa rituais: os JSONs são criados pelo mestre/usuário.
 *
 * Schema (v0.2 — estrutura extensível):
 * { "elemento": "SANGUE|MORTE|CONHECIMENTO|ENERGIA|MEDO", "circulo": 1,
 *   "custo_pe": 1, "execucao": "PADRAO|MOVIMENTO|COMPLETA|REACAO",
 *   "alcance": "PESSOAL|TOQUE|CURTO|MEDIO|LONGO", "alvo": "1 ser",
 *   "duracao": "INSTANTANEA|CENA|SUSTENTADA",
 *   "resistencia": "VONTADE_PARCIAL|FORTITUDE_ANULA|NENHUMA",
 *   "acao_script": "damage_entity:2d6:SANGUE" }
 */
public class RitualLoader extends SimpleJsonResourceReloadListener {
    public static final Map<ResourceLocation, JsonObject> RITUAIS = new HashMap<>();

    public RitualLoader() {
        super(new Gson(), "rituais");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager rm, ProfilerFiller profiler) {
        RITUAIS.clear();
        for (var e : files.entrySet()) {
            try {
                JsonObject obj = e.getValue().getAsJsonObject();
                // valida campos essenciais
                GsonHelper.getAsString(obj, "elemento");
                GsonHelper.getAsInt(obj, "circulo", 1);
                RITUAIS.put(e.getKey(), obj);
            } catch (Exception ex) {
                // JSON inválido: ignora e continua (log reduzido)
            }
        }
    }
}
