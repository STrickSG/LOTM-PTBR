package de.jakob.lotm.beyonders.abilities.common;

import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.PathwayPriorityResolver;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class ExpelCorruptionAbility extends Ability {
    public ExpelCorruptionAbility(String id) {
        super(id, 5.0f);
        this.canBeUsedByNPC = false;
        this.canBeCopied = false;
        this.cannotBeStolen = true;
        this.canBeReplicated = false;
        this.canBeUsedInArtifact = false;
        this.canBeShared = false;
        this.doesNotIncreaseDigestion = true;
    }

    @Override
    protected float getSpiritualityCost() {
        return 100f;
    }
    @Override
    public Map<String, Integer> getRequirements() {
        Map<String, Integer> reqs = new HashMap<>();
        for (String pathway : BeyonderData.pathways) reqs.put(pathway, 4);
        return reqs;
    }
    public static CorruptionTier maxRemovableTier(int sequence) {
        if (sequence >= 8) return CorruptionTier.NONE;
        if (sequence >= 5) return CorruptionTier.MINOR;
        if (sequence >= 3) return CorruptionTier.NORMAL;
        return CorruptionTier.MAJOR;
    }
    @Nullable
    public static String findTarget(ServerPlayer player) {
        CorruptionComponent component = CorruptionManager.get(player);
        CorruptionTier max = maxRemovableTier(BeyonderData.getSequence(player, false, true));
        int lowest = Integer.MAX_VALUE;
        for (CorruptionTier tier : component.getPermanent().values()) if (!tier.isAbove(max)) lowest = Math.min(lowest, tier.level());
        if (lowest == Integer.MAX_VALUE) return null;
        List<String> tied = new ArrayList<>();
        for (Map.Entry<String, CorruptionTier> e : component.getPermanent().entrySet()) if (e.getValue().level() == lowest) tied.add(e.getKey());
        String own = BeyonderData.getPathway(player, true);
        List<String> foreign = new ArrayList<>();
        for (String pathway : tied) if (!pathway.equals(own)) foreign.add(pathway);
        if (!foreign.isEmpty()) tied = foreign;
        return PathwayPriorityResolver.pickTierRecipient(player, tied, component);
    }
    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) return;
        if (!player.isCreative() && BeyonderData.getDigestionProgress(player) < 1.0f) {
            AbilityUtil.sendActionBar(player, Component.literal("You must be fully digested to expel corruption.").withColor(0xBFA7FF));
            return;
        }
        if (findTarget(player) == null) {
            AbilityUtil.sendActionBar(player, Component.literal("You have no corruption you are able to expel.").withColor(0xBFA7FF));
            return;
        }
        String pathway = findTarget(player);
        if (pathway == null) return;
        CorruptionTier after = CorruptionManager.reduceTier(player, pathway);
        BeyonderData.setDigestionProgress(player, 0f);
        AbilityUtil.sendActionBar(player, Component.literal("Expelled " + pathway + " corruption" + (after == CorruptionTier.NONE ? " completely." : " down to " + after.name().toLowerCase() + ".")).withColor(0xBFA7FF));
        ParticleUtil.spawnParticles((ServerLevel) level, ParticleTypes.END_ROD, player.position(), 100, 1.5, 0.05);
        level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 0.8f);
    }
}