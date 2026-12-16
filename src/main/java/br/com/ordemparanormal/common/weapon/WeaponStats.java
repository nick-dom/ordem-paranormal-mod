package br.com.ordemparanormal.common.weapon;

import java.util.HashMap;
import java.util.Map;

/**
 * Estatísticas de armas da v0.2 (Capítulo 3). Registradas por id de item;
 * os valores-padrão vêm do livro, mas TUDO pode ser sobrescrito pelo arquivo
 * config/ordem_weapon_stats.json (regra S1 e compatibilidade R com mods externos).
 */
public final class WeaponStats {
    public enum Tipo { CORPO, FOGO }

    public record Stat(Tipo tipo, int diceCount, int diceSides, int criticaExtra,
                       int categoria, String municao, boolean somaAtributo) {
        public String danoString() {
            return diceCount + "d" + diceSides;
        }
    }

    private static final Map<String, Stat> STATS = new HashMap<>();

    private WeaponStats() {}

    static {
        // ---- Corpo a corpo (dano soma FOR) ----
        put("faca", new Stat(Tipo.CORPO, 1, 4, 0, 1, null, true));
        put("punhal", new Stat(Tipo.CORPO, 1, 4, 0, 0, null, true));
        put("bastao", new Stat(Tipo.CORPO, 1, 6, 0, 0, null, true));
        put("martelo", new Stat(Tipo.CORPO, 1, 8, 0, 1, null, true));
        put("machete", new Stat(Tipo.CORPO, 1, 6, 0, 1, null, true));
        put("lanca", new Stat(Tipo.CORPO, 1, 8, 0, 1, null, true));
        put("cajado", new Stat(Tipo.CORPO, 1, 6, 0, 0, null, true));
        put("katana", new Stat(Tipo.CORPO, 1, 10, 0, 2, null, true));
        put("machado", new Stat(Tipo.CORPO, 1, 8, 0, 1, null, true));
        put("montante", new Stat(Tipo.CORPO, 2, 6, 0, 2, null, true));
        put("motosserra", new Stat(Tipo.CORPO, 3, 6, 0, 3, null, true));
        // ---- Fogo (não soma atributo; consomem munição) ----
        put("pistola", new Stat(Tipo.FOGO, 1, 12, 0, 1, "balas_leves", false));
        put("revolver", new Stat(Tipo.FOGO, 2, 6, 0, 1, "balas_leves", false));
        put("submetralhadora", new Stat(Tipo.FOGO, 2, 6, 0, 1, "balas_leves", false));
        put("espingarda", new Stat(Tipo.FOGO, 4, 6, 0, 1, "cartuchos", false));
        put("fuzil_de_caca", new Stat(Tipo.FOGO, 2, 8, 0, 1, "balas_pesadas", false));
        put("fuzil_de_assalto", new Stat(Tipo.FOGO, 2, 10, 0, 2, "balas_pesadas", false));
        put("arco_composto", new Stat(Tipo.FOGO, 1, 8, 0, 1, "flechas", true));
    }

    private static void put(String id, Stat s) {
        STATS.put(id, s);
    }

    public static Stat get(String itemId) {
        return STATS.get(itemId);
    }

    /** Sobrescreve/define stats (usado pelo carregador de config/ordem_weapon_stats.json). */
    public static void override(String itemId, Stat s) {
        STATS.put(itemId, s);
    }

    public static boolean isLoaded() {
        return !STATS.isEmpty();
    }
}
