package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.RageHandler;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.ThunderGod;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.FearResistanceAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.WrathPassiveAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.CameraShakePacket;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.ClientBeyonderCache;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.util.data.Location;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class RoarOfTheThunderGodAbility extends Ability {
    private static final int HORROR_DURATION_TICKS = 20 * 6;
    private static final int AWE_STUN_TICKS = 20 * 4;
    private static final int PANIC_TICKS = 20 * 10;
    private static final int PANIC_TURN = 20;
    private static final double PANIC_SPEED = 0.45;
    private static final int WRATH_SEAL_TICKS = 20 * 3;

    public RoarOfTheThunderGodAbility(String id) {
        super(id, 20, "purification");
        optimalDistance = 15.0f;
        canBeShared = false;
        canBeImitated = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(10, 15));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(4000f, 1800f));

        baseDamage = 54f;
    }

    @Override
    public MutableComponent getName() {
        if (ClientBeyonderCache.localSequence() <= 0) return Component.translatable("ability.lotmcraft.tyrant_authority");
        return super.getName();
    }

    @Override
    public Component getDescription() {
        if (ClientBeyonderCache.localSequence() <= 0) return Component.translatable("ability.lotmcraft.tyrant_authority.description").withStyle(ChatFormatting.DARK_GRAY);
        return super.getDescription();
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 1));
    }

    @Override
    public float getSpiritualityCost() {
        return 1330;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if(level.isClientSide) {
            return;
        }

        for (ServerPlayer player : ((ServerLevel) level).players()) {
            if (player.distanceToSqr(entity) <= 60 * 60) PacketHandler.sendToPlayer(player, new CameraShakePacket(2F, (int) (30* multiplier(entity))));
        }

        Vec3 startPos = entity.position();
        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        double multiplier = multiplier(entity);
        float damage = baseDamage;

        level.playSound(null, BlockPos.containing(startPos), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.BLOCKS, 10, 1);
        level.playSound(null, BlockPos.containing(startPos), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.BLOCKS, 10, 1);
        level.playSound(null, BlockPos.containing(startPos), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.BLOCKS, 10, 1);
        level.playSound(null, BlockPos.containing(startPos), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.BLOCKS, 10, 1);

        int casterSeq = AbilityUtil.getSeqWithArt(entity, this);
        ServerLevel serverLevel = (ServerLevel) level;

        boolean authority = casterSeq <= 0;
        double radius = authority ? 100 : 50* multiplier(entity);
        boolean wrath = WrathPassiveAbility.active(entity);
        if (wrath) RageHandler.spend(entity, 100);
        AbilityUtil.getNearbyEntities(entity, (ServerLevel) level, startPos, radius).forEach(e -> {
            boolean purified = ThunderGod.doubled(e, true);
            float share = (purified ? damage * 2 : damage) / ThunderGod.ROAR_TYPES.size();
            for (ResourceKey<DamageType> type : ThunderGod.ROAR_TYPES) {
                e.hurt(ModDamageTypes.source(level, type, entity), type != ModDamageTypes.MIND_BASED && type != ModDamageTypes.AWE ? share : share * FearResistanceAbility.factor(e));
                e.invulnerableTime = 0;
            }
            panic(serverLevel, e);
            if (wrath) {
                EffectManager.playEffect(EffectIds.LIGHTNING_DISCHARGE, e.getX(), e.getY(), e.getZ(), serverLevel, EffectParams.ofParams(e.getBbHeight()));
                LightningAbility.pillar(serverLevel, e.position());
                AbilityUtil.sealAllTargetAbilities(entity, e, "roar_of_the_thunder_god", WRATH_SEAL_TICKS);
            }

            Vec3 knockBack = new Vec3(e.position().subtract(startPos).normalize().x, .75, e.position().subtract(startPos).normalize().z).normalize().scale(2.75);
            e.setDeltaMovement(authority ? Vec3.ZERO : knockBack);
            e.hurtMarked = true;
            if (authority) {
                e.hurt(ModDamageTypes.source(level, ModDamageTypes.AWE, entity), damage / 4);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, AWE_STUN_TICKS, 9, false, true, true));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, AWE_STUN_TICKS, 4, false, true, true));
                e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, AWE_STUN_TICKS, 4, false, true, true));
                AbilityUtil.sealAllTargetAbilities(entity, e, "tyrant_authority", AWE_STUN_TICKS);
            }

            //unsure if Darkness beyonders should be immuine to horror
            //int targetSeq = BeyonderData.getSequence(e);
            //if ("darkness".equals(targetPathway) && targetSeq <= 3) return;
            Location targetLoc = new Location(e.position(), serverLevel);
            if (InteractionHandler.isInteractionPossible(targetLoc, "purification", casterSeq)) return;
            e.addEffect(FearResistanceAbility.weaken(e, new MobEffectInstance(MobEffects.DARKNESS, HORROR_DURATION_TICKS, 5, false, true, true)));
            e.addEffect(FearResistanceAbility.weaken(e, new MobEffectInstance(MobEffects.BLINDNESS, HORROR_DURATION_TICKS, 4, false, true, true)));
            e.addEffect(FearResistanceAbility.weaken(e, new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, HORROR_DURATION_TICKS, 4, false, true, true)));
            e.addEffect(FearResistanceAbility.weaken(e, new MobEffectInstance(MobEffects.CONFUSION, HORROR_DURATION_TICKS, 0, false, true, true)));
            e.addEffect(FearResistanceAbility.weaken(e, new MobEffectInstance(MobEffects.WEAKNESS, HORROR_DURATION_TICKS, purified ? 4 : 1, false, true, true)));

            SanityComponent sanity = e.getData(ModAttachments.SANITY_COMPONENT);
            sanity.decreaseSanityWithSequenceDifference((purified ? 0.3f : 0.15f) * multiplier(entity) * FearResistanceAbility.factor(e), e, casterSeq, BeyonderData.getSequence(e));
        });

        EffectManager.playEffect(EffectIds.THUNDER_EXPLOSION, startPos.x, startPos.y + .5, startPos.z, (ServerLevel) level, entity);

//        for(int y = 0; y < 3; y++) {
//            for (int i = 3; i < 27; i+=2) {
//                AbilityUtil.getBlocksInCircleOutline((ServerLevel) level, startPos.subtract(0, 1 - y, 0), i).forEach(b -> {
//                    spawnFallingBlocks(level, startPos, b, griefing);
//                });
//            }
//        }
    }

    private void panic(ServerLevel level, LivingEntity target) {
        if (target instanceof Mob mob) mob.getNavigation().stop();
        Vec3[] heading = {Vec3.ZERO};
        int[] tick = {0};
        ServerScheduler.scheduleForDuration(0, 2, FearResistanceAbility.duration(target, PANIC_TICKS), () -> {
            if (!target.isAlive()) return;
            if (tick[0] % PANIC_TURN == 0) {
                double angle = target.getRandom().nextDouble() * Math.PI * 2;
                heading[0] = new Vec3(Math.cos(angle), 0, Math.sin(angle)).scale(PANIC_SPEED);
            }
            tick[0] += 2;
            if (target instanceof Mob mob) mob.getNavigation().stop();
            target.setDeltaMovement(heading[0].x, target.getDeltaMovement().y, heading[0].z);
            target.hurtMarked = true;
        }, level);
    }

    private void spawnFallingBlocks(Level level, Vec3 startPos, BlockPos b, boolean griefing) {
        BlockState state = level.getBlockState(b);
        BlockState above = level.getBlockState(b.above());
        if(state.getCollisionShape(level, b).isEmpty() || !above.getCollisionShape(level, b.above()).isEmpty())
            return;

        Vec3 vectorFromCenter = new Vec3(b.getX() + 0.5 - startPos.x, 0, b.getZ() + 0.5 - startPos.z).normalize();
        Vec3 movement = (new Vec3(vectorFromCenter.x, 1, vectorFromCenter.z)).normalize().scale(.75);

//        FallingBlockEntity block = FallingBlockEntity.fall(level, b.above(), state);
//        block.setDeltaMovement(movement);
//        if(!griefing || state.getDestroySpeed(level, b) < 0)
//            block.disableDrop();
//        else {
//            level.setBlockAndUpdate(b, Blocks.AIR.defaultBlockState());
//        }
//        block.hurtMarked = true;
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.worthy(entity, 40);
    }
}
