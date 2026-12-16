package br.com.ordemparanormal.common;

import java.util.Locale;

/**
 * Trilhas de classe (NEX 10%/40%/65%/99% — regra L). Efeito numérico implementado
 * onde viável em tempo real; os demais são registrados na ficha e resolvidos
 * pelo sistema de combate/rituais.
 */
public enum Trail {
    // Combatente
    ANIQUILADOR(RpgClass.COMBATENTE, "Reduz em 1 a categoria de uma arma favorita escolhida."),
    COMANDANTE_DE_CAMPO(RpgClass.COMBATENTE, "2 PE: concede ação de movimento ou bônus de ataque a um aliado próximo."),
    GUERREIRO(RpgClass.COMBATENTE, "+2 na margem de ameaça com armas corpo a corpo."),
    OPERACOES_ESPECIAIS(RpgClass.COMBATENTE, "+5 em Iniciativa; 2 PE por ação extra no 1º turno."),
    TROPA_DE_CHOQUE(RpgClass.COMBATENTE, "+VIG nos PV por NEX; atrai ataques de inimigos adjacentes."),
    // Especialista
    ATIRADOR_DE_ELITE(RpgClass.ESPECIALISTA, "Soma INT no dano de armas de fogo com mira."),
    INFILTRADOR(RpgClass.ESPECIALISTA, "Ataque Furtivo: +1d6 em alvos desprevenidos/flanqueados (escala com NEX)."),
    MEDICO_DE_CAMPO(RpgClass.ESPECIALISTA, "2 PE + Medicina: cura 2d10+INT em aliado adjacente."),
    NEGOCIADOR(RpgClass.ESPECIALISTA, "2 PE substitui perícia social por Diplomacia; +1 item por patente."),
    TECNICO(RpgClass.ESPECIALISTA, "Soma INT na capacidade de carga (5*FOR + INT); conserta itens em campo."),
    // Ocultista
    CONDUITE(RpgClass.OCULTISTA, "+2 PE aumenta alcance/área do ritual."),
    FLAGELADOR(RpgClass.OCULTISTA, "Paga rituais com PV (2 PV por 1 PE)."),
    GRADUADO(RpgClass.OCULTISTA, "Rituais adicionais por círculo e bônus na DT dos seus rituais."),
    INTUITIVO(RpgClass.OCULTISTA, "RD 5 contra dano de Sanidade; +5 em resistências a rituais."),
    LAMINA_PARANORMAL(RpgClass.OCULTISTA, "Usa Ocultismo no lugar de Luta/Pontaria com armas ritualísticas.");

    public final RpgClass clazz;
    public final String efeito;

    Trail(RpgClass clazz, String efeito) {
        this.clazz = clazz;
        this.efeito = efeito;
    }

    public static Trail byName(String name) {
        if (name == null) return null;
        try {
            return valueOf(name.toUpperCase(Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
