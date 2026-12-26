package de.jakob.lotm.beyonders.abilities.red_priest;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.damage.Destruction;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PriestFlameVariants;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class ExplosiveHitsAbility extends ToggleAbility {

    public static final String ID = "explosive_hits_ability";
    private static final int BLAST_SPACING = 8;
    private static final Map<UUID, Long> LAST_BLAST = new HashMap<>();

    public ExplosiveHitsAbility(String id) {
        super(id, "explosion", "burning");
        canBeShared = false;
        hasOptimalDistance = false;
        interactionRadius = 3;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(400f, 180f, 120f, 90f, 60f));
        baseDamage = 10.6f;
    }

    @Override
    protected float getSpiritualityCost() {
        return 1;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("red_priest", 4));
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        level.playSound(null, entity.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1f, 0.7f);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        LAST_BLAST.remove(entity.getUUID());
    }

    public static boolean isActive(LivingEntity entity) {
        return LOTMCraft.abilityHandler.getById(ID) instanceof ToggleAbility toggle && toggle.isActiveForEntity(entity);
    }

    private static float blastCost(int sequence) {
        return switch (Math.max(0, Math.min(4, sequence))) {
            case 4 -> 18f;
            case 3 -> 30f;
            case 2 -> 55f;
            case 1 -> 90f;
            default -> 140f;
        };
    }

    /**
     * Detonates a blow on {@code target}. Safe to call for every hit; spacing and cost are handled here.
     * The blast goes off one tick after the blow: firing it inside the swing would hand the target hurt-immunity
     * before the weapon itself connects, and the swing's damage would be lost.
     */
    public static void detonate(LivingEntity attacker, LivingEntity target) {
        if (!(attacker.level() instanceof ServerLevel level) || !isActive(attacker)) return;
        long now = level.getGameTime();
        Long last = LAST_BLAST.get(attacker.getUUID());
        if (last != null && now - last < BLAST_SPACING) return;
        LAST_BLAST.put(attacker.getUUID(), now);
        ServerScheduler.scheduleDelayed(1, () -> {
            if (attacker.isAlive() && target.isAlive() && target.level() == level) blast(level, attacker, target);
        }, level);
    }

    private static void blast(ServerLevel level, LivingEntity attacker, LivingEntity target) {
        int seq = BeyonderData.getSequence(attacker);
        if (attacker instanceof Player player && !player.hasInfiniteMaterials()) {
            float cost = blastCost(seq);
            if (BeyonderData.getSpirituality(attacker) < cost) return;
            BeyonderData.reduceSpirituality(attacker, cost);
        }

        ExplosiveHitsAbility ability = (ExplosiveHitsAbility) LOTMCraft.abilityHandler.getById(ID);
        float multiplier = ability == null ? 1f : ability.multiplier(attacker);
        float power = Math.min(3.2f, 1.6f + 0.35f * (4 - Math.min(4, seq)));
        boolean griefing = BeyonderData.isGriefingEnabled(attacker);
        Vec3 at = target.position().add(0, target.getBbHeight() * 0.5, 0);

        ExplosionDamageCalculator spare = new ExplosionDamageCalculator() {
            @Override
            public @NotNull Optional<Float> getBlockExplosionResistance(@NotNull Explosion explosion, @NotNull BlockGetter getter, @NotNull BlockPos pos,
                                                                         @NotNull BlockState state, @NotNull FluidState fluid) {
                return griefing ? super.getBlockExplosionResistance(explosion, getter, pos, state, fluid) : Optional.of(Float.MAX_VALUE);
            }

            @Override
            public boolean shouldDamageEntity(@NotNull Explosion explosion, @NotNull Entity entity) {
                return entity != attacker && entity != target
                        && !(entity instanceof LivingEntity living && AllyUtil.areAllies(attacker, living));
            }
        };
        level.explode(attacker, ModDamageTypes.source(level, ModDamageTypes.FIRE, attacker), spare, at.x, at.y, at.z, power, griefing,
                griefing ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);

        float damage = (ability == null ? 10.6f : ability.baseDamage * ability.damageScale(attacker)) * multiplier;
        target.invulnerableTime = 0;
        target.hurt(Destruction.source(level, ModDamageTypes.FIRE, attacker, target), damage);

        target.igniteForSeconds(5);
        for (LivingEntity near : AbilityUtil.getNearbyEntities(attacker, level, at, power + 1.5)) {
            if (near != target) near.igniteForSeconds(4);
        }

        String variant = PriestFlameVariants.byId(seq).name().toLowerCase(Locale.ROOT);
        FxHandler.play(level, "fire_raven_burst_" + variant, at, 0.9);
        level.playSound(null, BlockPos.containing(at), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.9f, 0.6f);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return de.jakob.lotm.entity.goals.NPCAI.within(entity, 6);
    }
}
