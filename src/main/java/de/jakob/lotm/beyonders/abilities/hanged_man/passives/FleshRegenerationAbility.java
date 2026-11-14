package de.jakob.lotm.beyonders.abilities.hanged_man.passives;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.hanged_man.FleshCloakAbility;
import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManCurses;
import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class FleshRegenerationAbility extends PassiveAbility {

    public FleshRegenerationAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 6));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide || entity.tickCount % 40 >= 5) return;
        float reserve = HangedManUtil.reserve(entity);
        boolean player = entity instanceof Player;

        if (player && reserve <= 0.5f) {
            if (entity.tickCount % 200 < 5) {
                entity.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityAndSync(0.004f, entity);
                AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.flesh_regeneration.starving").withColor(HangedManUtil.FLESH_COLOR));
            }
            return;
        }
        if (HangedManCurses.isHealBlocked(entity, level.getGameTime())) return;

        if (entity.getHealth() < entity.getMaxHealth()) {
            float amount = FleshCloakAbility.isCloaked(entity) ? 2.5f : 1.5f;
            entity.heal(amount);
            if (player) HangedManUtil.consumeReserveSilently(entity, 0.6f);
            if (player && entity.tickCount % 80 < 5) HangedManUtil.data(entity).sync(entity);
        }
        if (entity.tickCount % 120 < 5) {
            entity.removeEffect(MobEffects.POISON);
            entity.removeEffect(MobEffects.WITHER);
            entity.removeEffect(MobEffects.HUNGER);
        }
    }
}
