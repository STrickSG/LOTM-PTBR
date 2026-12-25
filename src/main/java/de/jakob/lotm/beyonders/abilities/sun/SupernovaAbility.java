package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.*;

public class SupernovaAbility extends ToggleAbility {

    private static final int CHARGE_TICKS = 20 * 60;
    private static final int FLARING_AT = 20 * 20, ENVOY_AT = 20 * 40, WARN_AT = CHARGE_TICKS - 20 * 10;
    private static final double MAX_RADIUS = 100;

    private static final class Charge {
        final long start;
        final UUID visual;
        long lastBeat;

        Charge(long start, UUID visual) {
            this.start = start;
            this.visual = visual;
        }
    }
    private final Map<UUID, Charge> charges = new HashMap<>();

    public SupernovaAbility(String id) {
        super(id, "light_strong", "purification", "drought");
        hasOptimalDistance = false;
        canBeCopied = false;
        canBeReplicated = false;
        canBeImitated = false;
        cannotBeStolen = true;
        canBeUsedByNPC = false;
        tickRate = 10;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        for (TrueSunEntity sun : TrueSunEntity.of(serverLevel, entity.getUUID(), false)) sun.discard();
        EternalDaytimeData.get(serverLevel.getServer()).removeDomain(serverLevel.getServer(), entity.getUUID());
        if (LOTMCraft.abilityHandler.getById("sun_embodiment_ability") instanceof SunEmbodimentAbility embodiment
                && !embodiment.isActiveForEntity(entity)) {
            embodiment.onAbilityUse(level, entity);
        }
        TrueSunEntity visual = TrueSunEntity.create(ModEntities.TRUE_SUN.get(), level, entity, TrueSunEntity.VISUAL);
        visual.setPos(entity.getBoundingBox().getCenter());
        serverLevel.addFreshEntity(visual);
        charges.put(entity.getUUID(), new Charge(level.getGameTime(), visual.getUUID()));
        level.playSound(null, entity.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 10f, .5f);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        Charge charge = charges.get(entity.getUUID());
        if (charge == null) return;
        long t = level.getGameTime() - charge.start;
        float c = Math.min(1f, t / (float) CHARGE_TICKS);
        double radius = SolarRadiance.Tier.EMBODIMENT.core + (MAX_RADIUS - SolarRadiance.Tier.EMBODIMENT.core) * c;
        TrueSunEntity visual = serverLevel.getEntity(charge.visual) instanceof TrueSunEntity v ? v : null;

        if (t >= CHARGE_TICKS + TrueSunEntity.IMPLODE_TICKS) {
            explode(serverLevel, entity, visual);
            return;
        }
        if (visual != null) {
            visual.setPos(entity.getBoundingBox().getCenter());
            visual.setScale((float) (radius / 6.0));
            if (t < CHARGE_TICKS) visual.setProgress(c);
        }
        if (t >= CHARGE_TICKS) {
            if (visual != null && visual.stage() == TrueSunEntity.CHARGING) {
                visual.setStage(TrueSunEntity.IMPLODING);
                for (ServerPlayer p : serverLevel.players()) {
                    p.playNotifySound(SoundEvents.BEACON_DEACTIVATE, SoundSource.MASTER, 2f, .4f);
                    p.playNotifySound(SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.MASTER, 2f, .5f);
                }
            }
            return;
        }
        burnInside(serverLevel, entity, radius);

        int interval = Math.round(Mth.lerp(c, 100, 16));
        if (t - charge.lastBeat >= interval) {
            charge.lastBeat = t;
            for (ServerPlayer p : serverLevel.players()) {
                p.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.MASTER, 1.5f + c, .5f + .5f * c);
            }
        }
        if (t >= FLARING_AT && t % 20 < tickRate) {
            float dmg = (t >= ENVOY_AT ? SolarRadiance.Tier.ENVOY.damage : SolarRadiance.Tier.FLARING.damage) * (float) multiplier(entity);
            DamageSource source = ModDamageTypes.source(level, ModDamageTypes.PURIFICATION, entity);
            List<LivingEntity> targets = new ArrayList<>();
            for (Entity e : serverLevel.getAllEntities()) {
                if (e instanceof LivingEntity l && l != entity && l.isAlive()) targets.add(l);
            }
            for (LivingEntity l : targets) l.hurt(source, dmg);
        }
        if (t >= WARN_AT && t % 20 < tickRate) {
            int left = (int) Math.max(1, (CHARGE_TICKS - t) / 20);
            for (ServerPlayer p : serverLevel.players()) {
                AbilityUtil.sendActionBar(p, Component.translatable("ability.lotmcraft.supernova.warning", left).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
            }
        }
    }

    private void burnInside(ServerLevel level, LivingEntity caster, double radius) {
        DamageSource source = ModDamageTypes.source(level, ModDamageTypes.PURIFICATION, caster);
        float dmg = SolarRadiance.Tier.EMBODIMENT.damage * 2 * (float) multiplier(caster);
        double radiusSq = radius * radius;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(radius),
                e -> e != caster && e.isAlive() && e.distanceToSqr(caster) <= radiusSq)) {
            e.invulnerableTime = 0;
            e.hurt(source, dmg);
            e.setRemainingFireTicks(Math.max(e.getRemainingFireTicks(), 100));
        }
    }

    private void explode(ServerLevel level, LivingEntity caster, TrueSunEntity visual) {
        charges.remove(caster.getUUID());
        if (visual != null) {
            visual.setStage(TrueSunEntity.EXPLODING);
        }
        for (ServerPlayer p : level.players()) {
            p.playNotifySound(SoundEvents.GENERIC_EXPLODE.value(), SoundSource.MASTER, 4f, .3f);
            p.playNotifySound(SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.MASTER, 4f, .5f);
            p.playNotifySound(SoundEvents.WITHER_DEATH, SoundSource.MASTER, 1.5f, .4f);
        }
        cancel(level, caster);
        if (LOTMCraft.abilityHandler.getById("sun_embodiment_ability") instanceof SunEmbodimentAbility embodiment) {
            embodiment.forceCancel(level, caster);
        }
        if (visual == null) TrueSunEntity.killAll(level, null);
        caster.invulnerableTime = 0;
        caster.hurt(level.damageSources().genericKill(), Float.MAX_VALUE);
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        Charge charge = charges.remove(entity.getUUID());
        if (charge != null && level instanceof ServerLevel serverLevel && serverLevel.getEntity(charge.visual) instanceof TrueSunEntity visual) {
            visual.discard();
        }
    }
}
