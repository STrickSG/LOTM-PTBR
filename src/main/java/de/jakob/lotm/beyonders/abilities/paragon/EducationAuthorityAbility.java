package de.jakob.lotm.beyonders.abilities.paragon;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.DreamMazeData;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.visionary.DreamMazeAbility;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EducationAuthorityAbility extends SelectableAbility {
    private static final int TARGET_RANGE = 30;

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
                "ability.lotmcraft.education_authority.educate",
                "ability.lotmcraft.education_authority.maze"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (abilityIndex == 0) educate(serverLevel, entity);
        else banish(serverLevel, entity);
    }

    private void educate(ServerLevel level, LivingEntity entity) {
        if (!(AbilityUtil.getTargetEntity(entity, TARGET_RANGE, 1.5f, true, true) instanceof Villager villager)) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.education_authority.no_villager").withStyle(ChatFormatting.RED));
            return;
        }
        List<VillagerProfession> professions = new ArrayList<>();
        for (VillagerProfession profession : BuiltInRegistries.VILLAGER_PROFESSION) {
            if (profession != VillagerProfession.NONE && profession != VillagerProfession.NITWIT) professions.add(profession);
        }
        if (professions.isEmpty()) return;
        int current = professions.indexOf(villager.getVillagerData().getProfession());
        VillagerProfession next = professions.get((current + 1) % professions.size());
        villager.setVillagerData(villager.getVillagerData().setProfession(next));
        villager.setVillagerXp(0);
        villager.setOffers(null);
        level.sendParticles(ParticleTypes.ENCHANT, villager.getX(), villager.getEyeY(), villager.getZ(), 30, 0.4, 0.4, 0.4, 0.5);
        level.playSound(null, villager.blockPosition(), SoundEvents.VILLAGER_WORK_LIBRARIAN, SoundSource.NEUTRAL, 1f, 1f);
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.education_authority.educated",
                Component.translatable("entity.minecraft.villager." + BuiltInRegistries.VILLAGER_PROFESSION.getKey(next).getPath())).withStyle(ChatFormatting.GOLD));
    }

    private void banish(ServerLevel level, LivingEntity entity) {
        if (level.dimension().equals(ModDimensions.DREAM_MAZE_DIMENSION_KEY)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, TARGET_RANGE, 1.5f, true);
        if (target == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.civilization_authority.no_target").withStyle(ChatFormatting.RED));
            return;
        }
        if (!(LOTMCraft.abilityHandler.getById("dream_maze_ability") instanceof DreamMazeAbility maze)) return;
        DreamMazeData data = DreamMazeData.get(level.getServer());
        if (data.isOccupant(target.getUUID())) return;
        level.sendParticles(ParticleTypes.ENCHANT, target.getX(), target.getEyeY(), target.getZ(), 80, 0.5, 0.8, 0.5, 1);
        maze.sendIntoDreamMaze(target, entity.getUUID(), level, data);
    }
}
