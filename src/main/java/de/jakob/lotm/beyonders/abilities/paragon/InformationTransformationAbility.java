package de.jakob.lotm.beyonders.abilities.paragon;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.DisabledFlightComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class InformationTransformationAbility extends ToggleAbility {
    private static final Set<UUID> ACTIVE = ConcurrentHashMap.newKeySet();
    private static final float DAMAGE_MULTIPLIER = 0.6f;

    public InformationTransformationAbility(String id) {
        super(id);
        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInArtifact = false;
        canBeShared = false;
        tickRate = 1;
    }

    @Override
    public float getSpiritualityCost() {
        return 40;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 2));
    }

    public static boolean isActive(LivingEntity entity) {
        return ACTIVE.contains(entity.getUUID());
    }

    public static void disrupt(LivingEntity entity) {
        ACTIVE.remove(entity.getUUID());
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        ACTIVE.add(entity.getUUID());
        TransformationComponent transformation = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        transformation.setTransformedAndSync(true, entity);
        transformation.setTransformationIndexAndSync(TransformationComponent.TransformationType.CONCEPTUALIZATION, entity);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        if (!ACTIVE.contains(entity.getUUID())) {
            cancel((ServerLevel) level, entity);
            return;
        }
        DisabledFlightComponent disabledFlight = entity.getData(ModAttachments.FLIGHT_DISABLE_COMPONENT);
        if (entity instanceof Player player) {
            boolean canFly = disabledFlight.getCooldownTicks() <= 0;
            player.getAbilities().mayfly = canFly;
            player.getAbilities().flying = canFly;
            player.getAbilities().setFlyingSpeed(canFly ? .35f : .05f);
            player.onUpdateAbilities();
        }
        TransformationComponent transformation = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        if (!transformation.isTransformed() || transformation.getTransformationIndex() != TransformationComponent.TransformationType.CONCEPTUALIZATION.getIndex()) {
            cancel((ServerLevel) level, entity);
            return;
        }
        ParticleUtil.spawnParticles((ServerLevel) level, ParticleTypes.ENCHANT, entity.position(), 100, 1, 1, 1, .1);
        ParticleUtil.spawnParticles((ServerLevel) level, ParticleTypes.GLOW, entity.position(), 3, .8, .8, .8, .05);
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        if (entity instanceof Player player) {
            if (!player.isCreative()) {
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
            }
            player.getAbilities().setFlyingSpeed(.05f);
            player.onUpdateAbilities();
        }
        ACTIVE.remove(entity.getUUID());
        TransformationComponent transformation = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        if (transformation.isTransformed() && transformation.getTransformationIndex() == TransformationComponent.TransformationType.CONCEPTUALIZATION.getIndex()) {
            transformation.setTransformedAndSync(false, entity);
        }
        ServerScheduler.scheduleForDuration(0, 1, 50, entity::resetFallDistance);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onLivingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (!ACTIVE.contains(entity.getUUID())) return;
        if (event.getSource().is(ModDamageTypes.INFORMATION_DESTRUCTION)) {
            ACTIVE.remove(entity.getUUID());
            return;
        }
        event.setAmount(event.getAmount() * DAMAGE_MULTIPLIER);
    }
}
