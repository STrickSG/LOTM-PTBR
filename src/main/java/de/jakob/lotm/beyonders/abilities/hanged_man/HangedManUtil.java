package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.attachments.MarionetteComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.hanged_man.grazing.GrazingHandler;
import de.jakob.lotm.beyonders.corruption.characteristic.ForeignCharacteristics;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.HangedManSummonEntity;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.subordinates.SubordinateComponent;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

public final class HangedManUtil {

    public static final String PATHWAY = "hanged_man";
    public static final int SHADOW_COLOR = 0xA878FF;
    public static final int FLESH_COLOR = 0xD0202E;
    public static final String CORRUPTED_TAG = "lotmcraft_corrupted";
    public static final String REVIVE_TAG = "lotmcraft_corrupted_revive";

    private HangedManUtil() {
    }

    public static boolean isHangedMan(LivingEntity entity, int maxSequence) {
        return isNativeHangedMan(entity, maxSequence) || absorbedSequence(entity) <= maxSequence;
    }

    public static boolean isNativeHangedMan(LivingEntity entity, int maxSequence) {
        if (!BeyonderData.isBeyonder(entity) || BeyonderData.getSequence(entity) > maxSequence) return false;
        return PATHWAY.equals(BeyonderData.getPathway(entity)) || reachedInHistory(BeyonderData.getPathwayHistory(entity), maxSequence);
    }

    public static int absorbedSequence(LivingEntity entity) {
        int absorbed = ForeignCharacteristics.strongestSequence(entity, PATHWAY, 0, 9);
        return absorbed < 0 ? 10 : absorbed;
    }

    public static boolean reachedInHistory(String[] history, int maxSequence) {
        if (history == null) return false;
        for (int i = 0; i <= Math.min(maxSequence, history.length - 1); i++) {
            if (PATHWAY.equals(history[i])) return true;
        }
        return false;
    }

    public static HangedManComponent data(LivingEntity entity) {
        return entity.getData(ModAttachments.HANGED_MAN_COMPONENT);
    }

    public static float reserve(LivingEntity entity) {
        return data(entity).getFleshReserve();
    }

    public static float maxReserve(int sequence) {
        return switch (Math.max(0, Math.min(6, sequence))) {
            case 6 -> 100f;
            case 5 -> 150f;
            case 4 -> 220f;
            case 3 -> 300f;
            case 2 -> 400f;
            case 1 -> 520f;
            default -> 680f;
        };
    }

    public static float maxReserve(LivingEntity entity) {
        return maxReserve(seq(entity));
    }

    public static float gainMultiplier(int sequence) {
        return 1f + 0.35f * Math.max(0, 6 - sequence);
    }

    public static float costMultiplier(int sequence) {
        return switch (Math.max(0, Math.min(6, sequence))) {
            case 6 -> 1f;
            case 5 -> 0.8f;
            case 4 -> 0.65f;
            case 3 -> 0.5f;
            case 2 -> 0.4f;
            case 1 -> 0.3f;
            default -> 0.2f;
        };
    }

    public static void addReserve(LivingEntity entity, float amount) {
        HangedManComponent data = data(entity);
        float before = data.getFleshReserve();
        int sequence = seq(entity);
        float max = maxReserve(sequence);
        if (before >= max) return;
        data.setFleshReserve(Math.min(max, before + amount * gainMultiplier(sequence)));
        if (before != data.getFleshReserve()) data.sync(entity);
    }

    public static void fillReserve(LivingEntity entity) {
        HangedManComponent data = data(entity);
        data.setFleshReserve(maxReserve(entity));
        data.sync(entity);
    }

    public static boolean consumeReserveSilently(LivingEntity entity, float amount) {
        if (!(entity instanceof Player player) || player.isCreative()) return true;
        return data(entity).consumeFleshReserve(amount * costMultiplier(seq(entity)));
    }

    public static boolean consumeReserve(LivingEntity entity, float amount) {
        if (!(entity instanceof Player player) || player.isCreative()) return true;
        HangedManComponent data = data(entity);
        if (data.consumeFleshReserve(amount * costMultiplier(seq(entity)))) {
            data.sync(entity);
            return true;
        }
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.hanged_man.no_reserve").withColor(FLESH_COLOR));
        return false;
    }

    public static int lightAt(Level level, Vec3 pos) {
        BlockPos blockPos = BlockPos.containing(pos);
        int block = level.getBrightness(LightLayer.BLOCK, blockPos);
        int sky = level.getBrightness(LightLayer.SKY, blockPos) - level.getSkyDarken();
        return Math.max(block, Math.max(0, sky));
    }

    public static boolean isInShadow(LivingEntity entity, int maxLight) {
        return lightAt(entity.level(), entity.position().add(0, 0.2, 0)) <= maxLight;
    }

    public static void chill(LivingEntity target, int ticks, int amplifier) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, amplifier));
        target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + 40, target.getTicksFrozen() + ticks));
    }

    public static void degenerate(LivingEntity target, int ticks, int amplifier) {
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, amplifier));
        target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, ticks, amplifier));
    }

    public static boolean shadowHit(ServerLevel level, LivingEntity source, LivingEntity target, float damage) {
        if (!AbilityUtil.mayDamage(source, target)) return false;
        boolean hurt = target.hurt(ModDamageTypes.source(level, ModDamageTypes.DARKNESS, source), damage);
        if (hurt) {
            chill(target, 40, 1);
            degenerate(target, 60, 0);
        }
        return hurt;
    }

    public static boolean fleshHit(ServerLevel level, LivingEntity source, LivingEntity target, float damage) {
        if (!AbilityUtil.mayDamage(source, target)) return false;
        return target.hurt(ModDamageTypes.source(level, ModDamageTypes.CORROSION, source), damage);
    }

    public static void playLine(ServerLevel level, String fx, Vec3 from, Vec3 to, int steps, int ticksPerStep) {
        for (int i = 0; i <= steps; i++) {
            Vec3 point = from.lerp(to, i / (double) steps);
            int delay = i * ticksPerStep;
            if (delay == 0) {
                FxHandler.play(level, fx, point, 1);
            } else {
                ServerScheduler.scheduleDelayed(delay, () -> FxHandler.play(level, fx, point, 1), level);
            }
        }
    }

    public static float depravity(LivingEntity entity) {
        return data(entity).getDepravity(entity.level().getGameTime());
    }

    public static void addDepravity(ServerLevel level, LivingEntity target, float amount) {
        HangedManComponent data = data(target);
        long now = level.getGameTime();
        float before = data.getDepravity(now);
        data.setDepravity(before + amount, now);
        if (target instanceof Player player) {
            player.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityAndSync(amount * 0.0015f, player);
        } else if (before < 100f && data.getDepravity(now) >= 100f && target instanceof Mob mob) {
            corrupt(level, mob);
        }
    }

    private static void corrupt(ServerLevel level, Mob mob) {
        mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 60, 1));
        mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 60, 0));
        FxHandler.playAtFeet(level, "shadow_curse_pulse", mob);
        ServerScheduler.scheduleForDuration(0, 20, 20 * 60, () -> {
            if (!mob.isAlive()) return;
            LivingEntity current = mob.getTarget();
            if (current != null && current.isAlive() && current.distanceToSqr(mob) < 256) return;
            LivingEntity nearest = null;
            double best = Double.MAX_VALUE;
            for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(16), e -> e != mob && e.isAlive())) {
                if (other instanceof Player p && (p.isCreative() || p.isSpectator())) continue;
                double d = other.distanceToSqr(mob);
                if (d < best) {
                    best = d;
                    nearest = other;
                }
            }
            if (nearest != null) mob.setTarget(nearest);
        }, level);
    }

    public static boolean isFollower(LivingEntity owner, LivingEntity entity) {
        if (owner == null || entity == null || owner == entity) return false;
        if (AllyUtil.areAllies(owner, entity)) return true;
        if (entity instanceof HangedManSummonEntity summon && summon.isOwnedBy(owner)) return true;
        SubordinateComponent subordinate = entity.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
        if (subordinate.isSubordinate() && owner.getStringUUID().equals(subordinate.getControllerUUID())) return true;
        MarionetteComponent marionette = entity.getData(ModAttachments.MARIONETTE_COMPONENT);
        return marionette.isMarionette() && owner.getStringUUID().equals(marionette.getControllerUUID());
    }

    public static boolean isCorrupted(LivingEntity entity) {
        return entity.getTags().contains(CORRUPTED_TAG);
    }

    public static boolean canDegenerate(LivingEntity entity) {
        return entity instanceof Mob && !(entity instanceof BeyonderNPCEntity) && !isCorrupted(entity)
                && !GrazingHandler.isTracked(entity) && !entity.getType().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES);
    }

    public static Mob spawnCorrupted(ServerLevel level, Vec3 pos, boolean beast, LivingEntity owner) {
        EntityType<? extends Mob> type = beast ? ModEntities.DEGENERATED_BEAST.get() : ModEntities.DEGENERATE.get();
        Mob monster = type.create(level);
        if (monster == null) return null;
        monster.moveTo(pos.x, pos.y, pos.z, level.random.nextFloat() * 360f, 0f);
        monster.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(pos)), MobSpawnType.MOB_SUMMONED, null);
        monster.addTag(CORRUPTED_TAG);
        monster.addTag(REVIVE_TAG);
        monster.setPersistenceRequired();
        level.addFreshEntity(monster);
        if (owner != null) SubordinateUtils.turnEntityIntoSubordinate(monster, owner);
        return monster;
    }

    public static Mob degenerateInto(ServerLevel level, Mob mob, LivingEntity owner) {
        boolean beast = mob.getBbHeight() < 1.5f || mob.getBbWidth() > mob.getBbHeight();
        Vec3 pos = mob.position();
        FxHandler.play(level, "corrupt_transform", pos, Math.max(0.8, mob.getBbHeight() / 1.8));
        level.playSound(null, mob.blockPosition(), net.minecraft.sounds.SoundEvents.WARDEN_EMERGE, net.minecraft.sounds.SoundSource.HOSTILE, 1f, 1.3f);
        mob.discard();
        return spawnCorrupted(level, pos, beast, owner);
    }

    public static int seq(LivingEntity entity) {
        int own = BeyonderData.getSequence(entity);
        if (PATHWAY.equals(BeyonderData.getPathway(entity)) || reachedInHistory(BeyonderData.getPathwayHistory(entity), 9)) return own;
        int absorbed = absorbedSequence(entity);
        return absorbed <= 9 ? absorbed : own;
    }
}
