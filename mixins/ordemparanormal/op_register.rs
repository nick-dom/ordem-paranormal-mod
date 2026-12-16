// Registra os usos de /op na árvore de comandos do servidor (API 8).
// Injetado no início de Game::native_register_commands.
fn registrar_comandos(commands: &mut Vec<NativeCommand>) {
    for uso in [
        "op ajuda",
        "op ficha",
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
    ] {
        commands.push(NativeCommand::new(uso));
    }
}
