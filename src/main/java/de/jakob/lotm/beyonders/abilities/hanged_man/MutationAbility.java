package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MutationAbility extends SelectableAbility {

    public static final int WITHERED = 1;
    public static final int EYES = 2;
    public static final int BLOATED = 3;
    public static final int FUSED = 4;
    public static final int GILLS = 5;

    private static final int SPAWNS = 4;
    private static final int SPAWN_LIFETIME = 20 * 180;
    private static final int MUTATION_DURATION = 20 * 60;
    private static final ResourceLocation FUSED_JOINTS = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "fused_joints");

    public MutationAbility(String id) {
        super(id, 20f, "degeneration");
        baseDamage = 39.2f;
        optimalDistance = 14f;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1200;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.mutation.spawn", "ability.lotmcraft.mutation.mutate"};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (selectedAbility == 0) spawn(serverLevel, entity);
        else mutate(serverLevel, entity);
    }

    private void spawn(ServerLevel level, LivingEntity entity) {
        List<BlockPos> spots = new ArrayList<>();
        BlockPos origin = entity.blockPosition();
        for (int attempt = 0; attempt < 80 && spots.size() < SPAWNS; attempt++) {
            BlockPos probe = origin.offset(level.random.nextInt(17) - 8, level.random.nextInt(7) - 3, level.random.nextInt(17) - 8);
            if (!level.getBlockState(probe.below()).isFaceSturdy(level, probe.below(), Direction.UP)) continue;
            if (!level.getBlockState(probe).isAir() || !level.getBlockState(probe.above()).isAir()) continue;
            if (HangedManUtil.lightAt(level, Vec3.atCenterOf(probe)) > 7) continue;
            spots.add(probe);
        }
        if (spots.isEmpty()) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.mutation.no_darkness").withColor(0xC8243A));
            return;
        }
        level.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 1.5f, 0.7f);
        for (int i = 0; i < spots.size(); i++) {
            Vec3 at = Vec3.atBottomCenterOf(spots.get(i));
            boolean beast = i % 2 == 1;
            FxHandler.play(level, "darkness_birth", at, 1);
            ServerScheduler.scheduleDelayed(18, () -> {
                Mob monster = HangedManUtil.spawnCorrupted(level, at, beast, entity);
                if (monster != null) monster.getPersistentData().putLong(ProfaneWords.EXPIRES_TAG, level.getGameTime() + SPAWN_LIFETIME);
            }, level);
        }
    }

    private void mutate(ServerLevel level, LivingEntity entity) {
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 32, 1.5f);
        if (target == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.hanged_man.no_target").withColor(0xC8243A));
            return;
        }
        int mutation = 1 + level.random.nextInt(5);
        HangedManComponent data = HangedManUtil.data(target);
        data.setMutation(mutation, level.getGameTime() + MUTATION_DURATION);
        data.sync(target);
        target.hurt(ModDamageTypes.source(level, ModDamageTypes.DEGENERATION, entity), baseDamage);
        FxHandler.play(level, "mutation", target.position(), FxHandler.bodyScale(target));
        level.playSound(null, target.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 1.5f, 0.4f);
        level.playSound(null, target.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.5f, 1.4f);
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.mutation.mutated", target.getDisplayName(),
                Component.translatable("ability.lotmcraft.mutation.kind_" + mutation)).withColor(0xC8243A));
        if (target instanceof Player player) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.mutation.victim_" + mutation).withColor(0x8A1A2A));
        }
        tick(level, target, data);
    }

    public static void tick(ServerLevel level, LivingEntity entity, HangedManComponent data) {
        int mutation = data.getMutation(level.getGameTime());
        AttributeInstance jump = entity.getAttribute(Attributes.JUMP_STRENGTH);
        if (jump != null) {
            if (mutation == FUSED && !jump.hasModifier(FUSED_JOINTS)) {
                jump.addTransientModifier(new AttributeModifier(FUSED_JOINTS, -0.85, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            } else if (mutation != FUSED && jump.hasModifier(FUSED_JOINTS)) {
                jump.removeModifier(FUSED_JOINTS);
            }
        }
        switch (mutation) {
            case WITHERED -> {
                entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2, false, false));
                entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 1, false, false));
            }
            case EYES -> {
                entity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false));
                entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0, false, false));
            }
            case BLOATED -> {
                entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0, false, false));
                entity.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, 1, false, false));
                entity.addEffect(new MobEffectInstance(MobEffects.HUNGER, 40, 2, false, false));
            }
            case FUSED -> entity.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, 2, false, false));
            case GILLS -> {
                if (entity.isInWaterOrBubble()) {
                    entity.setAirSupply(entity.getMaxAirSupply());
                } else {
                    entity.setAirSupply(Math.max(-20, entity.getAirSupply() - 60));
                    if (entity.getAirSupply() <= 0) entity.hurt(level.damageSources().drown(), 2f);
                }
            }
            default -> {
            }
        }
    }
}
