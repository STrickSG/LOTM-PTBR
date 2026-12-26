package de.jakob.lotm.beyonders.abilities.error;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.error.handler.TheftHandler;
import de.jakob.lotm.beyonders.corruption.ability.CorruptionTransfer;
import de.jakob.lotm.events.ProhibitionHandler;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.CopiedAbilityHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;


public class AbilityTheftAbility extends SelectableAbility {
    public AbilityTheftAbility(String id) {
        super(id, 3f);
        optimalDistance = 10.0f;
        canBeCopied = false;
        canBeReplicated = false;
        canBeShared = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 2, 2, 3, 3));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(4000f, 1600f, 1000f, 670f, 650f, 430f, 400f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("error", 6));
    }

    @Override
    public float getSpiritualityCost() {
        return 200;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.ability_theft_ability.theft",
                "ability.lotmcraft.ability_theft_ability.use_stolen",
                "ability.lotmcraft.ability_theft_ability.steal_corruption",
        };
    }


    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (selectedAbility == 0) {
            performTheft(level, entity);
        } else if (selectedAbility == 1) {
            openCopiedAbilityWheel(level, entity);
        }
        else if (selectedAbility == 2){
            stealCorruption(level,entity);
        }
    }

    private void openCopiedAbilityWheel(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel) || !(entity instanceof ServerPlayer player)) return;
        CopiedAbilityHelper.openCopiedAbilityWheel(player);
    }

    public void performTheft(Level level, LivingEntity entity){
        if (!(level instanceof ServerLevel)) {
            if (entity instanceof Player player) {
                player.playSound(SoundEvents.BELL_RESONATE, 1, 1);
            }
            return;
        }
        if (ProhibitionHandler.IsInTheftZone(entity.position(), (ServerLevel) level, AbilityUtil.getSeqWithArt(entity, this))) return;

        LivingEntity target = AbilityUtil.getTargetEntity(entity, baseDistance, 2, true);

        if (target == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.ability_theft.no_target").withColor(0x6d32a8));
            return;
        }

        TheftHandler.performAbilityTheft(level, entity, target, random, false, this);
    }
    private void stealCorruption(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer caster)) return;
        if (ProhibitionHandler.IsInTheftZone(entity.position(), serverLevel, AbilityUtil.getSeqWithArt(entity, this))) return;

        boolean stolen;
        ItemStack offHand = caster.getOffhandItem();
        if (!offHand.isEmpty() && de.jakob.lotm.beyonders.corruption.characteristic.CorruptedCharacteristics.isCorrupted(offHand)) {
            stolen = CorruptionTransfer.steal(caster, offHand);
        } else {
            LivingEntity target = AbilityUtil.getTargetEntity(entity, baseDistance, 2, true);
            if (!(target instanceof ServerPlayer targetPlayer)) {
                AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.ability_theft.no_target").withColor(0x6d32a8));
                return;
            }
            if (CorruptionTransfer.stealablePathway(caster, targetPlayer) == null) {
                AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.ability_theft.corruption_permanent").withColor(0x6d32a8));
                return;
            }
            stolen = CorruptionTransfer.steal(caster, targetPlayer);
        }
        AbilityUtil.sendActionBar(entity, (stolen ? Component.translatableWithFallback("lotmcraft.msg.ability_theft_ability.you_take_the_corruption_into_yourself", "You take the corruption into yourself.") : Component.translatableWithFallback("lotmcraft.msg.ability_theft_ability.the_corruption_slips_away", "The corruption slips away.")).withColor(0x6d32a8));
    }
    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return NPCAI.attack(entity, NPCAI.castRange(entity)) && NPCAI.targetIsBeyonder(entity) ? 0 : -1;
    }
}
