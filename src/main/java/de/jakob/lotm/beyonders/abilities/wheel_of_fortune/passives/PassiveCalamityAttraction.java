package de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.CalamityAttractionAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PassiveCalamityAttraction extends PassiveAbility {
    private static final int WARN = 20 * 60;
    private static final int MIN_GAP = 20 * 240;
    private static final int MAX_GAP = 20 * 480;

    private final Map<UUID, Long> nextCalamity = new HashMap<>();
    private final Map<UUID, Vec3> landing = new HashMap<>();

    public PassiveCalamityAttraction(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 6));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        UUID id = entity.getUUID();
        if (!nextCalamity.containsKey(id)) {
            nextCalamity.put(id, (long) random.nextInt(MIN_GAP, MAX_GAP));
            return;
        }
        if (CalamityAttractionAbility.attractionOff(entity)) return;

        long left = nextCalamity.get(id) - 5;
        if (left <= WARN && !landing.containsKey(id)) {
            double ox = (random.nextDouble() - 0.5) * 24;
            double oz = (random.nextDouble() - 0.5) * 24;
            landing.put(id, entity.position().add(ox, 0, oz));
        }

        Vec3 spot = landing.get(id);
        boolean sees = ForesightAbility.sees(entity);
        if (spot != null && left <= WARN && sees && entity instanceof ServerPlayer player) {
            serverLevel.sendParticles(player, ParticleTypes.END_ROD, true, spot.x, spot.y + 0.2, spot.z, 4, 0.12, 0.45, 0.12, 0.01);
        }
        if (left <= WARN && (left / 5) % 40 == 0) {
            if (sees && spot != null) CalamityAttractionAbility.showLanding(serverLevel, entity, spot);
            else AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.passive_calamity_attraction.approaching_calamity").withColor(0xFFc0f6fc));
        }

        if (left <= 0) {
            Vec3 pos = spot != null ? spot : entity.position();
            int sequence = BeyonderData.getSequence(entity);
            CalamityAttractionAbility.spawnOwned(serverLevel, entity, pos, sequence, BeyonderData.isGriefingEnabled(entity));
            landing.remove(id);
            nextCalamity.put(id, (long) random.nextInt(MIN_GAP, MAX_GAP));
            return;
        }
        nextCalamity.put(id, left);
    }
}
