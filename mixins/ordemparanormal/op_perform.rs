// Executa /ordem e /o ... do jogador e responde no chat (hook
// `perform_command` v1). v1.0: alias ultrarrápido /o, comandos do mestre
// (PV/PE/SAN/PP/NEX/curar/pedirteste/dica/estabilizar/acalmar), kits, NPCs,
// painel do mestre com TODOS os jogadores conectados (host e convidados LAN)
// e fan-out de cenas/membrana para a mesa inteira.
fn executar_comando(
    game: &mut Game,
    player: &NativeServerPlayer,
    command: &str,
    ran: &mut bool,
) {
    use crate::game::native_mobs::NativeSpawn;
    use crate::game::ordemparanormal::jogo;

    let primeiro = command.split_whitespace().next().unwrap_or("");
    if primeiro != "ordem" && primeiro != "o" {
        return;
    }
    ordemparanormal_util::op_diretorio();
    let uuid_str = ordemparanormal_util::op_uuid_de(player.uuid);
    jogo::definir_ativo(&uuid_str, &player.name);

    // Alias /o: r → rolar, c → conjurar, f → ficha; o resto passa igual.
    let mut command = command.to_string();
    if primeiro == "o" {
        let partes: Vec<&str> = command.split_whitespace().collect();
        let expansao = match partes.get(1).copied().unwrap_or("") {
            "r" => "rolar",
            "c" => "conjurar",
            "f" => "ficha",
            outro => outro,
        };
        command = format!("ordem {} {}", expansao, partes[2..].join(" "));
    }
    let command = command.trim_end();

    let parts: Vec<&str> = command.split_whitespace().collect();
    let sub = parts.get(1).copied().unwrap_or("");
    let alvo = parts.get(2).copied();

    // ----- Lista de jogadores conectados (host + convidados de LAN) -----
    let online: Vec<(u128, String, String)> = game
        .native_server_players()
        .iter()
        .map(|p| (p.uuid, p.name.clone(), ordemparanormal_util::op_uuid_de(p.uuid)))
        .collect();

    fn resolver(nome: &str, online: &[(u128, String, String)]) -> Option<(u128, String)> {
        let n = nome.to_lowercase();
        online
            .iter()
            .find(|(_, nome, _)| nome.to_lowercase().contains(&n) || n == nome.to_lowercase())
            .map(|(u, _, us)| (*u, us.clone()))
    }

    // ----- Comandos do mestre sobre outro agente -----
    match sub {
        "pv" | "pe" | "san" | "pp" | "nex" => {
            let Some(alvo_nome) = alvo else {
                game.native_tell(player.uuid, Text::literal(format!("Uso: /o {} <jogador> <+/-valor>", sub)));
                *ran = true;
                return;
            };
            let Some(valor) = parts.get(3).and_then(|v| v.parse::<i32>().ok()) else {
                game.native_tell(player.uuid, Text::literal(format!("Uso: /o {} <jogador> <+/-valor>", sub)));
                *ran = true;
                return;
            };
            let delta = valor;
            let Some((alvo_uuid, alvo_uuid_str)) = resolver(alvo_nome, &online) else {
                game.native_tell(player.uuid, Text::literal(format!("Jogador '{}' não está online.", alvo_nome)));
                *ran = true;
                return;
            };
            let msgs = match sub {
                "pv" => jogo::ajustar_recurso(&alvo_uuid_str, "pv", delta),
                "pe" => jogo::ajustar_recurso(&alvo_uuid_str, "pe", delta),
                "san" => jogo::ajustar_recurso(&alvo_uuid_str, "san", delta),
                "pp" => jogo::ajustar_recurso(&alvo_uuid_str, "pp", delta),
                _ => jogo::ajustar_recurso(&alvo_uuid_str, "nex", delta),
            };
            for m in &msgs {
                game.native_tell(player.uuid, ordemparanormal_util::op_msg_text(m));
            }
            for m in &msgs {
                game.native_tell(alvo_uuid, ordemparanormal_util::op_msg_text(m));
            }
            let _ = jogo::salvar_jogador(&alvo_uuid_str);
            *ran = true;
            return;
        }
        "curar" => {
            let Some(alvo_nome) = alvo else {
                game.native_tell(player.uuid, Text::literal("Uso: /o curar <jogador>"));
                *ran = true;
                return;
            };
            let Some((alvo_uuid, alvo_uuid_str)) = resolver(alvo_nome, &online) else {
                game.native_tell(player.uuid, Text::literal(format!("Jogador '{}' não está online.", alvo_nome)));
                *ran = true;
                return;
            };
            let msgs = jogo::curar_tudo(&alvo_uuid_str);
            for m in &msgs {
                game.native_tell(player.uuid, ordemparanormal_util::op_msg_text(m));
                game.native_tell(alvo_uuid, ordemparanormal_util::op_msg_text(m));
            }
            let _ = jogo::salvar_jogador(&alvo_uuid_str);
            *ran = true;
            return;
        }
        "estabilizar" | "acalmar" => {
            // Sem alvo: escolhe o primeiro jogador Morrendo/Enlouquecendo.
            let alvo_uuid_str = match alvo.and_then(|n| resolver(n, &online)) {
                Some((_, us)) => Some(us),
                None => online
                    .iter()
                    .map(|(_, _, us)| us.clone())
                    .find(|us| {
                        let e = jogo::estado_publico(us);
                        if sub == "estabilizar" { e.morrendo > 0 } else { e.enlouquecendo > 0 }
                    }),
            };
            let Some(alvo_uuid_str) = alvo_uuid_str else {
                game.native_tell(player.uuid, Text::literal(format!(
                    "Nenhum agente {}.",
                    if sub == "estabilizar" { "Morrendo" } else { "Enlouquecendo" }
                )));
                *ran = true;
                return;
            };
            let alvo_uuid = u128::from_str_radix(&alvo_uuid_str, 16).unwrap_or(0);
            let msgs = if sub == "estabilizar" {
                jogo::estabilizar(&uuid_str, &alvo_uuid_str)
            } else {
                jogo::acalmar(&uuid_str, &alvo_uuid_str)
            };
            for m in &msgs {
                game.native_tell(player.uuid, ordemparanormal_util::op_msg_text(m));
                if alvo_uuid != 0 {
                    game.native_tell(alvo_uuid, ordemparanormal_util::op_msg_text(m));
                }
            }
            let _ = jogo::salvar_jogador(&uuid_str);
            *ran = true;
            return;
        }
        "pedirteste" => {
            let Some(alvo_nome) = alvo else {
                game.native_tell(player.uuid, Text::literal("Uso: /o pedirteste <jogador> [pericia]"));
                *ran = true;
                return;
            };
            let pericia = parts.get(3).copied().unwrap_or("percepcao");
            let Some((alvo_uuid, _)) = resolver(alvo_nome, &online) else {
                game.native_tell(player.uuid, Text::literal(format!("Jogador '{}' não está online.", alvo_nome)));
                *ran = true;
                return;
            };
            let _ = game.native_title(
                alvo_uuid,
                &Text::colored("TESTE SOLICITADO!", 0xFFAA00),
                &Text::literal(format!("Role: {}", pericia)),
                5,
                60,
                20,
            );
            ordemparanormal_util::op_som(
                game,
                alvo_uuid,
                "minecraft:block.note_block.pling",
                game
                    .native_server_players()
                    .iter()
                    .find(|p| p.uuid == alvo_uuid)
                    .map(|p| p.position)
                    .unwrap_or([0.0, 64.0, 0.0]),
                1.0,
                1.5,
            );
            game.native_tell(player.uuid, Text::literal(format!("Teste de {} pedido a {}.", pericia, alvo_nome)));
            *ran = true;
            return;
        }
        "dica" => {
            let Some(alvo_nome) = alvo else {
                game.native_tell(player.uuid, Text::literal("Uso: /o dica <jogador> <mensagem>"));
                *ran = true;
                return;
            };
            let Some((alvo_uuid, _)) = resolver(alvo_nome, &online) else {
                game.native_tell(player.uuid, Text::literal(format!("Jogador '{}' não está online.", alvo_nome)));
                *ran = true;
                return;
            };
            // A mensagem vem depois do nome do jogador.
            let depois = command
                .splitn(4, ' ')
                .nth(3)
                .unwrap_or("(dica sem texto)");
            let m = jogo::Msg::novo(format!("◈ {} ◈", depois)).cor(0xFF55FF);
            game.native_tell(alvo_uuid, ordemparanormal_util::op_msg_text(&m));
            let _ = game.native_action_bar(alvo_uuid, ordemparanormal_util::op_msg_text(&m));
            game.native_tell(player.uuid, Text::literal(format!("Dica enviada a {}.", alvo_nome)));
            *ran = true;
            return;
        }
        "iniciativa" => {
            // Rolagem de iniciativa de TODOS os conectados (cena de combate).
            let mut ordem: Vec<(String, i32)> = Vec::new();
            for (u, nome, us) in &online {
                let semente = u.wrapping_mul(0x9E37_79B9) ^ jogo::semente_atual() as u128;
                let total = jogo::rolar_iniciativa(us, semente as u64);
                ordem.push((nome.clone(), total));
            }
            jogo::iniciativa_definir(ordem.clone());
            let lista: Vec<String> = ordem
                .iter()
                .map(|(n, v)| format!("{} → {}", n, v))
                .collect();
            let msg = Text::literal(format!("Iniciativa: {}", lista.join(" | ")));
            for (u, _, _) in &online {
                game.native_tell(*u, msg.clone());
            }
            *ran = true;
            return;
        }
        "kit" => {
            let Some(kit) = alvo else {
                game.native_tell(player.uuid, Text::literal("Uso: /o kit <recruta|operador|especial>"));
                *ran = true;
                return;
            };
            let Some(itens) = jogo::kit_lista(kit) else {
                game.native_tell(player.uuid, Text::literal("Kits: recruta, operador, especial."));
                *ran = true;
                return;
            };
            let mut entregues = 0;
            for (item, qtd) in &itens {
                entregues += game.native_give_items(item, *qtd);
            }
            game.native_tell(
                player.uuid,
                Text::literal(format!(
                    "Kit {} entregue ({} itens) no seu inventário: {:?}.",
                    kit,
                    entregues,
                    itens.iter().map(|(i, q)| format!("{}x{}", q, i)).collect::<Vec<_>>()
                )),
            );
            *ran = true;
            return;
        }
        "npc" => {
            let linha = command.splitn(4, ' ').nth(3).unwrap_or("");
            if parts.get(2).copied().unwrap_or("") == "criar" {
                let dim = game.dim.id().to_string();
                let pos = ordemparanormal_util::op_pos_frente(game, 2.0);
                let nome = linha.split('|').next().unwrap_or("Testemunha").trim();
                let spawn = NativeSpawn {
                    name: Some(nome.to_string()),
                    health: Some(20.0),
                    ..Default::default()
                };
                match game.native_spawn_mob(&dim, "minecraft:villager", pos, &spawn) {
                    Some(id) => {
                        for m in jogo::npc_criar(id as u32, linha) {
                            game.native_tell(player.uuid, ordemparanormal_util::op_msg_text(&m));
                        }
                    }
                    None => {
                        game.native_tell(player.uuid, Text::literal("Não consegui criar a testemunha aqui."));
                    }
                }
                *ran = true;
                return;
            }
            // falar/interrogar caem para o comando_msgs (jogo::npc_falar/interrogar).
        }
        "painel" => {
            // Painel do Mestre: cabeçalho + TODOS os jogadores conectados.
            if !jogo::mestre_ligado() {
                game.native_tell(
                    player.uuid,
                    Text::literal("Ative o modo mestre primeiro: /ordem mestre."),
                );
                *ran = true;
                return;
            }
            for m in jogo::painel_mestre_intro() {
                game.native_tell(player.uuid, ordemparanormal_util::op_msg_text(&m));
            }
            for (_, nome, us) in &online {
                let estado = jogo::estado_publico(us);
                game.native_tell(
                    player.uuid,
                    ordemparanormal_util::op_msg_text(&jogo::painel_agente(nome, &estado)),
                );
            }
            // Ações do agente específico: /o painel agente <nome>.
            if alvo == Some("agente") {
                if let Some(nome) = parts.get(3).copied() {
                    for m in jogo::painel_agente_acoes(nome) {
                        game.native_tell(player.uuid, ordemparanormal_util::op_msg_text(&m));
                    }
                }
            }
            *ran = true;
            return;
        }
        _ => {}
    }

    // ----- conjurar e invocar (efeitos no mundo) -----
    if sub == "conjurar" {
        let Some(id) = alvo else {
            game.native_tell(
                player.uuid,
                Text::literal("Uso: /ordem conjurar <ritual> — /ordem grimorio abre o menu."),
            );
            *ran = true;
            return;
        };
        let c = jogo::conjurar(&uuid_str, id);
        for m in &c.msgs {
            game.native_tell(player.uuid, ordemparanormal_util::op_msg_text(m));
        }
        ordemparanormal_util::op_aplicar_efeitos(game, player.uuid, &c.efeitos);
        let _ = jogo::salvar_jogador(&uuid_str);
        *ran = true;
        return;
    }

    if sub == "invocar" {
        let Some(id) = alvo else {
            game.native_tell(
                player.uuid,
                Text::literal(format!(
                    "Uso: /ordem invocar <ameaça>. Conhecidas: {}.",
                    crate::game::ordemparanormal::ameacas::lista_ids().join(", ")
                )),
            );
            *ran = true;
            return;
        };
        let (ameaca, msgs) = jogo::invocar_ameaca(&uuid_str, id);
        for m in &msgs {
            game.native_tell(player.uuid, ordemparanormal_util::op_msg_text(m));
        }
        if let Some(a) = ameaca {
            let pos = ordemparanormal_util::op_pos_frente(game, 4.0);
            let spawn = NativeSpawn {
                name: Some(a.nome.to_string()),
                health: Some(a.pv as f32),
                ..Default::default()
            };
            let dim = game.dim.id().to_string();
            match game.native_spawn_mob(&dim, a.entidade, pos, &spawn) {
                Some(mob_id) => {
                    // Registra a ameaça ativa (ciclo de elementos, aura, resistência).
                    jogo::ameaca_registrar(mob_id as u32, a.elemento, a.vd);
                    ordemparanormal_util::op_som(
                        game,
                        player.uuid,
                        "minecraft:entity.wither.spawn",
                        pos,
                        0.6,
                        1.4,
                    );
                }
                None => {
                    game.native_tell(
                        player.uuid,
                        Text::literal(
                            "O Outro Lado recusou a invocação aqui (chunk não carregado ou dificuldade pacífica).",
                        ),
                    );
                }
            }
        }
        let _ = jogo::salvar_jogador(&uuid_str);
        *ran = true;
        return;
    }

    // ----- Demais subcomandos: chat rico, com fan-out de mesa -----
    // `/ordem mestre` liga/desliga o Modo Mestre: ao ligar, entrega o
    // Livro do Mestre (painel interativo) no inventário de quem ativou.
    if sub == "mestre" && jogo::mestre_ligado() {
        let entregues = game.native_give_items("livro_mestre", 1);
        if entregues > 0 {
            game.native_tell(
                player.uuid,
                Text::literal("Livro do Mestre entregue: clique direito para abrir o Painel do Mestre."),
            );
        }
    }
    // Catalisador (regra v0.2): antes de conjurar, se o agente carrega o
    // catalisador do elemento do ritual, o custo cai em 1 PE (mínimo 1).
    if sub == "conjurar" || (primeiro == "o" && parts.get(1).copied() == Some("c")) {
        let id = parts.get(2).copied().unwrap_or("");
        if let Some(el) = jogo::ritual_elemento(id).map(|e| e.to_string()) {
            let catalisador = format!("ordemparanormal:catalisador_{}", el.to_lowercase());
            if game.native_count_items(&catalisador) > 0 {
                jogo::catalisador_armar(Some(el.clone()));
                game.native_tell(
                    player.uuid,
                    Text::literal(format!(
                        "Catalisador de {} detectado: -1 PE no próximo ritual.",
                        el
                    )),
                );
            } else {
                jogo::catalisador_armar(None);
            }
        }
    }
    let fanout = matches!(sub, "cena" | "membrana");
    for m in jogo::comando_msgs(&uuid_str, &player.name, command) {
        let texto = ordemparanormal_util::op_msg_text(&m);
        if fanout {
            for (u, _, _) in &online {
                game.native_tell(*u, ordemparanormal_util::op_msg_text(&m));
            }
        } else {
            game.native_tell(player.uuid, texto);
        }
    }
    let _ = jogo::salvar_jogador(&uuid_str);
    *ran = true;
}
