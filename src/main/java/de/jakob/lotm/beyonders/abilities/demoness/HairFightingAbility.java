package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.util.helper.FxHandler;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import de.jakob.lotm.beyonders.abilities.demoness.common.PetrifyStacks;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class HairFightingAbility extends ToggleAbility {
    public static final String ID = "hair_fighting_ability";
    private static final ResourceLocation REACH = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "hair_fighting_reach");
    private static final String DEFLECTED = "lotm_hair_deflected";
    private static final Map<UUID, LivingEntity> ACTIVE = new ConcurrentHashMap<>();
    private static final Map<UUID, UUID> HAIR_FX = new ConcurrentHashMap<>();

    public HairFightingAbility(String id) {
        super(id);
        tickRate = 20;
        hasOptimalDistance = true;
        optimalDistance = 4;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 2;
    }

    public static boolean active(LivingEntity entity) {
        return ACTIVE.containsKey(entity.getUUID());
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        ACTIVE.put(entity.getUUID(), entity);
        AttributeInstance reach = entity.getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
        if (reach != null && !reach.hasModifier(REACH)) reach.addTransientModifier(new AttributeModifier(REACH, 1.5, AttributeModifier.Operation.ADD_VALUE));
        level.playSound(null, entity.blockPosition(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 1f, 0.6f);
        if (level instanceof ServerLevel serverLevel) HAIR_FX.put(entity.getUUID(), FxHandler.playOnBody(serverLevel, "hair_fighting", entity));
        DemonessUtil.msg(entity, "ability.lotmcraft.hair_fighting.on");
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        ACTIVE.remove(entity.getUUID());
        UUID fx = HAIR_FX.remove(entity.getUUID());
        if (fx != null && level instanceof ServerLevel serverLevel) FxHandler.cancelOnEntity(serverLevel, fx);
        AttributeInstance instance = entity.getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
        if (instance != null) instance.removeModifier(REACH);
        DemonessUtil.msg(entity, "ability.lotmcraft.hair_fighting.off");
    }

    @SubscribeEvent
    public static void onHairHit(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || event.getSource().getDirectEntity() != attacker) return;
        if (!active(attacker) || event.getNewDamage() <= 0 || !DemonessUtil.isDemoness(attacker, 4)) return;
        PetrifyStacks.add(attacker, event.getEntity(), BeyonderData.getSequence(attacker), 0.25f);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (ACTIVE.isEmpty()) return;
        for (LivingEntity user : ACTIVE.values()) {
            if (!user.isAlive() || user.isRemoved() || !(user.level() instanceof ServerLevel level)) {
                ACTIVE.remove(user.getUUID());
                continue;
            }
            for (Projectile projectile : level.getEntitiesOfClass(Projectile.class, user.getBoundingBox().inflate(3))) {
                if (projectile.getPersistentData().getBoolean(DEFLECTED)) continue;
                Entity owner = projectile.getOwner();
                if (owner == user || owner instanceof LivingEntity living && AllyUtil.areAllies(user, living)) continue;
                Vec3 motion = projectile.getDeltaMovement();
                Vec3 toUser = user.position().add(0, user.getBbHeight() * 0.5, 0).subtract(projectile.position());
                if (motion.lengthSqr() < 1.0E-4 || motion.dot(toUser) <= 0) continue;
                boolean vanilla = projectile.getType().builtInRegistryHolder().key().location().getNamespace().equals("minecraft");
                if (!vanilla && !user.hasInfiniteMaterials()) {
                    if (BeyonderData.getSpirituality(user) < 20) continue;
                    BeyonderData.reduceSpirituality(user, 20);
                }
                projectile.getPersistentData().putBoolean(DEFLECTED, true);
                projectile.setOwner(user);
                projectile.setDeltaMovement(user.getLookAngle().normalize().scale(motion.length()));
                projectile.hurtMarked = true;
                level.playSound(null, projectile.blockPosition(), SoundEvents.WOOL_HIT, SoundSource.PLAYERS, 1f, 0.8f);
            }
        }
    }
}
