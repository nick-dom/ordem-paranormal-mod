package br.com.ordemparanormal.common;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Balanceamento configurável (regra S1: zero hardcode de balanceamento).
 * Valores do livro como padrão; ajustáveis em config/ordemparanormal-common.toml.
 */
public final class OPConfig {
    private OPConfig() {}

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue ROUND_TICKS;
    public static final ModConfigSpec.IntValue SCENE_END_TICKS;
    public static final ModConfigSpec.IntValue DYING_TICKS;
    public static final ModConfigSpec.IntValue MADNESS_TICKS;
    public static final ModConfigSpec.IntValue BLEED_DAMAGE_SIDES;
    public static final ModConfigSpec.IntValue BLEED_DT;
    public static final ModConfigSpec.IntValue MASSIVE_DAMAGE_FORT_DT;
    public static final ModConfigSpec.DoubleValue MOB_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.BooleanValue AUTO_NEX_CLUES;
    public static final ModConfigSpec.BooleanValue AUTO_NEX_KILLS;
    public static final ModConfigSpec.IntValue AUTO_NEX_PTS_PER_LEVEL;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ROUND_TICKS = b.comment("Duração de 1 rodada em ticks (livro: 6s = 120)").defineInRange("roundTicks", 120, 20, 24000);
        SCENE_END_TICKS = b.comment("Ticks fora de combate para encerrar a cena (livro: 15s = 300)").defineInRange("sceneEndTicks", 300, 20, 24000);
        DYING_TICKS = b.comment("Ticks do estado Morrendo (livro: 3 rodadas = 360)").defineInRange("dyingTicks", 360, 20, 24000);
        MADNESS_TICKS = b.comment("Ticks do estado Enlouquecendo (livro: 3 rodadas = 360)").defineInRange("madnessTicks", 360, 20, 24000);
        BLEED_DAMAGE_SIDES = b.comment("Faces do dado de dano de Sangrando (livro: 1d6)").defineInRange("bleedSides", 6, 2, 20);
        BLEED_DT = b.comment("DT do teste de Vigor para encerrar Sangrando (livro: 20)").defineInRange("bleedDt", 20, 1, 40);
        MASSIVE_DAMAGE_FORT_DT = b.comment("DT base do teste de Fortitude contra Dano Massivo (livro: 15)").defineInRange("massiveDamageDt", 15, 1, 40);
        MOB_DAMAGE_MULTIPLIER = b.comment("Multiplicador de dano de mobs vanilla contra jogadores com ficha (Survival vs Mesa)").defineInRange("mobDamageMultiplier", 1.0, 0.1, 10.0);
        AUTO_NEX_CLUES = b.comment("Ganho automático de NEX ao descobrir pistas").define("autoNexFromClues", true);
        AUTO_NEX_KILLS = b.comment("Ganho automático de NEX ao derrotar ameaças paranormais").define("autoNexFromKills", true);
        AUTO_NEX_PTS_PER_LEVEL = b.comment("Pontos de progressão necessários para +5% de NEX").defineInRange("autoNexPointsPerLevel", 3, 1, 20);
        SPEC = b.build();
    }
}
