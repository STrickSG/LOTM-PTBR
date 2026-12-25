package de.jakob.lotm.beyonders.abilities.justiciar;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.events.WorldJudgmentHandler;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class WorldJudgmentAbility extends Ability {

    public WorldJudgmentAbility(String id) {
        super(id, 45f);
        hasOptimalDistance = true;
        optimalDistance = 20f;
        canBeCopied = false;
        canBeUsedByNPC = false;
        canBeReplicated = false;
        canBeShared = false;
        canBeImitated = false;
        cannotBeStolen = true;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("justiciar", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 20000;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        int color = BeyonderData.pathwayInfos.get("justiciar").color();
        UUID casterUUID = entity.getUUID();

        // Re-cast: release active judgment
        if (WorldJudgmentHandler.JUDGED_BY_CASTER.containsKey(casterUUID)) {
            UUID targetUUID = WorldJudgmentHandler.JUDGED_BY_CASTER.remove(casterUUID);
            WorldJudgmentHandler.JUDGMENT_TIER.remove(targetUUID);

            if (entity instanceof ServerPlayer sp) {
                AbilityUtil.sendActionBar(sp, Component.translatable("ability.lotmcraft.world_judgment.released")
                        .withStyle(ChatFormatting.GOLD));
            }
            LivingEntity target = serverLevel.getEntity(targetUUID) instanceof LivingEntity le ? le : null;
            if (target != null) FxHandler.playAtFeet(serverLevel, "world_judgment_release", target);
            if (target instanceof ServerPlayer tsp) {
                AbilityUtil.sendActionBar(tsp, Component.translatable("ability.lotmcraft.world_judgment.target_released")
                        .withStyle(ChatFormatting.GOLD));
            }
            return;
        }

        // First cast: designate target
        LivingEntity target = AbilityUtil.getTargetEntity(entity, (int) (30*multiplier(entity)), 5);
        if (target == null || target == entity) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.world_judgment.no_target").withColor(color));
            return;
        }

        WorldJudgmentHandler.JUDGED_BY_CASTER.put(casterUUID, target.getUUID());
        WorldJudgmentHandler.JUDGMENT_TIER.put(target.getUUID(), 0);
        FxHandler.playAtFeet(serverLevel, "world_judgment_mark", target);

        if (entity instanceof ServerPlayer sp) {
            AbilityUtil.sendActionBar(sp, Component.translatable("ability.lotmcraft.world_judgment.designated_prefix")
                    .withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(target.getName().getString()).withStyle(ChatFormatting.WHITE))
                    .append(Component.translatable("ability.lotmcraft.world_judgment.designated_suffix").withStyle(ChatFormatting.GOLD)));
        }
        if (target instanceof ServerPlayer tsp) {
            AbilityUtil.sendActionBar(tsp, Component.translatable("ability.lotmcraft.world_judgment.target_designated")
                    .withStyle(ChatFormatting.DARK_RED));
        }
    }
}
