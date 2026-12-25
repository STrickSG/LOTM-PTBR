package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.combat.TargetLock;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.ShadowCageEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ControllingShadowsAbility extends SelectableAbility {

    private static final int MAX_LIGHT = 4;
    private static final String[] BASE = {"ability.lotmcraft.controlling_shadows.bind", "ability.lotmcraft.controlling_shadows.crush",
            "ability.lotmcraft.controlling_shadows.corrode"};
    private static final String[] WITH_CAGE = {BASE[0], BASE[1], BASE[2], "ability.lotmcraft.controlling_shadows.cage"};

    public ControllingShadowsAbility(String id) {
        super(id, 8f, "shadow");
        optimalDistance = 12.0f;
        baseDamage = 9f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 90;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return WITH_CAGE;
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        return sequence <= 4 ? WITH_CAGE : BASE;
    }

    private boolean deepShadow(Level level, Vec3 pos, LivingEntity caster) {
        if (HangedManUtil.lightAt(level, pos.add(0, 0.2, 0)) <= MAX_LIGHT) return true;
        AbilityUtil.sendActionBar(caster, Component.translatable("ability.lotmcraft.controlling_shadows.no_shadow").withColor(HangedManUtil.SHADOW_COLOR));
        return false;
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        float damage = baseDamage;
        switch (selectedAbility) {
            case 0 -> bind(serverLevel, entity, damage);
            case 1 -> crush(serverLevel, entity, damage);
            case 2 -> corrode(serverLevel, entity, damage);
            case 3 -> cage(serverLevel, entity);
            default -> {
            }
        }
    }

    private LivingEntity target(LivingEntity entity) {
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 28, 1.4f);
        if (target == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.hanged_man.no_target").withColor(HangedManUtil.SHADOW_COLOR));
        }
        return target;
    }

    private void bind(ServerLevel level, LivingEntity entity, float damage) {
        LivingEntity target = target(entity);
        if (target == null || !deepShadow(level, target.position(), entity)) return;
        Vec3 anchor = target.position();
        FxHandler.play(level, "shadow_grasp", anchor, Math.max(1.0, target.getBbWidth() / 0.6 * 0.8));
        level.playSound(null, target.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.HOSTILE, 0.5f, 0.4f);
        HangedManUtil.shadowHit(level, entity, target, damage * 0.4f);
        HangedManCurses.markShadowGrabbed(target, level.getGameTime() + 20 * 30);
        TargetLock.hold(entity, target, ServerScheduler.scheduleForDuration(0, 1, 60, () -> {
            if (!target.isAlive()) return;
            if (target.position().distanceToSqr(anchor) > 0.04) target.teleportTo(anchor.x, Math.min(target.getY(), anchor.y + 0.1), anchor.z);
            target.setDeltaMovement(0, Math.min(0, target.getDeltaMovement().y), 0);
            target.hurtMarked = true;
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 3, 6, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.JUMP, 3, 128, false, false));
        }, level));
    }

    private void crush(ServerLevel level, LivingEntity entity, float damage) {
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 28, 1.4f);
        Vec3 center = target != null ? target.position() : Vec3.atBottomCenterOf(AbilityUtil.getTargetBlock(entity, 28, true));
        if (!deepShadow(level, center, entity)) return;
        FxHandler.play(level, "shadow_crush", center, 1);
        level.playSound(null, BlockPos.containing(center), SoundEvents.WARDEN_DIG, SoundSource.HOSTILE, 1.5f, 0.6f);
        ServerScheduler.scheduleDelayed(10, () -> {
            level.playSound(null, BlockPos.containing(center), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.8f, 0.4f);
            for (LivingEntity hit : AbilityUtil.getNearbyEntities(entity, level, center, 2.2)) {
                if (HangedManUtil.shadowHit(level, entity, hit, damage * 1.3f)) {
                    hit.setDeltaMovement(hit.getDeltaMovement().x * 0.2, -0.6, hit.getDeltaMovement().z * 0.2);
                    hit.hurtMarked = true;
                }
            }
            if (!BeyonderData.isGriefingEnabled(entity)) return;
            BlockPos base = BlockPos.containing(center);
            for (BlockPos pos : BlockPos.betweenClosed(base.offset(-1, -1, -1), base.offset(1, 1, 1))) {
                BlockState state = level.getBlockState(pos);
                float hardness = state.getDestroySpeed(level, pos);
                if (!state.isAir() && hardness >= 0 && hardness <= 1.5f) level.destroyBlock(pos, true, entity);
            }
        }, level);
    }

    private void corrode(ServerLevel level, LivingEntity entity, float damage) {
        LivingEntity target = target(entity);
        if (target == null || !deepShadow(level, target.position(), entity)) return;
        UUID fx = FxHandler.playAtFeet(level, "shadow_corrode", target);
        level.playSound(null, target.blockPosition(), SoundEvents.SCULK_BLOCK_SPREAD, SoundSource.HOSTILE, 1.4f, 0.5f);
        ServerScheduler.scheduleForDuration(0, 10, 100, () -> {
            if (!target.isAlive()) return;
            if (target.hurt(ModDamageTypes.source(level, ModDamageTypes.CORROSION, entity), damage * 0.25f)) target.invulnerableTime = 0;
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (slot.isArmor() && !target.getItemBySlot(slot).isEmpty()) target.getItemBySlot(slot).hurtAndBreak(4, target, slot);
            }
            HangedManUtil.degenerate(target, 30, 0);
        }, () -> FxHandler.cancelOnEntity(level, fx), level);
    }

    private void cage(ServerLevel level, LivingEntity entity) {
        if (!deepShadow(level, entity.position(), entity)) return;
        ShadowCageEntity cage = new ShadowCageEntity(ModEntities.SHADOW_CAGE.get(), level, entity);
        cage.setPos(entity.position());
        level.addFreshEntity(cage);
        level.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 2f, 0.5f);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.attack(entity, 28)) return -1;
        return npcPick(entity, 0, 1, 2, 3);
    }
}
