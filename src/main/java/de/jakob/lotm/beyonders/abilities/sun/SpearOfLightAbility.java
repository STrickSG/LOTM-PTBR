package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.entity.custom.projectiles.SpearOfLightProjectileEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.VectorUtil;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

@net.neoforged.fml.common.EventBusSubscriber(modid = de.jakob.lotm.LOTMCraft.MOD_ID)
public class SpearOfLightAbility extends Ability {
    public SpearOfLightAbility(String id) {
        super(id, 2.5f, "purification", "light_source", "light_strong", "light_weak");
        optimalDistance = 12.0f;
        postsUsedAbilityEventManually = true;
        canBeShared = false;
        canBeImitated = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(11, 12, 14));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(5330f, 1780f, 890f));

        baseDamage = 35.5f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 890;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        Vec3 startPos = VectorUtil.getRelativePosition(entity.getEyePosition().add(entity.getLookAngle().normalize()), entity.getLookAngle().normalize(), 0, random.nextDouble(4.5f, 8f), random.nextDouble(-.1, .6));
        startPos = VectorUtil.clearSpawn(entity, startPos);
        Vec3 direction = AbilityUtil.getTargetLocation(entity, AbilityUtil.PROJECTILE_AIM_DISTANCE, 1.4f).subtract(startPos).normalize();

        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.BEACON_ACTIVATE, entity.getSoundSource(), 1.0f, 1.0f);

        SpearOfLightProjectileEntity spear = new SpearOfLightProjectileEntity(level, entity, baseDamage, BeyonderData.isGriefingEnabled(entity), this);
        spear.setPos(startPos.x, startPos.y, startPos.z); // Set initial position
        spear.shoot(direction.x, direction.y, direction.z, 6.5f, 0);
        level.addFreshEntity(spear);
    }

    public static final double STILL_RADIUS = 15;
    private static final int STILL_TICKS = 20 * 10;

    private record StillZone(java.util.UUID owner, net.minecraft.resources.ResourceKey<Level> dimension, Vec3 center, int sequence, long until) {}
    private static final List<StillZone> ZONES = new java.util.concurrent.CopyOnWriteArrayList<>();

    public static void openStillZone(net.minecraft.server.level.ServerLevel level, LivingEntity owner, Vec3 center) {
        ZONES.add(new StillZone(owner.getUUID(), level.dimension(), center, BeyonderData.getSequence(owner), level.getGameTime() + STILL_TICKS));
        de.jakob.lotm.util.helper.FxHandler.play(level, "spear_of_light_still_zone", center, 1);
    }

    private static StillZone zoneAt(LivingEntity e) {
        long now = e.level().getGameTime();
        for (StillZone z : ZONES) {
            if (z.until >= now && z.dimension == e.level().dimension() && e.position().distanceTo(z.center) <= STILL_RADIUS) return z;
        }
        return null;
    }

    @net.neoforged.bus.api.SubscribeEvent
    public static void onServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        if (ZONES.isEmpty() || event.getServer().getTickCount() % 10 != 0) return;
        long now = event.getServer().overworld().getGameTime();
        ZONES.removeIf(z -> z.until < now);
        for (StillZone z : ZONES) {
            net.minecraft.server.level.ServerLevel level = event.getServer().getLevel(z.dimension);
            if (level == null) continue;
            LivingEntity owner = level.getEntity(z.owner) instanceof LivingEntity l ? l : null;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(z.center, z.center).inflate(STILL_RADIUS))) {
                if (e.position().distanceTo(z.center) > STILL_RADIUS || (owner != null && de.jakob.lotm.util.helper.AllyUtil.areAllies(owner, e))) continue;
                e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 20, 6, true, false, false));
            }
        }
    }

    @net.neoforged.bus.api.SubscribeEvent
    public static void onAbilityUse(de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent event) {
        LivingEntity user = event.getEntity();
        if (ZONES.isEmpty() || user == null || user.level().isClientSide) return;
        String id = event.getAbility().getId();
        if (!de.jakob.lotm.beyonders.abilities.sun.notarization.decree.Decrees.TELEPORT.contains(id)
                && !de.jakob.lotm.beyonders.abilities.sun.notarization.decree.Decrees.REALMS.contains(id)
                && !de.jakob.lotm.beyonders.abilities.sun.notarization.decree.Decrees.SPACE.contains(id)) return;
        StillZone z = zoneAt(user);
        if (z == null || z.owner.equals(user.getUUID())) return;
        int seq = BeyonderData.getSequence(user);
        if (seq < z.sequence) return;
        if (seq == z.sequence && "door".equals(BeyonderData.getPathway(user)) && user.getRandom().nextBoolean()) return;
        misfire(user, event.getAbility());
        event.setCanceled(true);
    }

    public static void misfire(LivingEntity user, Ability ability) {
        int seq = Math.max(0, BeyonderData.getSequence(user));
        if (user instanceof net.minecraft.world.entity.player.Player && !user.hasInfiniteMaterials()) {
            BeyonderData.reduceSpirituality(user, ability.spiritualityCost(seq));
        }
        var cd = user.getData(de.jakob.lotm.attachments.ModAttachments.COOLDOWN_COMPONENT);
        cd.setCooldown(ability.getId(), ability.getCooldown(seq));
        de.jakob.lotm.attachments.AbilityCooldownComponent.syncToClient(user);
        if (user.level() instanceof net.minecraft.server.level.ServerLevel level) de.jakob.lotm.util.helper.FxHandler.playOnBody(level, "ability_misfire", user);
        AbilityUtil.sendActionBar(user, net.minecraft.network.chat.Component.translatable("ability.lotmcraft.misfire").withColor(0xffd04f));
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 40);
    }
}
