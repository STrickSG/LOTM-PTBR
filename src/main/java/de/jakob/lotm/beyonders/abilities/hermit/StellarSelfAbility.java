package de.jakob.lotm.beyonders.abilities.hermit;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class StellarSelfAbility extends Ability {

    private static final double RANGE = 12;
    private static final int MAX_SOLID = 9;
    private static final Map<UUID, Long> INTANGIBLE = new ConcurrentHashMap<>();

    public StellarSelfAbility(String id) {
        super(id, 6f);
        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInCharm = false;
        canBeUsedInArtifact = false;
        hasOptimalDistance = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HermitUtil.PATHWAY, 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 60;
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return entity.getHealth() < entity.getMaxHealth() * 0.4f && !StarRefinementAbility.stars(entity).isEmpty();
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        List<StarEntity> star = StarRefinementAbility.take(entity, 1);
        if (star.isEmpty()) {
            if (entity instanceof Player player) AbilityUtil.refund(player, this);
            return;
        }
        star.get(0).discard();
        Vec3 from = entity.position();
        Vec3 to = destination(serverLevel, entity);

        INTANGIBLE.put(entity.getUUID(), level.getGameTime() + 10);
        FxHandler.play(serverLevel, "hermit_stellar_shatter", from.add(0, entity.getBbHeight() * 0.5, 0), FxHandler.bodyScale(entity));
        level.playSound(null, from.x, from.y, from.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.4f, 1.4f);
        entity.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 5, 0, false, false, false));

        ServerScheduler.scheduleDelayed(3, () -> {
            if (!entity.isAlive()) return;
            if (entity instanceof ServerPlayer player) player.teleportTo(serverLevel, to.x, to.y, to.z, player.getYRot(), player.getXRot());
            else entity.teleportTo(to.x, to.y, to.z);
            entity.fallDistance = 0;
            entity.setDeltaMovement(entity.getDeltaMovement().multiply(0.3, 0, 0.3));
            entity.hurtMarked = true;
            FxHandler.play(serverLevel, "hermit_stellar_reform", to.add(0, entity.getBbHeight() * 0.5, 0), FxHandler.bodyScale(entity));
            level.playSound(null, to.x, to.y, to.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.6f, 1.6f);
        }, serverLevel);
    }

    private static Vec3 destination(ServerLevel level, LivingEntity entity) {
        Vec3 dir = entity.getLookAngle();
        if (Math.abs(dir.y) < 0.35) dir = new Vec3(dir.x, 0, dir.z).normalize();
        Vec3 start = entity.position();
        Vec3 best = start;
        int solid = 0;
        for (double d = 0.25; d <= RANGE; d += 0.25) {
            Vec3 p = start.add(dir.scale(d));
            AABB box = entity.getDimensions(entity.getPose()).makeBoundingBox(p);
            if (level.noCollision(entity, box)) {
                solid = 0;
                best = p;
            } else if (++solid > MAX_SOLID) {
                break;
            }
        }
        BlockPos below = BlockPos.containing(best).below();
        if (level.getBlockState(below).isAir() && !level.getBlockState(below.below()).isAir()) best = best.subtract(0, 1, 0);
        return best;
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        Long until = INTANGIBLE.get(event.getEntity().getUUID());
        if (until == null) return;
        if (event.getEntity().level().getGameTime() <= until) event.setCanceled(true);
        else INTANGIBLE.remove(event.getEntity().getUUID());
    }
}
