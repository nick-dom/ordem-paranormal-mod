// Registra os usos de /op na árvore de comandos do servidor (hook
// `register_commands` v1).
fn registrar_comandos(commands: &mut Vec<NativeCommand>) {
    for uso in [
        "op ajuda",
        "op ficha",
        // Assistente de criação de ficha (chat clicável)
        "op criar",
        "op criar classe <classe:word>",
        "op criar origem <origem:word>",
        "op criar ponto <atributo:word>",
        "op criar pronto",
        "op criar cancelar",
        "op classe <classe:word>",
        "op atributo <atributo:word> <valor:integer>",
        "op nex <valor:integer>",
        "op pericia <pericia:word> <grau:integer>",
        "op protecao <valor:integer>",
        "op pp <valor:integer>",
        "op rolar <pericia:word>",
        "op condicao <condicao:word>",
        "op maldicao <maldicao:word>",
        "op maldicao listar",
        "op maldicao remover <maldicao:word>",
        "op descanso",
        // Rituais (grimório clicável + execução)
        "op grimorio",
        "op rituais",
        "op conjurar <ritual:word>",
        "op aprender <ritual:word>",
        // Ameaças e modo mestre
        "op invocar <ameaca:word>",
        "op mestre",
    ] {
        commands.push(NativeCommand::new(uso));
    }
}
