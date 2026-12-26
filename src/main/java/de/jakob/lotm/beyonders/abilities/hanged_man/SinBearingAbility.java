package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SinBearingAbility extends ToggleAbility {

    public static final double RANGE = 32;
    private static final float PRIMARY_SHARE = 0.25f;
    private static final Map<UUID, UUID> AURAS = new ConcurrentHashMap<>();
    private static boolean redirecting = false;

    public SinBearingAbility(String id) {
        super(id, "shadow");
        hasOptimalDistance = false;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 4f;
    }

    private static boolean bearing(LivingEntity entity) {
        return LOTMCraft.abilityHandler.getById("sin_bearing_ability") instanceof SinBearingAbility ability && ability.isActiveForEntity(entity);
    }

    @Nullable
    public static LivingEntity bearerFor(LivingEntity follower) {
        if (!(follower.level() instanceof ServerLevel level)) return null;
        for (ServerPlayer player : level.players()) {
            if (player == follower || !player.isAlive() || player.distanceToSqr(follower) > RANGE * RANGE) continue;
            if (bearing(player) && HangedManUtil.isFollower(player, follower)) return player;
        }
        return null;
    }

    public static boolean shieldedFromJudgement(LivingEntity source, LivingEntity target) {
        if (source == null || target == null || target.level().isClientSide) return false;
        if (!"justiciar".equals(BeyonderData.getPathway(source))) return false;
        LivingEntity bearer = bearerFor(target);
        return bearer != null && bearer != source;
    }

    public static boolean redirect(ServerLevel level, LivingEntity victim, DamageSource source, float amount) {
        if (redirecting || amount <= 0) return false;
        boolean lethal = amount >= victim.getHealth() + victim.getAbsorptionAmount();
        boolean primary = amount >= victim.getMaxHealth() * PRIMARY_SHARE;
        boolean judged = source.getEntity() instanceof LivingEntity attacker && "justiciar".equals(BeyonderData.getPathway(attacker));
        if (!lethal && !primary && !judged) return false;
        LivingEntity bearer = bearerFor(victim);
        if (bearer == null || source.getEntity() == bearer) return false;
        redirecting = true;
        try {
            bearer.invulnerableTime = 0;
            bearer.hurt(source, amount);
        } finally {
            redirecting = false;
        }
        HangedManUtil.playLine(level, "sin_thread", victim.position().add(0, victim.getBbHeight() * 0.6, 0),
                bearer.position().add(0, bearer.getBbHeight() * 0.6, 0), (int) Math.max(4, victim.distanceTo(bearer) * 1.2), 1);
        FxHandler.play(level, "sin_transfer", bearer.position(), FxHandler.bodyScale(bearer));
        level.playSound(null, bearer.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1f, 0.5f);
        return true;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        AURAS.put(entity.getUUID(), FxHandler.playAtFeet(serverLevel, "sin_bearing_aura", entity));
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1f, 0.4f);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        UUID aura = AURAS.remove(entity.getUUID());
        if (aura != null) FxHandler.cancelOnEntity(serverLevel, aura);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1f, 0.4f);
    }
}
