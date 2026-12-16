package br.com.ordemparanormal.common;

/**
 * Fórmulas oficiais da v0.2 (Capítulos 1, 3 e 4).
 */
public final class Formulas {
    private Formulas() {}

    /** Níveis de NEX (Tabela 1.2): 5% a 99%. */
    public static final int[] NEX_LEVELS = {5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55, 60, 65, 70, 75, 80, 85, 90, 95, 99};

    /** Limite de PE por rodada (Tabela 1.2): 1 PE no NEX 5%, +1 por nível até 20 no NEX 99%. */
    public static int limitePe(int nex) {
        int idx = nexIndex(nex);
        return idx < 0 ? 0 : idx + 1;
    }

    /** Índice do nível de NEX (0 = NEX 5%). Retorna -1 se inválido. */
    public static int nexIndex(int nex) {
        for (int i = 0; i < NEX_LEVELS.length; i++) {
            if (NEX_LEVELS[i] == nex) return i;
        }
        return -1;
    }

    /** PV máximos: base + Vigor, mais (pvPerNex + Vigor) por nível de NEX além do primeiro. */
    public static int pvMax(RpgClass clazz, int vigor, int nex) {
        int idx = Math.max(nexIndex(nex), 0);
        return clazz.pvBase + vigor + idx * (clazz.pvPerNex + vigor);
    }

    /** PE máximos: base + Presença, mais (pePerNex + Presença) por nível de NEX além do primeiro. */
    public static int peMax(RpgClass clazz, int presenca, int nex) {
        int idx = Math.max(nexIndex(nex), 0);
        return clazz.peBase + presenca + idx * (clazz.pePerNex + presenca);
    }

    /** Sanidade máxima: base + sanPerNex por nível de NEX além do primeiro. */
    public static int sanMax(RpgClass clazz, int nex) {
        int idx = Math.max(nexIndex(nex), 0);
        return clazz.sanBase + idx * clazz.sanPerNex;
    }

    /** Defesa (Capítulo 3): 10 + AGI + bônus de proteção + outros. */
    public static int defesa(int agilidade, int bonusProtecao, int outros) {
        return 10 + agilidade + bonusProtecao + outros;
    }

    /** Capacidade de carga (Capítulo 3): 5 * FOR; se FOR 0, capacidade 2. */
    public static int capacidadeCarga(int forca) {
        return forca == 0 ? 2 : 5 * forca;
    }

    /** DT padrão de habilidades (Capítulo 4): 10 + (limite de PE / 2) + atributo. */
    public static int dtPadrao(int atributoUsado, int nex) {
        return 10 + limitePe(nex) / 2 + atributoUsado;
    }

    /** Patentes (Tabela 3.1) por Pontos de Prestígio. */
    public static String patente(int pp) {
        if (pp >= 200) return "Agente de Elite";
        if (pp >= 100) return "Oficial de Operações";
        if (pp >= 50) return "Agente Especial";
        if (pp >= 20) return "Operador";
        return "Recruta";
    }
}
