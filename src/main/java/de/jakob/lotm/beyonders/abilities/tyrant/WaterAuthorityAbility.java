package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Turtle;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class WaterAuthorityAbility extends SelectableAbility {
    private static final float SEA_RESISTANCE = 0.8f;
    private static final float SURGE_WATER_BONUS = 1.5f;
    private static final int SURGE_TICKS = 20 * 15;
    private static final int SURGE_RADIUS = 40;
    private static final int SURGE_HEIGHT = 45;
    private static final int OCTOPUS_TICKS = 20 * 120;
    private static final float OCTOPUS_SCALE = 6f;
    private static final Map<UUID, Long> surging = new ConcurrentHashMap<>();

    public WaterAuthorityAbility(String id) {
        super(id, 20, "water", "water_strong");
        optimalDistance = 20.0f;
        canBeShared = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(15000f));

        baseDamage = 5f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 15000;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.water_authority.surge",
                "ability.lotmcraft.water_authority.aquatic_morph"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (abilityIndex) {
            case 0 -> surge(serverLevel, entity);
            case 1 -> aquaticMorph(serverLevel, entity);
        }
    }

    private void surge(ServerLevel level, LivingEntity entity) {
        Vec3 center = entity.position();
        List<BlockPos> columns = new ArrayList<>();
        for (int x = -SURGE_RADIUS; x <= SURGE_RADIUS; x += 2) {
            for (int z = -SURGE_RADIUS; z <= SURGE_RADIUS; z += 2) {
                if (x * x + z * z > SURGE_RADIUS * SURGE_RADIUS) continue;
                int bx = (int) Math.floor(center.x) + x;
                int bz = (int) Math.floor(center.z) + z;
                BlockPos top = new BlockPos(bx, level.getHeight(Heightmap.Types.WORLD_SURFACE, bx, bz) - 1, bz);
                if (level.getFluidState(top).is(FluidTags.WATER) && level.canSeeSky(top.above())) columns.add(top.above());
            }
        }
        if (columns.isEmpty()) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.water_authority.no_water").withColor(0xFF1e78ff));
            return;
        }

        float damage = baseDamage;
        surging.put(entity.getUUID(), level.getGameTime() + SURGE_TICKS);
        level.playSound(null, entity.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.WEATHER, 4f, 0.5f);
        level.playSound(null, entity.blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.WEATHER, 6f, 0.4f);
        EffectManager.playEffect(EffectIds.WATER_SURGE, center.x, center.y, center.z, level,
                EffectParams.of(SURGE_TICKS, (float) SURGE_RADIUS, (float) SURGE_HEIGHT));
        int[] tick = {0};

        ServerScheduler.scheduleForDuration(0, 2, SURGE_TICKS, () -> {
            tick[0] += 2;
            int height = Math.min(SURGE_HEIGHT, tick[0] / 2);
            for (int i = 0; i < Math.min(8, columns.size()); i++) {
                BlockPos column = columns.get(random.nextInt(columns.size()));
                level.sendParticles(ParticleTypes.FALLING_WATER, column.getX() + 0.5, column.getY() + height, column.getZ() + 0.5, 4, 0.6, 0.3, 0.6, 0);
            }
            if (tick[0] % 40 == 0) level.playSound(null, BlockPos.containing(center), SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.WEATHER, 4f, 0.6f);

            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, center, SURGE_RADIUS + 2)) {
                if (AllyUtil.areAllies(entity, target)) continue;
                for (BlockPos column : columns) {
                    double dx = target.getX() - (column.getX() + 0.5);
                    double dz = target.getZ() - (column.getZ() + 0.5);
                    if (dx * dx + dz * dz > 2.25 || target.getY() < column.getY() - 1 || target.getY() > column.getY() + height) continue;
                    target.setDeltaMovement(target.getDeltaMovement().x * 0.5, 0.7, target.getDeltaMovement().z * 0.5);
                    target.hurtMarked = true;
                    if (tick[0] % 10 == 0) target.hurt(ModDamageTypes.source(level, ModDamageTypes.WATER, entity), damage);
                    break;
                }
            }
        }, () -> surging.remove(entity.getUUID()), level);
    }

    private static boolean isAquatic(LivingEntity entity) {
        return entity instanceof WaterAnimal || entity instanceof Guardian || entity instanceof Axolotl || entity instanceof Turtle;
    }

    private void aquaticMorph(ServerLevel level, LivingEntity entity) {
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 40, 3);
        if (target == null || !isAquatic(target)) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.water_authority.no_aquatic").withColor(0xFF1e78ff));
            return;
        }

        Squid octopus = target instanceof Squid squid ? squid : EntityType.SQUID.create(level);
        if (octopus == null) return;
        if (octopus != target) {
            octopus.moveTo(target.getX(), target.getY(), target.getZ(), target.getYRot(), target.getXRot());
            target.discard();
            level.addFreshEntity(octopus);
        }

        double strength = multiplier(entity);
        AttributeInstance scale = octopus.getAttribute(Attributes.SCALE);
        if (scale != null) scale.setBaseValue(OCTOPUS_SCALE);
        AttributeInstance health = octopus.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.setBaseValue(200 * strength);
        octopus.setHealth(octopus.getMaxHealth());
        octopus.setPersistenceRequired();
        octopus.setCustomName(Component.translatable("ability.lotmcraft.water_authority.octopus"));

        EffectManager.playMovableEffect(EffectIds.AQUATIC_MORPH, level, octopus,
                EffectParams.of(40, OCTOPUS_SCALE * 0.55f, OCTOPUS_SCALE * 0.9f));
        level.playSound(null, octopus.blockPosition(), SoundEvents.ELDER_GUARDIAN_AMBIENT, SoundSource.HOSTILE, 4f, 0.5f);

        float damage = baseDamage;
        int[] tick = {0};
        ServerScheduler.scheduleForDuration(0, 20, OCTOPUS_TICKS, () -> {
            tick[0] += 20;
            if (!octopus.isAlive()) return;
            octopus.setAirSupply(octopus.getMaxAirSupply());
            for (LivingEntity victim : AbilityUtil.getNearbyEntities(entity, level, octopus.position(), 16)) {
                if (victim == octopus || AllyUtil.areAllies(entity, victim)) continue;
                victim.hurt(ModDamageTypes.source(level, ModDamageTypes.IMPACT, entity), damage);
                Vec3 pull = octopus.position().subtract(victim.position()).normalize().scale(0.9);
                victim.setDeltaMovement(pull.add(0, 0.3, 0));
                victim.hurtMarked = true;
                level.sendParticles(ParticleTypes.SQUID_INK, victim.getX(), victim.getY() + 1, victim.getZ(), 20, 0.5, 0.6, 0.5, 0.05);
            }
        }, () -> {
            if (!octopus.isAlive()) return;
            level.sendParticles(ParticleTypes.SPLASH, octopus.getX(), octopus.getY() + 2, octopus.getZ(), 80, 3, 2, 3, 0.2);
            octopus.discard();
        }, level);
    }

    public static boolean hasAuthority(LivingEntity entity) {
        return BeyonderData.isBeyonder(entity) && "tyrant".equals(BeyonderData.getPathway(entity)) && BeyonderData.getSequence(entity) <= 0;
    }

    private static boolean isSeaDamage(DamageSource source) {
        return source.is(ModDamageTypes.CHAOS) || source.is(ModDamageTypes.DARKNESS) || source.is(ModDamageTypes.FORSAKEN_DARKNESS)
                || source.is(ModDamageTypes.SPIRITUAL) || source.is(ModDamageTypes.SPIRIT_CALLED) || source.is(ModDamageTypes.MIND_BASED)
                || source.is(ModDamageTypes.UNLUCK);
    }

    private static boolean inSea(LivingEntity entity) {
        var dimension = entity.level().dimension();
        return dimension.equals(ModDimensions.SPIRIT_WORLD_DIMENSION_KEY) || dimension.equals(ModDimensions.DREAM_MAZE_DIMENSION_KEY);
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        if (event.getSource().getEntity() instanceof LivingEntity attacker && event.getSource().is(ModDamageTypes.WATER)) {
            Long until = surging.get(attacker.getUUID());
            if (until != null && attacker.level().getGameTime() <= until) event.setAmount(event.getAmount() * SURGE_WATER_BONUS);
        }
        if (!hasAuthority(victim)) return;
        if (isSeaDamage(event.getSource()) || (inSea(victim) && event.getSource().getEntity() == null)) {
            event.setAmount(event.getAmount() * (1 - SEA_RESISTANCE));
        }
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.attack(entity, 40)) return -1;
        return npcHasSub(entity, 0) ? 0 : -1;
    }
}
