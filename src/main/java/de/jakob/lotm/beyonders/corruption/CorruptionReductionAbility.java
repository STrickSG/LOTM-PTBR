package de.jakob.lotm.beyonders.corruption;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

//made as example
public abstract class CorruptionReductionAbility extends Ability {
    @Nullable
    private final String targetPathway;
    private final float amount;
    protected CorruptionReductionAbility(String id, float cooldownSeconds, @Nullable String targetPathway, float amount) {
        super(id, cooldownSeconds);
        this.targetPathway = targetPathway;
        this.amount = amount;
    }
    /** Override to pick the pathway dynamically, e.g. the caster's current pathway. */
    @Nullable
    protected String resolveTargetPathway(ServerPlayer player) {
        return targetPathway;
    }
    protected float getReductionAmount(ServerPlayer player) {
        return amount;
    }
    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) return;
        CorruptionManager.reduceTemporary(player, resolveTargetPathway(player), getReductionAmount(player));
    }
}