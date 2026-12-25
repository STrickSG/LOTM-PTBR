package de.jakob.lotm.beyonders.abilities.paragon;

import de.jakob.lotm.network.packets.toClient.ParagonVfxPacket;
import de.jakob.lotm.beyonders.abilities.paragon.handler.ParagonVfx;
import de.jakob.lotm.beyonders.abilities.common.DivinationAbility;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class LearningAuthorityAbility extends Ability {
    private static final int TARGET_RANGE = 30;
    private static final int DURATION = 20 * 60 * 5;

    public LearningAuthorityAbility(String id) {
        super(id, 10f);
        canBeCopied = false;
        canBeShared = false;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 2000;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, TARGET_RANGE, 1.5f, true, true);
        if (target == null) target = entity;
        UUID id = target.getUUID();
        DivinationAbility.DIVINATION_IMMUNE.add(id);
        ServerScheduler.scheduleDelayed(DURATION, () -> DivinationAbility.DIVINATION_IMMUNE.remove(id), serverLevel);
        ParagonVfx.self(ParagonVfxPacket.LEARNING, target);
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1f, 0.6f);
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.learning_authority.applied", target.getDisplayName()).withStyle(ChatFormatting.GOLD));
    }
}
