package de.jakob.lotm.beyonders.abilities.demoness;

import java.util.UUID;
import java.util.Set;
import java.util.HashSet;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.minecraft.world.entity.player.Player;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.VectorUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class MightyBlowAbility extends Ability {
    private static final Set<UUID> CHARGED = new HashSet<>();

    public MightyBlowAbility(String id) {
        super(id, 2.0f);

        hasOptimalDistance = true;
        optimalDistance = 1.5f;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 2, 2, 2, 2, 3, 3, 3));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(2000f, 700f, 600f, 300f, 200f, 200f, 125f, 90f, 40f, 40f, 20f));

        baseDamage = 5f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 9));
    }

    @Override
    public float getSpiritualityCost() {
        return 15;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        Vec3 pos = VectorUtil.getRelativePosition(entity.getEyePosition(), entity.getLookAngle().normalize(), 1.5, 0, -.15);
        FxHandler.play((ServerLevel) level, "mighty_blow", pos, 1.0, FxHandler.facing(entity, 0));

        AbilityUtil.damageNearbyEntities((ServerLevel) level,
                entity, 3.5f, ModDamageTypes.IMPACT, baseDamage,
                pos, true, false, true, 0);

        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE.value(), entity.getSoundSource(), .7f, 1.4f);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.PLAYER_ATTACK_KNOCKBACK, entity.getSoundSource(), 1.2f, 0.7f);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.MACE_SMASH_GROUND, entity.getSoundSource(), 0.9f, 1.1f);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.within(entity, 3);
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) return;
        if (player.getAttackStrengthScale(0.5f) > 0.9f) CHARGED.add(player.getUUID());
        else CHARGED.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void onCriticalHit(CriticalHitEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || event.isCriticalHit() || !CHARGED.remove(player.getUUID())) return;
        if (!"demoness".equals(BeyonderData.getPathway(player))) return;
        event.setCriticalHit(true);
        event.setDamageMultiplier(Math.max(event.getDamageMultiplier(), 1.5f));
    }
}
