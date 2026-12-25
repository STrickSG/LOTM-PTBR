package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.common.ImmaterialForm;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.ThunderGod;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.TornadoEntity;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.StrongLightningEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class StormHellAbility extends ToggleAbility {
    private static final int RADIUS = 64;
    private static final int MIN_WATER = 200;
    private static final int CATACLYSM_INTERVAL = 20 * 60 * 3;
    private static final int DAMAGE_INTERVAL = 20;
    private static final int BORDER_POINTS = 48;
    private static final float SIZE = 6f;
    private static final int RISE_TICKS = 80;
    private static final double SUCTION_RADIUS = 48;
    private static final double BLOCK_RADIUS = 24;
    private static final double LIGHTNING_RADIUS = 32;
    private final Map<UUID, Storm> storms = new ConcurrentHashMap<>();

    public StormHellAbility(String id) {
        super(id, "explosion");
        tickRate = 2;
        canBeShared = false;
        optimalDistance = 20.0f;
        interactionRadius = RADIUS;
        interactionCacheTicks = 20;
        canBeImitated = false;

        baseDamage = 10f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 1));
    }

    @Override
    protected float getSpiritualityCost() {
        return 90;
    }

    private static int countWater(ServerLevel level, Vec3 center) {
        int count = 0;
        int cx = (int) Math.floor(center.x);
        int cz = (int) Math.floor(center.z);
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                if (x * x + z * z > RADIUS * RADIUS) continue;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, cx + x, cz + z) - 1;
                if (!level.getBlockState(new BlockPos(cx + x, y, cz + z)).is(Blocks.WATER)) continue;
                if (++count >= MIN_WATER) return count;
            }
        }
        return count;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        Vec3 pos = AbilityUtil.getTargetLocation(entity, RADIUS, 2);
        if (countWater(serverLevel, pos) < MIN_WATER) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.storm_hell.no_water").withColor(0xFF1e78ff));
            return;
        }

        float damage = baseDamage * multiplier(entity) * ThunderGod.boost(entity, this);
        TornadoEntity tornado = new TornadoEntity(ModEntities.TORNADO.get(), level, .12f, damage, entity, null, SIZE);
        tornado.setPos(pos);
        tornado.setRise(RISE_TICKS);
        tornado.setFollowCursor(entity instanceof Player);
        tornado.setSevering(true);
        tornado.setStormHell(true);
        tornado.setMaxLifeTicks(Integer.MAX_VALUE);
        level.addFreshEntity(tornado);

        storms.put(entity.getUUID(), new Storm(tornado.getUUID(), serverLevel.dimension().location().toString(), damage, BeyonderData.isGriefingEnabled(entity), serverLevel.getGameTime()));
        serverLevel.playSound(null, BlockPos.containing(pos), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 8f, 0.4f);
        serverLevel.playSound(null, BlockPos.containing(pos), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.WEATHER, 6f, 0.3f);
        if (!serverLevel.isThundering()) serverLevel.setWeatherParameters(0, 20 * 60, true, true);
        unleash(serverLevel, entity, pos);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        Storm storm = storms.get(entity.getUUID());
        if (storm == null || !storm.dimension().equals(serverLevel.dimension().location().toString()) || !(serverLevel.getEntity(storm.tornado()) instanceof TornadoEntity tornado) || !tornado.isAlive()) {
            cancel(serverLevel, entity);
            return;
        }

        Vec3 center = tornado.position();
        float growth = Math.min(1f, tornado.getSize() / SIZE);
        double radius = SUCTION_RADIUS * growth;
        suck(serverLevel, entity, tornado, center, radius);

        if (storm.griefing()) liftBlocks(serverLevel, center, BLOCK_RADIUS * growth);

        if (random.nextInt(10) == 0) {
            Vec3 strike = ground(serverLevel, center.add(random.nextDouble(-LIGHTNING_RADIUS, LIGHTNING_RADIUS), 0, random.nextDouble(-LIGHTNING_RADIUS, LIGHTNING_RADIUS)));
            serverLevel.addFreshEntity(new StrongLightningEntity(level, entity, strike, 65, 10, storm.damage(), storm.griefing(), 0, 200, 0x4a23e8));
        }

        long now = serverLevel.getGameTime();
        if (now - storm.lastCataclysm() >= CATACLYSM_INTERVAL) {
            storms.put(entity.getUUID(), new Storm(storm.tornado(), storm.dimension(), storm.damage(), storm.griefing(), now));
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = random.nextDouble() * RADIUS * 0.6;
            unleash(serverLevel, entity, center.add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance));
        }

        if (!serverLevel.isThundering()) serverLevel.setWeatherParameters(0, 20 * 60, true, true);

        if (now % 10 <= 1) border(serverLevel, center, now);

        if (now % DAMAGE_INTERVAL <= 1) {
            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, serverLevel, center, RADIUS)) {
                if (!ImmaterialForm.informational(target) || AllyUtil.areAllies(entity, target)) continue;
                ImmaterialForm.pierce(() -> target.hurt(ModDamageTypes.source(serverLevel, ModDamageTypes.INFORMATION_DESTRUCTION, entity), storm.damage()));
                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(), 20, 0.4, 0.6, 0.4, 0.1);
            }
        }
    }

    private void unleash(ServerLevel level, LivingEntity entity, Vec3 at) {
        if (!(LOTMCraft.abilityHandler.getById("cataclysm_beaconing_ability") instanceof CataclysmBeaconingAbility cataclysm)) return;
        Vec3 target = ground(level, at);
        cataclysm.unleash(level, entity, target);
        LightningAbility.pillar(level, target);
    }

    private void border(ServerLevel level, Vec3 center, long now) {
        for (int i = 0; i < BORDER_POINTS; i++) {
            double angle = Math.PI * 2 * i / BORDER_POINTS + now * 0.01;
            double x = center.x + Math.cos(angle) * RADIUS;
            double z = center.z + Math.sin(angle) * RADIUS;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y + 1, z, 2, 0.2, 1.5, 0.2, 0.05);
        }
    }

    private void suck(ServerLevel level, LivingEntity entity, TornadoEntity tornado, Vec3 center, double radius) {
        AABB area = new AABB(center, center).inflate(radius, radius * 0.6, radius);
        for (Entity target : level.getEntities(entity, area, e -> e.isAlive() && e != tornado && !(e instanceof TornadoEntity))) {
            if (target instanceof Player player && (player.isCreative() || player.isSpectator())) continue;
            if (target instanceof LivingEntity living && AllyUtil.areAllies(entity, living)) continue;
            Vec3 flat = new Vec3(center.x - target.getX(), 0, center.z - target.getZ());
            double distance = flat.length();
            if (distance > radius || distance < 1.0E-3) continue;
            double pull = 1 - distance / radius;
            Vec3 inward = flat.normalize();
            Vec3 tangent = new Vec3(-inward.z, 0, inward.x);
            double lift = distance < 10 ? 0.22 + 0.2 * pull : 0.04 * pull;
            Vec3 motion = target.getDeltaMovement().add(inward.scale(0.12 + 0.3 * pull)).add(tangent.scale(0.25 + 0.35 * pull)).add(0, lift, 0);
            if (target.getY() > center.y + 32) motion = new Vec3(motion.x, Math.min(motion.y, 0), motion.z);
            if (motion.length() > 2.2) motion = motion.normalize().scale(2.2);
            target.setDeltaMovement(motion);
            target.hurtMarked = true;
        }
    }

    private void liftBlocks(ServerLevel level, Vec3 center, double radius) {
        for (int i = 0; i < 4; i++) {
            int x = (int) Math.floor(center.x + random.nextDouble(-radius, radius));
            int z = (int) Math.floor(center.z + random.nextDouble(-radius, radius));
            BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
            BlockState state = level.getBlockState(pos);
            float hardness = state.getDestroySpeed(level, pos);
            if (state.isAir() || hardness < 0 || hardness > 50 || level.getBlockEntity(pos) != null || !state.getFluidState().isEmpty()) continue;
            FallingBlockEntity block = FallingBlockEntity.fall(level, pos, state);
            block.disableDrop();
            Vec3 inward = new Vec3(center.x - pos.getX(), 0, center.z - pos.getZ()).normalize();
            block.setDeltaMovement(inward.scale(0.6).add(0, 0.9 + random.nextDouble() * 0.6, 0));
            block.hurtMarked = true;
        }
    }

    private static Vec3 ground(ServerLevel level, Vec3 around) {
        int x = (int) Math.floor(around.x);
        int z = (int) Math.floor(around.z);
        return new Vec3(around.x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), around.z);
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        Storm storm = storms.remove(entity.getUUID());
        if (storm != null && serverLevel.getEntity(storm.tornado()) instanceof TornadoEntity tornado) tornado.discard();
    }

    private record Storm(UUID tornado, String dimension, float damage, boolean griefing, long lastCataclysm) {}

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 40) && NPCAI.worthy(entity);
    }
}
