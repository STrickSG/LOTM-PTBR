package de.jakob.lotm.beyonders.corruption.effect.hanged_man;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.DepravedShadowEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// Normal = the shadow only: every 600s your own shadow separates from you and attacks you, unless you are a Hanged Man, in which case it is your ally.
public class HangedManNormalEffects implements CorruptionEffectProvider {

    private static final String TIMER = "hanged_man_shadow";
    private static final int COOLDOWN_TICKS = 20 * 600;
    private static final int SHADOW_TICKS = 20 * 30;
    private static final float SHADOW_DAMAGE = 10f;

    private static final Map<UUID, List<UUID>> SHADOWS = new ConcurrentHashMap<>();

    @Override public String getPathway() { return "hanged_man"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {   // 1 Hz
        if (TriggerTimers.roll(player, TIMER, COOLDOWN_TICKS, 1f)) separateShadow(player);
    }

    private static void separateShadow(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        boolean friendly = "hanged_man".equals(BeyonderData.getPathway(player, true));

        Vec3 spot = player.position().subtract(player.getLookAngle().multiply(1, 0, 1).normalize().scale(1.2));
        DepravedShadowEntity shadow = new DepravedShadowEntity(ModEntities.DEPRAVED_SHADOW.get(), level);
        shadow.setup(player, SHADOW_TICKS, SHADOW_DAMAGE);
        shadow.setSource(player.getUUID());
        shadow.moveTo(spot.x, spot.y, spot.z, player.getYRot(), 0);
        if (!friendly) shadow.setForcedTarget(player);
        level.addFreshEntity(shadow);
        FxHandler.play(level, "depravation_peel", spot, FxHandler.bodyScale(player));
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.PLAYERS, 0.5f, 1.5f);
        AbilityUtil.sendActionBar(player, (friendly ? Component.translatableWithFallback("lotmcraft.msg.hanged_man_normal_effects.your_shadow_steps_free_of_you", "Your shadow steps free of you.") : Component.translatableWithFallback("lotmcraft.msg.hanged_man_normal_effects.your_shadow_tears_itself_loose", "Your shadow tears itself loose...")).withColor(0xC8243A));
        SHADOWS.computeIfAbsent(player.getUUID(), k -> new ArrayList<>()).add(shadow.getUUID());
    }

    @Override
    public void reset(ServerPlayer player) {
        TriggerTimers.forget(player.getUUID(), TIMER);
        List<UUID> ids = SHADOWS.remove(player.getUUID());
        if (ids == null) return;
        for (ServerLevel l : player.server.getAllLevels()) {
            for (UUID id : ids) {
                Entity e = l.getEntity(id);
                if (e != null) e.discard();
            }
        }
    }
}