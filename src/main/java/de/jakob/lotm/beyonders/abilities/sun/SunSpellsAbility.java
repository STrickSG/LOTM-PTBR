package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.PlayPhotonBlockEffectPacket;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import de.jakob.lotm.util.BeyonderData;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class SunSpellsAbility extends SelectableAbility {

    private final DustParticleOptions goldenDust = new DustParticleOptions(
            new Vector3f(1f, 0.8f, 0f),
            1.5f
    );

    public SunSpellsAbility(String id) {
        super(id, 4, "light_source", "purification", "light_weak");
        optimalDistance = 10.0f;
        postsUsedAbilityEventManually = true;

        interactionCacheTicks = 20 * 20;
        interactionRadius = 5;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 2, 2, 3, 4, 4, 5));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(2000f, 1000f, 670f, 380f, 325f, 170f, 110f, 69f, 20f));

        baseDamage = 2f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 8));
    }

    @Override
    protected float getSpiritualityCost() {
        return 24;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.sun_spells.sunshine", "ability.lotmcraft.sun_spells.blessing", "ability.lotmcraft.sun_spells.night_vision", "ability.lotmcraft.sun_spells.illuminate"};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if(!(entity instanceof Player)) selectedAbility = 0;
        if(level.isClientSide) return;
        switch (selectedAbility) {
            case 0 -> sunshine(level, entity);
            case 1 -> blessing(level, entity);
            case 2 -> nightVision(level, entity);
            case 3 -> illuminate(level, entity);
        }
    }

    final int radius = 12;
    final int duration = 20 * 25;

    final Vec3 eastFacing = new Vec3(1, 0, 0);
    final Vec3 southFacing = new Vec3(0, 0, 1);

    DustParticleOptions dustOptions = new DustParticleOptions(
            new Vector3f(255 / 255f, 180 / 255f, 66 / 255f),
            5f
    );

    private void illuminate(Level level, LivingEntity entity) {
        BlockPos targetBlock = AbilityUtil.getTargetBlock(entity, radius, true);

        BlockState lightBlock = Blocks.LIGHT.defaultBlockState();
        level.setBlock(targetBlock, lightBlock, 3);

        ParticleUtil.spawnCircleParticlesForDuration((ServerLevel) level, ParticleTypes.END_ROD, targetBlock.getCenter(), 1, duration, 10, 7);
        ParticleUtil.spawnCircleParticlesForDuration((ServerLevel) level, ParticleTypes.END_ROD, targetBlock.getCenter(), southFacing, 1, duration, 10, 7);
        ParticleUtil.spawnCircleParticlesForDuration((ServerLevel) level, ParticleTypes.END_ROD, targetBlock.getCenter(), eastFacing, 1, duration, 10, 7);
        ParticleUtil.spawnParticlesForDuration((ServerLevel) level, dustOptions, targetBlock.getCenter(), duration, 10, random.nextInt(1, 6), .9);

        ServerScheduler.scheduleDelayed(duration, () -> {
            if (level.getBlockState(targetBlock).is(Blocks.LIGHT)) {
                level.setBlock(targetBlock, Blocks.AIR.defaultBlockState(), 3);
            }
        }, (ServerLevel) level);
        NeoForge.EVENT_BUS.post(new AbilityUsedEvent((ServerLevel) level, targetBlock.getCenter(), entity, this, interactionFlags, interactionRadius, interactionCacheTicks));
    }

    private void sunshine(Level level, LivingEntity entity) {
        Vec3 targetLoc = AbilityUtil.getTargetLocation(entity, baseDistance, 2).add(0, 2, 0);

        if(level.getBlockState(BlockPos.containing(targetLoc)).getCollisionShape(level, BlockPos.containing(targetLoc)).isEmpty()) {
            level.setBlockAndUpdate(BlockPos.containing(targetLoc), Blocks.LIGHT.defaultBlockState());
        }

        level.playSound(null, BlockPos.containing(targetLoc), SoundEvents.BEACON_ACTIVATE, entity.getSoundSource(), 1, 1);

        ServerScheduler.scheduleDelayed(2, () -> FxHandler.play((ServerLevel) level, "sun_sunshine", targetLoc, 1.0));
        level.playSound(null, BlockPos.containing(targetLoc), SoundEvents.AMETHYST_BLOCK_RESONATE, entity.getSoundSource(), 2, 0.6f);

        ServerScheduler.scheduleForDuration(0, 5, 20 * 12, () -> withScaledDamage(entity, () -> {
            AbilityUtil.getNearbyEntities(null, (ServerLevel) level, targetLoc, 10).forEach(e -> {
                if(!AbilityUtil.isUndeadOrEvil(e)) return;

                if(e.hurt(ModDamageTypes.source(level, ModDamageTypes.LIGHT, entity),  baseDamage))
                    ParticleUtil.spawnParticles((ServerLevel) level, ParticleTypes.END_ROD, e.position().add(0, e.getBbHeight() / 2, 0), 4, .3, .3, .3, .03);
            });
        }), () -> {
            if(level.getBlockState(BlockPos.containing(targetLoc)).is(Blocks.LIGHT)) {
                level.setBlockAndUpdate(BlockPos.containing(targetLoc), Blocks.AIR.defaultBlockState());
            }
        }, (ServerLevel) level, () -> AbilityUtil.getTimeInArea(entity, new Location(targetLoc, level)));

        NeoForge.EVENT_BUS.post(new AbilityUsedEvent((ServerLevel) level, targetLoc, entity, this, interactionFlags, 10, 20 * 12));
    }

    private static final int BLESSING_TICKS = 20 * 30;
    private static final Map<UUID, Blessing> BLESSED = new HashMap<>();
    private record Blessing(int casterSeq, long until) {}

    public static boolean isBlessed(LivingEntity entity) {
        Blessing b = BLESSED.get(entity.getUUID());
        return b != null && b.until >= entity.level().getGameTime();
    }

    private void blessing(Level level, LivingEntity entity) {
        LivingEntity targetEntity = AbilityUtil.getTargetEntity(entity, 6, 2, false, true);
        if(targetEntity == null) {
            targetEntity = entity;
        }

        level.playSound(null, BlockPos.containing(targetEntity.position()), SoundEvents.BEACON_ACTIVATE, entity.getSoundSource(), 1, 1);
        targetEntity.getTags().add("light_supplicant_blessing");
        BLESSED.put(targetEntity.getUUID(), new Blessing(AbilityUtil.getSeqWithArt(entity, this), level.getGameTime() + BLESSING_TICKS));
        SunPurity.grantMorale(targetEntity, BLESSING_TICKS, 0);
        targetEntity.removeEffect(MobEffects.BLINDNESS);
        FxHandler.playOnBody((ServerLevel) level, "sun_blessing", targetEntity);
        level.playSound(null, BlockPos.containing(targetEntity.position()), SoundEvents.AMETHYST_BLOCK_CHIME, entity.getSoundSource(), 2, 1.2f);

        LivingEntity finalTargetEntity = targetEntity;
        ServerScheduler.scheduleDelayed(BLESSING_TICKS, () -> {
            if(!finalTargetEntity.isAlive() || isBlessed(finalTargetEntity)) return;
            FxHandler.playOnBody((ServerLevel) level, "sun_blessing_end", finalTargetEntity);
            finalTargetEntity.getTags().remove("light_supplicant_blessing");
            BLESSED.remove(finalTargetEntity.getUUID());
        });
    }

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        Blessing blessing = BLESSED.get(event.getEntity().getUUID());
        if (blessing == null || blessing.until < event.getEntity().level().getGameTime()) return;
        var effect = event.getEffectInstance().getEffect();
        if (effect.is(MobEffects.BLINDNESS)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            return;
        }
        if (effect.is(MobEffects.MOVEMENT_SLOWDOWN) && event.getEffectSource() instanceof LivingEntity source && BeyonderData.isBeyonder(source)) {
            String pathway = BeyonderData.getPathway(source);
            if ((pathway.equals("tyrant") || pathway.equals("demoness")) && blessing.casterSeq <= BeyonderData.getSequence(source)) {
                event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (BLESSED.isEmpty()) return;
        long now = event.getServer().overworld().getGameTime();
        BLESSED.entrySet().removeIf(e -> e.getValue().until < now);
        for (ServerLevel level : event.getServer().getAllLevels()) {
            for (UUID id : BLESSED.keySet()) {
                if (level.getEntity(id) instanceof LivingEntity blessed && blessed.getTicksFrozen() > 0) blessed.setTicksFrozen(0);
            }
        }
    }

    private void nightVision(Level level, LivingEntity entity) {
        level.playSound(null, BlockPos.containing(entity.position()), SoundEvents.BEACON_ACTIVATE, entity.getSoundSource(), 1, 1);

        entity.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 60, 0, false, false, false));
        ParticleUtil.spawnParticles((ServerLevel) level, ParticleTypes.END_ROD, entity.getEyePosition(), 20, .3, .3, .3, .075);
    }

    @SubscribeEvent
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if(event.getSource().getEntity() == null) return;
        if(!(event.getEntity().level() instanceof ServerLevel level)) return;

        LivingEntity entity = event.getEntity();
        Entity source = event.getSource().getEntity();

        if(!(source instanceof LivingEntity)) return;

        if(source.getTags().contains("light_supplicant_blessing") && AbilityUtil.isUndeadOrEvil(entity)) {
            event.setAmount(event.getAmount() * 1.1f);
            ParticleUtil.spawnParticles(level, ParticleTypes.END_ROD, entity.getEyePosition(), 10, .3, .3, .3, .075);
        }

        if(entity.getTags().contains("light_supplicant_blessing") && AbilityUtil.isUndeadOrEvil((LivingEntity) source)) {
            event.setAmount(event.getAmount() * 0.9f);
            ParticleUtil.spawnParticles(level, ParticleTypes.END_ROD, entity.getEyePosition(), 10, .3, .3, .3, .075);
        }
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.hasTarget(entity)) return -1;
        if (!entity.hasEffect(MobEffects.DAMAGE_BOOST) && NPCAI.chance(entity, 0.3f) && npcHasSub(entity, 1)) return 1;
        return NPCAI.attack(entity, NPCAI.castRange(entity)) ? npcFirst(entity, 0) : -1;
    }
}
