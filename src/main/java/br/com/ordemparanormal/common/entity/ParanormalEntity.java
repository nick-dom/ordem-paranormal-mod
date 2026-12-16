package br.com.ordemparanormal.common.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Criatura paranormal genérica (regra M). O comportamento é padrão; a aparência
 * (BESTIAL / ESGUIO / FLUTUANTE / COLOSSAL) é definida pelo campo "modelo" do
 * JSON da ameaça (ou inferida do elemento) e lida pelo renderer no cliente.
 * Fallback: qualquer valor inválido vira BESTIAL — nunca renderiza quebrado.
 */
public class ParanormalEntity extends Monster {
    public ParanormalEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 12;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.ARMOR, 4.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Arquétipo visual persistido (fallback BESTIAL se vazio/inválido). */
    public String modelo() {
        String m = this.getPersistentData().getString("op_modelo");
        return switch (m) {
            case "ESGUIO", "FLUTUANTE", "COLOSSAL", "BESTIAL" -> m;
            default -> "BESTIAL";
        };
    }

    public void setModelo(String m) {
        this.getPersistentData().putString("op_modelo", m);
        this.setNoGravity("FLUTUANTE".equals(modelo()));
    }

    public boolean flutuante() {
        return "FLUTUANTE".equals(modelo());
    }

    @Override
    public void tick() {
        super.tick();
        if (flutuante() && !this.level().isClientSide) {
            // Levitação: volta suavemente para a altura de hover (~2 blocos do chão)
            if (this.onGround()) this.setDeltaMovement(this.getDeltaMovement().add(0, 0.08, 0));
        }
    }
}
