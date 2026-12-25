package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.RageHandler;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.TyrantWater;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.AquaticAffinityAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.WrathPassiveAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.projectiles.WaterBoltEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.PlayPhotonBlockEffectPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.BeyonderRegeneration;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.TsunamiEntity;
import net.minecraft.world.effect.MobEffects;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.helper.VectorUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class WaterManipulationAbility extends SelectableAbility {
    private static final int HEAL_RANGE = 16;
    private static final float HEAL_AMOUNT = 4f;
    private static final float BOLT_DAMAGE = 4f;
    private static final double BOLT_KNOCKBACK = 1.8;
    private static final float WRATH_WAVE_CHANCE = 0.1f;
    private static final float WATER_DISCOUNT = 0.5f;
    private static final int WAVE_CHANNEL_TICKS = 20 * 3;
    private static final int WAVE_LIGHT_INTERVAL = 20;
    private static final int WAVE_LIGHT_TICKS = 20 * 60 * 5;
    private static final int MAX_WAVE_LIGHTS = 5;
    private static final int WAVE_LIGHT_LEVEL = 10;
    private static final double WAVE_RANGE = 32;
    private static final float WAVE_SIZE = 0.3f;
    private static final float ENRAGED_WAVE_SIZE = 0.45f;
    private static final float FURIOUS_WAVE_SIZE = 0.7f;
    private static final double BOLT_BURST_RADIUS = 4;
    private static final double SURGE_RADIUS = 5.5;
    private static final double SURGE_PUSH = 1.6;
    private static final int SURGE_ZONE_TICKS = 20 * 20;
    private static final float SURGE_ZONE_DAMAGE = 0.3f;
    private static final int FIRE_WARD_TICKS = 20 * 20;
    private static final float FIRE_WARD = 0.5f;
    private static final int ILLUMINATE_LIGHT_LEVEL = 12;
    private static final Map<UUID, Deque<WaveLight>> waveLights = new ConcurrentHashMap<>();
    private static final Map<UUID, List<WaveLight>> channelLights = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> fireWards = new ConcurrentHashMap<>();
    private static final Map<UUID, Illumination> illuminations = new ConcurrentHashMap<>();

    private record WaveLight(BlockPos pos, ServerLevel level, long until) {
    }

    private static final class Illumination {
        private final LivingEntity entity;
        private BlockPos light;

        private Illumination(LivingEntity entity) {
            this.entity = entity;
        }
    }

    private static final Set<UUID> gettingSuffocated = ConcurrentHashMap.newKeySet();

    public WaterManipulationAbility(String id) {
        super(id, 1.25f, "water");
        optimalDistance = 10.0f;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(3000f, 1330f, 670f, 330f, 260f, 130f, 90f, 78f));

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 1, 1, 2, 2, 3));

        baseDamage = 3.8f;
        isHoldable(WAVE_CHANNEL_TICKS, 4);
    }

    private static final DustParticleOptions dustOptions = new DustParticleOptions(
            new Vector3f(30 / 255f, 120 / 255f, 255 / 255f),
            1.5f
    );


    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(
                "tyrant", 7
        ));
    }

    @Override
    public float getSpiritualityCost() {
        return 28;
    }

    @Override
    public float getInflatedSpiritualityCost(LivingEntity entity, ServerLevel level, int seq) {
        float cost = super.getInflatedSpiritualityCost(entity, level, seq);
        return TyrantWater.nearWater(level, entity) ? cost * WATER_DISCOUNT : cost;
    }

    @Override
    public String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.water_manipulation.water_bolt",
                "ability.lotmcraft.water_manipulation.water_surge",
                "ability.lotmcraft.water_manipulation.disperse_water",
                "ability.lotmcraft.water_manipulation.heal",
                "ability.lotmcraft.water_manipulation.wave",
                "ability.lotmcraft.water_manipulation.illuminate",
        };
    }

    @Override
    public void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if(!(entity instanceof Player) && (abilityIndex == 2 || abilityIndex == 3 || abilityIndex == 4 || abilityIndex == 5))
            abilityIndex = 0;

        switch(abilityIndex) {
            case 0 -> waterBolt(level, entity);
            case 1 -> waterSurge(level, entity);
            case 2 -> disperseWater(level, entity);
            case 3 -> heal(level, entity);
            case 4 -> {
                if (level instanceof ServerLevel serverLevel) wave(serverLevel, entity, false);
            }
            case 5 -> illuminate(level, entity);
        }
    }

    private void waterBolt(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel))
            return;

        if (WrathPassiveAbility.active(entity) && random.nextFloat() < WRATH_WAVE_CHANCE) {
            RageHandler.add(entity, -RageHandler.THRESHOLD);
            wave(serverLevel, entity, true);
            return;
        }

        Vec3 startPos = VectorUtil.getRelativePosition(entity.getEyePosition().add(entity.getLookAngle().normalize()), entity.getLookAngle().normalize(), 0, random.nextDouble(1, 2.85f), random.nextDouble(-.1, .6));
        Vec3 direction = AbilityUtil.getTargetLocation(entity, AbilityUtil.PROJECTILE_AIM_DISTANCE, 1.4f).subtract(startPos).normalize();

        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.PLAYER_SPLASH, entity.getSoundSource(), 2.0f, 1.0f);

        WaterBoltEntity waterBolt = new WaterBoltEntity(level, entity, baseDamage * BOLT_DAMAGE, BeyonderData.isGriefingEnabled(entity));
        waterBolt.setKnockback(BOLT_KNOCKBACK);
        boolean burst = RageHandler.hasRage(entity) && RageHandler.reachedThresholds(entity) >= 2;
        waterBolt.setOnHit(target -> {
            if (!burst && !AllyUtil.areAllies(entity, target)) suffocate(serverLevel, entity, target);
        });
        if (burst) waterBolt.setOnImpact(at -> boltBurst(serverLevel, entity, at));
        waterBolt.setPos(startPos.x, startPos.y, startPos.z);
        waterBolt.shoot(direction.x, direction.y, direction.z, 3.2f, 0);
        level.addFreshEntity(waterBolt);
    }

    private static void boltBurst(ServerLevel level, LivingEntity entity, Vec3 at) {
        FxHandler.play(level, "water_bolt_hit", at, 4.0);
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 3, 0.8, 0.8, 0.8, 0);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), entity.getSoundSource(), 1.2f, 1.4f);
        for (LivingEntity target : AbilityUtil.getNearbyEntities(null, level, at, BOLT_BURST_RADIUS)) {
            if (target != entity) suffocate(level, entity, target);
        }
    }

    public static void suffocate(ServerLevel level, LivingEntity entity, LivingEntity target) {
        if(!gettingSuffocated.add(target.getUUID()))
            return;

        AquaticAffinityAbility.onSuffocate(target);

        AtomicBoolean wasCancelled = new AtomicBoolean(false);
        AtomicInteger suffocateTime = new AtomicInteger(0);
        ServerScheduler.scheduleForDuration(0, 1, 20 * 8, () -> {
            if(wasCancelled.get()) {
                return;
            }

            Location head = new Location(target.getEyePosition(), level);
            boolean evaporated = InteractionHandler.isInteractionPossible(head, "burning", 7, false)
                    || InteractionHandler.isInteractionPossible(head, "purification", 7, false)
                    || target.isOnFire();
            if(evaporated || target.isInWaterOrBubble() || !target.isAlive() || target.hasEffect(MobEffects.WATER_BREATHING)) {
                wasCancelled.set(true);
                return;
            }

            if(suffocateTime.get() % 30 == 0) {
                target.setAirSupply(-20);
                target.hurt(target.damageSources().drown(), 2.5F);
                suffocateTime.set(0);
            }

            suffocateTime.getAndIncrement();

            ParticleUtil.spawnParticles(level, ParticleTypes.BUBBLE, target.getEyePosition(), 15, 0.2, 0.1);
            ParticleUtil.spawnParticles(level, dustOptions, target.getEyePosition(), 4, 0.2, 0.1);

        }, () -> gettingSuffocated.remove(target.getUUID()), level, () -> AbilityUtil.getTimeInArea(entity, new Location(entity.position(), level)));
    }

    private void waterSurge(Level level, LivingEntity entity) {
        if(!(level instanceof ServerLevel serverLevel))
            return;

        Vec3 startPos = entity.getEyePosition().add(0, .5, 0);

        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, entity.getSoundSource(), 1.0f, 1.0f);

        float damage = baseDamage;
        boolean wrath = WrathPassiveAbility.active(entity);
        boolean corrosive = AbilityUtil.getSeqWithArt(entity, this) <= 5;
        ServerScheduler.scheduleDelayed(18, () -> {
            Vec3 center = entity.position();
            AbilityUtil.damageNearbyEntities(serverLevel, entity, SURGE_RADIUS, corrosive ? ModDamageTypes.CORROSION : ModDamageTypes.WATER, damage, center.add(0, .2, 0), true, false, true, 0);
            if (corrosive) TyrantWater.addZone(serverLevel, entity, center, SURGE_RADIUS, SURGE_ZONE_TICKS, damage * SURGE_ZONE_DAMAGE);
            extinguish(serverLevel, entity, center);
            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, serverLevel, center, SURGE_RADIUS)) {
                extinguish(serverLevel, target, null);
                if (!target.onGround()) continue;
                Vec3 away = target.position().subtract(center).multiply(1, 0, 1);
                Vec3 push = (away.lengthSqr() < 1.0E-4 ? entity.getLookAngle().multiply(1, 0, 1) : away).normalize().scale(SURGE_PUSH);
                target.setDeltaMovement(push.x, 0.4, push.z);
                target.hurtMarked = true;
                if (wrath) suffocate(serverLevel, entity, target);
            }
        }, serverLevel);

        Vec3 pos = entity.position();
        BlockPos blockPos = BlockPos.containing(pos);

        double offsetX = pos.x - (blockPos.getX() + 0.5);
        double offsetY = pos.y - (blockPos.getY() + 0.5) + 1.7;
        double offsetZ = pos.z - (blockPos.getZ() + 0.5);

        PacketHandler.sendToNearbyPlayers(
                new PlayPhotonBlockEffectPacket("water_surge", blockPos, offsetX, offsetY, offsetZ, 1.5, null, -1, false, true, null),
                serverLevel, pos, 128
        );
        ServerScheduler.scheduleDelayed(17, () -> level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_SPLASH, entity.getSoundSource(), 2.0f, 0.6f), serverLevel);
    }

    private static void extinguish(ServerLevel level, LivingEntity target, Vec3 fireCenter) {
        target.clearFire();
        fireWards.put(target.getUUID(), level.getGameTime() + FIRE_WARD_TICKS);
        if (fireCenter == null) return;
        BlockPos center = BlockPos.containing(fireCenter);
        int radius = (int) Math.ceil(SURGE_RADIUS);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -2, -radius), center.offset(radius, 3, radius))) {
            if (pos.getCenter().distanceTo(fireCenter) > SURGE_RADIUS) continue;
            if (level.getBlockState(pos).getBlock() instanceof BaseFireBlock) level.removeBlock(pos, false);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (fireWards.isEmpty() || event.getEntity().level().isClientSide || !event.getSource().is(DamageTypeTags.IS_FIRE)) return;
        Long until = fireWards.get(event.getEntity().getUUID());
        if (until == null) return;
        if (until < event.getEntity().level().getGameTime()) {
            fireWards.remove(event.getEntity().getUUID());
            return;
        }
        event.setAmount(event.getAmount() * FIRE_WARD);
    }

    private void disperseWater(Level level, LivingEntity entity) {
        if(level.isClientSide) return;

        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.PLAYER_SPLASH, entity.getSoundSource(), 1.0f, 1.0f);

        if (entity.level().dimension().equals(Level.NETHER)) {
            return;
        }

        if(!BeyonderData.isGriefingEnabled(entity)) {
            if(entity instanceof ServerPlayer serverPlayer) {
                ClientboundSetActionBarTextPacket packet = new ClientboundSetActionBarTextPacket(Component.translatable("lotmcraft.griefing_enabled_required").withColor(0x456bd6));
                serverPlayer.connection.send(packet);
            }
            return;
        }

        ItemStack handItem = entity.getMainHandItem();
        boolean wasOffHand = false;
        if(handItem.getItem() != Items.BUCKET && handItem.getItem() != Items.GLASS_BOTTLE) {
            handItem = entity.getOffhandItem();
            wasOffHand = true;
        }

        if(handItem.getItem() != Items.BUCKET && handItem.getItem() != Items.GLASS_BOTTLE) {
            BlockPos targetBlock = AbilityUtil.getTargetBlock(entity, 3, true);

            if(level.getBlockState(targetBlock).getCollisionShape(level, targetBlock).isEmpty()) {
                level.setBlockAndUpdate(targetBlock, Blocks.WATER.defaultBlockState());
            }
            return;
        }

        ItemStack newItem;
        if(handItem.getItem() == Items.BUCKET) {
            newItem = new ItemStack(Items.WATER_BUCKET);
        }
        else {
            newItem = new ItemStack(Items.POTION);
        }
        handItem.shrink(1);
        if(handItem.isEmpty()) {
            if(wasOffHand) {
                entity.setItemInHand(InteractionHand.OFF_HAND, newItem);
            }
            else {
                entity.setItemInHand(InteractionHand.MAIN_HAND, newItem);
            }
        }
        else if(entity instanceof Player player) {
            player.addItem(newItem);
        }
    }

    private void heal(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, HEAL_RANGE, 1.5f, false, true);
        if (target == null || (!target.equals(entity) && !AllyUtil.areAllies(entity, target))) target = entity;
        BeyonderRegeneration.allowHeal(target);
        target.heal(HEAL_AMOUNT);
        FxHandler.playOnBody(serverLevel, "healing", target);
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, entity.getSoundSource(), 1.0f, 1.2f);
    }

    @Override
    public void onHolding(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        if (subIndex != 4) return;
        if (ticks <= 1) channelLights.remove(entity.getUUID());
        List<WaveLight> channel = channelLights.computeIfAbsent(entity.getUUID(), k -> new ArrayList<>());
        int wanted = Math.min(holdTime, ticks) / WAVE_LIGHT_INTERVAL;
        while (channel.size() < wanted) {
            WaveLight light = placeWaveLight(level, entity, channel.size());
            if (light == null) break;
            channel.add(light);
        }
        if (ticks % 10 == 0) level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, entity.getSoundSource(), 0.6f, 1.2f + (float) ticks / holdTime);
    }

    @Override
    public void onRelease(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        if (subIndex == 4 && ticks < holdTime) channelLights.remove(entity.getUUID());
    }

    private static WaveLight placeWaveLight(ServerLevel level, LivingEntity entity, int index) {
        double angle = index * Math.PI * 2 / 3;
        Vec3 spot = entity.position().add(Math.cos(angle) * 0.8, 1.6, Math.sin(angle) * 0.8);
        BlockPos pos = BlockPos.containing(spot);
        if (!level.getBlockState(pos).isAir()) pos = entity.blockPosition().above();
        if (!level.getBlockState(pos).isAir() && !level.getBlockState(pos).is(Blocks.LIGHT)) return null;
        level.setBlock(pos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, WAVE_LIGHT_LEVEL), 3);
        WaveLight light = new WaveLight(pos.immutable(), level, level.getGameTime() + WAVE_LIGHT_TICKS);
        Deque<WaveLight> lights = waveLights.computeIfAbsent(entity.getUUID(), k -> new ArrayDeque<>());
        lights.addLast(light);
        while (lights.size() > MAX_WAVE_LIGHTS) removeWaveLight(lights.pollFirst());
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, entity.getSoundSource(), 0.8f, 1.6f);
        ServerScheduler.scheduleForDuration(0, 10, WAVE_LIGHT_TICKS, () -> {
            if (lights.contains(light)) ParticleUtil.spawnParticles(level, ParticleTypes.END_ROD, light.pos().getCenter(), 2, 0.12, 0.01);
        }, () -> {
            if (lights.remove(light)) removeWaveLight(light);
        }, level);
        return light;
    }

    private static void removeWaveLight(WaveLight light) {
        if (light == null) return;
        if (light.level().getBlockState(light.pos()).is(Blocks.LIGHT)) light.level().setBlock(light.pos(), Blocks.AIR.defaultBlockState(), 3);
    }

    private void wave(ServerLevel level, LivingEntity entity, boolean hitAllies) {
        List<WaveLight> channel = channelLights.remove(entity.getUUID());
        int glow = 1;
        if (channel != null) {
            Deque<WaveLight> lights = waveLights.get(entity.getUUID());
            for (WaveLight light : channel) {
                if (lights != null) lights.remove(light);
                removeWaveLight(light);
                FxHandler.play(level, "water_bolt_hit", light.pos().getCenter(), 1.0);
            }
            glow += channel.size();
        }
        LivingEntity target = AbilityUtil.getTargetEntity(entity, (int) WAVE_RANGE, 2);
        Vec3 look = entity.getLookAngle().multiply(1, 0, 1).normalize();
        double distance = WAVE_RANGE;
        if (target != null) {
            Vec3 toTarget = target.position().subtract(entity.position()).multiply(1, 0, 1);
            if (toTarget.lengthSqr() > 1.0E-4) look = toTarget.normalize();
            distance = Math.min(WAVE_RANGE, toTarget.length());
        }
        int thresholds = RageHandler.hasRage(entity) ? RageHandler.reachedThresholds(entity) : 0;
        Vec3 start = entity.position().add(look.scale(3));
        TsunamiEntity tsunami = new TsunamiEntity(level, start, look, baseDamage * 2, false, entity);
        tsunami.setSize(thresholds >= 3 ? FURIOUS_WAVE_SIZE : thresholds >= 2 ? ENRAGED_WAVE_SIZE : WAVE_SIZE);
        tsunami.setCarry(true);
        tsunami.setHitAllies(hitAllies);
        tsunami.setLifetime((int) Math.ceil(distance / tsunami.travelPerTick()) + 10);
        level.addFreshEntity(tsunami);
        level.playSound(null, entity.blockPosition(), SoundEvents.GENERIC_SPLASH, entity.getSoundSource(), 3f, 0.8f);
        int lightCount = glow;
        ServerScheduler.scheduleForDuration(0, 2, 20 * 10, () -> {
            if (!tsunami.isAlive()) return;
            ParticleUtil.spawnParticles(level, ParticleTypes.END_ROD, tsunami.position().add(0, 1.2, 0), 2 * lightCount, 1.5, 0.8, 1.5, 0.01);
            ParticleUtil.spawnParticles(level, ParticleTypes.GLOW, tsunami.position().add(0, 1, 0), lightCount, 1.2, 0.6, 1.2, 0.02);
        }, level);
    }

    private void illuminate(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        Illumination existing = illuminations.remove(entity.getUUID());
        if (existing != null) {
            clearIllumination(existing);
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.water_manipulation.illuminate_off").withColor(0x456bd6));
            return;
        }
        illuminations.put(entity.getUUID(), new Illumination(entity));
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.water_manipulation.illuminate_on").withColor(0x456bd6));
    }

    private static void clearIllumination(Illumination illumination) {
        if (illumination.light == null) return;
        Level level = illumination.entity.level();
        if (level.getBlockState(illumination.light).is(Blocks.LIGHT)) level.setBlock(illumination.light, Blocks.AIR.defaultBlockState(), 3);
        illumination.light = null;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (illuminations.isEmpty()) return;
        Iterator<Illumination> iterator = illuminations.values().iterator();
        while (iterator.hasNext()) {
            Illumination illumination = iterator.next();
            LivingEntity entity = illumination.entity;
            if (!entity.isAlive() || entity.isRemoved() || !(entity.level() instanceof ServerLevel level)) {
                clearIllumination(illumination);
                iterator.remove();
                continue;
            }
            if (entity.tickCount % 2 != 0) continue;
            Vec3 look = entity.getLookAngle().multiply(1, 0, 1);
            Vec3 behind = entity.getEyePosition().subtract(look.lengthSqr() < 1.0E-4 ? Vec3.ZERO : look.normalize().scale(0.6)).add(0, 0.4, 0);
            ParticleUtil.spawnParticles(level, ParticleTypes.END_ROD, behind, 1, 0.03, 0);
            BlockPos pos = BlockPos.containing(behind);
            if (pos.equals(illumination.light)) continue;
            BlockState state = level.getBlockState(pos);
            if (!state.isAir()) continue;
            clearIllumination(illumination);
            level.setBlock(pos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, ILLUMINATE_LIGHT_LEVEL), 3);
            illumination.light = pos.immutable();
        }
    }

    private void waterWhip(Level level, LivingEntity entity) {
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.attack(entity, 25)) return -1;
        if (NPCAI.within(entity, 5) && npcHasSub(entity, 1)) return 1;
        return npcPick(entity, 0);
    }
}
