package de.jakob.lotm.beyonders.abilities.paragon;

import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import de.jakob.lotm.beyonders.abilities.paragon.handler.MathMaze;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.DreamMazeData;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.visionary.DreamMazeAbility;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import de.jakob.lotm.effect.ModEffects;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.HashMap;
import java.util.Map;

public class EducationAuthorityAbility extends SelectableAbility {
    private static final int TARGET_RANGE = 30;
    private static final int INTELLIGENCE_DURATION = 20 * 120;
    public static final float INTELLIGENCE_SANITY = 0.7f;

    public static float intelligenceDrain(LivingEntity entity) {
        return entity.hasEffect(ModEffects.INCREASED_INTELLIGENCE) ? INTELLIGENCE_SANITY : 1f;
    }

    public EducationAuthorityAbility(String id) {
        super(id, 2f);
        canBeCopied = false;
        canBeShared = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 1));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1500;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.education_authority.maze",
                "ability.lotmcraft.education_authority.intelligence"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (abilityIndex == 0) banish(serverLevel, entity);
        else increaseIntelligence(serverLevel, entity);
    }

    private void increaseIntelligence(ServerLevel level, LivingEntity entity) {
        LivingEntity target = AbilityUtil.getTargetEntity(entity, TARGET_RANGE, 1.5f, true, true);
        if (target == null) target = entity;
        target.addEffect(new MobEffectInstance(ModEffects.INCREASED_INTELLIGENCE, INTELLIGENCE_DURATION, 0, false, false, false));
        level.sendParticles(ParticleTypes.ENCHANT, target.getX(), target.getEyeY(), target.getZ(), 60, 0.4, 0.5, 0.4, 1);
        level.playSound(null, target.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1f, 1.2f);
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.education_authority.intelligence_granted", target.getDisplayName()).withStyle(ChatFormatting.GOLD));
        if (target != entity) AbilityUtil.sendActionBar(target, Component.translatable("ability.lotmcraft.education_authority.intelligence_received").withStyle(ChatFormatting.GOLD));
    }

    private void banish(ServerLevel level, LivingEntity entity) {
        if (level.dimension().equals(ModDimensions.DREAM_MAZE_DIMENSION_KEY)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, TARGET_RANGE, 1.5f, true);
        if (target == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.civilization_authority.no_target").withStyle(ChatFormatting.RED));
            return;
        }
        if ("door".equals(BeyonderData.getPathway(target)) && BeyonderData.getSequence(target) < BeyonderData.getSequence(entity) + 2) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.education_authority.door_resists").withStyle(ChatFormatting.RED));
            return;
        }
        if (!(LOTMCraft.abilityHandler.getById("dream_maze_ability") instanceof DreamMazeAbility maze)) return;
        DreamMazeData data = DreamMazeData.get(level.getServer());
        if (data.isOccupant(target.getUUID())) return;
        level.sendParticles(ParticleTypes.ENCHANT, target.getX(), target.getEyeY(), target.getZ(), 80, 0.5, 0.8, 0.5, 1);
        maze.sendIntoDreamMaze(target, entity.getUUID(), level, data);
        if (target instanceof ServerPlayer player) MathMaze.trap(player);
    }
}
