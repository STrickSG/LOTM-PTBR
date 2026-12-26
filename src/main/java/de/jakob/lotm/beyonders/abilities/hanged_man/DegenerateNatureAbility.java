package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class DegenerateNatureAbility extends Ability {

    private static final float DEPRAVITY_PER_SECOND = 2.5f;

    public DegenerateNatureAbility(String id) {
        super(id, 60f, "degeneration", "shadow");
        optimalDistance = 16f;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 2000;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 32, 1.5f);
        if (target == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.hanged_man.no_target").withColor(0xC8243A));
            return;
        }
        HangedManComponent data = HangedManUtil.data(target);
        if (data.isDegenerate()) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.degenerate_nature.already", target.getDisplayName()).withColor(0xC8243A));
            return;
        }
        data.setDegenerate(true);
        data.sync(target);
        FxHandler.play(serverLevel, "degenerate_nature", target.position(), FxHandler.bodyScale(target));
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.HOSTILE, 1f, 0.4f);
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.degenerate_nature.cast", target.getDisplayName()).withColor(0xC8243A));
        if (target instanceof Player player) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.degenerate_nature.victim").withColor(0x8A1A2A));
        }
    }

    public static void tick(ServerLevel level, LivingEntity entity) {
        HangedManUtil.addDepravity(level, entity, DEPRAVITY_PER_SECOND);
    }

    public static void cleanse(ServerLevel level, LivingEntity entity) {
        HangedManComponent data = HangedManUtil.data(entity);
        if (!data.isDegenerate()) return;
        data.setDegenerate(false);
        data.sync(entity);
        FxHandler.play(level, "shadow_lurk_exit", entity.position(), FxHandler.bodyScale(entity));
        if (entity instanceof Player player) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.degenerate_nature.cleansed").withColor(0xE6D6FF));
        }
    }
}
