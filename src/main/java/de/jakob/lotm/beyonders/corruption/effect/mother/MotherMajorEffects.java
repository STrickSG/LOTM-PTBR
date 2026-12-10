package de.jakob.lotm.beyonders.corruption.effect.mother;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.mother.LifeAuthorityAbility;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

//every 1200s, with a 0.62% chance per tick after the cooldown, you get pregnant and lose 20 hearts unless you are a Mother). After 600s the child comes out.
public class MotherMajorEffects implements CorruptionEffectProvider {

    private static final String TIMER = "mother_pregnancy";
    private static final int COOLDOWN_TICKS = 20 * 1200;
    private static final int PREGNANCY_TICKS = 20 * 600;
    private static final float CHANCE_PER_TICK = 0.0062f;
    private static final double HEARTS_LOST = 20 * 2.0;
    private static final String CORRUPTION_FLAG = "corruption_pregnancy";
    private static final ResourceLocation MODIFIER = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "corruption_pregnancy");

    @Override public String getPathway() { return "mother"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.MAJOR; }

    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        if (player.hasEffect(ModEffects.GESTATION)) return;
        if (TriggerTimers.roll(player, TIMER, COOLDOWN_TICKS, CHANCE_PER_TICK)) conceive(player);
    }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        if (isOurPregnancy(player) && !isMother(player)) applyHealthLoss(player);
        else clearHealthLoss(player);
    }

    private static boolean isMother(ServerPlayer player) {
        return "mother".equals(BeyonderData.getPathway(player, true));
    }

    private static boolean hasOurFlag(ServerPlayer player) {
        return player.getPersistentData().getCompound(LifeAuthorityAbility.MOTHER_KEY).getBoolean(CORRUPTION_FLAG);
    }

    private static boolean isOurPregnancy(ServerPlayer player) {
        return player.hasEffect(ModEffects.GESTATION) && hasOurFlag(player);
    }

    // same state Act of Life puts on a target, applied to yourself
    private static void conceive(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        boolean god = BeyonderData.isBeyonder(player) && BeyonderData.getSequence(player) <= 0;
        CompoundTag mother = new CompoundTag();
        mother.putBoolean("god", god);
        mother.putBoolean(CORRUPTION_FLAG, true);
        player.getPersistentData().put(LifeAuthorityAbility.MOTHER_KEY, mother);
        player.addEffect(new MobEffectInstance(ModEffects.GESTATION, PREGNANCY_TICKS, 0, false, true, true));
        FxHandler.playOnBody(level, "act_of_life", player);
        level.playSound(null, player.blockPosition(), SoundEvents.SNIFFER_EGG_PLOP, SoundSource.PLAYERS, 1.4f, 0.5f);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2f, 0.5f);
        AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.mother_major_effects.you_feel_something_stirring_inside_you", "You feel something stirring inside you...").withColor(0x6bdb94));
        if (!isMother(player)) applyHealthLoss(player);
    }

    private static void applyHealthLoss(ServerPlayer player) {
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health == null || health.getModifier(MODIFIER) != null) return;
        double loss = Math.clamp(player.getMaxHealth() - 2.0, 0, HEARTS_LOST);
        health.addOrReplacePermanentModifier(new AttributeModifier(MODIFIER, -loss, AttributeModifier.Operation.ADD_VALUE));
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    private static void clearHealthLoss(ServerPlayer player) {
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health != null && health.getModifier(MODIFIER) != null) health.removeModifier(MODIFIER);
    }

    @Override
    public void reset(ServerPlayer player) {
        TriggerTimers.forget(player.getUUID(), TIMER);
        if (hasOurFlag(player)) {
            player.getPersistentData().remove(LifeAuthorityAbility.MOTHER_KEY);
            player.removeEffect(ModEffects.GESTATION);
        }
        clearHealthLoss(player);
    }
}