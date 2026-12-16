package br.com.ordemparanormal.common;

/** Atributos do sistema Ordem Paranormal RPG v0.2 (1 a 5; iniciais 1, +4 pontos, máx 3 na criação). */
public enum RpgAttribute {
    AGILIDADE("Agilidade", "AGI"),
    FORCA("Força", "FOR"),
    INTELECTO("Intelecto", "INT"),
    PRESENCA("Presença", "PRE"),
    VIGOR("Vigor", "VIG");

    public final String displayName;
    public final String abbr;

    RpgAttribute(String displayName, String abbr) {
        this.displayName = displayName;
        this.abbr = abbr;
    }

    /** Valor inicial padrão (todos começam em 1). */
    public static final int START_VALUE = 1;
    /** Pontos extras para distribuir na criação. */
    public static final int CREATION_POINTS = 4;
    /** Máximo de um atributo na criação de personagem. */
    public static final int CREATION_MAX = 3;
    /** Máximo absoluto. */
    public static final int MAX = 5;
}
