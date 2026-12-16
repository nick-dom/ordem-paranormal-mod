package br.com.ordemparanormal.common.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Catalisador Elemental (Cap. 3 — rituais): um ritual conjurado por um agente
 * a até 4 blocos de um catalisador do mesmo elemento tem custo reduzido em 1 PE.
 * O Medo não possui catalisador físico — é invocado, não contido.
 */
public class CatalisadorElementalBlock extends Block {
    private final String elemento;

    public CatalisadorElementalBlock(String elemento, Properties props) {
        super(props);
        this.elemento = elemento;
    }

    public String elemento() {
        return elemento;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            player.sendSystemMessage(Component.literal(
                    "§5[OP] Catalisador de §d" + elemento
                            + "§5 ativo. Rituais deste elemento a até 4 blocos custam §e-1 PE§5."));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
