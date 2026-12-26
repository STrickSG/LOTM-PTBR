package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class ProfaneLanguageAbility extends Ability {

    public ProfaneLanguageAbility(String id) {
        super(id, 25f, "words");
        optimalDistance = 12.0f;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 400;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 32, 1.5f);
        if (target == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.hanged_man.no_target").withColor(0xC8243A));
            return;
        }
        FxHandler.play(serverLevel, "profane_words", entity.position(), FxHandler.bodyScale(entity));
        FxHandler.playAtFeet(serverLevel, "soul_sink", target);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_NEARBY_CLOSER, SoundSource.PLAYERS, 1f, 0.5f);
        if (!(target instanceof ServerPlayer) && !BeyonderData.isBeyonder(target)) {
            ProfaneWords.corrupt(serverLevel, entity, target);
            return;
        }
        ProfaneWords.mark(entity, target, serverLevel.getGameTime());
        AbilityUtil.sendChat(entity, Component.translatable("ability.lotmcraft.profane_language.marked", target.getDisplayName()).withColor(0xC8243A));
        if (target instanceof ServerPlayer player) {
            AbilityUtil.sendChat(player, Component.translatable("ability.lotmcraft.profane_language.victim_marked").withColor(0x8A1A2A));
        }
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 32);
    }
}
