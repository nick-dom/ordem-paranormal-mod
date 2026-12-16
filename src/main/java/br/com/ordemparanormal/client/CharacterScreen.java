package br.com.ordemparanormal.client;

import br.com.ordemparanormal.OrdemParanormal;
import br.com.ordemparanormal.common.Formulas;
import br.com.ordemparanormal.common.Origin;
import br.com.ordemparanormal.common.RpgAttribute;
import br.com.ordemparanormal.common.RpgClass;
import br.com.ordemparanormal.common.Skill;
import br.com.ordemparanormal.network.OPNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Ficha do Agente (Capítulo 1 — passo a passo):
 *  Página 0: distribuição de atributos (todos 1, +4 pontos, máx 3) e classe.
 *  Página 1: escolha da origem (24 da v0.2).
 *  Página 2: perícias treinadas (origem + classe, com grupos "uma das duas" do Combatente).
 *  Página 3: resumo e confirmação.
 * Se a ficha já existe, mostra somente o resumo.
 */
public final class CharacterScreen extends Screen {
    private static final int ORIGINS_PER_PAGE = 10;
    private static final int SKILLS_PER_PAGE = 14;

    private int page = 0;

    // Criação
    private final int[] attrs = new int[5];
    private int pointsLeft = RpgAttribute.CREATION_POINTS;
    private RpgClass clazz = null;
    private Origin origin = null;
    private final boolean[] trained = new boolean[Skill.values().length];
    // Grupos "uma das duas" do Combatente
    private Skill pair1 = null, pair2 = null;

    // Paginação
    private int originPage = 0, skillPage = 0;
    private final List<Button> dynamicButtons = new ArrayList<>();

    public CharacterScreen() {
        super(Component.literal("Ficha do Agente — Ordem Paranormal RPG (v0.2)"));
        for (int i = 0; i < 5; i++) attrs[i] = RpgAttribute.START_VALUE;
    }

    @Override
    protected void init() {
        dynamicButtons.clear();
        if (ClientRpgData.isCreated()) {
            page = 3;
        }
        buildPage();
    }

    private void clearDynamic() {
        for (Button b : dynamicButtons) removeWidget(b);
        dynamicButtons.clear();
    }

    private Button addDyn(Button b) {
        dynamicButtons.add(b);
        return addRenderableWidget(b);
    }

    private void buildPage() {
        clearDynamic();
        int cx = this.width / 2;

        // Navegação inferior
        if (page > 0 && !ClientRpgData.isCreated()) {
            addDyn(Button.builder(Component.literal("< Voltar"), b -> { page--; init(); })
                    .bounds(cx - 200, this.height - 28, 90, 20).build());
        }
        if (page < 3 && !ClientRpgData.isCreated()) {
            addDyn(Button.builder(Component.literal("Avançar >"), b -> { page++; init(); })
                    .bounds(cx + 110, this.height - 28, 90, 20).build());
        }

        switch (page) {
            case 0 -> buildAttributesPage();
            case 1 -> buildOriginPage();
            case 2 -> buildSkillsPage();
            default -> buildReviewPage();
        }
    }

    // ---------------- Página 0: atributos + classe ----------------

    private void buildAttributesPage() {
        int x = this.width / 2 - 150, y = 40;
        addRenderableWidgetAlways(Component.literal("Distribua " + pointsLeft + " ponto(s) — todos começam em 1, máximo 3")
                .withStyle(ChatFormatting.GRAY));

        int rowY = y + 14;
        for (RpgAttribute a : RpgAttribute.values()) {
            int i = a.ordinal();
            addDyn(Button.builder(Component.literal("−"), b -> {
                if (attrs[i] > RpgAttribute.START_VALUE) { attrs[i]--; pointsLeft++; init(); }
            }).bounds(x, rowY, 20, 20).build());

            addDyn(Button.builder(Component.literal("+"), b -> {
                if (pointsLeft > 0 && attrs[i] < RpgAttribute.CREATION_MAX) { attrs[i]++; pointsLeft--; init(); }
            }).bounds(x + 150, rowY, 20, 20).build());

            rowY += 24;
        }

        int cy = rowY + 8;
        addRenderableWidgetAlways(Component.literal("Classe:").withStyle(ChatFormatting.YELLOW));
        int i = 0;
        for (RpgClass c : RpgClass.values()) {
            String label = c.displayName + (clazz == c ? "  ✓" : "");
            addDyn(Button.builder(Component.literal(label), b -> { clazz = c; resetSkillChoices(); init(); })
                    .bounds(this.width / 2 - 150 + (i % 3) * 105, cy + 14 + (i / 3) * 24, 100, 20).build());
            i++;
        }

        // Arquétipos prontos (começo rápido)
        int ay = cy + 14 + 24 + 6;
        addRenderableWidgetAlways(Component.literal("Arquétipos prontos:").withStyle(ChatFormatting.GOLD));
        String[][] arquetipos = {
                {"§cCombatente Soldado", "soldado"},
                {"§bEspecialista Investigador", "investigador"},
                {"§dOcultista Conduíte", "conduite"}};
        for (int a = 0; a < arquetipos.length; a++) {
            final String id = arquetipos[a][1];
            addDyn(Button.builder(Component.literal(arquetipos[a][0]), b -> aplicarArquetipo(id))
                    .bounds(this.width / 2 - 150 + a * 105, ay + 12, 100, 18).build());
        }
    }

    /** Preenche atributos, classe, origem e perícias automaticamente; vai direto ao resumo. */
    private void aplicarArquetipo(String id) {
        int[] a = switch (id) {
            case "soldado" -> { yield new int[]{2, 3, 1, 1, 2}; }   // AGI FOR INT PRE VIG
            case "investigador" -> { yield new int[]{2, 1, 3, 2, 1}; }
            default -> { yield new int[]{1, 1, 3, 2, 2}; }          // conduite
        };
        for (int i = 0; i < 5; i++) attrs[i] = a[i];
        pointsLeft = 0;

        List<Skill> fixas = List.of();
        switch (id) {
            case "soldado" -> {
                clazz = RpgClass.COMBATENTE;
                origin = Origin.byId("militar");
                pair1 = Skill.LUTA;
                pair2 = Skill.FORTITUDE;
                fixas = List.of(Skill.INICIATIVA, Skill.ATLETISMO, Skill.INTIMIDACAO, Skill.PERCEPCAO);
            }
            case "investigador" -> {
                clazz = RpgClass.ESPECIALISTA;
                origin = Origin.byId("investigador");
                fixas = List.of(Skill.FURTIVIDADE, Skill.CRIME, Skill.TECNOLOGIA, Skill.DIPLOMACIA,
                        Skill.ENGANACAO, Skill.INTUICAO, Skill.ATLETISMO, Skill.ACROBACIA, Skill.ATUALIDADES,
                        Skill.SOBREVIVENCIA);
            }
            default -> {
                clazz = RpgClass.OCULTISTA;
                origin = Origin.byId("cultista_arrependido");
                fixas = List.of(Skill.CIENCIAS, Skill.RELIGIAO, Skill.INVESTIGACAO, Skill.ATUALIDADES,
                        Skill.MEDICINA, Skill.SOBREVIVENCIA);
            }
        }
        resetSkillChoices();
        java.util.Arrays.fill(trained, false);
        // Preenche perícias livres até esgotar os slots
        for (Skill s : fixas) {
            if (usedFreeSlots() >= freeSkillSlots()) break;
            if (isFixedByOrigin(s) || isFixedByClass(s) || inPair(s)) continue;
            trained[s.ordinal()] = true;
        }
        page = 3;
        init();
    }

    // ---------------- Página 1: origem ----------------

    private void buildOriginPage() {
        List<Origin> list = new ArrayList<>(Origin.all());
        list.sort((a, b) -> a.nome().compareToIgnoreCase(b.nome()));
        int pages = (list.size() + ORIGINS_PER_PAGE - 1) / ORIGINS_PER_PAGE;
        originPage = Math.floorMod(originPage, pages);

        int x = this.width / 2 - 160, y = 40;
        addRenderableWidgetAlways(Component.literal("Escolha sua origem (2 perícias treinadas + 1 poder)")
                .withStyle(ChatFormatting.YELLOW));

        int rowY = y + 14;
        for (int i = originPage * ORIGINS_PER_PAGE; i < Math.min(list.size(), (originPage + 1) * ORIGINS_PER_PAGE); i++) {
            Origin o = list.get(i);
            String label = o.nome() + (origin == o ? "  ✓" : "");
            addDyn(Button.builder(Component.literal(label), b -> { origin = o; resetSkillChoices(); init(); })
                    .bounds(x, rowY, 230, 20).build());
            rowY += 24;
        }

        if (pages > 1) {
            addDyn(Button.builder(Component.literal("<"), b -> { originPage--; init(); })
                    .bounds(this.width / 2 - 170, this.height - 60, 40, 20).build());
            addDyn(Button.builder(Component.literal((originPage + 1) + "/" + pages), b -> {})
                    .bounds(this.width / 2 - 20, this.height - 60, 40, 20).build());
            addDyn(Button.builder(Component.literal(">"), b -> { originPage++; init(); })
                    .bounds(this.width / 2 + 130, this.height - 60, 40, 20).build());
        }

        if (origin != null) {
            addRenderableWidgetAlways(Component.literal(origin.poderNome() + ": " + origin.poderDescricao())
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    // ---------------- Página 2: perícias ----------------

    private int freeSkillSlots() {
        if (clazz == null) return 0;
        int intel = attrs[RpgAttribute.INTELECTO.ordinal()];
        return switch (clazz) {
            case COMBATENTE -> 1 + intel;
            case ESPECIALISTA -> 7 + intel;
            case OCULTISTA -> 3 + intel;
        };
    }

    private int usedFreeSlots() {
        int used = 0;
        for (Skill s : Skill.values()) {
            if (trained[s.ordinal()] && !isFixedByOrigin(s) && !isFixedByClass(s) && !inPair(s)) used++;
        }
        return used;
    }

    private void resetSkillChoices() {
        java.util.Arrays.fill(trained, false);
        pair1 = null;
        pair2 = null;
    }

    private boolean isFixedByOrigin(Skill s) {
        return origin != null && origin.pericias().contains(s);
    }

    private boolean isFixedByClass(Skill s) {
        return clazz == RpgClass.OCULTISTA && (s == Skill.OCULTISMO || s == Skill.VONTADE);
    }

    private boolean inPair(Skill s) {
        return clazz == RpgClass.COMBATENTE
                && (s == Skill.LUTA || s == Skill.PONTARIA || s == Skill.FORTITUDE || s == Skill.REFLEXOS);
    }

    private void buildSkillsPage() {
        if (origin == null || clazz == null) { page = 1; init(); return; }

        // Aplica origem
        for (Skill s : origin.pericias()) trained[s.ordinal()] = true;
        // Aplica fixas de classe (Ocultista)
        if (clazz == RpgClass.OCULTISTA) {
            trained[Skill.OCULTISMO.ordinal()] = true;
            trained[Skill.VONTADE.ordinal()] = true;
        }

        List<Skill> list = List.of(Skill.values());
        int pages = (list.size() + SKILLS_PER_PAGE - 1) / SKILLS_PER_PAGE;
        skillPage = Math.floorMod(skillPage, pages);

        addRenderableWidgetAlways(Component.literal("Perícias — livres: " + (freeSkillSlots() - usedFreeSlots())
                + " · fixas da origem/classe marcadas com ★").withStyle(ChatFormatting.YELLOW));

        int x = this.width / 2 - 160, y = 36;
        int rowY = y + 6;
        for (int i = skillPage * SKILLS_PER_PAGE; i < Math.min(list.size(), (skillPage + 1) * SKILLS_PER_PAGE); i++) {
            Skill s = list.get(i);
            boolean fixed = isFixedByOrigin(s) || isFixedByClass(s);
            boolean pair = inPair(s);
            boolean checked = fixed || trained[s.ordinal()]
                    || (pair && (s == pair1 || s == pair2));

            String prefix = fixed ? "★ " : (pair ? "◇ " : "");
            String label = prefix + s.name() + " (" + s.baseAttribute.abbr + ")" + (checked ? "  ✓" : "");

            final Skill fs = s;
            addDyn(Button.builder(Component.literal(label), b -> toggleSkill(fs))
                    .bounds(x + (i % 2) * 165, rowY + ((i / 2) % (SKILLS_PER_PAGE / 2)) * 22 - 0, 160, 18).build());
        }

        if (pages > 1) {
            addDyn(Button.builder(Component.literal("<"), b -> { skillPage--; init(); })
                    .bounds(this.width / 2 - 170, this.height - 60, 40, 20).build());
            addDyn(Button.builder(Component.literal((skillPage + 1) + "/" + pages), b -> {})
                    .bounds(this.width / 2 - 20, this.height - 60, 40, 20).build());
            addDyn(Button.builder(Component.literal(">"), b -> { skillPage++; init(); })
                    .bounds(this.width / 2 + 130, this.height - 60, 40, 20).build());
        }
    }

    private void toggleSkill(Skill s) {
        int ord = s.ordinal();
        if (clazz == RpgClass.COMBATENTE && inPair(s)) {
            // Grupos "uma das duas": (Luta|Pontaria) e (Fortitude|Reflexos).
            // Selecionar um substitui o outro do mesmo grupo; clicar no mesmo desmarca.
            if (s == Skill.LUTA || s == Skill.PONTARIA) {
                pair1 = (pair1 == s) ? null : s;
            } else {
                pair2 = (pair2 == s) ? null : s;
            }
            init();
            return;
        }
        if (isFixedByOrigin(s) || isFixedByClass(s)) return;

        if (!trained[ord]) {
            if (usedFreeSlots() < freeSkillSlots()) trained[ord] = true;
        } else {
            trained[ord] = false;
        }
        init();
    }

    // ---------------- Página 3: resumo/confirmar ----------------

    private void buildReviewPage() {
        if (ClientRpgData.isCreated()) {
            addRenderableWidgetAlways(Component.literal("=== FICHA DO AGENTE ===").withStyle(ChatFormatting.GOLD));
            Origin o = ClientRpgData.origin();
            RpgClass c = ClientRpgData.clazz();
            if (o != null && c != null) {
                addRenderableWidgetAlways(Component.literal(
                        o.nome() + " · " + c.displayName + " · " + Formulas.patente(ClientRpgData.prestige())
                                + " (NEX " + ClientRpgData.nex() + "%)").withStyle(ChatFormatting.YELLOW));
                addRenderableWidgetAlways(Component.literal(
                        "PV " + ClientRpgData.currentPv() + "/" + ClientRpgData.pvMax()
                                + " · PE " + ClientRpgData.currentPe() + "/" + ClientRpgData.peMax()
                                + " · SAN " + ClientRpgData.currentSan() + "/" + ClientRpgData.sanMax()));
                StringBuilder sb = new StringBuilder("Perícias treinadas: ");
                for (Skill s : Skill.values()) {
                    int t = ClientRpgData.skillTraining(s);
                    if (t > 0) sb.append(s.name()).append("(+").append(Skill.bonusFor(t)).append(") ");
                }
                addRenderableWidgetAlways(Component.literal(sb.toString()));
            }
        } else {
            boolean valid = validate().isEmpty();
            if (!valid) {
                addRenderableWidgetAlways(Component.literal(validate()).withStyle(ChatFormatting.RED));
            }
            addDyn(Button.builder(Component.literal("✔ Criar Agente"), b -> submit())
                    .bounds(this.width / 2 - 70, this.height - 70, 140, 22).build());
        }
    }

    private String validate() {
        if (pointsLeft > 0) return "Distribua todos os " + RpgAttribute.CREATION_POINTS + " pontos de atributo.";
        if (clazz == null) return "Escolha uma classe.";
        if (origin == null) return "Escolha uma origem.";
        if (clazz == RpgClass.COMBATENTE && (pair1 == null || pair2 == null))
            return "Escolha 1 entre Luta/Pontaria e 1 entre Fortitude/Reflexos.";
        if (usedFreeSlots() != freeSkillSlots())
            return "Escolha todas as perícias livres (" + usedFreeSlots() + "/" + freeSkillSlots() + ").";
        return "";
    }

    private void submit() {
        String err = validate();
        if (!err.isEmpty()) return;

        int[] skills = new int[Skill.values().length];
        for (Skill s : origin.pericias()) skills[s.ordinal()] = Skill.TREINADO;
        if (clazz == RpgClass.OCULTISTA) {
            skills[Skill.OCULTISMO.ordinal()] = Skill.TREINADO;
            skills[Skill.VONTADE.ordinal()] = Skill.TREINADO;
        }
        if (clazz == RpgClass.COMBATENTE) {
            if (pair1 != null) skills[pair1.ordinal()] = Skill.TREINADO;
            if (pair2 != null) skills[pair2.ordinal()] = Skill.TREINADO;
        }
        for (int i = 0; i < trained.length; i++) if (trained[i]) skills[i] = Skill.TREINADO;

        CompoundTag tag = new CompoundTag();
        tag.put("attrs", new IntArrayTag(attrs));
        tag.putString("clazz", clazz.name().toLowerCase());
        tag.putString("origin", origin.id());
        tag.put("skills", new IntArrayTag(skills));

        PacketDistributor.sendToServer(new OPNetwork.UpdateFichaPayload(tag));
        onClose();
    }

    // ---------------- Render ----------------

    private final List<Component> overlayLines = new ArrayList<>();

    private void addRenderableWidgetAlways(Component text) {
        overlayLines.add(text);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int y = 16;
        for (Component line : overlayLines) {
            g.drawString(this.font, line, this.width / 2 - 160, y, 0xFFFFFFFF, true);
            y += 12;
        }
        overlayLines.clear();
        g.drawCenteredString(this.font, this.title, this.width / 2, 4, 0xFFFFFFA0);

        // Selo da classe (arte dos mods de referência — ver CREDITS.md)
        String clazzId = null;
        if (ClientRpgData.isCreated() && ClientRpgData.clazz() != null) {
            clazzId = ClientRpgData.clazz().name().toLowerCase(java.util.Locale.ROOT);
        } else if (clazz != null) {
            clazzId = clazz.name().toLowerCase(java.util.Locale.ROOT);
        }
        if (clazzId != null) {
            var selo = ResourceLocation.fromNamespaceAndPath(OrdemParanormal.MODID,
                    "textures/gui/selo_" + clazzId + ".png");
            g.blit(selo, this.width - 48, 20, 0, 0, 0, 32, 32, 64, 64);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
