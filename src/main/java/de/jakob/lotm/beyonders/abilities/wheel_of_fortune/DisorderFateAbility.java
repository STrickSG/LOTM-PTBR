package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.FateKeeperPassiveAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.ability_entities.MeteorEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class DisorderFateAbility extends Ability {
    private static final String UNTIL = "lotm_disorder_fate";
    private static final int TEN_MINUTES = 20 * 60 * 10;

    public DisorderFateAbility(String id) {
        super(id, 10);
        optimalDistance = 12.0f;
        canBeShared = false;
        hasDynamicSpirituality = true;
        canBeImitated = false;
        dynamicSpirituality = new LinkedList<>(List.of(12000f, 6500f, 3600f, 1800f));
        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(8, 10, 12, 14));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 3));
    }

    @Override
    public float getSpiritualityCost() {
        return 1800;
    }

    public static boolean weakened(LivingEntity entity) {
        if (entity == null) return false;
        CompoundTag tag = entity.getPersistentData();
        return tag.contains(UNTIL) && entity.level().getGameTime() <= tag.getLong(UNTIL);
    }

    public static boolean chases(LivingEntity entity) {
        return weakened(entity);
    }

    public static float weaken(float resistance) {
        return resistance <= 0f ? 0.75f : Math.min(1f, resistance + (1f - resistance) * 0.75f);
    }

    public static boolean fateAttack(DamageSource source) {
        if (source.is(DamageTypes.EXPLOSION) || source.is(DamageTypes.PLAYER_EXPLOSION)) return true;
        if (source.getDirectEntity() instanceof MeteorEntity) return true;
        return source.is(ModDamageTypes.UNLUCK) || source.is(ModDamageTypes.CHAOS) || source.is(ModDamageTypes.CURSE) || source.is(ModDamageTypes.IMAGINATION);
    }

    public static void cleanse(LivingEntity entity) {
        entity.getPersistentData().remove(UNTIL);
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel server)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 24, 2, true);
        if (target == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.disorder_fate.no_target").withColor(0xFFc0f6fc));
            return;
        }
        if (FateKeeperPassiveAbility.resists(target, "disorder")) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.fate_keeper.held").withColor(0xFFc0f6fc));
            return;
        }
        target.getPersistentData().putLong(UNTIL, server.getGameTime() + TEN_MINUTES);
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.disorder_fate.hit", target.getName()).withColor(0xFFc0f6fc));
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 24);
    }
}
