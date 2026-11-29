package de.jakob.lotm.beyonders.abilities.demoness.passives;

import net.minecraft.world.effect.MobEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.beyonders.abilities.common.SpiritVisionAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MirrorSightAbility extends PassiveAbility {
    public static final String ID = "mirror_sight_ability";
    private static final int BLOCK_RANGE = 12;
    private static final double HOLDER_RANGE = 32;
    private static final Map<UUID, Set<Integer>> GLOWING = new ConcurrentHashMap<>();

    public MirrorSightAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 7));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer sensor)) return;
        if (BeyonderData.getSequence(sensor) <= 3) {
            sensor.removeEffect(MobEffects.BLINDNESS);
            sensor.removeEffect(MobEffects.DARKNESS);
        }
        if (sensor.tickCount % 20 >= 5) return;
        BlockPos center = sensor.blockPosition();
        int shown = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -BLOCK_RANGE; x <= BLOCK_RANGE && shown < 96; x++) {
            for (int y = -BLOCK_RANGE; y <= BLOCK_RANGE && shown < 96; y++) {
                for (int z = -BLOCK_RANGE; z <= BLOCK_RANGE && shown < 96; z++) {
                    pos.setWithOffset(center, x, y, z);
                    if (!DemonessUtil.isMirrorBlock(serverLevel.getBlockState(pos))) continue;
                    serverLevel.sendParticles(sensor, ParticleTypes.END_ROD, true, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1, 0.2, 0.2, 0.2, 0);
                    shown++;
                }
            }
        }
        Set<Integer> glowing = GLOWING.computeIfAbsent(sensor.getUUID(), uuid -> new HashSet<>());
        Set<Integer> holders = new HashSet<>();
        for (LivingEntity other : serverLevel.getEntitiesOfClass(LivingEntity.class, sensor.getBoundingBox().inflate(HOLDER_RANGE),
                living -> living != sensor && living.isAlive() && carriesMirror(living))) {
            holders.add(other.getId());
            if (glowing.add(other.getId())) SpiritVisionAbility.setGlowingForPlayer(other, sensor, true);
        }
        glowing.removeIf(id -> {
            if (holders.contains(id)) return false;
            Entity gone = serverLevel.getEntity(id);
            if (gone != null) SpiritVisionAbility.setGlowingForPlayer(gone, sensor, false);
            return true;
        });
    }

    private static boolean carriesMirror(LivingEntity living) {
        if (living instanceof Player player) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                if (isMirrorItem(player.getInventory().getItem(i))) return true;
            }
            return false;
        }
        return isMirrorItem(living.getMainHandItem()) || isMirrorItem(living.getOffhandItem());
    }

    private static boolean isMirrorItem(ItemStack stack) {
        return stack.getItem() instanceof BlockItem blockItem && DemonessUtil.isMirrorBlock(blockItem.getBlock().defaultBlockState());
    }
}
