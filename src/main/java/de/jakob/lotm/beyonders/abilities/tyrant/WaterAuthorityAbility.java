package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.AquaticLife;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.ChaosSea;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.RageHandler;
import de.jakob.lotm.dimension.SubconsciousSeaHandler;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class WaterAuthorityAbility extends SelectableAbility {
    private static final float SEA_RESISTANCE = 0.8f;
    private static final double CALM_RADIUS = 16;

    public WaterAuthorityAbility(String id) {
        super(id, 20, "water", "water_strong");
        optimalDistance = 20.0f;
        canBeShared = false;
        canBeImitated = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(4500f));

        baseDamage = 5f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 4500;
    }

    @Override
    public float getInflatedSpiritualityCost(LivingEntity entity, ServerLevel level, int seq) {
        if (!(entity instanceof Player)) return super.getInflatedSpiritualityCost(entity, level, seq);
        return switch (getCastSubAbilityIndex(entity)) {
            case 0 -> 2000;
            case 1 -> 15000;
            case 2 -> 5000;
            default -> 0;
        };
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.water_authority.subconscious_sea",
                "ability.lotmcraft.water_authority.chaos_sea",
                "ability.lotmcraft.water_authority.calm_river_of_fate",
                "ability.lotmcraft.water_authority.aquatic_life"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (abilityIndex) {
            case 0 -> {
                if (!SubconsciousSeaHandler.toggle(serverLevel, entity)) AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.water_authority.sea_unreachable").withColor(0xFF1e78ff));
            }
            case 1 -> chaosSea(serverLevel, entity);
            case 2 -> calm(serverLevel, entity);
            case 3 -> {
                if (entity instanceof ServerPlayer player) AquaticLife.open(player);
            }
        }
    }

    private void chaosSea(ServerLevel level, LivingEntity entity) {
        if (RageHandler.reachedThresholds(entity) < 1) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.water_authority.chaos_sea_no_rage").withColor(0xFF1e78ff));
            return;
        }
        RageHandler.consume(entity);
        ChaosSea.corrupt(entity);
        ChaosSea.plunge(entity);
        entity.getData(ModAttachments.COOLDOWN_COMPONENT).setCooldown(getId(), ChaosSea.AUTHORITY_COOLDOWN);
        AbilityCooldownComponent.syncToClient(entity);
        EffectManager.playEffect(EffectIds.WHIRLPOOL, entity.getX(), entity.getY(), entity.getZ(), level, EffectParams.of(60, 12f));
        level.playSound(null, entity.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 4f, 0.4f);
        level.sendParticles(ParticleTypes.SQUID_INK, entity.getX(), entity.getY() + 1, entity.getZ(), 120, 3, 2, 3, 0.1);
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.water_authority.chaos_sea_open", ChaosSea.GRANT_TICKS / 1200).withColor(0xFF1e78ff));
    }

    private void calm(ServerLevel level, LivingEntity entity) {
        List<LivingEntity> washed = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(CALM_RADIUS), LivingEntity::isAlive));
        if (!washed.contains(entity)) washed.add(entity);
        for (LivingEntity target : washed) {
            target.getData(ModAttachments.LUCK_COMPONENT).calm();
            target.removeEffect(MobEffects.UNLUCK);
            target.removeEffect(MobEffects.LUCK);
            target.removeEffect(MobEffects.BAD_OMEN);
            level.sendParticles(ParticleTypes.FALLING_WATER, target.getX(), target.getY() + target.getBbHeight(), target.getZ(), 30, 0.4, 0.3, 0.4, 0);
        }
        level.sendParticles(ParticleTypes.SPLASH, entity.getX(), entity.getY() + 0.2, entity.getZ(), 200, 8, 0.2, 8, 0.1);
        level.playSound(null, entity.blockPosition(), SoundEvents.CONDUIT_DEACTIVATE, SoundSource.PLAYERS, 3f, 0.7f);
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.water_authority.calmed", washed.size()).withColor(0xFF1e78ff));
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
        if (!hasAuthority(victim)) return;
        if (isSeaDamage(event.getSource()) || (inSea(victim) && event.getSource().getEntity() == null)) {
            event.setAmount(event.getAmount() * (1 - SEA_RESISTANCE));
        }
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return -1;
    }
}
