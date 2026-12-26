package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.entity.goals.NPCAI;
import com.zigythebird.playeranimcore.math.Vec3f;
import de.jakob.lotm.attachments.ActiveShaderComponent;
import de.jakob.lotm.attachments.FogComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.TornadoEntity;
import de.jakob.lotm.entity.custom.ability_entities.VolcanoEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.PlayPhotonBlockEffectPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public class CalamityCreationAbility extends SelectableAbility {
    public CalamityCreationAbility(String id) {
        super(id, 25);
        optimalDistance = 15.0f;
        postsUsedAbilityEventManually = true;
        canBeShared = false;
        canBeImitated = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(6000f, 2400f, 1250f));

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(15, 20, 25));

        baseDamage = 8f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 670;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.calamity_creation.volcano", "ability.lotmcraft.calamity_creation.snow_storm", "ability.lotmcraft.calamity_creation.drought", "ability.lotmcraft.calamity_creation.tornados", "ability.lotmcraft.calamity_creation.storm_seal"};
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        String[] all = getAllAbilityNames();
        return sequence <= 0 ? all : Arrays.copyOf(all, 4);
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if(!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        switch (abilityIndex) {
            case 0 -> createVolcano(serverLevel, entity);
            case 1 -> createSnowStorm(serverLevel, entity);
            case 2 -> createDrought(serverLevel, entity);
            case 3 -> createTornados(serverLevel, entity);
            case 4 -> stormSeal(serverLevel, entity);
        }
    }

    private static final int SEAL_MAX_TICKS = 20 * 60 * 10;
    private static final double SEAL_RADIUS = 7;
    private final Map<UUID, StormSeal> stormSeals = new java.util.concurrent.ConcurrentHashMap<>();
    private final DustParticleOptions stormDust = new DustParticleOptions(new Vector3f(0.35f, 0.4f, 0.5f), 2.5f);

    private void stormSeal(ServerLevel serverLevel, LivingEntity entity) {
        StormSeal active = stormSeals.remove(entity.getUUID());
        if (active != null) {
            ServerScheduler.cancel(active.task());
            if (active.level().getEntity(active.target()) instanceof LivingEntity sealed && sealed.isAlive()) {
                Vec3 pos = sealed.position();
                FxHandler.play(active.level(), "explosion", pos.add(0, 1, 0), 2);
                active.level().sendParticles(net.minecraft.core.particles.ParticleTypes.FLASH, pos.x, pos.y + 1, pos.z, 2, 0.5, 0.5, 0.5, 0);
                active.level().playSound(null, sealed.blockPosition(), net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_THUNDER, net.minecraft.sounds.SoundSource.WEATHER, 6f, 0.7f);
                sealed.hurt(ModDamageTypes.source(active.level(), ModDamageTypes.LIGHTNING, entity), baseDamage / 2);
                sealed.hurt(ModDamageTypes.source(active.level(), ModDamageTypes.WIND, entity), baseDamage / 2);
                sealed.setDeltaMovement(0, 2.2, 0);
                sealed.hurtMarked = true;
            }
            return;
        }

        LivingEntity target = AbilityUtil.getTargetEntity(entity, 60, 3);
        if (target == null) {
            AbilityUtil.sendActionBar(entity, net.minecraft.network.chat.Component.translatable("ability.lotmcraft.calamity_creation.no_target").withColor(0xFF4a23e8));
            return;
        }

        Vec3 center = target.position();
        UUID casterId = entity.getUUID();
        UUID targetId = target.getUUID();
        int[] tick = {0};
        serverLevel.playSound(null, target.blockPosition(), net.minecraft.sounds.SoundEvents.ELDER_GUARDIAN_CURSE, net.minecraft.sounds.SoundSource.WEATHER, 4f, 0.5f);

        UUID[] task = new UUID[1];
        task[0] = ServerScheduler.scheduleForDuration(0, 1, SEAL_MAX_TICKS, () -> {
            tick[0]++;
            StormSeal seal = stormSeals.get(casterId);
            if (seal == null || seal.task() != task[0]) return;
            if (!entity.isAlive() || !(serverLevel.getEntity(targetId) instanceof LivingEntity sealed) || !sealed.isAlive()) {
                stormSeals.remove(casterId, seal);
                ServerScheduler.cancel(task[0]);
                return;
            }

            Vec3 offset = sealed.position().subtract(center);
            if (offset.length() > SEAL_RADIUS) {
                sealed.teleportTo(center.x, center.y, center.z);
                sealed.setDeltaMovement(Vec3.ZERO);
                sealed.hurtMarked = true;
            }
            else {
                Vec3 tangent = new Vec3(-offset.z, 0, offset.x);
                if (tangent.lengthSqr() > 1.0E-4) sealed.setDeltaMovement(sealed.getDeltaMovement().add(tangent.normalize().scale(0.08)));
                sealed.hurtMarked = true;
            }

            double angle = tick[0] * 0.3;
            for (int arm = 0; arm < 4; arm++) {
                double a = angle + arm * Math.PI / 2;
                for (double h = 0; h < 10; h += 1.5) {
                    double r = SEAL_RADIUS - h * 0.2;
                    serverLevel.sendParticles(stormDust, center.x + Math.cos(a + h * 0.3) * r, center.y + h, center.z + Math.sin(a + h * 0.3) * r, 1, 0.2, 0.2, 0.2, 0);
                }
            }
            if (tick[0] % 2 == 0) serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.FALLING_WATER, center.x, center.y + 9, center.z, 12, SEAL_RADIUS * 0.6, 0.5, SEAL_RADIUS * 0.6, 0);
            if (tick[0] % 20 == 0) {
                serverLevel.playSound(null, BlockPos.containing(center), net.minecraft.sounds.SoundEvents.ELYTRA_FLYING, net.minecraft.sounds.SoundSource.WEATHER, 2f, 0.5f);
            }
            if (tick[0] % 60 == 0) {
                serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, sealed.getX(), sealed.getY() + 1, sealed.getZ(), 30, 0.5, 1, 0.5, 0.3);
            }
        }, () -> stormSeals.remove(casterId), serverLevel);
        stormSeals.put(casterId, new StormSeal(serverLevel, targetId, task[0]));
    }

    private record StormSeal(ServerLevel level, UUID target, UUID task) {}

    private void createVolcano(ServerLevel serverLevel, LivingEntity entity) {
        Vec3 targetPos = AbilityUtil.getTargetLocation(entity, baseDistance, 2);

        VolcanoEntity volcano = new VolcanoEntity(serverLevel, targetPos, baseDamage/2, entity);
        serverLevel.addFreshEntity(volcano);
    }

    private final DustParticleOptions blizzardDust = new DustParticleOptions(new Vector3f(202 / 255f, 232 / 255f, 235 / 255f), 10.0f);

    private void createSnowStorm(ServerLevel serverLevel, LivingEntity entity) {
        Vec3 startPos = entity.position();
        boolean griefing = BeyonderData.isGriefingEnabled(entity);

        List<BlockPos> snowSphereBlocks = griefing
                ? AbilityUtil.getBlocksInSphereRadius(serverLevel, startPos, 60* multiplier(entity), true, false, false)
                : Collections.emptyList();

        List<BlockPos> snowLayerPositions = snowSphereBlocks.stream()
                .filter(b -> serverLevel.getBlockState(b).isAir()
                        && !serverLevel.getBlockState(b.below()).isAir())
                .toList();

        List<BlockPos> snowPositions = snowSphereBlocks.stream()
                .filter(b -> !serverLevel.getBlockState(b).isAir()) // mimic excludeEmpty = true
                .filter(b -> serverLevel.isEmptyBlock(b.above()))    // mimic onlyExposed = true
                .toList();

        double multiplier = multiplier(entity);
        float damage = baseDamage/3;

        PacketHandler.sendToNearbyPlayers(new PlayPhotonBlockEffectPacket("snow_storm", BlockPos.containing(startPos), 0, 0, 0, 2, null, -1, false, true, null), serverLevel, startPos, 256);

        java.util.UUID snowTask = ServerScheduler.scheduleForDuration(0, 4, (int) (20 * 30), () -> {
            // Damage and Effects
            AbilityUtil.damageNearbyEntities(serverLevel, entity, 60* multiplier, ModDamageTypes.WATER ,damage/2, startPos, true, false);
            AbilityUtil.damageNearbyEntities(serverLevel, entity, 60* multiplier, ModDamageTypes.WIND ,damage/2, startPos, true, false);

            AbilityUtil.addPotionEffectToNearbyEntities(serverLevel, entity, 60* multiplier, startPos,
                    new MobEffectInstance(MobEffects.WEAKNESS, 20 * 5, 1, false, false, false),
                    new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 5, 7, false, false, false));

            PacketHandler.sendToNearbyPlayers(new PlayPhotonBlockEffectPacket("snow_shader", BlockPos.containing(startPos), 0, 0, 0, 1, null, -1, false, true, null), serverLevel, startPos, 45 * multiplier(entity));

            // Weather Change
            if(serverLevel.isRaining()) {
                serverLevel.setWeatherParameters(6000, 0, false, false);
            }

            // Block Changes
            if(griefing) {
                for (int i = 0; i < 120; i++) {
                    if (!snowLayerPositions.isEmpty()) {
                        BlockPos snowPos = snowLayerPositions.get(serverLevel.random.nextInt(snowLayerPositions.size()));
                        serverLevel.setBlockAndUpdate(snowPos, Blocks.SNOW.defaultBlockState());
                    }
                }

                for (int i = 0; i < 15; i++) {
                    if (!snowPositions.isEmpty()) {
                        BlockPos snowPos = snowPositions.get(serverLevel.random.nextInt(snowPositions.size()));
                        serverLevel.setBlockAndUpdate(snowPos, Blocks.SNOW_BLOCK.defaultBlockState());
                    }
                }
            }
        }, null, serverLevel, () -> AbilityUtil.getTimeInArea(entity, new Location(entity.position(), serverLevel)));
        de.jakob.lotm.beyonders.abilities.red_priest.weather.WeatherControl.register(entity, serverLevel, startPos, 60 * multiplier(entity), 20 * 30, snowTask, null);
    }

    private void createDrought(ServerLevel serverLevel, LivingEntity entity) {
        Vec3 startPos = entity.position();
        boolean griefing = BeyonderData.isGriefingEnabled(entity);

        // Post drought interaction event
        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, startPos, entity, (Ability) this, new String[]{"drought"}, 90.0, (int) (20 * 30* multiplier(entity))));

        List<BlockPos> sphereBlocks = griefing
                ? AbilityUtil.getBlocksInSphereRadius(serverLevel, startPos, 65* multiplier(entity), true, false, false)
                : Collections.emptyList();

        List<BlockPos> firePositions = sphereBlocks.stream()
                .filter(b -> serverLevel.getBlockState(b).isAir()
                        && !serverLevel.getBlockState(b.below()).isAir())
                .toList();

        List<BlockPos> sandPositions = sphereBlocks.stream()
                .filter(b -> !serverLevel.getBlockState(b).isAir()) // mimic excludeEmpty = true
                .filter(b -> serverLevel.isEmptyBlock(b.above()))    // mimic onlyExposed = true
                .toList();

        double multiplier = multiplier(entity);
        float damage = baseDamage/3;

        UUID droughtFx = FxHandler.playCancellable(serverLevel, "drought", startPos, Math.clamp(multiplier, .75, 2));
        AtomicInteger pulses = new AtomicInteger();

        java.util.UUID droughtTask = ServerScheduler.scheduleForDuration(0, 4, (int) (20 * 30), () -> {
            // Damage and Effects
            AbilityUtil.damageNearbyEntities(serverLevel, entity, 60* multiplier, ModDamageTypes.FIRE ,damage/2, startPos, true, false);
            AbilityUtil.damageNearbyEntities(serverLevel, entity, 60* multiplier, ModDamageTypes.WIND ,damage/2, startPos, true, false);

            AbilityUtil.addPotionEffectToNearbyEntities(serverLevel, entity, 90* multiplier, startPos,
                    new MobEffectInstance(MobEffects.WEAKNESS, 20 * 5, 1, false, false, false),
                    new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 5, 4, false, false, false));

            // Particles and shader
            boolean localFx = pulses.getAndIncrement() % 5 == 0;
            for(Player player : AbilityUtil.getNearbyEntities(null, serverLevel, startPos, 90, true)
                    .stream()
                    .filter(e -> e instanceof Player)
                    .map(e -> (Player)e)
                    .toList()) {

                if(localFx && player instanceof ServerPlayer serverPlayer) {
                    FxHandler.playFor(serverPlayer, "drought_local", player.position(), 1);
                }
            }

            // Weather Change
            if(serverLevel.isRaining()) {
                serverLevel.setWeatherParameters(6000, 0, false, false);
            }

            // Block Changes
            if(griefing) {
                for (int i = 0; i < 15; i++) {
                    if (!firePositions.isEmpty()) {
                        BlockPos firePos = firePositions.get(serverLevel.random.nextInt(firePositions.size()));
                        serverLevel.setBlockAndUpdate(firePos, Blocks.FIRE.defaultBlockState());
                    }
                }

                for (int i = 0; i < 50; i++) {
                    if (!sandPositions.isEmpty()) {
                        BlockPos sandPos = sandPositions.get(serverLevel.random.nextInt(sandPositions.size()));
                        serverLevel.setBlockAndUpdate(sandPos, Blocks.SAND.defaultBlockState());
                    }
                }

                for (int i = 0; i < 18; i++) {
                    if (!sandPositions.isEmpty()) {
                        BlockPos sandPos = sandPositions.get(serverLevel.random.nextInt(sandPositions.size()));
                        serverLevel.setBlockAndUpdate(sandPos, Blocks.SANDSTONE.defaultBlockState());
                    }
                }
            }
        }, () -> {
            FxHandler.cancel(serverLevel, droughtFx);
            FxHandler.play(serverLevel, "drought_end", startPos, Math.clamp(multiplier, .75, 2));
        }, serverLevel, () -> AbilityUtil.getTimeInArea(entity, new Location(entity.position(), serverLevel)));
        de.jakob.lotm.beyonders.abilities.red_priest.weather.WeatherControl.register(entity, serverLevel, startPos, 90 * multiplier, 20 * 30, droughtTask, () -> {
            FxHandler.cancel(serverLevel, droughtFx);
            FxHandler.play(serverLevel, "drought_end", startPos, Math.clamp(multiplier, .75, 2));
        });
    }

    private void createTornados(ServerLevel serverLevel, LivingEntity entity) {
        LivingEntity target = AbilityUtil.getTargetEntity(entity, baseDistance, 3);

        Vec3 pos = AbilityUtil.getTargetLocation(entity, (int) (12* multiplier(entity)), 2);

        float damage = baseDamage/5;
        TornadoEntity tornado = target == null ? new TornadoEntity(ModEntities.TORNADO.get(), serverLevel, .15f, damage , entity) : new TornadoEntity(ModEntities.TORNADO.get(), serverLevel, .15f, damage, entity, target, 3);
        tornado.setPos(pos);
        serverLevel.addFreshEntity(tornado);

        for(int i = 0; i < 30; i++) {
            TornadoEntity additionalTornado = target == null || random.nextInt(4) != 0 ? new TornadoEntity(ModEntities.TORNADO.get(), serverLevel, .15f, 10f, entity) : new TornadoEntity(ModEntities.TORNADO.get(), serverLevel, .15f, 10f, entity, target, 2);
            Vec3 randomOffset = new Vec3((serverLevel.random.nextDouble() - 0.5) * 120, 3, (serverLevel.random.nextDouble() - 0.5) * 120);
            additionalTornado.setPos(pos.add(randomOffset));
            serverLevel.addFreshEntity(additionalTornado);
        }
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.worthy(entity, NPCAI.castRange(entity)) || !NPCAI.canSee(entity)) return -1;
        return npcPick(entity, 0, 1, 2, 3, 4);
    }
}
