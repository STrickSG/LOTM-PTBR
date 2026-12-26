package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public class LeaveAWordToggleAbility extends ToggleAbility {

    public static final String ID = "leave_a_word_ability";

    public LeaveAWordToggleAbility(String id) {
        super(id);
        tickRate = 20;
        shouldBeHidden = true;
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeReplicated = false;
        canBeShared = false;
        canBeImitated = false;
        canBeUsedInArtifact = false;
        hasOptimalDistance = false;
    }

    @Nullable
    public static LeaveAWordToggleAbility get() {
        return LOTMCraft.abilityHandler != null && LOTMCraft.abilityHandler.getById(ID) instanceof LeaveAWordToggleAbility toggle ? toggle : null;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 40;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        level.playSound(null, entity.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.6f);
        DemonessUtil.msg(entity, "ability.lotmcraft.curse_of_destiny.word_on");
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof ServerPlayer player) CurseOfDestinyAbility.empowerBooks(player, AbilityUtil.getSeqWithArt(player, this));
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (!level.isClientSide) DemonessUtil.msg(entity, "ability.lotmcraft.curse_of_destiny.word_off");
    }
}
