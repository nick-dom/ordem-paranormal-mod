package br.com.ordemparanormal.common.blocks;

import br.com.ordemparanormal.common.Formulas;
import br.com.ordemparanormal.common.RpgData;
import br.com.ordemparanormal.common.weapon.OPItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Baú da Ordem (regra G): requisita itens respeitando os limites de categoria
 * da Patente (Tabela 3.1). Negociador concede +1 item Cat III.
 */
public class BauDaOrdemBlock extends Block {

    public BauDaOrdemBlock(Properties props) {
        super(props);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof net.minecraft.server.level.ServerLevel && player instanceof ServerPlayer sp) {
            RpgData data = RpgData.get(sp);
            if (!data.isCreated()) {
                sp.sendSystemMessage(Component.literal("§cCrie sua ficha primeiro (tecla K)."));
                return InteractionResult.CONSUME;
            }
            int pp = data.prestige();
            String patente = Formulas.patente(pp);
            int lim1 = 2, lim2 = 0, lim3 = 0;
            if (pp >= 20) { lim1 = 3; lim2 = 1; }
            if (pp >= 50) { lim2 = 2; lim3 = 1; }
            if (pp >= 100) { lim2 = 3; lim3 = 2; }
            if (pp >= 200) { lim3 = 3; }
            if ("negociador".equalsIgnoreCase(data.trilha())) lim3 += 1;

            sp.sendSystemMessage(Component.literal("§4===== BAÚ DA ORDEM — " + patente.toUpperCase() + " ====="));
            sp.sendSystemMessage(Component.literal(
                    "§7Cat I: §e" + data.requisitedCount(1) + "/" + lim1
                            + "  §7Cat II: §e" + data.requisitedCount(2) + "/" + lim2
                            + "  §7Cat III: §e" + data.requisitedCount(3) + "/" + lim3 + "§7 (por missão)"));
            sp.sendSystemMessage(Component.literal(
                    "§7Requisitar: §e/bau <item> §7· Zerar: §e/bau resetar §7· Cat I: cicatrizante, pistola, espingarda, fuzil_de_caca, faca, machado, protecao_leve, escudo_op, balas_leves, cartuchos, flechas, granadas…"));
            sp.sendSystemMessage(Component.literal(
                    "§7Cat II: fuzil_de_assalto, katana, montante, protecao_pesada, balas_pesadas, submetralhadora §7· Cat III: motosserra"));
            return InteractionResult.CONSUME;
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
