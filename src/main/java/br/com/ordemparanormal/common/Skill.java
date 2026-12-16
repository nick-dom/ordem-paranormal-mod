package br.com.ordemparanormal.common;

/**
 * As 28 perícias da v0.2 (Tabela 2.1, Capítulo 2), com atributo-base,
 * se exige treinamento e se sofre penalidade de carga.
 */
public enum Skill {
    ACROBACIA(RpgAttribute.AGILIDADE, false, true),
    ADESTRAMENTO(RpgAttribute.PRESENCA, true, false),
    ARTES(RpgAttribute.PRESENCA, true, false),
    ATLETISMO(RpgAttribute.FORCA, false, false),
    ATUALIDADES(RpgAttribute.INTELECTO, false, false),
    CIENCIAS(RpgAttribute.INTELECTO, true, false),
    CRIME(RpgAttribute.AGILIDADE, true, true),
    DIPLOMACIA(RpgAttribute.PRESENCA, false, false),
    ENGANACAO(RpgAttribute.PRESENCA, false, false),
    FORTITUDE(RpgAttribute.VIGOR, false, false),
    FURTIVIDADE(RpgAttribute.AGILIDADE, false, true),
    INICIATIVA(RpgAttribute.AGILIDADE, false, false),
    INTIMIDACAO(RpgAttribute.PRESENCA, false, false),
    INTUICAO(RpgAttribute.INTELECTO, false, false),
    INVESTIGACAO(RpgAttribute.INTELECTO, false, false),
    LUTA(RpgAttribute.FORCA, false, false),
    MEDICINA(RpgAttribute.INTELECTO, true, false),
    OCULTISMO(RpgAttribute.INTELECTO, true, false),
    PERCEPCAO(RpgAttribute.PRESENCA, false, false),
    PILOTAGEM(RpgAttribute.AGILIDADE, true, false),
    PONTARIA(RpgAttribute.AGILIDADE, false, false),
    PROFISSAO(RpgAttribute.INTELECTO, true, false),
    REFLEXOS(RpgAttribute.AGILIDADE, false, false),
    RELIGIAO(RpgAttribute.PRESENCA, true, false),
    SOBREVIVENCIA(RpgAttribute.INTELECTO, false, false),
    TATICA(RpgAttribute.INTELECTO, true, false),
    TECNOLOGIA(RpgAttribute.INTELECTO, true, false),
    VONTADE(RpgAttribute.PRESENCA, false, false);

    /** Graus de treinamento (v0.2): destreinado, treinado, veterano, expert. */
    public static final int DESTREINADO = 0;
    public static final int TREINADO = 1;
    public static final int VETERANO = 2;
    public static final int EXPERT = 3;

    public final RpgAttribute baseAttribute;
    /** Perícia "somente treinada": não pode ser usada destreinado. */
    public final boolean trainedOnly;
    /** Perícia sofre penalidade de carga. */
    public final boolean loadPenalty;

    Skill(RpgAttribute baseAttribute, boolean trainedOnly, boolean loadPenalty) {
        this.baseAttribute = baseAttribute;
        this.trainedOnly = trainedOnly;
        this.loadPenalty = loadPenalty;
    }

    /** Bônus da perícia pelo grau de treinamento: +0/+5/+10/+15. */
    public static int bonusFor(int training) {
        return training * 5;
    }

    public static String trainingName(int training) {
        return switch (training) {
            case TREINADO -> "Treinado";
            case VETERANO -> "Veterano";
            case EXPERT -> "Expert";
            default -> "Destreinado";
        };
    }

    public static Skill byName(String name) {
        if (name == null) return null;
        try {
            return valueOf(name.toUpperCase().replace('-', '_'));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
