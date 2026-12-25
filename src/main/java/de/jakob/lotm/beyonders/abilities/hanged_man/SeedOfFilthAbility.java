package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.common.SpiritVisionAbility;
import de.jakob.lotm.beyonders.abilities.core.Ability;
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
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class SeedOfFilthAbility extends Ability {

    private static final int LUCK_DRAIN = 3;
    private static final int LUCK_FLOOR = -600;

    public SeedOfFilthAbility(String id) {
        super(id, 45f, "curse");
        optimalDistance = 16f;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1500;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 48, 1.5f);
        if (target == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.hanged_man.no_target").withColor(0xC8243A));
            return;
        }
        HangedManComponent data = HangedManUtil.data(target);
        data.setSeedOwner(entity.getUUID());
        FxHandler.play(serverLevel, "seed_of_filth", target.position(), FxHandler.bodyScale(target));
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.HOSTILE, 0.6f, 0.4f);
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.seed_of_filth.planted", target.getDisplayName()).withColor(0xC8243A));
    }

    public static void tick(ServerLevel level, LivingEntity entity, HangedManComponent data) {
        entity.getData(ModAttachments.LUCK_COMPONENT).addLuckWithMin(-LUCK_DRAIN, LUCK_FLOOR);
        entity.addEffect(new MobEffectInstance(MobEffects.UNLUCK, 40, 1, false, false));
        if (!(level.getServer().getPlayerList().getPlayer(data.getSeedOwner()) instanceof ServerPlayer owner)) return;
        if (owner.level() != level || owner == entity) return;
        SpiritVisionAbility.setGlowingForPlayer(entity, owner, true);
        if (entity.tickCount % 600 < 20) {
            AbilityUtil.sendActionBar(owner, Component.translatable("ability.lotmcraft.seed_of_filth.leak", entity.getDisplayName(),
                    entity.getBlockX(), entity.getBlockY(), entity.getBlockZ()).withColor(0x8A6A3A));
        }
    }

    public static void cleanse(ServerLevel level, LivingEntity entity) {
        HangedManComponent data = HangedManUtil.data(entity);
        if (data.getSeedOwner() == null) return;
        if (level.getServer().getPlayerList().getPlayer(data.getSeedOwner()) instanceof ServerPlayer owner) {
            SpiritVisionAbility.setGlowingForPlayer(entity, owner, false);
        }
        data.setSeedOwner(null);
        FxHandler.play(level, "shadow_lurk_exit", entity.position(), FxHandler.bodyScale(entity));
    }
}
