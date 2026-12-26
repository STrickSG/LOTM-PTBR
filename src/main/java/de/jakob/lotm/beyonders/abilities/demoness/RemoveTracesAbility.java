package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.item.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class RemoveTracesAbility extends ToggleAbility {
    public static final String ID = "remove_traces_ability";

    public RemoveTracesAbility(String id) {
        super(id);
        tickRate = 20;
        hasOptimalDistance = false;
        canBeUsedByNPC = false;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 7));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        DemonessUtil.msg(entity, DemonessUtil.FLAME_COLOR, "ability.lotmcraft.remove_traces.on");
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        DemonessUtil.msg(entity, DemonessUtil.FLAME_COLOR, "ability.lotmcraft.remove_traces.off");
    }

    public static boolean erases(LivingEntity entity) {
        return entity != null && LOTMCraft.abilityHandler.getById(ID) instanceof RemoveTracesAbility ability && ability.isActiveForEntity(entity);
    }

    public static boolean erases(ServerLevel level, ItemStack stack) {
        if (!stack.is(ModItems.BLOOD.get())) return false;
        String owner = stack.get(ModDataComponents.BLOOD_OWNER);
        if (owner == null) return false;
        try {
            Entity entity = level.getEntity(UUID.fromString(owner));
            return entity instanceof LivingEntity living && erases(living);
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    @SubscribeEvent
    public static void onBloodDropped(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof ItemEntity item) || !(event.getLevel() instanceof ServerLevel level) || event.loadedFromDisk()) return;
        if (!erases(level, item.getItem())) return;
        event.setCanceled(true);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, item.getX(), item.getY() + 0.2, item.getZ(), 6, 0.1, 0.1, 0.1, 0.01);
    }
}
