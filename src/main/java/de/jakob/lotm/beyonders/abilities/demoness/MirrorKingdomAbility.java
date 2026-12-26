package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorClones;
import de.jakob.lotm.entity.custom.ability_entities.demoness_pathway.MirrorKingdomEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.CameraShakePacket;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class MirrorKingdomAbility extends Ability {

    private static final float RADIUS = 48;
    private static final int DURATION = 20 * 60;

    public MirrorKingdomAbility(String id) {
        super(id, 240);
        hasOptimalDistance = false;
        canBeCopied = false;
        canBeImitated = false;
        canBeReplicated = false;
        canBeShared = false;
        canBeUsedInArtifact = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 40000;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        MirrorKingdomEntity kingdom = new MirrorKingdomEntity(serverLevel, entity, entity.position(), RADIUS * (float) Math.max(1, multiplier(entity)),
                DURATION, BeyonderData.isGriefingEnabled(entity));
        serverLevel.addFreshEntity(kingdom);
        MirrorClones.shatter(serverLevel, entity.position().add(0, 2, 0), 5f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 4f, 0.4f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 4f, 0.3f);
        for (ServerPlayer player : serverLevel.players()) {
            if (player.distanceTo(entity) < RADIUS * 1.5) PacketHandler.sendToPlayer(player, new CameraShakePacket(player == entity ? 0.4f : 1.2f, 25));
        }
        DemonessUtil.msg(entity, "ability.lotmcraft.mirror_kingdom.raised", DURATION / 20);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.worthy(entity, 40);
    }
}
