package br.com.ordemparanormal.client;

import br.com.ordemparanormal.OrdemParanormal;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Manual do Agente — guia in-game das regras (pt-BR), sem dependências externas.
 * Conteúdo resumido dos Capítulos 1 a 4 do Ordem Paranormal RPG v0.2.
 */
public class ManualScreen extends Screen {
    private static final ResourceLocation SELO_OCULTISTA = ResourceLocation.fromNamespaceAndPath(
            OrdemParanormal.MODID, "textures/gui/selo_ocultista.png");

    private static final String[][] PAGINAS = {
            {"§6=== BEM-VINDO À ORDEM ===", "",
             "Você é um agente da Ordem Paranormal, combatendo o",
             "Outro Lado e suas Manifestações.",
             "",
             "§eSua Ficha:",
             "§fAtributos (1 a 5): AGI, FOR, INT, PRE, VIG.",
             "§fClasse: Combatente, Especialista ou Ocultista.",
             "§fOrigem: quem você era antes da Ordem.",
             "§fPerícias: treinadas (+5), veteranas (+10), expert (+15).",
             "",
             "§7Pressione §fK§7 para criar/editar sua ficha.",
             "§7Pressione §fR§7 para o Grimório (rituais e ameaças)."},

            {"§6=== TESTES ===", "",
             "§eTeste de perícia: §frole d20s = seu atributo",
             "e some o §fMAIOR§f + bônus de treinamento.",
             "Atributo 0: role 2 d20 e some o §fMENOR§f.",
             "",
             "§eDT (dificuldade): §fdefinida pelo Mestre.",
             "§eDesastre: §fnatural 1 — algo pior acontece.",
             "§eCrítico: §fnatural 20 — benefício extra.",
             "",
             "§7/perc definidas: /op rolar <pericia> [dt]",
             "§7Condições (Abalado, Apavorado, Alquebrado…)",
             "§7aplicam penalidades conforme a regra O."},

            {"§6=== COMBATE ===", "",
             "§eDefesa §f= 10 + AGI + Proteção.",
             "§ePV §f= base da classe + VIG (+ por NEX).",
             "§eSAN §f= base da classe (+ por NEX).",
             "§ePE §f= base + PRE (+ por NEX).",
             "",
             "§fArmas do mod rolam dano real (faca 1d4,",
             "montante 2d10, pistola 1d12+AGI...).",
             "§eDano Massivo: §fse dano > metade dos PV,",
             "teste Fortitude DT 15 (+2 a cada 10 acima).",
             "§ePV 0: §fMorrendo (3 rodadas p/ estabilizar)."},

            {"§6=== CLASSES ===", "",
             "§cCombatente: §fPV 20+VIG (+4/NEX), PE 2+PRE (+2/NEX).",
             "§f  1 perícia livre + INT; grupos Luta/Pontaria",
             "§f  e Fortitude/Reflexos. Mestre do combate.",
             "§bEspecialista: §fPV 16+VIG (+3/NEX), PE 3+PRE (+3/NEX).",
             "§f  7 perícias livres + INT. Investigação e técnica.",
             "§dOcultista: §fPV 12+VIG (+2/NEX), PE 4+PRE (+4/NEX).",
             "§f  SAN alta (20 base). Ocultismo e Vontade fixas.",
             "§f  Rituais: fórmulas do Outro Lado (custam PE)."},

            {"§6=== RITUAIS ===", "",
             "§fOcultistas conjuram rituais por elemento:",
             "§cSangue §8· §7Morte §8· §6Conhecimento §8· §dEnergia §8· §fMedo",
             "",
             "§eCusto: §fPE do ritual (limite PE/rodada = PE/3).",
             "§eCatalisadores: §fbloco do elemento a até 4 blocos",
             "§freduz o custo em 1 PE.",
             "§eFrasco Elemental: §fconsumido, reduz mais 2 PE.",
             "",
             "§7Grimório (tecla R) lista os rituais carregados",
             "§7em data/<namespace>/rituais/ — clique conjura."},

            {"§6=== PATENTES (PP) ===", "",
             "§fRecruta 0–19 §8· §fOperador 20–49 §8·",
             "§fAgente Especial 50–99 §8· §fOficial 100–199 §8·",
             "§fAgente de Elite 200+",
             "",
             "§fPP vêm de missões e feitos (regra G).",
             "§fNEX sobe com a patente: mais PV/PE/SAN e",
             "§facesso a rituais de círculos maiores.",
             "",
             "§7/op nex <5-99> e /op pp <+n> (operador)."},

            {"§6=== AMEAÇAS & MALDIÇÕES ===", "",
             "§fEntidades paranormais têm VD, elemento,",
             "§fresistências e vulnerabilidades (regra M).",
             "§fPresença Perturbadora: teste Vontade ou perde SAN.",
             "",
             "§eMaldições: §frituais inversos que marcam a vítima.",
             "§fA Bancada Amaldiçoada aplica uma marca aleatória",
             "§f(10%) em armas — e armas marcadas cortam fundo.",
             "§7/op maldicao <jogador> listar | add <id> | remover <id>",
             "",
             "§8Boa caçada, agente. A Ordem está com você."}
    };

    private int page = 0;

    public ManualScreen() {
        super(Component.literal("§6Manual do Agente — Ordem Paranormal RPG"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        addRenderableWidget(Button.builder(Component.literal("<"), b -> { if (page > 0) page--; })
                .bounds(cx - 100, this.height - 28, 40, 20).build());
        addRenderableWidget(Button.builder(Component.literal((page + 1) + "/" + PAGINAS.length), b -> {})
                .bounds(cx - 55, this.height - 28, 110, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> { if (page < PAGINAS.length - 1) page++; })
                .bounds(cx + 60, this.height - 28, 40, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        renderBackground(g, mouseX, mouseY, delta);
        g.drawCenteredString(this.font, this.title, this.width / 2, 8, 0xFFD9A040);

        int x = this.width / 2 - 145;
        int y = 28;
        // Selo da Ordem na primeira página
        if (page == 0) {
            g.blit(SELO_OCULTISTA, this.width / 2 + 105, 24, 0, 0, 0, 32, 32, 64, 64);
        }
        for (String line : PAGINAS[page]) {
            g.drawString(this.font, line, x, y, 0xFFFFFFFF, true);
            y += 12;
        }
        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
