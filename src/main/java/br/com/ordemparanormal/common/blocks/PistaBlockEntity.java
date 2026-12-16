package br.com.ordemparanormal.common.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Configuração da pista: perícia, DT, texto, urgência e estado. */
public class PistaBlockEntity extends BlockEntity {
    public PistaBlockEntity(BlockPos pos, BlockState state) {
        super(OPBlockEntities.PISTA.get(), pos, state);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("pista", cfg());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("pista")) {
            setCfg(tag.getCompound("pista"));
        }
    }

    public CompoundTag cfg() {
        var be = getPersistentData();
        return be.contains("cfg") ? be.getCompound("cfg") : new CompoundTag();
    }

    public void setCfg(CompoundTag c) {
        getPersistentData().put("cfg", c);
        setChanged();
    }
}
