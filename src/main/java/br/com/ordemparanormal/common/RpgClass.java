package br.com.ordemparanormal.common;

/**
 * Classes da v0.2 (Capítulo 1). Fórmulas extraídas das CARACTERÍSTICAS DE CLASSE do livro:
 * Combatente: PV 20+Vig (+4+Vig/nível), PE 2+Pre (+2+Pre/nível), SAN 12 (+3/nível)
 * Especialista: PV 16+Vig (+3+Vig/nível), PE 3+Pre (+3+Pre/nível), SAN 16 (+4/nível)
 * Ocultista: PV 12+Vig (+2+Vig/nível), PE 4+Pre (+4+Pre/nível), SAN 20 (+5/nível)
 */
public enum RpgClass {
    COMBATENTE("Combatente", 20, 4, 2, 2, 12, 3),
    ESPECIALISTA("Especialista", 16, 3, 3, 3, 16, 4),
    OCULTISTA("Ocultista", 12, 2, 4, 4, 20, 5);

    public final String displayName;
    /** PV base na criação (antes do Vigor). */
    public final int pvBase;
    /** PV por nível de NEX (antes do Vigor). */
    public final int pvPerNex;
    /** PE base (antes da Presença). */
    public final int peBase;
    /** PE por nível de NEX (antes da Presença). */
    public final int pePerNex;
    /** SAN base. */
    public final int sanBase;
    /** SAN por nível de NEX. */
    public final int sanPerNex;

    RpgClass(String displayName, int pvBase, int pvPerNex, int peBase, int pePerNex, int sanBase, int sanPerNex) {
        this.displayName = displayName;
        this.pvBase = pvBase;
        this.pvPerNex = pvPerNex;
        this.peBase = peBase;
        this.pePerNex = pePerNex;
        this.sanBase = sanBase;
        this.sanPerNex = sanPerNex;
    }

    public static RpgClass byName(String name) {
        if (name == null || name.isEmpty()) return null;
        try {
            return valueOf(name.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
