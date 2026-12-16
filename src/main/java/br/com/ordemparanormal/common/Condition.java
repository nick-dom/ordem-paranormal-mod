package br.com.ordemparanormal.common;

import java.util.Locale;

/**
 * Condições da v0.2 (regra O). Duração padrão em ticks quando temporizada
 * (valores exatos aplicados pelo TickHandlers via OPConfig).
 */
public enum Condition {
    ABALADO(-1, "-2 em testes de perícia"),
    APAVORADO(-1, "-5 em testes e pânico"),
    ALQUEBRADO(-1, "Habilidades custam +1 PE"),
    PERTURBADO(-1, "-2 em PRE e INT + efeitos de Alquebrado"),
    ENLOUQUECENDO(360, "SAN 0 — 3 rodadas para estabilizar"),
    ATORDOADO(-1, "Sem ações (náusea/lentidão)"),
    DESPREVENIDO(-1, "-5 Defesa, -2 Reflexos"),
    CAIDO(-1, "-5 Defesa melee, deslocamento reduzido"),
    INDEFESO(-1, "-10 Defesa, falha automática em Reflexos"),
    SANGRANDO(-1, "1d6 por rodada até Vigor DT 20 ou cura"),
    MACHUCADO(-1, "PV <= 50% (habilita efeitos específicos)"),
    MORRENDO(360, "PV 0 — 3 rodadas para estabilizar"),
    INCONSCIENTE(-1, "Incapacitado");

    /** Ticks restantes; -1 = sem limite de tempo (remove-se por cura/ação). */
    public final int defaultTicks;
    public final String descricao;

    Condition(int defaultTicks, String descricao) {
        this.defaultTicks = defaultTicks;
        this.descricao = descricao;
    }

    public static Condition byName(String name) {
        if (name == null) return null;
        try {
            return valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
