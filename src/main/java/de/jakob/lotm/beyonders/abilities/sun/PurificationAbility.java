package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactData;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactItem;
import de.jakob.lotm.beyonders.corruption.ability.CorruptionHealing;
import de.jakob.lotm.beyonders.corruption.effect.sun.SunMajorEffects;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItemHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.*;

public class PurificationAbility extends SelectableAbility {

    private static final int ENEMY = 0, ITEM = 1, SELF = 2;
    private static final int COLOR = 0xffd04f;
    private static final float METER_REDUCTION = 100f;

    public PurificationAbility(String id) {
        super(id, 8, "purification", "purification_holy");
        optimalDistance = 10f;
        baseDamage = 23.5f;
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(3000f, 1500f, 900f, 440f, 350f));
        isHoldable(20*50,2);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 350;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.purification.enemy", "ability.lotmcraft.purification.item","ability.lotmcraft.purification.self"};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (selected) {
            case ITEM -> purifyItem(serverLevel, entity);
            case SELF -> purifySelf(serverLevel, entity);
            default -> purifyEnemy(serverLevel, entity);
        }
    }
    private void purifySelf(ServerLevel level, LivingEntity caster) {
        FxHandler.playOnBody(level, "purification_strike", caster);
        level.playSound(null, caster.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.5f, 1.8f);
        level.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5f, 1.2f);
        SunPurity.purify(caster, caster, 20 * 8, 1);
        if (caster instanceof ServerPlayer player) {
            CorruptionHealing.lowerMeter(player, METER_REDUCTION);
            SunMajorEffects.voluntaryPurge(player);
        }
    }
    private void purifyEnemy(ServerLevel level, LivingEntity caster) {
        LivingEntity target = AbilityUtil.getTargetEntity(caster, 16, 2, true);
        if (target == null || AllyUtil.areAllies(caster, target)) {
            AbilityUtil.sendActionBar(caster, Component.translatable("ability.lotmcraft.purification.no_target").withColor(COLOR));
            return;
        }
        FxHandler.playOnBody(level, "purification_strike", target);
        level.playSound(null, target.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 2f, 1.5f);
        level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 2f, .7f);
        SunPurity.drainDigestion(target, 0.10f);
        SunPurity.purify(target, caster, 20 * 8, 1);
        if (SunPurity.isEvil(target)) {
            target.hurt(ModDamageTypes.source(level, ModDamageTypes.PURIFICATION, caster), baseDamage * (float) multiplier(caster));
        }
    }

    private void purifyItem(ServerLevel level, LivingEntity caster) {
        if (!(caster instanceof ServerPlayer player)) return;
        InteractionHand hand = player.getMainHandItem().getItem() instanceof SealedArtifactItem ? InteractionHand.MAIN_HAND
                : player.getOffhandItem().getItem() instanceof SealedArtifactItem ? InteractionHand.OFF_HAND : null;
        SealedArtifactData data = hand == null ? null : player.getItemInHand(hand).get(ModDataComponents.SEALED_ARTIFACT_DATA);
        if (data == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.purification.no_artifact").withColor(COLOR));
            return;
        }
        if (SealedArtifactItem.holdsNoCharacteristic(player.getItemInHand(hand))) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.purification.manufactured").withColor(COLOR));
            return;
        }
        if (data.sequence() < AbilityUtil.getSeqWithArt(player, this)) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.purification.too_strong").withColor(COLOR));
            return;
        }
        BeyonderCharacteristicItem characteristic = BeyonderCharacteristicItemHandler.selectCharacteristicOfPathwayAndSequence(data.pathway(), data.sequence());
        if (characteristic == null) return;
        player.setItemInHand(hand, new ItemStack(characteristic));
        FxHandler.playOnBody(level, "purification_strike", player);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.5f, 1.6f);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.5f, 1.2f);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return NPCAI.attack(entity, 16) ? ENEMY : -1;
    }
}
