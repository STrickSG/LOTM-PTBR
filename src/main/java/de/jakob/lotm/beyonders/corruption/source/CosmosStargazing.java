package de.jakob.lotm.beyonders.corruption.source;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.beyonders.corruption.ability.CorruptionImmunity;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionResistance;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionModifiers;
import de.jakob.lotm.beyonders.corruption.effect.cosmos.CosmosVeil;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;


@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class CosmosStargazing {

    private static final int STRONGEST_SEQUENCE = 3;
    private static final int WEAKEST_SEQUENCE = 9;
    private static final float METER_PER_SECOND = 1.0f;
    private static final float MIN_LOOK_UP_DEGREES = 35f;
    private static final double SKY_RAY_LENGTH = 128;

    private CosmosStargazing() {}

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        if (player.isCreative() || player.isSpectator()) return;
        if (!BeyonderData.isBeyonder(player)) return;
        int sequence = BeyonderData.getSequence(player, false, true);
        if (sequence < STRONGEST_SEQUENCE || sequence > WEAKEST_SEQUENCE) return;   // Sequence 3-9 only
        if (CorruptionImmunity.hasImmunity(player)) return;
        if (CorruptionResistance.ignores(player, CosmosVeil.PATHWAY)) return;
        if (!player.isUsingItem() || !player.getUseItem().is(Items.SPYGLASS)) return;
        if (!watchingStars(player)) return;
        CorruptionComponent component = CorruptionManager.get(player);
        if (component.getTier(CosmosVeil.PATHWAY).level() >= CorruptionTier.MAJOR.level()) return;
        float amount = METER_PER_SECOND * CorruptionModifiers.corruptionGainMultiplier(player) * CorruptionResistance.multiplier(player);
        if (amount <= 0f) return;
        component.addTemporary(CosmosVeil.PATHWAY, amount);
        if (component.isMeterFull()) CorruptionManager.awardPermanentTier(player);
        else CorruptionManager.sync(player);
    }
    private static boolean watchingStars(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (!level.dimensionType().hasSkyLight() || !level.isNight()) return false;
        if (level.isRaining()) return false;
        if (player.getXRot() > -MIN_LOOK_UP_DEGREES) return false;
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(SKY_RAY_LENGTH));
        return level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }
}