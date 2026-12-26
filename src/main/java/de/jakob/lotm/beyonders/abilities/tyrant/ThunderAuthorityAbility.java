package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.common.ImmaterialForm;
import de.jakob.lotm.beyonders.abilities.fool.marionettes.MarionetteUtils;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.RageHandler;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.ThunderGod;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.FearResistanceAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.WrathPassiveAbility;
import de.jakob.lotm.entity.custom.AvatarEntity;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.GiantLightningEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.SubstitutionHelper;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class ThunderAuthorityAbility extends SelectableAbility {
    private static final double BALL_RADIUS = 4;
    private static final double BALL_SPEED = 3;
    private static final int BALL_TICKS = 40;
    private static final int BALL_BURST_TICKS = 16;
    private static final float BALL_FACTOR = 4f;
    private static final int BALL_WRATH_THRESHOLDS = 5;
    private static final double OCEAN_RADIUS = 80;
    private static final int OCEAN_SEAL = 20 * 4;
    private static final int OCEAN_DELAY = 20 * 6;
    private static final int OCEAN_STORM_TICKS = 20 * 8;
    private static final int OCEAN_STORM_INTERVAL = 10;
    private static final int OCEAN_RANDOM_BOLTS = 3;
    private static final int OCEAN_STRIKE_GAP = 20;
    private static final float OCEAN_FACTOR = 7.5f;
    private static final float OCEAN_GRIEF_EXPLOSION = 2.5f;
    private static final Set<UUID> SPARED = ConcurrentHashMap.newKeySet();
    private static final Set<Integer> NON_PHYSICAL = Set.of(
            TransformationComponent.TransformationType.CONCEPTUALIZATION.getIndex(),
            TransformationComponent.TransformationType.ENERGY.getIndex(),
            TransformationComponent.TransformationType.FOG_OF_HISTORY.getIndex());

    public ThunderAuthorityAbility(String id) {
        super(id, 25, "explosion", "purification");
        optimalDistance = 20.0f;
        canBeShared = false;
        canBeImitated = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(6000f));

        baseDamage = 23.2f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 6000;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.thunder_authority.ball_lightning",
                "ability.lotmcraft.thunder_authority.ocean_of_thunder"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (abilityIndex) {
            case 0 -> ballLightning(serverLevel, entity);
            case 1 -> oceanOfThunder(serverLevel, entity);
        }
    }

    public static boolean isNonPhysical(LivingEntity entity) {
        TransformationComponent transformation = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        return transformation.isTransformed() && NON_PHYSICAL.contains(transformation.getTransformationIndex());
    }

    private static boolean informationStructure(LivingEntity target) {
        ImmaterialForm.Form form = ImmaterialForm.form(target);
        return form == ImmaterialForm.Form.INFORMATION || form == ImmaterialForm.Form.SYMBOLIZATION;
    }

    private static boolean unreal(LivingEntity target) {
        if (target instanceof Player) return false;
        return target.getPersistentData().getBoolean("VoidSummoned") || target.getData(ModAttachments.ENVISION_SPLIT).isEnvisioned();
    }

    private static UUID trueBody(LivingEntity target) {
        if (target instanceof AvatarEntity avatar) return avatar.getOriginalOwner();
        CompoundTag data = target.getPersistentData();
        if (data.getBoolean("VoidSummoned") && data.hasUUID("VoidSummonOwner")) return data.getUUID("VoidSummonOwner");
        if (MarionetteUtils.isMarionette(target)) {
            String controller = target.getData(ModAttachments.MARIONETTE_COMPONENT).getControllerUUID();
            try {
                return controller != null && !controller.isEmpty() ? UUID.fromString(controller) : null;
            } catch (IllegalArgumentException e) {
                return null;
            }
        }
        return null;
    }

    private void ballLightning(ServerLevel level, LivingEntity entity) {
        float damage = baseDamage * BALL_FACTOR;
        boolean wrath = WrathPassiveAbility.active(entity) && RageHandler.reachedThresholds(entity) >= BALL_WRATH_THRESHOLDS;
        if (wrath) RageHandler.spend(entity, BALL_WRATH_THRESHOLDS * RageHandler.THRESHOLD);
        Vec3 direction = entity.getLookAngle().normalize();
        Vec3[] position = {entity.getEyePosition().add(direction.scale(5))};
        Set<UUID> hit = new HashSet<>();
        boolean[] done = {false};
        level.playSound(null, entity.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 6f, 0.5f);
        level.playSound(null, entity.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 4f, 0.6f);

        Vec3 start = position[0];
        Vec3 end = level.clip(new ClipContext(start, start.add(direction.scale(120)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity)).getLocation();
        EffectParams fx = EffectParams.direction(BALL_TICKS + BALL_BURST_TICKS, start.x, start.y, start.z, end.x, end.y, end.z);
        fx.params()[6] = 4f;
        fx.params()[7] = 3f;
        fx.params()[8] = wrath ? 1f : 0f;
        EffectManager.playEffect(EffectIds.BALL_LIGHTNING, start.x, start.y, start.z, level, fx);

        ServerScheduler.scheduleForDuration(0, 1, BALL_TICKS, () -> {
            if (done[0]) return;
            Vec3 from = position[0];
            for (double d = 0; d < BALL_SPEED; d++) {
                Vec3 point = from.add(direction.scale(d));
                for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, point, BALL_RADIUS)) {
                    if (!hit.add(target.getUUID()) || AllyUtil.areAllies(entity, target)) continue;
                    strikeBall(level, entity, target, damage, wrath);
                }
                if (!level.getBlockState(BlockPos.containing(point)).getCollisionShape(level, BlockPos.containing(point)).isEmpty()) {
                    done[0] = true;
                    position[0] = point;
                    burst(level, point);
                    return;
                }
            }
            position[0] = from.add(direction.scale(BALL_SPEED));
        }, () -> {
            if (!done[0]) burst(level, position[0]);
        }, level);
    }

    private static void burst(ServerLevel level, Vec3 at) {
        level.playSound(null, BlockPos.containing(at), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.WEATHER, 8f, 0.6f);
        level.playSound(null, BlockPos.containing(at), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.WEATHER, 5f, 0.6f);
    }

    private static void discharge(ServerLevel level, LivingEntity target) {
        EffectManager.playEffect(EffectIds.LIGHTNING_DISCHARGE, target.getX(), target.getY(), target.getZ(), level, EffectParams.ofParams(target.getBbHeight()));
    }

    private void strikeBall(ServerLevel level, LivingEntity entity, LivingEntity target, float damage, boolean wrath) {
        discharge(level, target);
        if (unreal(target)) {
            UUID owner = wrath ? trueBody(target) : null;
            target.discard();
            if (owner != null) strikeTrueBody(level, entity, owner, damage);
            return;
        }
        if (informationStructure(target)) {
            ImmaterialForm.pierce(() -> SubstitutionHelper.bypass(target, () -> target.hurt(ModDamageTypes.source(level, ModDamageTypes.INFORMATION_DESTRUCTION, entity), Float.MAX_VALUE)));
            return;
        }
        UUID owner = wrath ? trueBody(target) : null;
        ThunderGod.punish(level, entity, target, damage);
        if (owner != null) strikeTrueBody(level, entity, owner, damage);
    }

    private static void strikeTrueBody(ServerLevel level, LivingEntity entity, UUID owner, float damage) {
        if (!(level.getServer().getPlayerList().getPlayer(owner) instanceof ServerPlayer body) || !body.isAlive()) return;
        SPARED.add(body.getUUID());
        try {
            ThunderGod.punish(body.serverLevel(), entity, body, damage);
        } finally {
            SPARED.remove(body.getUUID());
        }
        discharge(body.serverLevel(), body);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity body = event.getEntity();
        if (!SPARED.contains(body.getUUID())) return;
        event.setNewDamage(Math.min(event.getNewDamage(), Math.max(0, body.getHealth() - 1)));
    }

    private void oceanOfThunder(ServerLevel level, LivingEntity entity) {
        Vec3 aim = AbilityUtil.getTargetLocation(entity, 80, 2);
        Vec3 ground = new Vec3(aim.x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(aim.x), (int) Math.floor(aim.z)), aim.z);
        float damage = baseDamage * OCEAN_FACTOR;
        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        level.setWeatherParameters(0, 20 * 60, true, true);
        EffectManager.playEffect(EffectIds.STORM_CLOUD, ground.x, ground.y + 40, ground.z, level, EffectParams.of(320, (float) OCEAN_RADIUS, 1f));
        level.playSound(null, BlockPos.containing(ground), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 12f, 0.3f);
        level.playSound(null, BlockPos.containing(ground), SoundEvents.WARDEN_ROAR, SoundSource.WEATHER, 6f, 0.4f);

        for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, ground, OCEAN_RADIUS)) {
            if (AllyUtil.areAllies(entity, target)) continue;
            int ticks = FearResistanceAbility.duration(target, OCEAN_SEAL);
            LightningAbility.stun(target, ticks);
            AbilityUtil.sealAllTargetAbilities(entity, target, "ocean_of_thunder", ticks);
        }

        int extra = 0;
        if (WrathPassiveAbility.active(entity)) {
            int thresholds = RageHandler.reachedThresholds(entity);
            RageHandler.consume(entity);
            extra = thresholds / 3;
        }
        int strikes = 1 + extra;

        ServerScheduler.scheduleDelayed(OCEAN_DELAY, () -> {
            level.playSound(null, BlockPos.containing(ground), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 12f, 0.5f);
            ServerScheduler.scheduleForDuration(0, OCEAN_STORM_INTERVAL, OCEAN_STORM_TICKS, () -> {
                for (int i = 0; i < OCEAN_RANDOM_BOLTS; i++) {
                    double angle = random.nextDouble() * Math.PI * 2;
                    double distance = OCEAN_RADIUS * Math.sqrt(random.nextDouble());
                    double x = ground.x + Math.cos(angle) * distance;
                    double z = ground.z + Math.sin(angle) * distance;
                    bolt(level, entity, new Vec3(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z)), z), damage, griefing);
                }
            }, level);
            for (int strike = 0; strike < strikes; strike++) {
                ServerScheduler.scheduleDelayed(strike * OCEAN_STRIKE_GAP, () -> {
                    for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, ground, OCEAN_RADIUS)) {
                        if (AllyUtil.areAllies(entity, target)) continue;
                        bolt(level, entity, target.position(), damage, griefing);
                    }
                }, level);
            }
        }, level);
    }

    private static void bolt(ServerLevel level, LivingEntity entity, Vec3 at, float damage, boolean griefing) {
        GiantLightningEntity lightning = new GiantLightningEntity(level, entity, at, 50, 0, damage, griefing, griefing ? OCEAN_GRIEF_EXPLOSION : 0, 120, 0x6522a8);
        lightning.clearBranches();
        lightning.setPiercing(true);
        lightning.setStriker((victim, amount) -> ThunderGod.punish(level, entity, victim, amount));
        level.addFreshEntity(lightning);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.attack(entity, 50)) return -1;
        if (NPCAI.hasTarget(entity) && entity instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() != null && isNonPhysical(mob.getTarget())) return 0;
        return npcHasSub(entity, 1) ? 1 : -1;
    }
}
