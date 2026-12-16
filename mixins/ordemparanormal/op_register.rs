// Registra os usos de /ordem na árvore de comandos do servidor (hook
// `register_commands` v1).
fn registrar_comandos(commands: &mut Vec<NativeCommand>) {
    for uso in [
        "ordem ajuda",
        "ordem ficha",
        // Assistente de criação de ficha (chat clicável)
        "ordem criar",
        "ordem criar classe <classe:word>",
        "ordem criar origem <origem:word>",
        "ordem criar ponto <atributo:word>",
        "ordem criar pronto",
        "ordem criar cancelar",
        "ordem classe <classe:word>",
        "ordem atributo <atributo:word> <valor:integer>",
        "ordem nex <valor:integer>",
        "ordem pericia <pericia:word> <grau:integer>",
        "ordem protecao <valor:integer>",
        "ordem pp <valor:integer>",
        "ordem rolar <pericia:word>",
        "ordem condicao <condicao:word>",
        "ordem maldicao <maldicao:word>",
        "ordem maldicao listar",
        "ordem maldicao remover <maldicao:word>",
        "ordem descanso",
        // Rituais (grimório clicável + execução)
        "ordem grimorio",
        "ordem rituais",
        "ordem conjurar <ritual:word>",
        "ordem aprender <ritual:word>",
        // Ameaças e modo mestre
        "ordem invocar <ameaca:word>",
        "ordem mestre",
        // Alias ultrarrápido /o (r = rolar, c = conjurar, f = ficha)
        "o",
        "o f",
        "o r <pericia:word>",
        "o c <ritual:word>",
        "o kit <kit:word>",
        "o hab <acao:word>",
        "o dica <jogador:word>",
        "o pv <jogador:word> <valor:integer>",
        "o pe <jogador:word> <valor:integer>",
        "o san <jogador:word> <valor:integer>",
        "o pp <jogador:word> <valor:integer>",
        "o nex <jogador:word> <valor:integer>",
        "o curar <jogador:word>",
        "o pedirteste <jogador:word>",
        "o estabilizar <jogador:word>",
        "o acalmar <jogador:word>",
        "o npc <acao:word>",
        "o painel",
        // v1.1: HUD configurável, iniciativa da mesa e manual
        "ordem hud <modo:word>",
        "ordem hud <modo:word> <escala:word>",
        "o hud <modo:word>",
        "ordem iniciativa",
        "o iniciativa",
        "ordem manual <pagina:integer>",
    ] {
        commands.push(NativeCommand::new(uso));
    }
}
