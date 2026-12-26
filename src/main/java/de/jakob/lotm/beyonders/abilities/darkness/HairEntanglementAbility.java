package de.jakob.lotm.beyonders.abilities.darkness;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Set;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.LOTMCraft;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import de.jakob.lotm.combat.TargetLock;
import de.jakob.lotm.entity.custom.ability_entities.TendrilEntity;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class HairEntanglementAbility extends SelectableAbility {
    private static final Map<UUID, Trap> TRAPS = new ConcurrentHashMap<>();

    private static final class Trap {
        private final ServerLevel level;
        private final Vec3 center;
        private final Set<UUID> caught = new HashSet<>();

        private Trap(ServerLevel level, Vec3 center) {
            this.level = level;
            this.center = center;
        }
    }

    private static final HashSet<UUID> pacifiedEntities = new HashSet<>();
    private static final int HAIR_LOCKS = 9;
    private static final int HAIR_FADE = 10;
    private static final float HAIR_WIDTH = .06f;

    public HairEntanglementAbility(String id) {
        super(id, 3);
        optimalDistance = 10.0f;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(4, 6, 8, 10, 12));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(10000f, 4000f, 3000f, 2250f, 1900f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("darkness", 4));
    }

    @Override
    public float getSpiritualityCost() {
        return 1200;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.hair_entanglement.entangle", "ability.lotmcraft.hair_entanglement.trap"};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (selected == 1) {
            TRAPS.put(entity.getUUID(), new Trap(serverLevel, entity.position()));
            serverLevel.playSound(null, entity.blockPosition(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 1f, 0.6f);
            if (entity instanceof ServerPlayer player) AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.hair_entanglement.trap_set").withColor(0xFF3300b5));
            return;
        }
        entangle(serverLevel, entity, AbilityUtil.getTargetEntity(entity, baseDistance, 2));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (TRAPS.isEmpty() || event.getServer().getTickCount() % 5 != 0) return;
        if (!(LOTMCraft.abilityHandler.getById("hair_entanglement_ability") instanceof HairEntanglementAbility hair)) return;
        TRAPS.entrySet().removeIf(entry -> {
            Trap trap = entry.getValue();
            if (!(trap.level.getEntity(entry.getKey()) instanceof LivingEntity caster) || !caster.isAlive() || caster.level() != trap.level
                    || caster.position().distanceTo(trap.center) > 20) return true;
            trap.level.sendParticles(ParticleTypes.WHITE_ASH, trap.center.x, trap.center.y + 1, trap.center.z, 4, 3, 1, 3, 0);
            for (LivingEntity target : AbilityUtil.getNearbyEntities(caster, trap.level, trap.center, 6)) {
                if (AllyUtil.areAllies(caster, target) || trap.caught.contains(target.getUUID())) continue;
                trap.caught.add(target.getUUID());
                hair.entangle(trap.level, caster, target);
                if (trap.caught.size() >= 3) return true;
            }
            return false;
        });
    }

    private void entangle(ServerLevel serverLevel, LivingEntity entity, LivingEntity targetEntity) {
        Level level = serverLevel;
        float multiplier = multiplier(entity);
        Vec3 targetLoc = AbilityUtil.getTargetLocation(entity, 35*(int) Math.max(multiplier/2,1), 1.4f);
        List<Vec3> anchors = new ArrayList<>();
        for(int i = 0; i < HAIR_LOCKS; i++) {
            anchors.add(VectorUtil.getRelativePosition(entity.getEyePosition().add(entity.getLookAngle().normalize()), entity.getLookAngle().normalize(),  random.nextDouble(-4.5, 3f), random.nextDouble(-7, 7), random.nextDouble(-2, 5)));
        }

        if(targetEntity == null) {
            lashOut(serverLevel, anchors, targetLoc);
            return;
        }

        if(pacifiedEntities.contains(targetEntity.getUUID())) {
            lashOut(serverLevel, anchors, targetLoc);
            if(entity instanceof ServerPlayer player) {
                ClientboundSetActionBarTextPacket packet = new ClientboundSetActionBarTextPacket(Component.translatableWithFallback("lotmcraft.text.entity_is_already_pacified", "Entity is already pacified.").withColor(0xFFff124d));
                player.connection.send(packet);
            }
            return;
        }
        pacifiedEntities.add(targetEntity.getUUID());
        int duration = 0;

        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);
        int targetSeq = BeyonderData.getSequence(targetEntity);
        Location eLoc = new Location(targetEntity.position(), (ServerLevel) level);

        if(entitySeq < targetSeq) {
            duration = 20 * 20;
        }else if (entitySeq > targetSeq){
            if (!BeyonderData.getPathway(targetEntity).equals("darkness")){
                duration = 20;
            }
        }else{
            duration = 20 * 2;
        }

        if(targetSeq > entitySeq-1 ) {
            if(targetEntity instanceof Mob) {
                ((Mob) targetEntity).setNoAi(true);
                ServerScheduler.scheduleDelayed(duration, () -> ((Mob) targetEntity).setNoAi(false));
            }
            if(BeyonderData.isBeyonder(targetEntity)) {
                boolean hasMorale = InteractionHandler.isInteractionPossibleForEntity(eLoc, "morale_boost", targetSeq, targetEntity)
                        || de.jakob.lotm.beyonders.abilities.sun.SunPurity.hasMorale(targetEntity, BeyonderData.getSequence(entity));
                int durationmorale = hasMorale? 20*2:20*3;

                BeyonderData.addModifierWithTimeLimit(targetEntity, "hair_entanglement_multiplier_reduction", 0.8f, durationmorale);
            }
        }

        Location loc = new Location(targetEntity.position(), targetEntity.level());
        if(duration <= 0) {
            lashOut(serverLevel, anchors, targetLoc);
        }
        List<TendrilEntity> locks = new ArrayList<>();
        if(duration > 0) {
            for(Vec3 anchor : anchors) {
                locks.add(TendrilEntity.spawn(serverLevel, TendrilEntity.Kind.HAIR, anchor, targetEntity, targetLoc, reach(anchor, targetEntity.position()),
                        duration + HAIR_FADE, HAIR_FADE, (float) random.nextDouble(1.5, 3.2), HAIR_WIDTH));
            }
        }
        UUID bind = duration > 0 ? FxHandler.playOnBody(serverLevel, "hair_bind", targetEntity) : null;
        TargetLock.hold(entity, targetEntity, ServerScheduler.scheduleDelayed(duration, () -> FxHandler.cancelOnEntity(serverLevel, bind), serverLevel));

        AtomicReference<UUID> taskIdRef = new AtomicReference<>();
        UUID taskId = TargetLock.hold(entity, targetEntity, ServerScheduler.scheduleForDuration(0, 5, duration, () -> {
            // Burn Binding
            if(InteractionHandler.isInteractionPossible(loc, "burning")) {
                ServerScheduler.cancel(taskIdRef.get());

                targetEntity.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                targetEntity.removeEffect(MobEffects.WEAKNESS);
                targetEntity.removeEffect(MobEffects.DIG_SLOWDOWN);
                if (targetEntity instanceof Mob mob) mob.setNoAi(false);

                Vec3 pos = targetEntity.getPosition(0.5f);
                FxHandler.cancelOnEntity(serverLevel, bind);
                locks.forEach(TendrilEntity::release);
                FxHandler.playOnBody(serverLevel, "hair_burn", targetEntity);
                level.playSound(null, BlockPos.containing(pos),
                        SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 1.5f, 1.2f);

                pacifiedEntities.remove(targetEntity.getUUID());
                return;
            }

            if(InteractionHandler.isInteractionPossibleForEntity(loc, "escape", AbilityUtil.getSeqWithArt(entity, this), targetEntity)) {
                ServerScheduler.cancel(taskIdRef.get());
                FxHandler.cancelOnEntity(serverLevel, bind);
                locks.forEach(TendrilEntity::release);

                targetEntity.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                targetEntity.removeEffect(MobEffects.WEAKNESS);
                targetEntity.removeEffect(MobEffects.DIG_SLOWDOWN);
                if (targetEntity instanceof Mob mob) mob.setNoAi(false);

                pacifiedEntities.remove(targetEntity.getUUID());
                return;
            }

            targetEntity.addEffect(new MobEffectInstance(ModEffects.ASLEEP, 40, 10, false, false, false));
            targetEntity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 10, false, false, false));
            targetEntity.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, 10, false, false, false));
            targetEntity.setDeltaMovement(Vec3.ZERO);
            targetEntity.setOnGround(true);
            var pos = targetEntity.position();
            targetEntity.setDeltaMovement(new Vec3(0, 0, 0));
            targetEntity.hurtMarked = true;

            targetEntity.teleportTo(pos.x, pos.y, pos.z);
        }, null, (ServerLevel) level, () -> AbilityUtil.getTimeInArea(entity, new Location(entity.position(), level))),
                () -> locks.forEach(TendrilEntity::release));
        taskIdRef.set(taskId);


        TargetLock.hold(entity, targetEntity, ServerScheduler.scheduleDelayed(duration, () -> pacifiedEntities.remove(targetEntity.getUUID())));
    }

    private static void lashOut(ServerLevel level, List<Vec3> anchors, Vec3 targetLoc) {
        for(Vec3 anchor : anchors) {
            int reach = reach(anchor, targetLoc);
            TendrilEntity.spawn(level, TendrilEntity.Kind.HAIR, anchor, null, targetLoc, reach, reach + 25, HAIR_FADE, 0, HAIR_WIDTH);
        }
    }

    private static int reach(Vec3 from, Vec3 to) {
        return Mth.clamp((int) (from.distanceTo(to) / 1.6), 4, 14);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, NPCAI.castRange(entity)) && !NPCAI.targetHas(entity, ModEffects.ASLEEP);
    }
}
