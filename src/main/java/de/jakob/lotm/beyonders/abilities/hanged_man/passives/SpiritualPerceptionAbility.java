package de.jakob.lotm.beyonders.abilities.hanged_man.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.HangedManSensePayload;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SpiritualPerceptionAbility extends PassiveAbility {

    private static final int RANGE = 14;

    public SpiritualPerceptionAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 9));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        if (player.tickCount % 40 >= 5) return;

        List<HangedManSensePayload.Mark> marks = new ArrayList<>();
        for (LivingEntity other : AbilityUtil.getNearbyEntities(player, serverLevel, player.position(), RANGE)) {
            if (!(other instanceof Enemy) || player.hasLineOfSight(other)) continue;
            marks.add(new HangedManSensePayload.Mark(other.getId(), HangedManSensePayload.KIND_PRESENCE, 10));
        }
        if (!marks.isEmpty()) {
            PacketHandler.sendToPlayer(player, new HangedManSensePayload(marks, 45));
        }

        boolean dark = HangedManUtil.isInShadow(player, 3);
        boolean underground = player.getY() < serverLevel.getHeight(Heightmap.Types.WORLD_SURFACE, player.getBlockX(), player.getBlockZ()) - 6;
        if ((dark || underground) && random.nextFloat() < 0.012f) {
            player.playNotifySound(SoundEvents.AMBIENT_CAVE.value(), SoundSource.AMBIENT, 0.6f, 0.6f + random.nextFloat() * 0.3f);
            String key = "ability.lotmcraft.spiritual_perception.sense_" + random.nextInt(4);
            AbilityUtil.sendActionBar(player, Component.translatable(key).withColor(0x8A7AA8));
        }
    }
}
