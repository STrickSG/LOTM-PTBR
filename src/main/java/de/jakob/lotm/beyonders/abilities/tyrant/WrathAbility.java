package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.RageHandler;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.WrathGrant;
import de.jakob.lotm.util.ClientBeyonderCache;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.MutableComponent;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import java.util.*;

public class WrathAbility extends SelectableAbility {
    private static final int RANGE = 25;
    private static final int COLOR = 0xFFb33a1e;

    public WrathAbility(String id) {
        super(id, 12);
        canBeUsedByNPC = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(3000f, 1500f, 1000f, 650f, 650f, 380f, 300f, 200f, 100f));
    }

    @Override
    public MutableComponent getName() {
        if (ClientBeyonderCache.localSequence() <= 2) return Component.translatable("ability.lotmcraft.source_of_wrath");
        return super.getName();
    }

    @Override
    public Component getDescription() {
        if (ClientBeyonderCache.localSequence() <= 2) return Component.translatable("ability.lotmcraft.source_of_wrath.description").withStyle(ChatFormatting.DARK_GRAY);
        return super.getDescription();
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.source_of_wrath.self",
                "ability.lotmcraft.source_of_wrath.others"
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        return getAllAbilityNames();
    }

    @Override
    public boolean canUse(LivingEntity entity, boolean hasToHaveAbility, boolean doesConsumeSpirituality, boolean isCopied) {
        if (entity instanceof Player && !entity.level().isClientSide) {
            if (RageHandler.reachedThresholds(entity) < 1) {
                AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.source_of_wrath.no_rage").withColor(COLOR));
                return false;
            }
            LivingEntity receiver = getCastSubAbilityIndex(entity) == 1 ? AbilityUtil.getTargetEntity(entity, RANGE, 2, false, true) : entity;
            if (receiver == null) {
                AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.source_of_wrath.no_target").withColor(COLOR));
                return false;
            }
            if (!WrathGrant.canReceive(receiver)) {
                AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.source_of_wrath.no_higher").withColor(COLOR));
                return false;
            }
        }
        return super.canUse(entity, hasToHaveAbility, doesConsumeSpirituality, isCopied);
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (level.isClientSide) {
            if (entity instanceof Player player) player.playSound(SoundEvents.RAVAGER_ROAR, 1, 0.6f);
            return;
        }
        ServerLevel serverLevel = (ServerLevel) level;
        LivingEntity target = abilityIndex == 1 ? AbilityUtil.getTargetEntity(entity, RANGE, 2, false, true) : entity;
        if (target == null || !WrathGrant.canReceive(target) || RageHandler.reachedThresholds(entity) < 1) return;
        RageHandler.consume(entity);
        WrathGrant.blockRage(entity);
        WrathGrant.grant(target);
        FxHandler.playAtFeet(serverLevel, "mighty_blow", target);
        serverLevel.sendParticles(ParticleTypes.ANGRY_VILLAGER, target.getX(), target.getEyeY() + 0.3, target.getZ(), 12, 0.5, 0.4, 0.5, 0);
        serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(), 60, 0.6, 1, 0.6, 0.3);
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.RAVAGER_ROAR, target.getSoundSource(), 1.5f, 0.6f);
        AbilityUtil.sendActionBar(target, Component.translatable("ability.lotmcraft.source_of_wrath.granted", WrathGrant.DURATION / 20).withColor(COLOR));
        if (target != entity) AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.source_of_wrath.given", target.getDisplayName()).withColor(COLOR));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 90;
    }
}
