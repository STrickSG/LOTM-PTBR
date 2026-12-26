package de.jakob.lotm.beyonders.abilities.darkness;

import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.world.entity.player.Player;
import de.jakob.lotm.beyonders.corruption.ability.CorruptionHealing;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionStatus;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.FxHandler;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.DisabledAbilitiesComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.SealUtil;
import de.jakob.lotm.beyonders.abilities.common.SpiritVisionAbility;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.DevilBloodlines.DevilBloodlineAbilites.FlameDevil.BloodlineFilthFlameSpiritAbility;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.beyonders.abilities.death.handlers.SpiritHandler;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.sound.ModSounds;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.helper.VectorUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class RequiemAbility extends SelectableAbility {
    private final DustParticleOptions dust = new DustParticleOptions(new Vector3f(250 / 255f, 40 / 255f, 64 / 255f), .5f);
    private final DustParticleOptions bigDust = new DustParticleOptions(new Vector3f(250 / 255f, 40 / 255f, 64 / 255f), 1f);
    private static final HashSet<UUID> pacifiedEntities = new HashSet<>();

    public RequiemAbility(String id) {
        super(id, 3, "calming");
        optimalDistance = 10.0f;
        postsUsedAbilityEventManually = true;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(2, 3, 3, 4, 4, 5, 5));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(5000f, 3500f, 2000f, 1500f, 1040f, 725f, 400f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("darkness", 6));
    }

    @Override
    public float getSpiritualityCost() {
        return 45;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.requiem.sooth",
                "ability.lotmcraft.requiem.spirituality",
                "ability.lotmcraft.requiem.souls",
                "ability.lotmcraft.requiem.mind",
                "ability.lotmcraft.requiem.mind_self",
                "ability.lotmcraft.requiem.soothe_corruption",
                "ability.lotmcraft.requiem.aura"
        };
    }
    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        if (sequence == 0) return getAllAbilityNames();
        if (sequence <= 2) return new String[]{
                "ability.lotmcraft.requiem.sooth",
                "ability.lotmcraft.requiem.spirituality",
                "ability.lotmcraft.requiem.souls",
                "ability.lotmcraft.requiem.mind",
                "ability.lotmcraft.requiem.mind_self",
                "ability.lotmcraft.requiem.aura"
        };
        return new String[]{
                "ability.lotmcraft.requiem.sooth",
                "ability.lotmcraft.requiem.spirituality",
                "ability.lotmcraft.requiem.souls",
                "ability.lotmcraft.requiem.mind",
                "ability.lotmcraft.requiem.mind_self"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        String[] names = entity instanceof Player ? getSequenceDependantAbilityNames(listSequence(entity)) : getAllAbilityNames();
        String name = abilityIndex >= 0 && abilityIndex < names.length ? names[abilityIndex] : "";
        switch (name.substring(name.lastIndexOf('.') + 1)) {
            case "spirituality" -> soothSpirituality(level, entity);
            case "souls" -> soothSouls(level, entity);
            case "mind" -> soothMind(level, entity);
            case "mind_self" -> soothMind(level, entity, entity);
            case "soothe_corruption" -> sootheCorruption(level, entity);
            case "aura" -> toggleAura(entity);
            default -> sooth(level, entity);
        }
    }

    private static final Set<UUID> AURAS = new HashSet<>();
    private static final Map<String, Long> AURA_IMMUNE = new HashMap<>();
    private static final DustParticleOptions AREA_DUST = new DustParticleOptions(new Vector3f(0.15f, 0.05f, 0.3f), 1.6f);

    private void toggleAura(LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player)) return;
        if (AURAS.remove(player.getUUID())) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.requiem.aura_off").withColor(0xFF3300b5));
            return;
        }
        AURAS.add(player.getUUID());
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.requiem.aura_on").withColor(0xFF3300b5));
    }

    private List<LivingEntity> targets(ServerLevel level, LivingEntity caster, boolean hostile) {
        int sequence = BeyonderData.getSequence(caster);
        if (sequence > 4) {
            LivingEntity target = AbilityUtil.getTargetEntity(caster, baseDistance, 2);
            if (target == null) return hostile ? List.of() : List.of(caster);
            return List.of(target);
        }
        double radius = sequence <= 2 ? 16 : 10;
        ParticleUtil.spawnCircleParticles(level, AREA_DUST, caster.position().add(0, 0.2, 0), radius, 160);
        List<LivingEntity> targets = new ArrayList<>(AbilityUtil.getNearbyEntities(caster, level, caster.position(), radius).stream()
                .filter(target -> hostile != AllyUtil.areAllies(caster, target)).toList());
        if (!hostile) targets.add(caster);
        return targets;
    }

    @SubscribeEvent
    public static void onAuraTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0 || !AURAS.contains(player.getUUID())) return;
        if (!(LOTMCraft.abilityHandler.getById("requiem_ability") instanceof RequiemAbility requiem)
                || !"darkness".equals(BeyonderData.getPathway(player)) || BeyonderData.getSequence(player) > 2 || BeyonderData.getSpirituality(player) < 10) {
            AURAS.remove(player.getUUID());
            return;
        }
        BeyonderData.reduceSpirituality(player, 5);
        long now = player.serverLevel().getGameTime();
        for (LivingEntity target : AbilityUtil.getNearbyEntities(player, player.serverLevel(), player.position(), 4)) {
            if (AllyUtil.areAllies(player, target)) continue;
            String key = player.getUUID() + "/" + target.getUUID();
            if (AURA_IMMUNE.getOrDefault(key, 0L) > now) continue;
            AURA_IMMUNE.put(key, now + 20 * 10);
            requiem.soothOne(player.serverLevel(), player, target);
        }
        if (AURA_IMMUNE.size() > 256) AURA_IMMUNE.values().removeIf(until -> until <= now);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        AURAS.remove(event.getEntity().getUUID());
    }

    public static boolean blocksSpiritVision(LivingEntity entity) {
        return entity.getPersistentData().getLong("lotm_sooth_spirit_until") > entity.level().getGameTime();
    }

    public static float consumption(LivingEntity entity) {
        if (!blocksSpiritVision(entity)) return 1f;
        float multiplier = entity.getPersistentData().getFloat("lotm_sooth_spirit_mult");
        return multiplier < 1f ? 1f : multiplier;
    }

    private void sooth(Level level, LivingEntity entity) {
        if(!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        if(level.isClientSide)
            return;

        FxHandler.playAtHead(serverLevel, "requiem_cast", entity);

        float multiplier = multiplier(entity);
        level.playSound(null, BlockPos.containing(entity.position()), ModSounds.MIDNIGHT_POEM.get(), SoundSource.BLOCKS, 1, 1);

        for (LivingEntity targetEntity : targets(serverLevel, entity, true)) soothOne(serverLevel, entity, targetEntity);
    }

    private void soothOne(ServerLevel serverLevel, LivingEntity entity, LivingEntity targetEntity) {
        Level level = serverLevel;
        if (BloodlineFilthFlameSpiritAbility.shieldSpirit(AbilityUtil.getSeqWithArt(entity, this), entity, targetEntity)) {
            AbilityUtil.sendActionBar(entity, Component.translatableWithFallback("lotmcraft.text.their_spirit_burns_your_requiem_away", "Their spirit burns your requiem away!").withColor(0xB5651D));
            return;
        }

        if(pacifiedEntities.contains(targetEntity.getUUID())) {
            if(entity instanceof ServerPlayer player) {
                ClientboundSetActionBarTextPacket packet = new ClientboundSetActionBarTextPacket(Component.translatableWithFallback("lotmcraft.text.entity_is_already_pacified", "Entity is already pacified.").withColor(0xFFff124d));
                player.connection.send(packet);
            }
            return;
        }

        Location currentLoc = new Location(entity.position(), serverLevel);
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        boolean purified = InteractionHandler.isInteractionPossible(currentLoc, "purification", seq);

        NeoForge.EVENT_BUS.post(new AbilityUsedEvent((ServerLevel) level, entity.position(), entity, targetEntity, this, interactionFlags, interactionRadius, interactionCacheTicks));

        pacifiedEntities.add(targetEntity.getUUID());

        float multiplier_target = multiplier(targetEntity);
        int duration = 0;

        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);
        int targetEntitySeq = BeyonderData.getSequence(targetEntity);
        if(entitySeq < targetEntitySeq && !BeyonderData.getPathway(targetEntity).equals("darkness")) {
            duration = 20;
        }else if (entitySeq > targetEntitySeq){
            duration = 20 * 6;
        }else{
            duration = 20;
        };

        if(!BeyonderData.isBeyonder(targetEntity) || (targetEntitySeq >= entitySeq-1)) {
            if(targetEntity instanceof Mob) {
                ((Mob) targetEntity).setNoAi(true);
                ServerScheduler.scheduleDelayed(duration, () -> ((Mob) targetEntity).setNoAi(false));
            }

            if(BeyonderData.isBeyonder(targetEntity)) {
                AbilityUtil.sealAllTargetAbilities(entity, targetEntity, "requiem", purified ? duration / 2 : duration);
                SealUtil.record(entity, targetEntity, "requiem", purified ? duration / 2 : duration);
            }
        }

        Location loc = new Location(targetEntity.position(), targetEntity.level());

        int finalDuration = duration;
        UUID sleepFx = FxHandler.playAtHead(serverLevel, "requiem_sleep", targetEntity);
        ServerScheduler.scheduleDelayed(finalDuration + 10, () -> FxHandler.cancelOnEntity(serverLevel, sleepFx), serverLevel);

        final UUID[] taskIdHolder = new UUID[1];
        taskIdHolder[0] = ServerScheduler.scheduleForDuration(0, 5, duration, () -> {
            if(SealUtil.sealOn(targetEntity.getUUID()) == null) {
                targetEntity.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                targetEntity.removeEffect(MobEffects.WEAKNESS);
                targetEntity.removeEffect(MobEffects.DIG_SLOWDOWN);
                targetEntity.removeEffect(MobEffects.BLINDNESS);
                if (targetEntity instanceof Mob mob) mob.setNoAi(false);
                return;
            }
            if(InteractionHandler.isInteractionPossible(loc, "explosion", entitySeq)) {
                if(taskIdHolder[0] != null) ServerScheduler.cancel(taskIdHolder[0]);
                FxHandler.cancelOnEntity(serverLevel, sleepFx);

                targetEntity.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                targetEntity.removeEffect(MobEffects.WEAKNESS);
                targetEntity.removeEffect(MobEffects.DIG_SLOWDOWN);
                if (targetEntity instanceof Mob mob) mob.setNoAi(false);
                if(BeyonderData.isBeyonder(targetEntity)) {
                    DisabledAbilitiesComponent component = targetEntity.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT);
                    component.enableAbilityUsage("requiem");
                }
                pacifiedEntities.remove(targetEntity.getUUID());
                return;
            }

            targetEntity.addEffect(new MobEffectInstance(ModEffects.ASLEEP, 40, 10, false, false, false));
            targetEntity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 10, false, false, false));
            targetEntity.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, 10, false, false, false));
            targetEntity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 4, false, false, false));
            targetEntity.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 5, false, false, false));
            targetEntity.setOnGround(true);

            var pos = targetEntity.position();
            targetEntity.setDeltaMovement(new Vec3(0, 0, 0));
            targetEntity.hurtMarked = true;

            targetEntity.teleportTo(pos.x, pos.y, pos.z);

            loc.setLevel(targetEntity.level());
            loc.setPosition(targetEntity.position());
        }, null, (ServerLevel) level, () -> AbilityUtil.getTimeInArea(entity, new Location(entity.position(), level)));


        ServerScheduler.scheduleDelayed(duration, () -> pacifiedEntities.remove(targetEntity.getUUID()));
    }

    private void soothSpirituality(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        List<LivingEntity> targets = targets(serverLevel, entity, true);
        if (targets.isEmpty()) {
            refund(entity);
            return;
        }
        for (LivingEntity target : targets) soothSpirituality(serverLevel, entity, target);
    }

    private void soothSpirituality(ServerLevel serverLevel, LivingEntity entity, LivingEntity target) {
        Level level = serverLevel;
        int gap = BeyonderData.getSequence(target) - AbilityUtil.getSeqWithArt(entity, this);
        float multiplier = gap >= 2 ? 3f : gap == 1 ? 2.25f : gap == 0 ? 2f : 1.5f;
        int duration = 20 * 30;
        target.getPersistentData().putLong("lotm_sooth_spirit_until", serverLevel.getGameTime() + duration);
        target.getPersistentData().putFloat("lotm_sooth_spirit_mult", multiplier);
        if (LOTMCraft.abilityHandler.getById("spirit_vision_ability") instanceof SpiritVisionAbility vision) {
            vision.forceStop(serverLevel, target);
        }
        level.playSound(null, target.blockPosition(), ModSounds.MIDNIGHT_POEM.get(), SoundSource.PLAYERS, 1, 1.2f);
        FxHandler.playAtFeet(serverLevel, "requiem_soothe", target);
    }

    private void soothSouls(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        int duration = 20 * 90;
        List<LivingEntity> souls = AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), 16).stream()
                .filter(target -> SpiritHandler.isCapturableSpirit(target) || AbilityUtil.isUndead(target))
                .toList();
        List<LivingEntity> targets = souls.stream().filter(target -> target.getHealth() <= target.getMaxHealth() * 0.3f).toList();
        if (targets.isEmpty()) {
            AbilityUtil.sendActionBar(entity, Component.translatable(souls.isEmpty() ? "ability.lotmcraft.requiem.souls_none" : "ability.lotmcraft.requiem.souls_health").withColor(0xFF3300b5));
            refund(entity);
            return;
        }
        long until = serverLevel.getGameTime() + duration;
        for (LivingEntity target : targets) {
            if (target instanceof Mob mob) mob.setNoAi(true);
            UUID sleepFx = FxHandler.playAtHead(serverLevel, "requiem_sleep", target);
            ServerScheduler.scheduleDelayed(duration, () -> FxHandler.cancelOnEntity(serverLevel, sleepFx), serverLevel);
            target.addEffect(new MobEffectInstance(ModEffects.ASLEEP, duration, 4, false, false, true));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, 6, false, false, false));
            if (SpiritHandler.isCapturableSpirit(target)) {
                target.getPersistentData().putBoolean("lotm_soothed_souls", true);
                target.getPersistentData().putLong("lotm_soothed_souls_until", until);
            }
            ServerScheduler.scheduleDelayed(duration, () -> {
                if (target.getPersistentData().getLong("lotm_soothed_souls_until") > target.level().getGameTime()) return;
                target.getPersistentData().remove("lotm_soothed_souls");
                target.getPersistentData().remove("lotm_soothed_souls_until");
                if (target instanceof Mob mob) mob.setNoAi(false);
            }, serverLevel);
        }
        level.playSound(null, entity.blockPosition(), ModSounds.MIDNIGHT_POEM.get(), SoundSource.PLAYERS, 1, 0.8f);
        FxHandler.playAtFeet(serverLevel, "requiem_soothe", entity, 3.5);
    }

    private void soothMind(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        for (LivingEntity target : targets(serverLevel, entity, false)) soothMind(level, entity, target);
    }

    private void soothMind(Level level, LivingEntity entity, LivingEntity target) {
        if (level.isClientSide) return;
        target.getData(ModAttachments.SANITY_COMPONENT).increaseSanityAndSync(0.15f, target);
        target.removeEffect(ModEffects.LOOSING_CONTROL);
        level.playSound(null, target.blockPosition(), ModSounds.MIDNIGHT_POEM.get(), SoundSource.PLAYERS, 1, 1.4f);
        if (level instanceof ServerLevel serverLevel)
            FxHandler.playAtFeet(serverLevel, "requiem_soothe", target);
    }
    private void sootheCorruption(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        for (LivingEntity target : targets(serverLevel, entity, false)) {
            // puts corruption up to the caster's limit to sleep for 5min; Complete is never soothed
            CorruptionStatus.soothe(target, 20 * 300, CorruptionHealing.maxLevel(entity));
            level.playSound(null, target.blockPosition(), ModSounds.MIDNIGHT_POEM.get(), SoundSource.PLAYERS, 1, 1.6f);
            FxHandler.playAtFeet(serverLevel, "requiem_soothe", target);
        }
    }

    private void refund(LivingEntity entity) {
        BeyonderData.incrementSpirituality(entity, spiritualityCost(BeyonderData.getSequence(entity)));
    }

    private void animateParticleLine(Location startLoc, Vec3 end, int step, int interval, int duration) {
        if(!(startLoc.getLevel() instanceof ServerLevel level))
            return;
        AtomicInteger tick = new AtomicInteger(0);

        float distance = (float) end.distanceTo(startLoc.getPosition());
        float bezierSteps = .15f / distance;

        int maxPoints = Math.max(2, Math.min(10, (int) Math.ceil(distance * 1.5)));

        List<Vec3> points = VectorUtil.createBezierCurve(startLoc.getPosition(), end, bezierSteps, random.nextInt(1, maxPoints + 1));

        ServerScheduler.scheduleForDuration(0, interval, duration, () -> {
            for(int i = 0; i < Math.min(tick.get(), points.size() - step); i+=step) {
                for(int j = 0; j < step; j++) {
                    ParticleUtil.spawnParticles(level, dust, points.get(i + j), 1, 0, 0);
                }
            }

            tick.addAndGet(1);
        }, null, level, () -> AbilityUtil.getTimeInArea(null, startLoc));
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (entity.hasEffect(ModEffects.LOOSING_CONTROL) && npcHasSub(entity, 4)) return 4;
        if (!NPCAI.hasTarget(entity)) return -1;
        if (NPCAI.within(entity, 16) && AbilityUtil.isUndead(NPCAI.target(entity)) && npcHasSub(entity, 2)) return 2;
        return NPCAI.attack(entity, NPCAI.castRange(entity)) ? npcPick(entity, 0, 1) : -1;
    }

    @Override
    public float getNPCPriority(LivingEntity entity) {
        return entity.hasEffect(ModEffects.LOOSING_CONTROL) ? 4f : 1f;
    }
}
