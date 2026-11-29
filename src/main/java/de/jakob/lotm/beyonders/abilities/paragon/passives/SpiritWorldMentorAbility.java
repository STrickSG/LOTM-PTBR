package de.jakob.lotm.beyonders.abilities.paragon.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.dimension.spirit_world.SpiritWorldHandler;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public class SpiritWorldMentorAbility extends PassiveAbility {
    private static final int DIVINATION_BONUS = 8;

    public SpiritWorldMentorAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 0));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !level.dimension().equals(ModDimensions.SPIRIT_WORLD_DIMENSION_KEY)) return;
        Vec3 coordinates = SpiritWorldHandler.getCoordinatesInOverworld(entity.position(), serverLevel);
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.spirit_world_awareness.overworld_coordinates")
                .append(": (" + (int) coordinates.x + ", " + (int) coordinates.y + ", " + (int) coordinates.z + ")").withColor(0xf58e40));
    }

    public static int bonus(LivingEntity entity) {
        boolean mentor = LOTMCraft.passiveAbilityHandler.getPassiveAbilitiesForEntity(entity).stream().anyMatch(ability -> ability instanceof SpiritWorldMentorAbility);
        return mentor ? DIVINATION_BONUS : 0;
    }
}
