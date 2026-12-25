package de.jakob.lotm.beyonders.abilities.demoness;

import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import de.jakob.lotm.entity.goals.NPCAI;
import com.google.common.util.concurrent.AtomicDouble;
import com.zigythebird.playeranimcore.math.Vec3f;
import de.jakob.lotm.attachments.FogComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionStatus;
import de.jakob.lotm.beyonders.abilities.demoness.common.Catastrophe;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorClones;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorRoom;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorWorld;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessStatus;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.MeteorEntity;
import de.jakob.lotm.entity.custom.ability_entities.TornadoEntity;
import de.jakob.lotm.network.packets.toClient.PlayPhotonBlockEffectPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class DisasterManifestationAbility extends SelectableAbility {
    public DisasterManifestationAbility(String id) {
        super(id, 4);
        optimalDistance = 15.0f;
        postsUsedAbilityEventManually = true;
        canBeShared = false;
        canBeImitated = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(4000f, 1330f, 750f));

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(10, 15, 20));

        baseDamage = 25; //to hook into multiplier
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 750;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.disaster_manifestation.meteor",
                "ability.lotmcraft.disaster_manifestation.ice_age",
                "ability.lotmcraft.disaster_manifestation.tornados",
                "ability.lotmcraft.disaster_manifestation.catastrophe",
                "ability.lotmcraft.disaster_manifestation.shatter_mirror_world",
                "ability.lotmcraft.disaster_manifestation.destabilize",
                "ability.lotmcraft.disaster_manifestation.drought"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if(!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        switch (abilityIndex) {
            case 0 -> spawnMeteor(serverLevel, entity);
            case 1 -> iceAge(serverLevel, entity);
            case 2 -> createTornados(serverLevel, entity);
            case 3 -> strengthen(serverLevel, entity);
            case 4 -> shatterMirrorWorld(serverLevel, entity);
            case 5 -> destabilize(serverLevel, entity);
            case 6 -> drought(serverLevel, entity);
        }
    }
    private void strengthen(ServerLevel level, LivingEntity entity) {   // makes existing corruption effects one tier higher (up to Major); never inflicts any
        LivingEntity target = AbilityUtil.getTargetEntity(entity, baseDistance, 2);
        if (target == null) target = entity;
        CorruptionStatus.boost(target, 20 * 60);
    }

    private static double nationalScale(LivingEntity entity) {
        return DemonessUtil.isDemoness(entity, 1) ? 8 : 1;
    }

    private void iceAge(ServerLevel serverLevel, LivingEntity entity) {
        AtomicDouble radius = new AtomicDouble(0.5);
        Vec3 startPos = entity.position();
        double scale = nationalScale(entity);

        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, startPos, entity, this, new String[]{"freezing"}, 55 * scale, 110));
        Catastrophe.markAll(serverLevel, entity, startPos, 55 * scale);

        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        float damage = baseDamage;

        PacketDistributor.sendToPlayersNear(
                serverLevel, null,
                startPos.x, startPos.y, startPos.z, 2056,
                new PlayPhotonBlockEffectPacket("ice_age", BlockPos.containing(startPos), 0, 0, 0, 1, null, -1, true, false, null)
        );

        ServerScheduler.scheduleForDuration(0, 2, 110, () -> {
            AbilityUtil.getBlocksInSphereRadius(serverLevel, startPos, radius.get(), true, true, false).forEach(b -> {
                BlockState state = serverLevel.getBlockState(b);
                BlockState aboveState = serverLevel.getBlockState(b.above());
                if(!state.is(Blocks.PACKED_ICE) && aboveState.getCollisionShape(serverLevel, b.above()).isEmpty()) {
                    ParticleUtil.spawnParticles(serverLevel, ParticleTypes.SNOWFLAKE, b.getCenter().add(0, 1, 0), 1, .4);
                }
                if(griefing) {
                    serverLevel.setBlockAndUpdate(b, Blocks.PACKED_ICE.defaultBlockState());
                }
            });

            // the freezing front is a band between last step's radius and this one (min == max used to hit nothing)
            double outer = radius.get() * scale;
            double inner = Math.max(0, (radius.get() - 0.5) * scale - 1);
            AbilityUtil.damageNearbyEntities(serverLevel, entity, inner, outer,
                    damage/2,
                    startPos, true, false, false,
                    0,
                    ModDamageTypes.source(serverLevel, ModDamageTypes.WATER, entity));
            AbilityUtil.damageNearbyEntities(serverLevel, entity, inner, outer,
                    damage/2,
                    startPos, true, false, false,
                    20,
                    ModDamageTypes.source(serverLevel, ModDamageTypes.WIND, entity));

            // Particles and shader
            for(Player player : AbilityUtil.getNearbyEntities(null, serverLevel, startPos, radius.get() * scale, true)
                    .stream()
                    .filter(e -> e instanceof Player)
                    .map(e -> (Player)e)
                    .toList()) {

                if(player != entity) {
                    FogComponent fogComponent = player.getData(ModAttachments.FOG_COMPONENT);
                    fogComponent.setActiveAndSync(true, player);
                    fogComponent.setFogIndexAndSync(FogComponent.FOG_TYPE.BLIZZARD, player);
                    fogComponent.setFogColorAndSync(new Vec3f(152 / 255f, 237 / 255f, 237 / 255f), player);
                }
            }

            radius.addAndGet(.5);
        }, null, serverLevel, () -> AbilityUtil.getTimeInArea(entity, new Location(entity.position(), serverLevel)));
    }

    private void spawnMeteor(ServerLevel serverLevel, LivingEntity entity) {
        Vec3 targetLoc = AbilityUtil.getTargetLocation(entity, baseDistance, 3);

        float damage = baseDamage * 1.2f;

        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, targetLoc, entity, this, new String[]{"burning", "explosion"}, 18, 20 * 10));

        double scale = nationalScale(entity);
        Catastrophe.markAll(serverLevel, entity, targetLoc, 18 * scale);
        MeteorEntity meteor = new MeteorEntity(serverLevel, 3.25f,  damage, 4, entity, BeyonderData.isGriefingEnabled(entity), 0, 30);
        meteor.setPosition(targetLoc);
        serverLevel.addFreshEntity(meteor);
        for (int i = 1; i < (int) scale; i++) {
            Vec3 offset = new Vec3((random.nextDouble() - 0.5) * 18 * scale, 0, (random.nextDouble() - 0.5) * 18 * scale);
            MeteorEntity extra = new MeteorEntity(serverLevel, 3.25f, damage, 4, entity, BeyonderData.isGriefingEnabled(entity), 0, 30);
            extra.setPosition(targetLoc.add(offset));
            serverLevel.addFreshEntity(extra);
        }
    }

    private void createTornados(ServerLevel serverLevel, LivingEntity entity) {
        LivingEntity target = AbilityUtil.getTargetEntity(entity, baseDistance, 3);

        Vec3 pos = AbilityUtil.getTargetLocation(entity, baseDistance, 2);

        double scale = nationalScale(entity);
        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, pos, entity, this, new String[]{"explosion"}, 60 * scale, 20 * 15));
        Catastrophe.markAll(serverLevel, entity, pos, 60 * scale);

        float damage = baseDamage * 0.8f;
        TornadoEntity tornado = target == null ?
                new TornadoEntity(ModEntities.TORNADO.get(),
                        serverLevel, .15f, damage, entity)
                : new TornadoEntity(ModEntities.TORNADO.get(),
                serverLevel, .15f, damage, entity, target, 3);

        tornado.setPos(pos);
        serverLevel.addFreshEntity(tornado);

        for(int i = 0; i < 25 * (scale > 1 ? 2 : 1); i++) {
            TornadoEntity additionalTornado = target == null ||
                    random.nextInt(4) != 0 ?
                    new TornadoEntity(ModEntities.TORNADO.get(),
                            serverLevel, .15f, damage, entity)
                    : new TornadoEntity(ModEntities.TORNADO.get(),
                    serverLevel, .15f, damage, entity, target, 2.5f);

            Vec3 randomOffset = new Vec3((serverLevel.random.nextDouble() - 0.5) * 120 * scale, 3, (serverLevel.random.nextDouble() - 0.5) * 120 * scale);
            additionalTornado.setPos(pos.add(randomOffset));
            serverLevel.addFreshEntity(additionalTornado);
        }
    }

    private void drought(ServerLevel level, LivingEntity entity) {
        Vec3 center = AbilityUtil.getTargetLocation(entity, baseDistance, 3);
        double radius = 60 * nationalScale(entity);
        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        float damage = baseDamage * 0.6f;
        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(level, center, entity, this, new String[]{"burning", "drought"}, radius, 20 * 30));
        Catastrophe.markAll(level, entity, center, radius);
        level.playSound(null, BlockPos.containing(center), SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 3f, 0.4f);
        int[] tick = {0};
        ServerScheduler.scheduleForDuration(0, 5, 20 * 30, () -> {
            tick[0]++;
            for (int i = 0; i < (radius > 60 ? 240 : 60); i++) {
                double a = random.nextDouble() * Math.PI * 2;
                double d = Math.sqrt(random.nextDouble()) * radius;
                double x = center.x + Math.cos(a) * d, z = center.z + Math.sin(a) * d;
                int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
                level.sendParticles(ParticleTypes.WHITE_ASH, x, top + 0.5 + random.nextDouble() * 3, z, 1, 0.3, 0.3, 0.3, 0.01);
                if (!griefing) continue;
                BlockPos surface = BlockPos.containing(x, top - 1, z);
                BlockState state = level.getBlockState(surface);
                if (state.is(Blocks.WATER)) level.setBlockAndUpdate(surface, Blocks.AIR.defaultBlockState());
                else if (state.is(Blocks.GRASS_BLOCK)) level.setBlockAndUpdate(surface, Blocks.COARSE_DIRT.defaultBlockState());
                else if (state.is(Blocks.FARMLAND)) level.setBlockAndUpdate(surface, Blocks.DIRT.defaultBlockState());
                else if (state.is(net.minecraft.tags.BlockTags.LEAVES) || state.is(net.minecraft.tags.BlockTags.CROPS) || state.is(net.minecraft.tags.BlockTags.FLOWERS)) {
                    level.setBlockAndUpdate(surface, Blocks.AIR.defaultBlockState());
                }
            }
            for (LivingEntity victim : AbilityUtil.getNearbyEntities(entity, level, center, radius)) {
                victim.addEffect(new MobEffectInstance(MobEffects.HUNGER, 40, 2, false, false, true));
                victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 1, false, false, true));
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0, false, false, true));
                if (victim instanceof Player player) player.causeFoodExhaustion(1.5f);
                if (tick[0] % 4 == 0) victim.hurt(ModDamageTypes.source(level, ModDamageTypes.CHAOS, entity), damage);
            }
        }, null, level, () -> AbilityUtil.getTimeInArea(entity, new Location(center, level)));
    }

    private void shatterMirrorWorld(ServerLevel level, LivingEntity entity) {
        Vec3 center = entity.position();
        double radius = 18;
        EffectManager.playEffect(EffectIds.MIRROR_SHATTER, center.x, center.y + 1, center.z, level, EffectParams.ofParams((float) radius));
        level.playSound(null, entity.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 3f, 0.4f);
        level.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2f, 0.5f);
        MirrorWorldOwnerAbility.shatterFusion(level, center, radius * 2);
        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(level, center, entity, this, new String[]{"space_warp", "destruction"}, radius * 2, 60));

        float damage = baseDamage * 1.2f;
        ServerScheduler.scheduleForDuration(0, 5, 60, () -> {
            for (LivingEntity victim : AbilityUtil.getNearbyEntities(entity, level, center, radius)) {
                victim.setDeltaMovement(victim.getDeltaMovement().add((random.nextDouble() - 0.5) * 0.9, 0.15 + random.nextDouble() * 0.3, (random.nextDouble() - 0.5) * 0.9));
                victim.hurtMarked = true;
                victim.hurt(ModDamageTypes.source(level, ModDamageTypes.CHAOS, entity), damage * 0.25f);
            }
        }, () -> {
            level.playSound(null, BlockPos.containing(center), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 3f, 0.5f);
            for (LivingEntity victim : AbilityUtil.getNearbyEntities(entity, level, center, radius)) {
                Catastrophe.mark(victim);
                flingAway(level, victim);
            }
        }, level, () -> AbilityUtil.getTimeInArea(entity, new Location(center, level)));
    }

    private void flingAway(ServerLevel origin, LivingEntity victim) {
        List<ServerLevel> worlds = new java.util.ArrayList<>();
        for (ServerLevel candidate : origin.getServer().getAllLevels()) {
            if (candidate.dimension().equals(Level.OVERWORLD) || candidate.dimension().equals(Level.NETHER)
                    || candidate.dimension().equals(Level.END) || MirrorWorld.isMirrorWorld(candidate)) worlds.add(candidate);
        }
        if (worlds.isEmpty()) return;
        ServerLevel to = worlds.get(random.nextInt(worlds.size()));
        Vec3 spot;
        if (MirrorWorld.isMirrorWorld(to)) {
            MirrorRoom room = MirrorWorld.nearestRoom(origin.getServer(), BlockPos.containing(random.nextInt(4000) - 2000, MirrorWorld.ROOM_Y, random.nextInt(4000) - 2000));
            if (room == null) to = origin.getServer().overworld();
            spot = room == null ? null : MirrorWorld.standNear(to, room.origin, room.origin);
        } else {
            spot = null;
        }
        if (spot == null) spot = randomSurface(to);
        if (spot == null) return;
        MirrorClones.shatter(origin, victim.position().add(0, 1, 0), 1f);
        victim.teleportTo(to, spot.x, spot.y, spot.z, java.util.Set.of(), victim.getYRot(), victim.getXRot());
        victim.resetFallDistance();
        to.playSound(null, BlockPos.containing(spot), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.5f, 0.6f);
    }

    private Vec3 randomSurface(ServerLevel level) {
        for (int attempt = 0; attempt < 12; attempt++) {
            int range = level.dimension().equals(Level.END) ? 60 : level.dimension().equals(Level.NETHER) ? 400 : 1500;
            int x = random.nextInt(range * 2) - range, z = random.nextInt(range * 2) - range;
            if (level.dimension().equals(Level.END) && Math.abs(x) < 25 && Math.abs(z) < 25) continue;
            level.getChunk(x >> 4, z >> 4);
            if (level.dimension().equals(Level.NETHER)) {
                for (int y = 100; y > 32; y--) {
                    BlockPos feet = new BlockPos(x, y, z);
                    if (level.getBlockState(feet).isAir() && level.getBlockState(feet.above()).isAir()
                            && level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), net.minecraft.core.Direction.UP)) {
                        return Vec3.atBottomCenterOf(feet);
                    }
                }
                continue;
            }
            BlockPos top = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            if (top.getY() <= level.getMinBuildHeight() + 1 || !level.getFluidState(top.below()).isEmpty()) continue;
            return Vec3.atBottomCenterOf(top);
        }
        return null;
    }

    private void destabilize(ServerLevel level, LivingEntity entity) {
        Vec3 center = entity.position();
        double radius = 28 * multiplier(entity);
        EffectManager.playEffect(EffectIds.DESTABILIZE, center.x, center.y, center.z, level, EffectParams.ofParams((float) radius));
        level.playSound(null, entity.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 1.2f, 0.6f);
        int touched = 0;
        for (LivingEntity victim : AbilityUtil.getNearbyEntities(entity, level, center, radius)) {
            Catastrophe.destabilize(victim, 20 * 30);
            Catastrophe.mark(victim);
            AbilityUtil.addTargetLuck(entity, victim, -25);
            if (Catastrophe.recentlyLostControl(victim)) Catastrophe.deepenLosingControl(entity, victim, 1.5f);
            if (entity instanceof ServerPlayer caster) DemonessStatus.sendTo(caster, victim, DemonessStatus.Kind.DESTABILIZED, 20 * 30, 0);
            touched++;
        }
        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(level, center, entity, this, new String[]{"unluck"}, radius, 60));
        DemonessUtil.msg(entity, "ability.lotmcraft.disaster_manifestation.destabilized", touched);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.worthy(entity, NPCAI.castRange(entity)) || !NPCAI.canSee(entity)) return -1;
        if (NPCAI.enemiesNear(entity, 12) >= 2 && npcHasSub(entity, 3) && random.nextInt(4) == 0) return 3;
        return npcPick(entity, 0, 1, 2, 4);
    }
}
