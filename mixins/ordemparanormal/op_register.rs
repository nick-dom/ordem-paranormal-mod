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
    ] {
        commands.push(NativeCommand::new(uso));
    }
}
