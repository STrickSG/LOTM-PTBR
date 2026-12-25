package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public class SunBlinkAbility extends Ability {

    private static final int IMMUNITY_TICKS = 20;

    public SunBlinkAbility(String id) {
        super(id, 2.5f, "light_strong", "blink_escape");
        hasOptimalDistance = false;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 200;
    }

    public static int range(int seq) {
        return seq <= 0 ? 500 : seq == 1 ? 200 : 100;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        int range = range(AbilityUtil.getSeqWithArt(entity, this));
        Vec3 eye = entity.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(entity.getLookAngle().scale(range)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
        if (hit.getType() != HitResult.Type.BLOCK) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.sun_blink.no_block").withColor(0xffd04f));
            return;
        }
        BlockPos landing = hit.getBlockPos().relative(hit.getDirection());
        for (int i = 0; i < 4 && !level.noCollision(entity, entity.getBoundingBox().move(Vec3.atBottomCenterOf(landing).subtract(entity.position()))); i++) {
            landing = landing.above();
        }
        Vec3 from = entity.position();
        Vec3 to = Vec3.atBottomCenterOf(landing);

        SunCombat.addIncoming(entity, "sun_blink", IMMUNITY_TICKS, 0f, (a, v, s) -> true);
        FxHandler.play(serverLevel, "sun_blink", from.add(0, entity.getBbHeight() / 2, 0), 1);
        entity.teleportTo(to.x, to.y, to.z);
        entity.resetFallDistance();
        FxHandler.play(serverLevel, "sun_blink", to.add(0, entity.getBbHeight() / 2, 0), 1);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1f, 2f);
        level.playSound(null, to.x, to.y, to.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.5f, 1.8f);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.hasTarget(entity) && NPCAI.health(entity) < 0.35f;
    }
}
