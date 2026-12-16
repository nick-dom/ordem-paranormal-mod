package br.com.ordemparanormal.common.blocks;

import br.com.ordemparanormal.common.RpgData;
import br.com.ordemparanormal.common.Skill;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;

/**
 * Bloco de Pista (regra J): configurado pelo mestre via /ordem pista, guarda
 * perícia exigida, DT, texto da pista e estado. Clique direito dispara o teste:
 * sucesso revela a pista (+1 PP); falha por 5 ou mais perde tempo da cena;
 * Desastre (1 natural) danifica a pista.
 */
public class PistaBlock extends BaseEntityBlock {

    public PistaBlock(Properties props) {
        super(props);
    }

    @Override
    protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(PistaBlock::new);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PistaBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof net.minecraft.server.level.ServerLevel server && player instanceof net.minecraft.server.level.ServerPlayer sp) {
            BlockEntity be = level.getBlockEntity(pos);
            CompoundTag cfg = be instanceof PistaBlockEntity pbe ? pbe.cfg() : new CompoundTag();
            if (!cfg.contains("skill")) {
                sp.sendSystemMessage(Component.literal(
                        "§7[OP] Pista não configurada. Use §e/ordem pista <pericia> <dt> <texto...>§7 mirando no bloco."));
                return InteractionResult.CONSUME;
            }
            RpgData data = RpgData.get(sp);
            if (!data.isCreated()) return InteractionResult.CONSUME;

            Skill skill = Skill.byName(cfg.getString("skill"));
            int dt = cfg.getInt("dt");
            String texto = cfg.getString("texto");
            boolean solved = cfg.getBoolean("solved");

            if (skill == null) return InteractionResult.CONSUME;
            if (skill.trainedOnly && data.skillTraining(skill) == Skill.DESTREINADO) {
                sp.sendSystemMessage(Component.literal("§c[OP] " + skill.name() + " exige treinamento."));
                return InteractionResult.CONSUME;
            }
            if (solved) {
                sp.sendSystemMessage(Component.literal("§7[OP] Esta pista já foi descoberta."));
                return InteractionResult.CONSUME;
            }

            var roll = data.rollSkill(skill);
            boolean desastre = roll.chosen() == 1;
            if (desastre) {
                if (be instanceof PistaBlockEntity pbe2) {
                    CompoundTag c = pbe2.cfg();
                    c.putBoolean("solved", true);
                    c.putBoolean("danificada", true);
                    pbe2.setCfg(c);
                }
                sp.sendSystemMessage(Component.literal("§4[OP] DESASTRE (1 natural)! §cA pista foi danificada."));
                server.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS, 1f, 0.6f);
                return InteractionResult.CONSUME;
            }

            if (roll.total() >= dt) {
                if (be instanceof PistaBlockEntity pbe2) {
                    CompoundTag c = pbe2.cfg();
                    c.putBoolean("solved", true);
                    pbe2.setCfg(c);
                }
                sp.sendSystemMessage(Component.literal("§a[OP] §6PISTA DESCOBERTA:§r " + texto
                        + " §7(" + skill.name() + " " + roll.total() + " vs DT " + dt + ")"));
                data.addPrestige(1);
                data.applyAndSync(sp);
                server.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 1f, 1.5f);
            } else {
                boolean failBy5 = roll.total() <= dt - 5;
                sp.sendSystemMessage(Component.literal("§c[OP] Falha §7(" + skill.name() + " " + roll.total()
                        + " vs DT " + dt + ")." + (failBy5 ? " §cA cena perde tempo (urgência avança)!" : "")));
            }
            return InteractionResult.CONSUME;
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
