// HUD temática de Ordem Paranormal (hook `hud`).
// v1.1: painel com barras gráficas animadas (PV/PE/SAN com texturas
// próprias `ordemparanormal:gui/hud/*`), indicadores táticos (defesa,
// carga, munição, reação, condições), barra de cena/iniciativa no topo
// e pop-up de 20/1 natural. Três modos (completa/compacta/oculta, tecla
// K cicla) e escala configurável (/ordem hud).
// Desempenho: tudo é leitura de statics + retângulos/sprites no batch
// do próprio frame — nenhum cálculo pesado fora do loop de HUD.
fn desenhar_hud(game: &mut Game, batch: &mut HudBatch, corners: &mut Corners) {
    use crate::game::ordemparanormal::jogo;

    if !game.native_playing() {
        return;
    }
    let modo = jogo::hud_modo();
    if modo == 2 {
        return;
    }
    let escala = jogo::hud_escala() as f32 / 100.0;

    // ----- dados da ficha (leituras baratas de statics) -----
    let (uuid_str, _) = jogo::jogador_ativo().unwrap_or_default();
    let e = jogo::estado_publico(&uuid_str);
    let ficha_ok = e.ficha_criada;

    let pv_max = e.ficha.pv_max().max(1);
    let pe_max = e.ficha.pe_max().max(1);
    let san_max = e.san_max_atual().max(1);
    let defesa = if ficha_ok { e.defesa_total() } else { 0 };

    // ----- carga / munição (inventário local) -----
    let held = game
        .inventory
        .get(game.selected)
        .and_then(|s| s.as_ref())
        .map(|s| s.item.to_string())
        .unwrap_or_default();
    let usados: u32 = game.native_carried_items().iter().map(|(_, q)| *q).sum();
    let carga_max = jogo::carga_max_de(&uuid_str).unwrap_or(10);
    let municao_txt = {
        use crate::game::ordemparanormal::armas;
        match armas::arma_fogo(&held) {
            Some(arma) => {
                let id = format!("ordemparanormal:{}", arma.municao);
                format!("{}", game.native_count_items(&id))
            }
            None => String::new(),
        }
    };

    // ----- cena e iniciativa -----
    let cena = jogo::cena_atual();
    let iniciativa = jogo::iniciativa_lista();

    // ----- painel principal (canto superior direito) -----
    let largura = 96.0 * escala;
    let altura = 58.0 * escala;
    let mut px = 0.0_f32;
    let mut py = 0.0_f32;
    if modo == 0 {
        if !game.native_corner_shown(Corner::TopRight) {
            return;
        }
        let (bx, by) = corners.place(Corner::TopRight, largura, altura);
        px = bx;
        py = by;

        // fundo: sprite próprio com fallback para fill translúcido
        if !game.native_sprite(
            batch,
            "ordemparanormal:gui/hud/painel",
            [0.0, 0.0, 64.0, 64.0],
            [px, py, largura, altura],
        ) {
            game.native_fill(batch, [px, py, largura, altura], 0x9012_0A12);
            game.native_fill(batch, [px, py, largura, 1.0], 0xFF78_6E82);
            game.native_fill(batch, [px, py + altura - 1.0, largura, 1.0], 0xFF78_6E82);
            game.native_fill(batch, [px, py, 1.0, altura], 0xFF78_6E82);
            game.native_fill(batch, [px + largura - 1.0, py, 1.0, altura], 0xFF78_6E82);
        }

        // três barras: (rótulo, atual, máx, sprite, cor, pulso)
        let barras: [(&str, i32, i32, &str, u32, bool); 3] = [
            (
                "PV",
                e.pv,
                pv_max,
                "bar_pv",
                0xFFC8_1E28,
                pv_max > 0 && e.pv * 2 <= pv_max,
            ),
            ("PE", e.pe, pe_max, "bar_pe", 0xFFDC_A01E, false),
            ("SAN", e.san, san_max, "bar_san", 0xFF6E_3CC8, false),
        ];
        let bar_w = largura - 34.0 * escala;
        let bar_x = px + 22.0 * escala;
        for (i, (rot, atual, max, sprite, cor, pulso)) in barras.iter().enumerate() {
            let byy = py + 6.0 * escala + i as f32 * 14.0 * escala;
            // rótulo
            game.native_text(
                batch,
                rot,
                [px + 5.0 * escala, byy + 1.0 * escala],
                0xE8E4F0,
                false,
            );
            // trilho
            game.native_fill(batch, [bar_x, byy, bar_w, 7.0 * escala], 0xB010_0C14);
            // preenchimento proporcional (com pulso quando machucado)
            let frac = (*atual as f32 / *max as f32).clamp(0.0, 1.0);
            if frac > 0.0 {
                let alpha = if *pulso {
                    // pulso suave ~1 Hz usando o relógio do mundo (20 ticks/s)
                    let fase = (game.native_day_time() % 20) as f32 / 20.0;
                    let t = (fase * std::f32::consts::TAU).sin() * 0.25 + 0.75;
                    (255.0 * t) as u32
                } else {
                    255
                };
                let argb = (alpha << 24) | (cor & 0x00FF_FFFF);
                let ok = game.native_sprite(
                    batch,
                    &format!("ordemparanormal:gui/hud/{}", sprite),
                    [0.0, 0.0, 32.0 * frac, 8.0],
                    [bar_x, byy, bar_w * frac, 7.0 * escala],
                );
                if !ok {
                    game.native_fill(batch, [bar_x, byy, bar_w * frac, 7.0 * escala], argb);
                }
            }
            // marcações de 25/50/75%
            for k in 1..4 {
                let mx = bar_x + bar_w * (0.25 * k as f32);
                game.native_fill(batch, [mx, byy, 1.0, 7.0 * escala], 0x5000_0000);
            }
            // valor
            game.native_text(
                batch,
                &format!("{}/{}", atual, max),
                [px + largura - 30.0 * escala, byy + 1.0 * escala],
                0xFFFFFF,
                false,
            );
            // distorção de SAN: estática na borda da barra
            if *sprite == "bar_san" {
                let pct = e.san * 100 / san_max;
                if pct < 50 {
                    let seg = game.native_day_time() % 5;
                    for k in 0..4i64 {
                        let nx = (seg * 7 + k * 31) as f32 % bar_w.max(1.0);
                        game.native_fill(
                            batch,
                            [bar_x + nx, byy, 2.0, 2.0],
                            if pct < 25 { 0xFFB0_40FF } else { 0x6090_60E0 },
                        );
                    }
                }
            }
        }

        // ----- indicadores táticos (1 linha compacta) -----
        let ty = py + altura - 12.0 * escala;
        let mut tx = px + 6.0 * escala;
        // defesa
        if game.native_sprite(
            batch,
            "ordemparanormal:gui/hud/icon_defesa",
            [0.0, 0.0, 8.0, 8.0],
            [tx, ty, 8.0 * escala, 8.0 * escala],
        ) {
            tx += 10.0 * escala;
        }
        game.native_text(batch, &format!("{}", defesa), [tx, ty + 1.0], 0x9CC0FF, true);
        tx += 18.0 * escala;
        // carga
        if game.native_sprite(
            batch,
            "ordemparanormal:gui/hud/icon_carga",
            [0.0, 0.0, 8.0, 8.0],
            [tx, ty, 8.0 * escala, 8.0 * escala],
        ) {
            tx += 10.0 * escala;
        }
        game.native_text(
            batch,
            &format!("{}/{}", usados, carga_max),
            [tx, ty + 1.0],
            0xE8C890,
            true,
        );
        tx += 26.0 * escala;
        // munição (só com arma de fogo na mão)
        if !municao_txt.is_empty() {
            if game.native_sprite(
                batch,
                "ordemparanormal:gui/hud/icon_municao",
                [0.0, 0.0, 8.0, 8.0],
                [tx, ty, 8.0 * escala, 8.0 * escala],
            ) {
                tx += 10.0 * escala;
            }
            game.native_text(batch, &municao_txt, [tx, ty + 1.0], 0xFFE0A0, true);
        }
        // reação
        if !e.reacao.is_empty() {
            game.native_text(
                batch,
                if e.reacao == "bloqueio" { "[BLQ]" } else { "[ESQ]" },
                [px + largura - 30.0 * escala, ty + 1.0],
                0xFFAA28,
                true,
            );
        }

        // ----- ícones de condições (abaixo do painel) -----
        let mut conds: Vec<(&str, u32)> = Vec::new();
        if e.morrendo > 0 {
            conds.push(("MORRENDO", 0xFF5555));
        }
        if e.enlouquecendo > 0 {
            conds.push(("ENLOUQ.", 0xB040FF));
        }
        if e.condicoes.sangrando {
            conds.push(("SANGUE", 0xFF3344));
        }
        if e.condicoes.apavorado {
            conds.push(("PAVOR", 0xA03CD8));
        } else if e.condicoes.abalado {
            conds.push(("ABALADO", 0xFFD23C));
        }
        if e.condicoes.desprevenido {
            conds.push(("DESPREV.", 0xEEEEEE));
        }
        if e.condicoes.indefeso {
            conds.push(("INDEFESO", 0x999999));
        }
        if e.condicoes.alquebrado {
            conds.push(("ALQUEBR.", 0xB4B4BE));
        }
        if !conds.is_empty() {
            let cy = py + altura + 2.0;
            let cw = conds.len() as f32 * 44.0 * escala;
            let cx = px + largura - cw;
            for (i, (nome, cor)) in conds.iter().enumerate() {
                let ix = cx + i as f32 * 44.0 * escala;
                game.native_fill(batch, [ix, cy, 40.0 * escala, 9.0 * escala], 0x8800_0000);
                game.native_fill(
                    batch,
                    [ix, cy, 2.0 * escala, 9.0 * escala],
                    0xFF00_0000 | cor,
                );
                game.native_text(
                    batch,
                    nome,
                    [ix + 4.0 * escala, cy + 1.0 * escala],
                    *cor,
                    true,
                );
            }
        }
    } else {
        // ----- HUD compacta: uma linha única no topo direito -----
        let linha = if ficha_ok {
            format!(
                "PV {}/{} | PE {}/{} | SAN {}/{} | DEF {} | CARGA {}/{}{}",
                e.pv,
                pv_max,
                e.pe,
                pe_max,
                e.san,
                san_max,
                defesa,
                usados,
                carga_max,
                if municao_txt.is_empty() {
                    String::new()
                } else {
                    format!(" | MUN {}", municao_txt)
                }
            )
        } else {
            "Sem ficha: use /ordem criar".to_string()
        };
        let w = game.native_text_width(&linha) + 10.0;
        if !game.native_corner_shown(Corner::TopRight) {
            return;
        }
        let (bx, by) = corners.place(Corner::TopRight, w, 12.0);
        game.native_fill(batch, [bx, by, w, 12.0], 0x7812_0A12);
        game.native_text(batch, &linha, [bx + 5.0, by + 3.0], 0xE8E4F0, true);
    }

    // ----- barra de cena / iniciativa (topo centro) -----
    if !cena.is_empty() && cena != "fim" {
        let (titulo, cor) = match cena.as_str() {
            "investigacao" => ("URGÊNCIA — CENA DE INVESTIGAÇÃO", 0x00AAAA),
            "combate" => ("CENA DE COMBATE", 0xFFAA00),
            _ => ("INTERLÚDIO", 0x55FF55),
        };
        let mut linha = titulo.to_string();
        if !iniciativa.is_empty() {
            let ordem: Vec<String> = iniciativa
                .iter()
                .take(4)
                .map(|(n, v)| format!("{} ({})", n, v))
                .collect();
            linha = format!("{}  > {}", titulo, ordem.join(" | "));
        }
        let w = game.native_text_width(&linha) + 16.0;
        let bx = (batch.width - w) / 2.0;
        game.native_fill(batch, [bx, 2.0, w, 13.0], 0x8812_0A12);
        game.native_fill(batch, [bx, 2.0, w, 1.0], 0xFF00_0000 | cor);
        game.native_text(batch, &linha, [bx + 8.0, 5.0], 0xFFFFFF, true);
    }

    // ----- pop-up de crítico/desastre (acima da hotbar) -----
    if let Some((pericia, dado)) = jogo::teste_destaque() {
        let (texto, cor) = if dado == 20 {
            (
                format!("20 NATURAL — CRÍTICO! ({})", pericia),
                0xFFD23C,
            )
        } else {
            (
                format!("1 NATURAL — DESASTRE! ({})", pericia),
                0xFF4040,
            )
        };
        let w = game.native_text_width(&texto) + 12.0;
        let bx = (batch.width - w) / 2.0;
        let by = batch.height * 0.62;
        game.native_fill(batch, [bx, by, w, 14.0], 0x9000_0000);
        let glow = if dado == 20 {
            "ordemparanormal:gui/hud/glow_crit"
        } else {
            "ordemparanormal:gui/hud/glow_desastre"
        };
        let _ = game.native_sprite(batch, glow, [0.0, 0.0, 16.0, 8.0], [bx, by, 12.0, 14.0]);
        game.native_text(batch, &texto, [bx + 6.0, by + 3.0], cor, true);
    }
}
