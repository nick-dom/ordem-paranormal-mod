package br.com.ordemparanormal.common;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * As 24 origens da v0.2 (Capítulo 1, Tabela 1.1 + textos). Cada origem concede
 * 2 perícias treinadas (ou "duas à escolha do mestre", no caso de Amnésico —
 * aqui representadas como duas livres) e 1 poder de origem (efeitos na Fase 3).
 */
public record Origin(String id, String nome, List<Skill> pericias, String poderNome, String poderDescricao) {

    public static final Origin AMNESICO = new Origin("amnesico", "Amnésico", List.of(),
            "Vislumbres do Passado",
            "Uma vez por missão, faça um teste de Intelecto (DT 10) para reconhecer pessoas ou lugares do seu passado. Se passar, recebe 1d4 PE temporários e, a critério do mestre, uma informação útil.");

    private static final Map<String, Origin> ALL = List.of(
            AMNESICO,
            new Origin("academico", "Acadêmico", List.of(Skill.CIENCIAS, Skill.INVESTIGACAO),
                    "Saber é Poder", "Uma vez por cena, gaste 2 PE em um teste usando Intelecto para receber +5 no teste."),
            new Origin("agente_de_saude", "Agente de Saúde", List.of(Skill.INTUICAO, Skill.MEDICINA),
                    "Técnica Medicinal", "Sempre que curar um personagem, adicione seu Intelecto no total de PV curados."),
            new Origin("artista", "Artista", List.of(Skill.ARTES, Skill.ENGANACAO),
                    "Magnum Opus", "Uma vez por missão, um personagem de uma cena de Interação o reconhece: +5 em Diplomacia, Enganação, Intuição e Intimidação contra ele."),
            new Origin("atleta", "Atleta", List.of(Skill.ACROBACIA, Skill.ATLETISMO),
                    "110%", "Uma vez por cena, gaste 2 PE em um teste de perícia usando Força ou Agilidade (exceto ataques) para receber +5."),
            new Origin("criminoso", "Criminoso", List.of(Skill.CRIME, Skill.FURTIVIDADE),
                    "O Crime Compensa", "No fim de uma missão, escolha um item encontrado para levar na próxima sem contar no limite de itens por Prestígio."),
            new Origin("cultista_arrependido", "Cultista Arrependido", List.of(Skill.ENGANACAO, Skill.OCULTISMO),
                    "Traços do Outro Lado", "Você possui um poder paranormal à sua escolha."),
            new Origin("desgarrado", "Desgarrado", List.of(Skill.FORTITUDE, Skill.SOBREVIVENCIA),
                    "Calejado", "Você recebe +5 pontos de vida."),
            new Origin("engenheiro", "Engenheiro", List.of(Skill.PROFISSAO, Skill.TECNOLOGIA),
                    "Ferramentas Favoritas", "Escolha um kit de perícia: sua categoria conta como uma abaixo da real."),
            new Origin("executivo", "Executivo", List.of(Skill.DIPLOMACIA, Skill.PROFISSAO),
                    "Processo Otimizado", "Em testes estendidos, pague 2 PE para receber +5 no teste de perícia."),
            new Origin("investigador", "Investigador", List.of(Skill.INVESTIGACAO, Skill.PERCEPCAO),
                    "Faro para Pistas", "Uma vez por cena, gaste 2 PE em um teste para procurar pistas e receber +5."),
            new Origin("lutador", "Lutador", List.of(Skill.LUTA, Skill.REFLEXOS),
                    "Mão Pesada", "Você recebe +1 em rolagens de dano com ataques corpo a corpo."),
            new Origin("magnata", "Magnata", List.of(Skill.DIPLOMACIA, Skill.PILOTAGEM),
                    "Patrocinador da Ordem", "Seu limite de crédito é sempre considerado um acima do atual."),
            new Origin("mercenario", "Mercenário", List.of(Skill.INICIATIVA, Skill.INTIMIDACAO),
                    "Posição de Combate", "No primeiro turno de cada cena, gaste 2 PE para receber uma ação de movimento adicional."),
            new Origin("militar", "Militar", List.of(Skill.PONTARIA, Skill.TATICA),
                    "Para Bellum", "Você recebe +1 em rolagens de dano com armas de fogo."),
            new Origin("operario", "Operário", List.of(Skill.FORTITUDE, Skill.PROFISSAO),
                    "Ferramentas da Profissão", "Escolha uma arma simples ou tática usável como ferramenta: sabe usá-la e recebe +2 de dano com ela."),
            new Origin("policial", "Policial", List.of(Skill.PERCEPCAO, Skill.PONTARIA),
                    "Patrulha", "Você recebe +1 em Defesa."),
            new Origin("religioso", "Religioso", List.of(Skill.RELIGIAO, Skill.VONTADE),
                    "Acalentar", "Pode usar Religião em vez de Diplomacia para acalmar; a pessoa recupera 1d6 de SAN em vez de 1."),
            new Origin("servidor_publico", "Servidor Público", List.of(Skill.INTUICAO, Skill.VONTADE),
                    "Espírito Cívico", "Ao prestar ajuda, gaste 1 PE para aumentar o bônus concedido em +2."),
            new Origin("teorico_da_conspiracao", "Teórico da Conspiração", List.of(Skill.INVESTIGACAO, Skill.OCULTISMO),
                    "Eu Já Sabia", "Você não se abala com entidades ou anomalias (não sofre condições de medo por surpresa)."),
            new Origin("ti", "T.I.", List.of(Skill.INVESTIGACAO, Skill.TECNOLOGIA),
                    "Motor de Busca", "Com acesso à internet e a critério do mestre, gaste 2 PE para substituir um teste de perícia por um teste de Tecnologia."),
            new Origin("trabalhador_rural", "Trabalhador Rural", List.of(Skill.ADESTRAMENTO, Skill.SOBREVIVENCIA),
                    "Desbravador", "Não sofre penalidade em deslocamento e Sobrevivência por clima ruim ou terreno difícil natural."),
            new Origin("trambiqueiro", "Trambiqueiro", List.of(Skill.CRIME, Skill.ENGANACAO),
                    "Impostor", "Uma vez por cena, gaste 2 PE para substituir um teste de perícia por um teste de Enganação."),
            new Origin("universitario", "Universitário", List.of(Skill.ATUALIDADES, Skill.INVESTIGACAO),
                    "Empenho", "Ao fazer um teste de perícia, gaste 2 PE para receber +1d6 no teste.")
    ).stream().collect(Collectors.toUnmodifiableMap(Origin::id, Function.identity()));

    public static Origin byId(String id) {
        if (id == null) return null;
        return ALL.get(id.toLowerCase(Locale.ROOT));
    }

    /** Lista ordenada pelo nome em PT-BR para exibição na ficha. */
    public static java.util.Collection<Origin> all() {
        return ALL.values();
    }

    public static int count() {
        return ALL.size();
    }
}
