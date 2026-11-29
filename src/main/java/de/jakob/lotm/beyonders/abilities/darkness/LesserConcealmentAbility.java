package de.jakob.lotm.beyonders.abilities.darkness;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import de.jakob.lotm.util.shapeShifting.ShapeShiftingUtil;
import de.jakob.lotm.util.shapeShifting.NameUtils;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

import net.minecraft.world.level.Level;

import java.util.HashMap;

import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class LesserConcealmentAbility extends SelectableAbility {
    public LesserConcealmentAbility(String id) {
        super(id, 4f);
        canBeShared = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(2, 3, 4, 6, 7));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(18000f, 6700f, 3750f, 2500f, 2340f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("darkness", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1500;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[] {
                "ability.lotmcraft.minor_concealment.conceal_self",
                "ability.lotmcraft.minor_concealment.conceal_target",
                "ability.lotmcraft.minor_concealment.conceal_appearance"
        };
    }


    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        switch (abilityIndex) {
            case 0 -> conceal_self(level, entity);
            case 1 -> conceal_target(level, entity);
            case 2 -> conceal_appearance(level, entity);

        }
    }

    private void conceal_self(Level level, LivingEntity entity) {
        if(level.isClientSide) return;

        if(!(entity instanceof ServerPlayer player)) return;

        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);
        int durationTicks = 20*getDuration(entitySeq);
        int totalPower= 10-BeyonderData.getSequence(entity);

        if (entity.hasEffect(ModEffects.CONCEALMENT)) {
            entity.removeEffect(ModEffects.CONCEALMENT);
        }
        else{
            entity.addEffect(new MobEffectInstance(ModEffects.CONCEALMENT, durationTicks, totalPower, false, false));
        }

        level.playSound(null,
                player.blockPosition(),
                SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.BLOCKS,
                10.0f,
                1.0f);
    }

    private static final String APPEARANCE = "lotm_concealed_appearance";

    private void conceal_appearance(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        if (player.getPersistentData().getBoolean(APPEARANCE)) {
            player.getPersistentData().remove(APPEARANCE);
            ShapeShiftingUtil.resetShape(player);
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.minor_concealment.appearance_off").withColor(0xFF3300b5));
        } else {
            player.getPersistentData().putBoolean(APPEARANCE, true);
            ShapeShiftingUtil.shapeShift(player, "lotmcraft:beyonder_npc:" + BeyonderNPCEntity.getRandomBeyonderSkin(), false);
            NameUtils.setPlayerName(player, "Rogue Beyonder");
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.minor_concealment.appearance_on").withColor(0xFF3300b5));
        }
        FxHandler.playAtFeet(serverLevel, "shadow_curse_pulse", player, 1.0);
        level.playSound(null, player.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 1.0f, 0.7f);
    }

    private void conceal_target(Level level, LivingEntity entity) {
        if(level.isClientSide) return;

        if(!(entity instanceof ServerPlayer player)) return;

        level.playSound(null,
                player.blockPosition(),
                SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.BLOCKS,
                10.0f,
                1.0f);

            LivingEntity targetEntity = AbilityUtil.getTargetEntity(entity, baseDistance, 2, true, true);
            if(targetEntity == null){
                return;
            }

            int entitySeq = AbilityUtil.getSeqWithArt(entity, this);
            int durationTicks =20*getDuration(entitySeq);
            int totalPower= 10-BeyonderData.getSequence(entity);

            if (targetEntity.hasEffect(ModEffects.CONCEALMENT)) {
                targetEntity.removeEffect(ModEffects.CONCEALMENT);
            }else{
                targetEntity.addEffect(new MobEffectInstance(ModEffects.CONCEALMENT, durationTicks, totalPower, false, false));
            }
        }

        private int getDuration(int seq){
        return switch (seq){
          case 4 -> 60 * 15;
          case 3 -> 60 * 30;
          case 2 -> 60 * 60;
          case 1 -> 60 * 100;
          case 0 -> 60 * 130;
            default -> 0;
        };
        }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return -1;
    }
}

