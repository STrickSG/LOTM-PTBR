package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.BalanceAbility;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncForcedInversionPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MagneticPolePullAbility extends SelectableAbility {
    private static final int ZONE_TICKS = 20 * 15;
    private static final double ZONE_RADIUS = 16;
    private static final double ROTATE_RADIUS = 40;
    private static final int TARGET_RANGE = 48;
    private static final double STRONG_FACTOR = 0.35;
    private static final float EFFECT_CHANCE = 0.02f;
    private static final int MIN_COOLDOWN = 20 * 5;
    private static final int MAX_COOLDOWN = 20 * 20;
    private static final int MIN_INVERSION = 20 * 2;
    private static final int MAX_INVERSION = 20 * 5;
    private static final String[] METAL_WORDS = {"iron", "copper", "gold", "chain", "netherite", "anvil", "bucket", "shears", "minecart", "rail", "hopper", "cauldron", "compass", "clock", "lantern", "flint_and_steel", "steel", "metal", "bell", "trident"};
    private final Map<UUID, Long> effectCooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, Long> inversionCooldowns = new ConcurrentHashMap<>();
    private static final int ROTATE_TICKS = 50;
    private static final double ORBIT_RADIUS = 7.5;
    private static final double ORBIT_HEIGHT = 4;
    private final Map<UUID, Orbit> rotating = new ConcurrentHashMap<>();
    private static final int TAP_TICKS = 5;
    private final Set<UUID> launched = ConcurrentHashMap.newKeySet();

    public MagneticPolePullAbility(String id) {
        super(id, 6);
        optimalDistance = 15.0f;
        canBeShared = false;
        canBeImitated = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(4, 5, 6));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(8000f, 4500f, 3000f));

        isHoldable(ROTATE_TICKS, 2);
        onHoldTickInverval = 1;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 2));
    }

    @Override
    public float getSpiritualityCost() {
        return 3000;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.magnetic_pole_pull.push",
                "ability.lotmcraft.magnetic_pole_pull.pull",
                "ability.lotmcraft.magnetic_pole_pull.rotate"
        };
    }

    private static boolean isMetal(ItemStack stack) {
        if (stack.isEmpty()) return false;
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        for (String word : METAL_WORDS) {
            if (path.contains(word)) return true;
        }
        return false;
    }

    private static double metalScore(ItemStack stack) {
        return stack.getMaxStackSize() == 1 ? 8 : stack.getCount() / 8.0;
    }

    private static double metalFactor(Entity entity) {
        if (entity instanceof IronGolem) return 5;
        if (entity instanceof ItemEntity item) return isMetal(item.getItem()) ? 4 : 1;
        if (!(entity instanceof LivingEntity living)) return 1;
        double score = 0;
        if (living instanceof Player player) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (isMetal(stack)) score += metalScore(stack);
            }
        }
        else {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack stack = living.getItemBySlot(slot);
                if (isMetal(stack)) score += metalScore(stack);
            }
        }
        return 1 + Math.min(score, 64) / 16;
    }

    private boolean tooStrong(LivingEntity entity, Entity target) {
        return target instanceof LivingEntity living && BeyonderData.isBeyonder(living) && BeyonderData.getSequence(living) < AbilityUtil.getSeqWithArt(entity, this);
    }

    private void magnetize(ServerLevel level, LivingEntity entity, boolean pull) {
        Vec3 center = AbilityUtil.getTargetLocation(entity, TARGET_RANGE, 2, true);
        double radius = ZONE_RADIUS * multiplier(entity);
        level.playSound(null, BlockPos.containing(center), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 3f, pull ? 0.5f : 1.6f);
        level.playSound(null, BlockPos.containing(center), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 1.5f, pull ? 0.6f : 1.2f);

        int[] tick = {0};
        ServerScheduler.scheduleForDuration(0, 1, ZONE_TICKS, () -> {
            int now = tick[0]++;
            if (now % 4 == 0) {
                for (int i = 0; i < 24; i++) {
                    double angle = Math.PI * 2 * i / 24 + now * (pull ? -0.05 : 0.05);
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x + Math.cos(angle) * radius, center.y + 0.3, center.z + Math.sin(angle) * radius, 1, 0, 0.2, 0, 0.02);
                }
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y + 1, center.z, 20, radius * 0.3, 1.5, radius * 0.3, pull ? -0.3 : 0.3);
            }
            if (now % 20 == 0) level.playSound(null, BlockPos.containing(center), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 2f, pull ? 0.6f : 1.6f);

            for (Entity target : AbilityUtil.getAllNearbyEntities(entity, level, center, radius)) {
                if (target == entity) continue;
                double factor = metalFactor(target) * (tooStrong(entity, target) ? STRONG_FACTOR : 1);
                Vec3 offset = target.position().subtract(center);
                double distance = Math.max(0.5, offset.length());
                Vec3 direction = offset.scale(1 / distance);
                double strength = 0.6 + 0.3 * factor;
                Vec3 motion = pull
                        ? BalanceAbility.pull(target, direction.scale(-Math.min(strength, distance * 0.25))).add(0, 0.08, 0)
                        : direction.scale(strength).add(0, 0.1 * factor, 0);
                target.setDeltaMovement(motion);
                target.hurtMarked = true;
                if (target instanceof LivingEntity living) living.resetFallDistance();
            }
        }, level);
    }

    private void rotate(ServerLevel level, LivingEntity entity) {
        double radius = ROTATE_RADIUS * multiplier(entity);
        level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 3f, 0.6f);

        int[] tick = {0};
        ServerScheduler.scheduleForDuration(0, 1, ZONE_TICKS, () -> {
            if (!entity.isAlive() || !(entity.level() instanceof ServerLevel current)) return;
            int now = tick[0]++;
            Vec3 center = entity.position();
            if (now % 5 == 0) {
                for (int i = 0; i < 32; i++) {
                    double angle = Math.PI * 2 * i / 32 + now * 0.08;
                    current.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x + Math.cos(angle) * radius, center.y + 1, center.z + Math.sin(angle) * radius, 1, 0, 0.5, 0, 0.02);
                }
            }
            long time = current.getGameTime();
            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, current, center, radius)) {
                if (AllyUtil.areAllies(entity, target)) continue;
                disorient(target, time);
                if (target instanceof ServerPlayer player) invert(player, time);
            }
        }, level);
    }

    private void spin(ServerLevel level, LivingEntity entity, LivingEntity target, Orbit orbit, int ticks) {
        double factor = metalFactor(target);
        boolean strong = tooStrong(entity, target);
        orbit.angle += strong ? 0.36 : 0.75 + 0.18 * factor;
        double height = Math.min(ORBIT_HEIGHT, ticks * 0.15) * (strong ? 0.4 : 1);
        Vec3 desired = orbit.anchor.add(Math.cos(orbit.angle) * ORBIT_RADIUS, height, Math.sin(orbit.angle) * ORBIT_RADIUS);
        Vec3 motion = desired.subtract(target.position());
        if (motion.length() > ORBIT_RADIUS) motion = motion.normalize().scale(ORBIT_RADIUS);
        target.setDeltaMovement(motion);
        target.hurtMarked = true;
        target.resetFallDistance();
        if (!(target instanceof Player)) {
            float yaw = target.getYRot() + (float) (12 + 8 * factor);
            target.setYRot(yaw);
            target.setYHeadRot(yaw);
            target.setYBodyRot(yaw);
        }
        if (ticks % 2 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(), 6, 0.5, 0.6, 0.5, 0.2);
        if (ticks % 20 == 0) level.playSound(null, target.blockPosition(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 1f, 1.8f);
    }

    private void launch(ServerLevel level, LivingEntity entity, LivingEntity target, Orbit orbit) {
        double factor = metalFactor(target);
        double speed = tooStrong(entity, target) ? 1.0 : 2.0 + 0.8 * factor;
        Vec3 tangent = new Vec3(-Math.sin(orbit.angle), 0, Math.cos(orbit.angle));
        target.setDeltaMovement(tangent.scale(speed).add(0, 0.4, 0));
        target.hurtMarked = true;
        level.playSound(null, target.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 1.2f, 1.5f);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(), 30, 0.6, 0.6, 0.6, 0.5);
    }

    @Override
    public void onHolding(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        if (subIndex != 2) return;
        Orbit orbit = rotating.get(entity.getUUID());
        if (orbit == null) {
            LivingEntity target = AbilityUtil.getTargetEntity(entity, TARGET_RANGE, 2);
            if (target == null || AllyUtil.areAllies(entity, target)) return;
            orbit = new Orbit(target.getUUID(), target.position(), 0);
            rotating.put(entity.getUUID(), orbit);
        }
        if (!(level.getEntity(orbit.target) instanceof LivingEntity target) || !target.isAlive() || target.distanceTo(entity) > 48 || ticks > holdTime) return;
        spin(level, entity, target, orbit, ticks);
    }

    @Override
    public void onRelease(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        if (subIndex != 2) return;
        Orbit orbit = rotating.remove(entity.getUUID());
        if (ticks < TAP_TICKS) {
            rotate(level, entity);
            charge(entity);
            return;
        }
        if (orbit == null) return;
        if (level.getEntity(orbit.target) instanceof LivingEntity target && target.isAlive()) launch(level, entity, target, orbit);
        if (ticks >= holdTime) launched.add(entity.getUUID());
        else charge(entity);
    }

    private void charge(LivingEntity entity) {
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        float cost = dynamicSpirituality.get(Math.max(0, Math.min(sequence, dynamicSpirituality.size() - 1)));
        if (entity instanceof Player player && !player.isCreative()) BeyonderData.reduceSpirituality(entity, Math.min(cost, BeyonderData.getSpirituality(entity)));
        AbilityCooldownComponent cooldowns = entity.getData(ModAttachments.COOLDOWN_COMPONENT);
        cooldowns.setCooldown(getId(), getCooldown(sequence));
        AbilityCooldownComponent.syncToClient(entity);
    }

    private void disorient(LivingEntity target, long time) {
        Long cooldown = effectCooldowns.get(target.getUUID());
        if (cooldown != null && time < cooldown) return;
        if (target.getRandom().nextFloat() > EFFECT_CHANCE) return;
        int choice = target.getRandom().nextInt(100);
        if (choice < 40) target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 30, target.getRandom().nextInt(2), false, true, true));
        else if (choice < 70) target.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, true, true));
        else target.addEffect(new MobEffectInstance(MobEffects.JUMP, 120, 1 + target.getRandom().nextInt(3), false, true, true));
        effectCooldowns.put(target.getUUID(), time + MIN_COOLDOWN + target.getRandom().nextInt(MAX_COOLDOWN - MIN_COOLDOWN));
    }

    private void invert(ServerPlayer player, long time) {
        Long cooldown = inversionCooldowns.get(player.getUUID());
        if (cooldown != null && time < cooldown) return;
        if (player.getRandom().nextFloat() > EFFECT_CHANCE) return;
        int duration = MIN_INVERSION + player.getRandom().nextInt(MAX_INVERSION - MIN_INVERSION + 1);
        PacketHandler.sendToPlayer(player, new SyncForcedInversionPacket(duration));
        inversionCooldowns.put(player.getUUID(), time + duration + MIN_COOLDOWN + player.getRandom().nextInt(MAX_COOLDOWN - MIN_COOLDOWN));
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1f, 1.8f);
    }

    private static final class Orbit {
        private final UUID target;
        private final Vec3 anchor;
        private double angle;

        private Orbit(UUID target, Vec3 anchor, double angle) {
            this.target = target;
            this.anchor = anchor;
            this.angle = angle;
        }
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (abilityIndex) {
            case 0 -> magnetize(serverLevel, entity, false);
            case 1 -> magnetize(serverLevel, entity, true);
            case 2 -> {
                if (entity instanceof Player) {
                    if (!launched.remove(entity.getUUID())) rotate(serverLevel, entity);
                    return;
                }
                rotate(serverLevel, entity);
                LivingEntity target = AbilityUtil.getTargetEntity(entity, TARGET_RANGE, 2);
                if (target == null) return;
                int[] tick = {0};
                Orbit orbit = new Orbit(target.getUUID(), target.position(), 0);
                ServerScheduler.scheduleForDuration(0, 1, 40, () -> {
                    if (target.isAlive()) spin(serverLevel, entity, target, orbit, tick[0]++);
                }, () -> {
                    if (target.isAlive()) launch(serverLevel, entity, target, orbit);
                }, serverLevel);
            }
        }
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.attack(entity, 25)) return -1;
        return npcPick(entity, 0, 1, 2);
    }
}
