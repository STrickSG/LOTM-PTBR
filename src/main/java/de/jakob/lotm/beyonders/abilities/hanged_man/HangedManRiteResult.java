package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.rituals.RitualResultHandler;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.ShadowStalkerEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;

public class HangedManRiteResult implements RitualResultHandler {

    @Override
    public void perform(Map<String, Object> params, ServerPlayer player, BlockPos ritualCenter) {
        Object rite = params.get("rite");
        if (rite == null) return;
        ServerLevel level = player.serverLevel();
        switch (rite.toString()) {
            case "white_candle_vigil" -> {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 600, 0));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 600, 0));
                player.removeEffect(MobEffects.DARKNESS);
                player.removeEffect(MobEffects.BLINDNESS);
                player.getData(ModAttachments.SANITY_COMPONENT).increaseSanityAndSync(0.1f, player);
                FxHandler.play(level, "aura_sense_pulse", player.position(), 0.6);
                message(player, "white_candle_vigil");
            }
            case "offering_to_the_true_kin" -> {
                BeyonderData.incrementSpirituality(player, BeyonderData.getMaxSpirituality(player) * 0.6f);
                player.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityAndSync(0.04f, player);
                List<MobEffectInstance> gifts = List.of(
                        new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 300, 0),
                        new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 300, 1),
                        new MobEffectInstance(MobEffects.REGENERATION, 20 * 60, 1),
                        new MobEffectInstance(MobEffects.ABSORPTION, 20 * 300, 2));
                player.addEffect(new MobEffectInstance(gifts.get(player.getRandom().nextInt(gifts.size()))));
                FxHandler.play(level, "shadow_curse_cast", player.position(), 1);
                message(player, "offering_to_the_true_kin");
            }
            case "listening_beyond_the_veil" -> {
                for (LivingEntity entity : AbilityUtil.getNearbyEntities(player, level, player.position(), 64)) {
                    entity.removeEffect(MobEffects.INVISIBILITY);
                    entity.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 60, 0));
                }
                FxHandler.play(level, "aura_sense_pulse", player.position(), 2.0);
                message(player, "listening_beyond_the_veil");
            }
            case "pact_of_the_lurking_shadow" -> {
                Vec3 look = player.getLookAngle();
                Vec3 spot = player.position().add(look.x * 3, 0, look.z * 3);
                FxHandler.play(level, "shadow_rift", spot, 1.2);
                SummonShadowsAbility.summon(level, player, spot, ShadowStalkerEntity.LOYAL, 20 * 600, 11f);
                message(player, "pact_of_the_lurking_shadow");
            }
            case "rose_communion" -> {
                HangedManUtil.fillReserve(player);
                player.setHealth(player.getMaxHealth());
                player.getActiveEffects().stream().filter(e -> e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL)
                        .map(MobEffectInstance::getEffect).toList().forEach(player::removeEffect);
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 20 * 300, 3));
                FxHandler.play(level, "flesh_revive", player.position(), 1);
                message(player, "rose_communion");
            }
            default -> {
            }
        }
    }

    private static void message(ServerPlayer player, String rite) {
        player.displayClientMessage(Component.translatable("ritual.lotmcraft.result." + rite).withColor(0xB98CFF), false);
    }
}
