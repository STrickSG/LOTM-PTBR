package de.jakob.lotm.beyonders.abilities.abyss;

import de.jakob.lotm.beyonders.abilities.abyss.blood.BloodClaws;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.ClientBeyonderCache;
import de.jakob.lotm.util.helper.ParticleUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;



public class DemonicClawsAbility extends ToggleAbility {

    private static final int TICK_RATE = 10;

    public DemonicClawsAbility(String id) {
        super(id);
        hasOptimalDistance = false;
        autoClear = false;
        canBeCopied = false;
        canBeUsedInArtifact = false;
        canBeShared = false;
        tickRate = TICK_RATE;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("abyss", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0; // paid per melee hit instead
    }

    @Override
    public MutableComponent getName() {
        if (ClientBeyonderCache.localSequence() <= 2) return Component.translatable("ability.lotmcraft.bloody_claws");
        return super.getName();
    }

    private static boolean isClawTier(LivingEntity entity) {
        BloodClaws.Tier tier = BloodClaws.tierOf(entity);
        return tier == BloodClaws.Tier.DEMONIC || tier == BloodClaws.Tier.BLOODY;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        if (!isClawTier(entity)) return;
        BloodClaws.setActive(entity, true);
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        BloodClaws.setActive(entity, false);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!isClawTier(entity)) {
            cancel(serverLevel, entity);
            return;
        }
        boolean bloody = BloodClaws.tierOf(entity) == BloodClaws.Tier.BLOODY;
        ParticleUtil.spawnSphereParticles(serverLevel, bloody ? BloodClaws.BLOOD : BloodClaws.FILTH,
                entity.position().add(0, 1, 0), 0.8, 10);
    }
}