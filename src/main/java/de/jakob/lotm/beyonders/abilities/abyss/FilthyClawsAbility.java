package de.jakob.lotm.beyonders.abilities.abyss;

import de.jakob.lotm.beyonders.abilities.abyss.blood.BloodClaws;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
public class FilthyClawsAbility extends Ability {
    //tuning
    private static final int HOLD_TICKS = 5 * 20;// 5s per charge
    private static final int COLOR = 0xFF6B5E10;

    public FilthyClawsAbility(String id) {
        super(id, 1);
        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInArtifact = false;
        canBeShared = false;
        canBeUsedByNPC = false;
        isHoldable(HOLD_TICKS);
    }
    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("abyss", 7));
    }
    @Override
    public boolean hasNativeAbility(LivingEntity entity, boolean ignoreCreativeMode) {
        if ("abyss".equals(BeyonderData.getPathway(entity, true))) {
            int seq = BeyonderData.getSequence(entity, false, true);
            if (seq < 5 || seq > 7) return false;
        }
        return super.hasNativeAbility(entity, ignoreCreativeMode);
    }
    @Override
    protected float getSpiritualityCost() {
        return 20;
    }
    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        if (BloodClaws.tierOf(player) != BloodClaws.Tier.FILTHY) return;
        if (BloodClaws.isFull(player)) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.filthy_claws_ability.you_are_already_fully_charged", "You are already fully charged.").withColor(COLOR));
            return;
        }
        int charges = BloodClaws.addCharge(player);
        ParticleUtil.spawnSphereParticles(serverLevel, BloodClaws.FILTH, player.position().add(0, 1, 0), 0.8, 30);
        AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.filthy_claws_ability.filth_charges_s_s", "Filth charges: %s/%s", String.valueOf(charges), String.valueOf(BloodClaws.MAX_CHARGES)).withColor(COLOR));
    }
}