package br.com.ordemparanormal.common;

import java.util.Random;

/**
 * Engine de rolagens da v0.2 (Capítulo 2, "Testes"):
 * - Atributo > 0: rola N d20 (N = valor do atributo) e usa o MAIOR + bônus de perícia.
 * - Atributo == 0: rola 2 d20 e usa o MENOR + bônus de perícia.
 * Inclui o dado de bônus do poder Perito (d6/d8/d10/d12).
 */
public final class Dice {
    private Dice() {}

    public record RollResult(int[] rolls, int chosen, int skillBonus, int bonusDiceValue, int bonusDieSides, int total) {
        public String rollsString() {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < rolls.length; i++) {
                if (i > 0) sb.append(", ");
                sb.append(rolls[i]);
            }
            return sb.append(']').toString();
        }
    }

    /** Teste de perícia padrão da v0.2. */
    public static RollResult skillTest(Random rng, int attribute, int skillBonus) {
        if (attribute > 0) {
            int[] rolls = new int[attribute];
            int max = 0;
            for (int i = 0; i < attribute; i++) {
                rolls[i] = 1 + rng.nextInt(20);
                max = Math.max(max, rolls[i]);
            }
            return new RollResult(rolls, max, skillBonus, 0, 0, max + skillBonus);
        } else {
            int[] rolls = new int[2];
            int min = Integer.MAX_VALUE;
            for (int i = 0; i < 2; i++) {
                rolls[i] = 1 + rng.nextInt(20);
                min = Math.min(min, rolls[i]);
            }
            return new RollResult(rolls, min, skillBonus, 0, 0, min + skillBonus);
        }
    }

    /** Dado de bônus (Perito): soma 1dS ao total. sides <= 0 ignora. */
    public static RollResult withBonusDie(Random rng, RollResult base, int sides) {
        if (sides <= 0) return base;
        int v = 1 + rng.nextInt(sides);
        return new RollResult(base.rolls(), base.chosen(), base.skillBonus(), v, sides, base.total + v);
    }

    public static int d(Random rng, int sides) {
        return 1 + rng.nextInt(sides);
    }

    /** "XdY+Z" simples para itens (Cicatrizante 2d8+2 etc.). */
    public static int rollExpr(Random rng, int count, int sides, int bonus) {
        int total = bonus;
        for (int i = 0; i < count; i++) total += d(rng, sides);
        return total;
    }
}
