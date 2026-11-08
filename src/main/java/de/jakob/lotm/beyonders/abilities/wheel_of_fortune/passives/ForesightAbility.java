package de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ForesightAbility extends PassiveAbility {
    private static final Map<UUID, BlockPos> mark = new HashMap<>();
    private static final Map<UUID, Long> until = new HashMap<>();

    public ForesightAbility(String id) {
        super(id);
    }

    public static boolean sees(LivingEntity entity) {
        PassiveAbility ability = PassiveAbilityHandler.getById("foresight_ability");
        return ability != null && ability.shouldApplyTo(entity);
    }

    public static void onHit(LivingEntity entity, ServerLevel level) {
        if (!sees(entity)) return;
        UUID id = entity.getUUID();
        long now = level.getGameTime();
        Long end = until.get(id);
        if (mark.containsKey(id) && end != null && now < end) return;

        BlockPos origin = entity.blockPosition();
        BlockPos chosen = origin.north();
        for (int i = 0; i < 12; i++) {
            BlockPos pos = origin.offset(level.getRandom().nextInt(7) - 3, level.getRandom().nextInt(3) - 1, level.getRandom().nextInt(7) - 3);
            if (pos.distManhattan(origin) < 1) continue;
            if (level.getBlockState(pos).isAir() && !level.getBlockState(pos.below()).isAir()) {
                chosen = pos;
                break;
            }
        }
        mark.put(id, chosen);
        until.put(id, now + 600L);
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.foresight.mark", chosen.getX(), chosen.getY(), chosen.getZ()).withColor(0xFFc0f6fc));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 5));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        UUID id = entity.getUUID();
        BlockPos pos = mark.get(id);
        if (pos == null) return;
        long now = serverLevel.getGameTime();
        Long end = until.get(id);
        if (end == null || now >= end) {
            mark.remove(id);
            until.remove(id);
            return;
        }
        if (entity.blockPosition().equals(pos)) {
            entity.invulnerableTime = Math.max(entity.invulnerableTime, 20);
            mark.remove(id);
            until.remove(id);
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.foresight.safe").withColor(0xFFc0f6fc));
            return;
        }
        if (entity instanceof ServerPlayer player) {
            serverLevel.sendParticles(player, ParticleTypes.HAPPY_VILLAGER, true, pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, 4, 0.2, 0.15, 0.2, 0.01);
        }
    }
    /*
    private static int safeTicks(int sequence) {
        if (sequence <= 0) return 60;
        if (sequence >= 5) return 20;
        if (sequence == 4) return 30;
        return Math.round(30f + (4 - sequence) * 10f / 3f);
    }
    */

}
