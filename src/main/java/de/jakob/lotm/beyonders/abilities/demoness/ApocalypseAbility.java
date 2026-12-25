package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.beyonders.corruption.ability.CorruptionDamageBonus;
import com.google.common.util.concurrent.AtomicDouble;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionStatus;
import de.jakob.lotm.beyonders.abilities.demoness.common.Catastrophe;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.CameraShakePacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class ApocalypseAbility extends Ability {

    private static final int FATE_SEAL_TICKS = 20 * 20;

    public ApocalypseAbility(String id) {
        super(id, 60, "destruction");
        optimalDistance = 15.0f;
        autoClear = false;
        interactionRadius = 50;
        interactionCacheTicks = 110;
        canBeShared = false;
        canBeImitated = false;
        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(10, 20));
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(8000f, 2670f));
        baseDamage = 17f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 1));
    }

    @Override
    public float getSpiritualityCost() {
        return 2670;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        Vec3 loc = entity.position();
        double reach = 40 * multiplier(entity);

        FxHandler.play(serverLevel, "apocalypse", loc.add(0, 3, 0), 1);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 3f, 0.4f);
        for (ServerPlayer player : serverLevel.players()) {
            if (player.position().distanceTo(loc) < reach * 1.5) PacketHandler.sendToPlayer(player, new CameraShakePacket(player == entity ? 0.6f : 1.6f, 30));
        }
        CorruptionStatus.apocalypse(entity, 30);
        int ended = Catastrophe.endDurations(serverLevel, entity, loc, reach);
        Map<UUID, Float> doom = new HashMap<>();
        int disrupted = 0;
        for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, serverLevel, loc, reach)) {
            int marks = Catastrophe.strikeApocalypse(target);
            doom.put(target.getUUID(), 1f + 0.4f * marks);
            Catastrophe.disruptFate(entity, target, FATE_SEAL_TICKS);
            disrupted++;
            if (Catastrophe.recentlyLostControl(target) || CorruptionDamageBonus.isCorrupted(target)) Catastrophe.deepenLosingControl(entity, target, 2f);
            if (marks > 0) FxHandler.playOnBody(serverLevel, "chaos_vortex", target);
        }
        DemonessUtil.msg(entity, "ability.lotmcraft.apocalypse.ended", ended, disrupted);

        double yLevel = loc.y - 1;
        AtomicDouble radius = new AtomicDouble(2);
        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        float damage = baseDamage;
        Set<UUID> struck = new HashSet<>();
        ServerScheduler.scheduleForDuration(0, 2, 20 * 3, () -> {
            double r = radius.get();
            if (griefing) {
                AbilityUtil.getBlocksInSphereRadius(serverLevel, loc, r, true, true, false).forEach(blockPos -> {
                    if (serverLevel.getBlockState(blockPos).getDestroySpeed(serverLevel, blockPos) < 0 || serverLevel.getBlockState(blockPos).hasBlockEntity()) return;
                    if (blockPos.getY() <= yLevel && random.nextBoolean()) {
                        serverLevel.setBlockAndUpdate(blockPos, Blocks.OBSIDIAN.defaultBlockState());
                    } else if (!serverLevel.getBlockState(blockPos).is(Blocks.OBSIDIAN)) {
                        serverLevel.setBlockAndUpdate(blockPos, Blocks.AIR.defaultBlockState());
                    }
                });
            }
            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, serverLevel, loc, r)) {
                if (target.position().distanceTo(loc) < r - 3 && struck.contains(target.getUUID())) continue;
                struck.add(target.getUUID());
                float multiplier = doom.getOrDefault(target.getUUID(), 1f);
                target.hurt(ModDamageTypes.source(serverLevel, ModDamageTypes.CHAOS, entity), damage * multiplier);
            }
            radius.addAndGet(0.8);
        }, () -> clearArtifactScaling(entity), serverLevel, () -> AbilityUtil.getTimeInArea(entity, new Location(entity.position(), serverLevel)));
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.worthy(entity, 40);
    }
}
