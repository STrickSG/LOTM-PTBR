package de.jakob.lotm.beyonders.abilities.darkness.passives;

import de.jakob.lotm.beyonders.abilities.abyss.passives.DevilBloodlines.DevilBloodlineAbilites.Phantom.PhantomDetectionUtil;
import de.jakob.lotm.beyonders.abilities.common.SpiritVisionAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.death.handlers.SpiritHandler;
import de.jakob.lotm.beyonders.abilities.visionary.handlers.VisionaryHandler;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class HighSpiritualityDarknessAbility extends PassiveAbility {
    private static final Map<UUID, Set<LivingEntity>> HIGHLIGHTED = new ConcurrentHashMap<>();

    public HighSpiritualityDarknessAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("darkness", 6));
    }

    private static boolean hidden(LivingEntity target) {
        return SpiritHandler.isSpirit(target) || target.isInvisible() || target.hasEffect(MobEffects.INVISIBILITY);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel serverLevel)) return;
        int sequence = BeyonderData.getSequence(player);
        Set<LivingEntity> now = new HashSet<>();
        for (LivingEntity target : AbilityUtil.getNearbyEntities(player, serverLevel, player.position(), 30)) {
            if (!hidden(target) || VisionaryHandler.shouldStayInvisible(sequence, target) || PhantomDetectionUtil.isHiddenFromSpiritVision(player, target)) continue;
            now.add(target);
            SpiritVisionAbility.setGlowingForPlayer(target, player, true);
        }
        Set<LivingEntity> before = HIGHLIGHTED.put(player.getUUID(), now);
        if (before == null) return;
        for (LivingEntity old : before) {
            if (!now.contains(old)) SpiritVisionAbility.setGlowingForPlayer(old, player, false);
        }
    }
}
