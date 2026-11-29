package de.jakob.lotm.beyonders.abilities.demoness;

import java.util.concurrent.ConcurrentHashMap;
import java.util.UUID;
import java.util.Set;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorClones;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class MirrorAreaAbility extends Ability {
    private static final Set<UUID> DECOYS = ConcurrentHashMap.newKeySet();

    private static final int RADIUS = 6;
    private static final int GLASS = 20;
    private static final int DURATION = 20 * 30;

    public MirrorAreaAbility(String id) {
        super(id, 45);
        optimalDistance = 6;
        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(15, 18, 22, 26, 30, 40));
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(6000f, 2600f, 1600f, 1000f, 800f, 500f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 500;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 32, 2f);
        if (target == null && entity instanceof Mob mob) target = mob.getTarget();
        if (target == null) {
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_area.no_target");
            return;
        }
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        Vec3 center = entity.position();
        List<BlockPos> placed = raiseGlass(serverLevel, entity.blockPosition());
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.5f, 0.7f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.5f, 0.8f);

        LivingEntity victim = target;
        List<BeyonderNPCEntity> reflections = new ArrayList<>();
        Map<BeyonderNPCEntity, BlockPos> panes = new HashMap<>();
        int count = Math.max(2, Math.min(6, placed.size() / 4 + (5 - Math.min(5, sequence))));
        for (int i = 0; i < count && !placed.isEmpty(); i++) {
            BlockPos pane = placed.get(i * placed.size() / count);
            Vec3 inward = center.subtract(Vec3.atBottomCenterOf(pane)).normalize();
            Vec3 spot = Vec3.atBottomCenterOf(pane).add(inward.scale(1.2));
            BeyonderNPCEntity reflection = MirrorClones.reflection(serverLevel, entity, "demoness", Math.max(7, sequence + 2), true);
            reflection.moveTo(spot.x, spot.y, spot.z, entity.getYRot(), 0);
            var health = reflection.getAttribute(Attributes.MAX_HEALTH);
            if (health != null) health.setBaseValue(Math.max(10, entity.getMaxHealth() * 0.35));
            reflection.setHealth(reflection.getMaxHealth());
            reflection.setPuppetWarrior(true);
            reflection.setMaxLifetimeIfPuppet(DURATION);
            if (serverLevel.addFreshEntity(reflection)) {
                AllyUtil.makeAllies(entity, reflection, false);
                reflection.setTarget(victim);
                MirrorClones.shine(reflection);
                MirrorClones.shatter(serverLevel, spot.add(0, 1, 0), 0.4f);
                reflections.add(reflection);
                panes.put(reflection, pane);
                DECOYS.add(reflection.getUUID());
            }
        }

        Map<Mob, Component> renamed = new HashMap<>();
        for (LivingEntity creature : AbilityUtil.getNearbyEntities(entity, serverLevel, center, RADIUS + 1)) {
            if (creature == victim || !(creature instanceof Mob mob) || creature instanceof BeyonderNPCEntity npc && reflections.contains(npc)) continue;
            renamed.put(mob, mob.getCustomName());
            mob.setCustomName(entity.getName());
            mob.setTarget(victim);
            serverLevel.sendParticles(ParticleTypes.END_ROD, mob.getX(), mob.getEyeY(), mob.getZ(), 6, 0.2, 0.3, 0.2, 0.01);
        }

        ServerScheduler.scheduleForDuration(0, 5, DURATION, () -> {
            panes.forEach((reflection, pane) -> {
                if (reflection.isAlive() && !DemonessUtil.isMirrorBlock(serverLevel.getBlockState(pane))) {
                    DECOYS.remove(reflection.getUUID());
                    MirrorClones.dismiss(reflection);
                }
            });
            for (Mob mob : renamed.keySet()) {
                if (mob.isAlive() && victim.isAlive() && mob.getTarget() != victim) mob.setTarget(victim);
            }
        }, () -> {
            renamed.forEach((mob, name) -> {
                if (mob.isAlive()) {
                    mob.setCustomName(name);
                    mob.setTarget(null);
                }
            });
            reflections.forEach(reflection -> {
                DECOYS.remove(reflection.getUUID());
                if (reflection.isAlive()) MirrorClones.dismiss(reflection);
            });
            for (BlockPos pos : placed) {
                if (serverLevel.getBlockState(pos).is(Blocks.GLASS)) serverLevel.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        }, serverLevel, () -> AbilityUtil.getTimeInArea(entity, new Location(center, serverLevel)));

        DemonessUtil.msg(entity, "ability.lotmcraft.mirror_area.raised", reflections.size(), victim.getName());
    }

    @SubscribeEvent
    public static void onDecoyStrike(LivingIncomingDamageEvent event) {
        if (!DECOYS.isEmpty() && event.getSource().getEntity() != null && DECOYS.contains(event.getSource().getEntity().getUUID())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onDecoyAbility(AbilityUseEvent event) {
        if (!DECOYS.isEmpty() && DECOYS.contains(event.getEntity().getUUID())) event.setCanceled(true);
    }

    private static List<BlockPos> raiseGlass(ServerLevel level, BlockPos center) {
        List<BlockPos> placed = new ArrayList<>();
        int columns = GLASS / 2;
        for (int i = 0; i < columns; i++) {
            double a = i * Mth.TWO_PI / columns;
            BlockPos base = center.offset((int) Math.round(Math.cos(a) * RADIUS), 0, (int) Math.round(Math.sin(a) * RADIUS));
            for (int dy = 0; dy < 2; dy++) {
                BlockPos pos = base.above(dy);
                if (!level.getBlockState(pos).isAir()) continue;
                level.setBlockAndUpdate(pos, Blocks.GLASS.defaultBlockState());
                level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0.01);
                placed.add(pos);
            }
        }
        return placed;
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 20);
    }
}
