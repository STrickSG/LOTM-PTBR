package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.FxHandler;
import com.google.common.util.concurrent.AtomicDouble;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.projectiles.WaterBoltEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.PlayPhotonBlockEffectPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.TsunamiEntity;
import net.minecraft.world.effect.MobEffectInstance;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public class WaterManipulationAbility extends SelectableAbility {
    private static final int HEAL_RANGE = 16;
    private static final int REGENERATION_TICKS = 20 * 4;
    private static final int WAVE_LIGHTS = 4;
    private static final double WAVE_LIGHT_RANGE = 16;
    private static final double WAVE_LIGHT_SPREAD = 12;
    private static final float WAVE_SIZE = 0.3f;
    private static final Map<UUID, List<AqueousLight>> aqueousLights = new HashMap<>();

    private record AqueousLight(BlockPos pos, Level level, long until) {
    }

    private final HashSet<UUID> gettingSuffocated = new HashSet<>();

    public WaterManipulationAbility(String id) {
        super(id, 1.25f, "water");
        optimalDistance = 10.0f;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(3000f, 1500f, 1000f, 650f, 650f, 380f, 300f, 260f));

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 1, 1, 2, 2, 3));

        baseDamage = 3f;
    }

    private final DustParticleOptions dustOptions = new DustParticleOptions(
            new Vector3f(30 / 255f, 120 / 255f, 255 / 255f),
            1.5f
    );
    private final DustParticleOptions dustOptions2 = new DustParticleOptions(
            new Vector3f(30 / 255f, 153 / 255f, 255 / 255f),
            2.5f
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
    public String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.water_manipulation.water_bolt",
                "ability.lotmcraft.water_manipulation.aqueous_light",
                "ability.lotmcraft.water_manipulation.suffocate",
                "ability.lotmcraft.water_manipulation.disperse_water",
                "ability.lotmcraft.water_manipulation.water_surge",
                "ability.lotmcraft.water_manipulation.heal",
                "ability.lotmcraft.water_manipulation.wave",
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        String[] names = getAllAbilityNames().clone();
        if (sequence <= 3) names[0] = "ability.lotmcraft.water_manipulation.destructive_droplet";
        return names;
    }

    private void destructiveDroplet(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        Vec3 startPos = entity.getEyePosition().add(entity.getLookAngle().normalize().scale(1.2));
        Vec3 direction = AbilityUtil.getTargetLocation(entity, AbilityUtil.PROJECTILE_AIM_DISTANCE, 1.4f).subtract(startPos).normalize();

        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, entity.getSoundSource(), 2.0f, 0.6f);

        WaterBoltEntity droplet = new WaterBoltEntity(level, entity, baseDamage * 2, BeyonderData.isGriefingEnabled(entity), 0.4f);
        droplet.setOwner(entity);
        droplet.setDestructive(true);
        droplet.setPos(startPos.x, startPos.y, startPos.z);
        droplet.shoot(direction.x, direction.y, direction.z, 2.2f, 0);
        level.addFreshEntity(droplet);
    }

    private void heal(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, HEAL_RANGE, 1.5f, false, true);
        if (target == null || (!target.equals(entity) && !AllyUtil.areAllies(entity, target))) target = entity;
        target.addEffect(new MobEffectInstance(MobEffects.REGENERATION, REGENERATION_TICKS, 0, false, true, true));
        FxHandler.playOnBody(serverLevel, "healing", target);
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, entity.getSoundSource(), 1.0f, 1.2f);
    }

    private static List<BlockPos> activeLights(ServerLevel level, LivingEntity entity) {
        List<AqueousLight> marks = aqueousLights.get(entity.getUUID());
        if (marks == null) return new ArrayList<>();
        long now = level.getGameTime();
        marks.removeIf(mark -> mark.until < now || !mark.level.getBlockState(mark.pos).is(Blocks.LIGHT));
        List<BlockPos> lights = new ArrayList<>();
        for (AqueousLight mark : marks) {
            if (mark.level == level && mark.pos.getCenter().distanceToSqr(entity.position()) <= WAVE_LIGHT_RANGE * WAVE_LIGHT_RANGE) lights.add(mark.pos);
        }
        lights.sort(Comparator.comparingDouble(pos -> pos.getCenter().distanceToSqr(entity.position())));
        return lights;
    }

    private void wave(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        List<BlockPos> lights = activeLights(serverLevel, entity);
        List<BlockPos> chosen = lights.size() >= WAVE_LIGHTS ? new ArrayList<>(lights.subList(0, WAVE_LIGHTS)) : lights;
        boolean together = chosen.size() == WAVE_LIGHTS;
        for (BlockPos first : chosen) {
            for (BlockPos second : chosen) {
                if (first.getCenter().distanceTo(second.getCenter()) > WAVE_LIGHT_SPREAD) together = false;
            }
        }
        if (!together) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.water_manipulation.wave_lights", Math.min(lights.size(), WAVE_LIGHTS), WAVE_LIGHTS).withColor(0x456bd6));
            return;
        }
        for (BlockPos light : chosen) {
            serverLevel.setBlock(light, Blocks.AIR.defaultBlockState(), 3);
            FxHandler.play(serverLevel, "water_bolt_hit", light.getCenter(), 1.5);
        }
        Vec3 look = entity.getLookAngle().multiply(1, 0, 1).normalize();
        Vec3 start = entity.position().add(look.scale(3));
        TsunamiEntity tsunami = new TsunamiEntity(serverLevel, start, look, baseDamage * 2, false, entity);
        tsunami.setSize(WAVE_SIZE);
        serverLevel.addFreshEntity(tsunami);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.GENERIC_SPLASH, entity.getSoundSource(), 3f, 0.8f);
    }

    @Override
    public void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if(!(entity instanceof Player) && (abilityIndex == 1 || abilityIndex == 3 || abilityIndex == 5 || abilityIndex == 6))
            abilityIndex = 0;

        switch(abilityIndex) {
            case 0 -> {
                if (AbilityUtil.getSeqWithArt(entity, this) <= 3) destructiveDroplet(level, entity);
                else waterBolt(level, entity);
            }
            case 1 -> aqueousLight(level, entity);
            case 2 -> suffocate(level, entity);
            case 3 -> disperseWater(level, entity);
            case 4 -> waterSurge(level, entity);
            case 5 -> heal(level, entity);
            case 6 -> wave(level, entity);
        }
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

    private void suffocate(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        LivingEntity target = AbilityUtil.getTargetEntity(entity, 10, 1.5f);
        if(target == null)
            return;

        if(gettingSuffocated.contains(target.getUUID()))
            return;

        gettingSuffocated.add(target.getUUID());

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
            if(evaporated || target.isInWaterOrBubble() || !target.isAlive()) {
                wasCancelled.set(true);
                return;
            }

            if(suffocateTime.get() % 30 == 0) {
                target.setAirSupply(-20);
                target.hurt(target.damageSources().drown(), 2.5F);
                suffocateTime.set(0);
            }

            suffocateTime.getAndIncrement();

            ParticleUtil.spawnParticles((ServerLevel) level, ParticleTypes.BUBBLE, target.getEyePosition(), 15, 0.2, 0.1);
            ParticleUtil.spawnParticles((ServerLevel) level, dustOptions, target.getEyePosition(), 4, 0.2, 0.1);

        }, () -> gettingSuffocated.remove(target.getUUID()), (ServerLevel) level, () -> AbilityUtil.getTimeInArea(entity, new Location(entity.position(), level)));
    }

    private void waterSurge(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        Vec3 startPos = entity.getEyePosition().add(0, .5, 0);

        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, entity.getSoundSource(), 1.0f, 1.0f);

        float damage = baseDamage;
        ServerScheduler.scheduleDelayed(18, () -> AbilityUtil.damageNearbyEntities((ServerLevel) level, entity, 5.5, ModDamageTypes.WATER ,damage, entity.position().add(0, .2, 0), true, false, true, 0));

        Vec3 pos = entity.position();
        BlockPos blockPos = BlockPos.containing(pos);

        double offsetX = pos.x - (blockPos.getX() + 0.5);
        double offsetY = pos.y - (blockPos.getY() + 0.5) + 1.7;
        double offsetZ = pos.z - (blockPos.getZ() + 0.5);

        PacketHandler.sendToNearbyPlayers(
                new PlayPhotonBlockEffectPacket("water_surge", blockPos, offsetX, offsetY, offsetZ, 1.5, null, -1, false, true, null),
                (ServerLevel) level, pos, 128
        );
        ServerScheduler.scheduleDelayed(17, () -> level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_SPLASH, entity.getSoundSource(), 2.0f, 0.6f), (ServerLevel) level);
    }

    private void waterBolt(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        Vec3 startPos = VectorUtil.getRelativePosition(entity.getEyePosition().add(entity.getLookAngle().normalize()), entity.getLookAngle().normalize(), 0, random.nextDouble(1, 2.85f), random.nextDouble(-.1, .6));
        Vec3 direction = AbilityUtil.getTargetLocation(entity, AbilityUtil.PROJECTILE_AIM_DISTANCE, 1.4f).subtract(startPos).normalize();

        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.PLAYER_SPLASH, entity.getSoundSource(), 2.0f, 1.0f);

        WaterBoltEntity waterBolt = new WaterBoltEntity(level, entity, baseDamage, BeyonderData.isGriefingEnabled(entity));
        waterBolt.setPos(startPos.x, startPos.y, startPos.z);
        waterBolt.shoot(direction.x, direction.y, direction.z, 3.2f, 0);
        level.addFreshEntity(waterBolt);
    }

    final Vec3 eastFacing = new Vec3(1, 0, 0);
    final Vec3 southFacing = new Vec3(0, 0, 1);

    private void aqueousLight(Level level, LivingEntity entity) {
        BlockPos targetBlock = AbilityUtil.getTargetBlock(entity, 8, true);

        if (!level.isClientSide) {
            BlockState lightBlock = Blocks.LIGHT.defaultBlockState();
            level.setBlock(targetBlock, lightBlock, 3);

            ParticleUtil.spawnCircleParticlesForDuration((ServerLevel) level, ParticleTypes.END_ROD, targetBlock.getCenter(), .75, 20 * 20, 15, 7);
            ParticleUtil.spawnCircleParticlesForDuration((ServerLevel) level, ParticleTypes.END_ROD, targetBlock.getCenter(), southFacing, .75, 20 * 20, 15, 7);
            ParticleUtil.spawnCircleParticlesForDuration((ServerLevel) level, ParticleTypes.END_ROD, targetBlock.getCenter(), eastFacing, .75, 20 * 20, 15, 7);
            ParticleUtil.spawnParticlesForDuration((ServerLevel) level, dustOptions2, targetBlock.getCenter(), 20 * 20, 10, 3, .9);

            aqueousLights.computeIfAbsent(entity.getUUID(), k -> new ArrayList<>())
                    .add(new AqueousLight(targetBlock.immutable(), level, level.getGameTime() + (long) (20 * 20 * multiplier(entity))));

            ServerScheduler.scheduleForDuration(0, 10, (int) (20 * 20 * multiplier(entity)), () -> {
                AbilityUtil.getNearbyEntities(null, (ServerLevel) level, targetBlock.getCenter(), 3).forEach(e -> {
                    e.heal(.5f * multiplier(entity));
                });
            }, null, (ServerLevel) level, () -> AbilityUtil.getTimeInArea(entity, new Location(entity.position(), level)));

            ServerScheduler.scheduleDelayed((int) (20 * 20 * multiplier(entity)), () -> {
                if (level.getBlockState(targetBlock).is(Blocks.LIGHT)) {
                    level.setBlock(targetBlock, Blocks.AIR.defaultBlockState(), 3);
                }
            }, (ServerLevel) level, () -> AbilityUtil.getTimeInArea(entity, new Location(entity.position(), level)));

        }
    }

    private void waterWhip(Level level, LivingEntity entity) {
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.attack(entity, 25)) return -1;
        if (NPCAI.within(entity, 5) && npcHasSub(entity, 4)) return 4;
        return npcPick(entity, 0, 2);
    }
}
