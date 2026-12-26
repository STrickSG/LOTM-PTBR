package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.RageHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.VectorUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class RagingBlowsAbility extends Ability {
    private static final float BLOW_BONUS = 2.5f;

    public RagingBlowsAbility(String id) {
        super(id, 0);
        optimalDistance = 2.0f;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 1, 2, 2, 3, 3, 3));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(800f, 700f, 600f, 330f, 260f, 130f, 80f, 50f, 13f));

        baseDamage = 5.4f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 8));
    }

    @Override
    public float getSpiritualityCost() {
        return 14;
    }

    @Override
    public int getCooldown(int seq) {
        return 0;
    }

    @Override
    public boolean canUse(LivingEntity entity, boolean hasToHaveAbility, boolean doesConsumeSpirituality, boolean isCopied) {
        if (entity instanceof Player && !entity.level().isClientSide && RageHandler.hasRage(entity) && RageHandler.get(entity) < RageHandler.RAGING_BLOW_COST) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.raging_blows.no_rage").withColor(0xFFb33a1e));
            return false;
        }
        return super.canUse(entity, hasToHaveAbility, doesConsumeSpirituality, isCopied);
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (RageHandler.hasRage(entity)) {
            if (!RageHandler.spend(entity, RageHandler.RAGING_BLOW_COST)) return;
        }
        else if (entity instanceof Player) {
            AbilityCooldownComponent cooldowns = entity.getData(ModAttachments.COOLDOWN_COMPONENT);
            cooldowns.setCooldown(getId(), super.getCooldown(AbilityUtil.getSeqWithArt(entity, this)));
            AbilityCooldownComponent.syncToClient(entity);
        }
        blow(serverLevel, entity, baseDamage * BLOW_BONUS);
    }

    private void blow(ServerLevel level, LivingEntity entity, float damage) {
        double reach = 1.5 + (HandOfWindAbility.activeFor(entity) ? 4.0 : 0.0);
        Vec3 pos = VectorUtil.getRelativePosition(entity.getEyePosition(), entity.getLookAngle().normalize(), reach, 0, 0);
        FxHandler.play(level, "raging_blow", pos, 1.2, FxHandler.facing(entity, 0));
        FxHandler.playAtFeet(level, "mighty_blow", entity);

        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.PLAYER_ATTACK_STRONG, entity.getSoundSource(), 1.4f, 0.6f);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE.value(), entity.getSoundSource(), .6f, 1.3f);

        AbilityUtil.damageNearbyEntities(level, entity, 2.75f, ModDamageTypes.IMPACT, damage, pos, true, false);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.within(entity, 3.5);
    }
}
