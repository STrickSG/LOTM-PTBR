package de.jakob.lotm.beyonders.abilities.darkness;

import de.jakob.lotm.beyonders.abilities.darkness.bloodline.DarknessBloodline;
import de.jakob.lotm.beyonders.abilities.darkness.passives.NocturnalityAbility;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.DarknessEffectPacket;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class SurgeOfDarknessAbility extends Ability {
    /** Ticks the darkness front takes per block of distance from the caster. */
    private static final double TICKS_PER_BLOCK = 1.5;

    public SurgeOfDarknessAbility(String id) {
        super(id, 11, "darkness");
        optimalDistance = 15.0f;
        autoClear = false;
        interactionRadius = 45;
        interactionCacheTicks = 20 * 15;
        canBeShared = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(5, 7, 9, 12));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(18500f, 7000f, 3500f, 1750f));

        baseDamage = 42;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("darkness", 3));
    }

    @Override
    public float getSpiritualityCost() {
        return 1750;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!level.isClientSide) {
            Vec3 center = entity.position();
            float multiplier = multiplier(entity);
            float damage = baseDamage / 5f;
            FxHandler.play((ServerLevel) level, "surge_of_darkness", center, 1);
            // Affect entities

            ServerScheduler.scheduleForDuration(0, 4, 20 * 5, () -> {
                // Surge of Darkness is weakened by light_strong
                Location currentLoc = new Location(center, level);
                int seq = AbilityUtil.getSeqWithArt(entity, this);
                boolean purified = InteractionHandler.isInteractionPossible(currentLoc, "light_strong", seq);
                float damageMult = purified ? 0.3f : 1f;

                AbilityUtil.addPotionEffectToNearbyEntities((ServerLevel) level, entity, 45,
                        center, new MobEffectInstance(MobEffects.BLINDNESS, purified ? 20 * 2 : 20 * 10, purified ? 1 : 5, false, false, false));

                AbilityUtil.damageNearbyEntities((ServerLevel) level, entity, 45, damage * damageMult, center, true, false, ModDamageTypes.source(level, ModDamageTypes.DARKNESS, entity));
                AbilityUtil.getNearbyEntities(entity, (ServerLevel) level, center, 45).forEach(e -> DarknessBloodline.onDomainHit(entity, e));
            }, () -> clearArtifactScaling(entity), (ServerLevel) level);

            List<BlockPos> affectedBlocks = AbilityUtil.getBlocksInEllipsoid((ServerLevel) level, center, 45, 18, true, false, true)
                    .stream().filter(blockPos -> !level.getBlockState(blockPos).isAir()).toList();

            // Sort blocks by distance from center for spreading effect
            List<BlockPos> sortedBlocks = affectedBlocks.stream()
                    .sorted(Comparator.comparingDouble(pos -> pos.distSqr(BlockPos.containing(center))))
                    .toList();

            // Group blocks into waves by distance so the darkness front advances at a steady
            // TICKS_PER_BLOCK, matching the tide of the surge_of_darkness effect.
            Map<Integer, List<BlockPos>> waves = new TreeMap<>();
            for (BlockPos pos : sortedBlocks) {
                int wave = (int) (Math.sqrt(pos.distToCenterSqr(center)) * TICKS_PER_BLOCK);
                waves.computeIfAbsent(wave, k -> new ArrayList<>()).add(pos);
            }

            int waveNumber = 0;
            for (Map.Entry<Integer, List<BlockPos>> wave : waves.entrySet()) {
                final int currentWave = wave.getKey();
                final List<BlockPos> waveBlocks = wave.getValue();
                ServerScheduler.scheduleDelayed(currentWave, () -> {
                    DarknessEffectPacket packet = new DarknessEffectPacket(waveBlocks, false, currentWave);
                    PacketHandler.sendToAllPlayersInSameLevel(packet, (ServerLevel) level);
                }, (ServerLevel) level);
                waveNumber = currentWave + 1;
            }

            // Calculate total spread time based on number of waves
            int totalSpreadTime = waveNumber;

            int restorationTime = (20 * 5) + totalSpreadTime;
            NocturnalityAbility.shroud((ServerLevel) level, center, 45, restorationTime);

            ServerScheduler.scheduleDelayed(restorationTime, () -> {
                // Send restoration packet to clients
                DarknessEffectPacket packet = new DarknessEffectPacket(sortedBlocks, true, 0);
                PacketHandler.sendToAllPlayersInSameLevel(packet, (ServerLevel) level);

                // Force block updates server-side to ensure sync
                sortedBlocks.forEach(b -> {
                    level.sendBlockUpdated(b, level.getBlockState(b), level.getBlockState(b), Block.UPDATE_ALL);
                });
            }, (ServerLevel) level);

        }
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.worthy(entity, 35);
    }
}