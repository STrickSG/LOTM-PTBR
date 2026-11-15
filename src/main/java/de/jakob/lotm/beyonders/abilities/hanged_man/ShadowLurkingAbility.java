package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class ShadowLurkingAbility extends ToggleAbility {

    public static final int MAX_LIGHT_TO_ENTER = 7;
    public static final int LIGHT_THAT_BREAKS = 12;

    public ShadowLurkingAbility(String id) {
        super(id, "concealment");
        canBeUsedByNPC = false;
        tickRate = 1;
    }

    public static boolean isLurking(LivingEntity entity) {
        return LOTMCraft.abilityHandler.getById("shadow_lurking_ability") instanceof ShadowLurkingAbility lurking && lurking.isActiveForEntity(entity);
    }

    public static void forceStop(ServerLevel level, LivingEntity entity) {
        if (LOTMCraft.abilityHandler.getById("shadow_lurking_ability") instanceof ShadowLurkingAbility lurking && lurking.isActiveForEntity(entity)) {
            lurking.cancel(level, entity);
        }
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 7));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0.4f;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!HangedManUtil.isInShadow(entity, MAX_LIGHT_TO_ENTER)) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.shadow_lurking.too_bright").withColor(0xE0C080));
            cancel(serverLevel, entity);
            return;
        }
        FxHandler.play(serverLevel, "shadow_lurk_enter", entity.position(), FxHandler.bodyScale(entity));
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.SCULK_BLOCK_SPREAD, SoundSource.PLAYERS, 1f, 0.5f);
        HangedManComponent data = HangedManUtil.data(entity);
        data.setLurking(true);
        data.sync(entity);
        entity.setSilent(true);
        conceal(entity);
    }

    private static void conceal(LivingEntity entity) {
        entity.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, false, false, false));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (HangedManUtil.lightAt(level, entity.position().add(0, 0.5, 0)) >= LIGHT_THAT_BREAKS) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.shadow_lurking.light_breaks").withColor(0xE0C080));
            cancel(serverLevel, entity);
            return;
        }
        if (entity.tickCount % 10 == 0) conceal(entity);
        if (entity.tickCount % 5 == 0) {
            for (LivingEntity nearby : AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), 32)) {
                if (nearby instanceof Mob mob && mob.getTarget() == entity && mob.getLastHurtByMob() != entity) {
                    mob.setTarget(null);
                    mob.getNavigation().stop();
                }
            }
        }
        if (entity.tickCount % 60 == 0 && entity instanceof ServerPlayer player) {
            LivingEntity watched = AbilityUtil.getTargetEntity(player, 24, 1.2f, true);
            if (watched instanceof ServerPlayer target && player.getRandom().nextFloat() < 0.5f) {
                target.displayClientMessage(Component.translatable("ability.lotmcraft.shadow_lurking.watched").withColor(0x6A5A88), true);
                target.playNotifySound(SoundEvents.AMBIENT_CAVE.value(), SoundSource.AMBIENT, 0.4f, 1.6f);
            }
        }
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        HangedManComponent data = HangedManUtil.data(entity);
        if (!data.isLurking()) return;
        FxHandler.play(serverLevel, "shadow_lurk_exit", entity.position(), FxHandler.bodyScale(entity));
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 0.8f, 0.6f);
        entity.removeEffect(MobEffects.INVISIBILITY);
        entity.setSilent(false);
        data.setLurking(false);
        data.sync(entity);
    }
}
