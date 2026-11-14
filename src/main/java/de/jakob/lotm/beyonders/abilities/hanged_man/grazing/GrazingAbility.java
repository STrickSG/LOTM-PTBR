package de.jakob.lotm.beyonders.abilities.hanged_man.grazing;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.UniquenessComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public class GrazingAbility extends Ability {

    private static final int CHANNEL = 40;
    private static final double RANGE = 6;

    public GrazingAbility(String id) {
        super(id, 6f, "soul");
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeShared = false;
        cannotBeStolen = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 80;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return;
        if (GrazingHandler.souls(player).size() >= GrazingHandler.capacity(player)) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.grazing.flock_full").withColor(HangedManUtil.SHADOW_COLOR));
            return;
        }

        LivingEntity target = AbilityUtil.getTargetEntity(player, (int) RANGE, 1.4f, true, true);
        GrazedSoul soul;
        Vec3 origin;
        String uniqueness = "";
        if (target != null) {
            soul = GrazingHandler.soulOf(target, GrazingHandler.hasAuthority(player));
            if (soul == null) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.grazing.too_faint").withColor(HangedManUtil.SHADOW_COLOR));
                return;
            }
            if (!GrazingHandler.hasAuthority(player) && target.getHealth() > target.getMaxHealth() * 0.25f && HangedManUtil.depravity(target) < 100f) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.grazing.anchored").withColor(HangedManUtil.SHADOW_COLOR));
                return;
            }
            origin = target.position().add(0, target.getBbHeight() * 0.6, 0);
            UniquenessComponent held = target.getData(ModAttachments.UNIQUENESS_COMPONENT);
            if (held.hasUniqueness()) uniqueness = held.getUniquenessPathway();
        } else {
            Vec3 look = player.getEyePosition().add(player.getLookAngle().scale(RANGE * 0.6));
            GrazingHandler.Remnant remnant = GrazingHandler.takeRemnant(player, look, RANGE);
            if (remnant == null) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.grazing.no_soul").withColor(HangedManUtil.SHADOW_COLOR));
                return;
            }
            soul = remnant.soul();
            origin = remnant.pos();
            uniqueness = remnant.uniqueness();
        }

        FxHandler.play(serverLevel, "soul_rip", origin.subtract(0, 0.9, 0), 1);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.5f, 0.4f);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.4f, 0.5f);

        GrazedSoul captured = soul;
        String claimed = uniqueness;
        AtomicBoolean broken = new AtomicBoolean(false);
        AtomicReference<UUID> task = new AtomicReference<>();
        int[] elapsed = {0};
        task.set(ServerScheduler.scheduleForDuration(0, 1, CHANNEL, () -> {
            if (broken.get()) return;
            elapsed[0]++;
            Vec3 from = target != null && target.isAlive() ? target.position().add(0, target.getBbHeight() * 0.6, 0) : origin;
            if (!player.isAlive() || player.position().distanceToSqr(from) > (RANGE + 4) * (RANGE + 4)) {
                broken.set(true);
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.grazing.broken").withColor(HangedManUtil.SHADOW_COLOR));
                ServerScheduler.cancel(task.get());
                return;
            }
            if (target != null && target.isAlive()) {
                target.setDeltaMovement(0, Math.min(0, target.getDeltaMovement().y), 0);
                target.hurtMarked = true;
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 3, 9, false, false));
            }
            if (elapsed[0] % 5 == 1) {
                HangedManUtil.playLine(serverLevel, "soul_wisp", from, player.position().add(0, player.getBbHeight() * 0.6, 0), 6, 1);
            }
        }, () -> {
            if (broken.get()) return;
            GrazingHandler.claimUniqueness(player, claimed, target instanceof ServerPlayer held ? held : null);
            if (target != null && target.isAlive()) {
                GrazingHandler.markSwallowed(target);
                target.hurt(ModDamageTypes.source(serverLevel, ModDamageTypes.SOUL_BASED, player), Float.MAX_VALUE);
                if (target.isAlive()) target.kill();
            }
            FxHandler.play(serverLevel, "soul_swallow", player.position(), FxHandler.bodyScale(player));
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.5f, 0.6f);
            GrazingHandler.addSoul(player, captured);
        }, serverLevel));
    }
}
