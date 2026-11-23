package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MagneticPolePullAbility extends SelectableAbility {
    private static final int ROTATE_TICKS = 100;
    private static final double RADIUS = 30;
    private static final String[] METAL_WORDS = {"iron", "copper", "gold", "chain", "netherite", "anvil", "bucket", "shears", "minecart", "rail", "hopper", "cauldron", "compass", "clock", "lantern", "flint_and_steel", "steel", "metal", "bell", "trident"};
    private static final double ORBIT_RADIUS = 2.5;
    private static final double ORBIT_HEIGHT = 4;
    private final Map<UUID, Orbit> rotating = new ConcurrentHashMap<>();

    public MagneticPolePullAbility(String id) {
        super(id, 6);
        optimalDistance = 15.0f;
        canBeShared = false;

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

    private static void ripItems(ServerLevel level, LivingEntity caster, LivingEntity target, double factor, boolean pull) {
        List<ItemStack> ripped = new ArrayList<>();
        int max = 1 + (int) factor;
        if (target instanceof Player player) {
            for (int i = 0; i < player.getInventory().getContainerSize() && ripped.size() < max; i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (!isMetal(stack)) continue;
                ripped.add(stack.copy());
                player.getInventory().setItem(i, ItemStack.EMPTY);
            }
        }
        else {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (ripped.size() >= max) break;
                ItemStack stack = target.getItemBySlot(slot);
                if (!isMetal(stack)) continue;
                ripped.add(stack.copy());
                target.setItemSlot(slot, ItemStack.EMPTY);
            }
        }
        Vec3 away = target.position().subtract(caster.position()).normalize();
        for (ItemStack stack : ripped) {
            ItemEntity item = new ItemEntity(level, target.getX(), target.getEyeY(), target.getZ(), stack);
            item.setPickUpDelay(40);
            Vec3 motion = (pull ? away.scale(-1.2) : away.scale(1.2)).add(level.random.nextGaussian() * 0.1, 0.35, level.random.nextGaussian() * 0.1);
            item.setDeltaMovement(motion);
            level.addFreshEntity(item);
        }
    }

    private void magnetize(ServerLevel level, LivingEntity entity, boolean pull) {
        double radius = RADIUS * multiplier(entity);
        Vec3 center = entity.position();
        FxHandler.play(level, "spells_wind", entity.getEyePosition().add(entity.getLookAngle().normalize().scale(pull ? 6 : 1.5)), 2.5, FxHandler.facing(entity, pull ? 180 : 0));
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y + 1, center.z, 160, radius * 0.3, 1.5, radius * 0.3, 0.4);
        level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 3f, pull ? 0.5f : 1.6f);
        level.playSound(null, entity.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 1.5f, pull ? 0.6f : 1.2f);

        for (Entity target : AbilityUtil.getAllNearbyEntities(entity, level, center, radius)) {
            if (target == entity) continue;
            if (target instanceof LivingEntity living && AllyUtil.areAllies(entity, living)) continue;
            double factor = metalFactor(target);
            if (tooStrong(entity, target)) {
                ripItems(level, entity, (LivingEntity) target, factor, pull);
                continue;
            }
            Vec3 offset = target.position().subtract(center);
            double distance = Math.max(0.5, offset.length());
            Vec3 direction = offset.scale(1 / distance);
            double strength = 1.5 + 1.5 * factor;
            Vec3 motion = pull
                    ? direction.scale(-Math.min(strength, distance * 0.22)).add(0, 0.3, 0)
                    : direction.scale(strength).add(0, 0.35 * factor, 0);
            target.setDeltaMovement(motion);
            target.hurtMarked = true;
            if (target instanceof LivingEntity living) living.resetFallDistance();
        }
    }

    private void spin(ServerLevel level, LivingEntity entity, LivingEntity target, Orbit orbit, int ticks) {
        double factor = metalFactor(target);
        boolean strong = tooStrong(entity, target);
        orbit.angle += strong ? 0.12 : 0.25 + 0.06 * factor;
        double height = Math.min(ORBIT_HEIGHT, ticks * 0.15) * (strong ? 0.4 : 1);
        Vec3 desired = orbit.anchor.add(Math.cos(orbit.angle) * ORBIT_RADIUS, height, Math.sin(orbit.angle) * ORBIT_RADIUS);
        Vec3 motion = desired.subtract(target.position());
        if (motion.length() > 2.5) motion = motion.normalize().scale(2.5);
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
            LivingEntity target = AbilityUtil.getTargetEntity(entity, 40, 2);
            if (target == null) return;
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
        if (orbit == null) return;
        if (level.getEntity(orbit.target) instanceof LivingEntity target && target.isAlive()) launch(level, entity, target, orbit);
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        float cost = dynamicSpirituality.get(Math.max(0, Math.min(sequence, dynamicSpirituality.size() - 1)));
        if (entity instanceof Player player && !player.isCreative()) BeyonderData.reduceSpirituality(entity, Math.min(cost, BeyonderData.getSpirituality(entity)));
        AbilityCooldownComponent cooldowns = entity.getData(ModAttachments.COOLDOWN_COMPONENT);
        cooldowns.setCooldown(getId(), getCooldown(sequence));
        AbilityCooldownComponent.syncToClient(entity);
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
                if (entity instanceof Player) return;
                LivingEntity target = AbilityUtil.getTargetEntity(entity, 40, 2);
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
