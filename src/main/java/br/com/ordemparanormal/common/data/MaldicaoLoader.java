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
 * Carregador data-driven de MALDIÇÕES (Cap. 4 / regra N — adaptação dos loot
 * modifiers do mod de referência do guga para JSON próprio).
 * Arquivos: data/&lt;namespace&gt;/maldicoes/*.json
 *
 * Schema: {
 *   "nome": "Maldição Ardente", "elemento": "ENERGIA",
 *   "periodo_ticks": 600,
 *   "efeitos": ["effect:minecraft:weakness:0:200", "fire:60", "message:Você queima por dentro."]
 * }
 * Efeito "effect" = efeito de poção (id, amplificador, ticks);
 * "fire" = incêndio por N ticks; "message" = aviso ao jogador.
 */
public class MaldicaoLoader extends SimpleJsonResourceReloadListener {
    public static final Map<ResourceLocation, JsonObject> MALDICOES = new HashMap<>();

    public MaldicaoLoader() {
        super(new Gson(), "maldicoes");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager rm, ProfilerFiller profiler) {
        MALDICOES.clear();
        for (var e : files.entrySet()) {
            try {
                JsonObject obj = e.getValue().getAsJsonObject();
                GsonHelper.getAsString(obj, "nome");
                GsonHelper.getAsInt(obj, "periodo_ticks");
                GsonHelper.getAsJsonArray(obj, "efeitos");
                MALDICOES.put(e.getKey(), obj);
            } catch (Exception ignored) {
            }
        }
    }
}
