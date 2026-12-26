package de.jakob.lotm.beyonders.abilities.red_priest;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.FxHandler;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.damage.Destruction;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.FireRavenEntity;
import de.jakob.lotm.entity.custom.projectiles.FlamingSpearProjectileEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.PlayPhotonBlockEffectPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PriestFlameVariants;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.VectorUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

public class PyrokinesisAbility extends SelectableAbility {

    public PyrokinesisAbility(String id) {
        super(id, 1.25f, "burning");
        optimalDistance = 10.0f;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 1, 2, 2, 3, 3));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(2400f, 800f, 600f, 400f, 310f, 150f, 96f, 62f));

        baseDamage = 23f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(
                "red_priest", 7
        ));
    }

    @Override
    protected float getSpiritualityCost() {
        return 30;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.pyrokinesis.flame_wave",
                "ability.lotmcraft.pyrokinesis.wall_of_fire",
                "ability.lotmcraft.pyrokinesis.fire_ravens",
                "ability.lotmcraft.pyrokinesis.flaming_spear",
                "ability.lotmcraft.pyrokinesis.meteor_shower"
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        String[] all = getAllAbilityNames();
        return sequence <= METEOR_SEQUENCE ? all : java.util.Arrays.copyOf(all, all.length - 1);
    }

    private static final int METEOR_SEQUENCE = 2;
    private static final int METEOR_COOLDOWN = 20 * 12;

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        switch(abilityIndex) {
            case 0 -> flameWave(level, entity);
            case 1 -> wallOfFire(level, entity);
            case 2 -> fireRavens(level, entity);
            case 3 -> flamingSpear(level, entity);
            case 4 -> meteorShower(level, entity);
        }
    }

    private void flamingSpear(Level level, LivingEntity entity) {
        if(level.isClientSide || !(entity instanceof ServerPlayer player))
            return;

        Vec3 startPos = VectorUtil.getRelativePosition(entity.getEyePosition().add(entity.getLookAngle().normalize()), entity.getLookAngle().normalize(), 0, random.nextDouble(1, 2.85f), random.nextDouble(-.1, .6));
        Vec3 direction = AbilityUtil.getTargetLocation(entity, AbilityUtil.PROJECTILE_AIM_DISTANCE, 1.4f).subtract(startPos).normalize();

        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.BLAZE_SHOOT, entity.getSoundSource(), 1.0f, 1.0f);
        boolean ride = player.isShiftKeyDown() && BeyonderData.getSequence(entity) <= 5;
        if(player.isPassenger()) ride = false;
        FlamingSpearProjectileEntity spear = new FlamingSpearProjectileEntity(level, entity, baseDamage * 0.6f, BeyonderData.isGriefingEnabled(entity), 2.0f, ride);
        spear.setPos(startPos.x, startPos.y, startPos.z); // Set initial position
        spear.setVariant(PriestFlameVariants.byId(BeyonderData.getSequence(entity)));
        spear.shoot(direction.x, direction.y, direction.z, 3, 0);
        level.addFreshEntity(spear);
        if(player.isShiftKeyDown() && BeyonderData.getSequence(entity) <= 6) {
            if(player.getVehicle() instanceof FlamingSpearProjectileEntity) return;
            spear.setRide(true);
            player.startRiding(spear, true);
        }
    }

    private void fireRavens(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);
        float damage = baseDamage * 0.75f / Math.clamp(8 - entitySeq, 1, 3);

        level.playSound(null, entity.blockPosition(), SoundEvents.BLAZE_SHOOT, entity.getSoundSource(), 1.0f, 0.6f);
        level.playSound(null, entity.blockPosition(), SoundEvents.PHANTOM_FLAP, entity.getSoundSource(), 1.5f, 0.8f);

        for(int i = 0; i < 8 - entitySeq; i++) {
            Vec3 startPos = VectorUtil.getRelativePosition(entity.getEyePosition().add(entity.getLookAngle().normalize()), entity.getLookAngle().normalize(), random.nextDouble(.5, 11f), random.nextDouble(-10.5, 10.5), random.nextDouble(.1, 9));

            LivingEntity target = AbilityUtil.getTargetEntity(entity, baseDistance, 1.4f);
            FireRavenEntity fireRaven;

            if(target == null) {
                Vec3 targetPos = AbilityUtil.getTargetLocation(entity, baseDistance, 1.4f);
                fireRaven = new FireRavenEntity(level, targetPos, entity, damage, BeyonderData.isGriefingEnabled(entity));
            }
            else {
                fireRaven = new FireRavenEntity(level, target, entity, damage, BeyonderData.isGriefingEnabled(entity));
            }

            fireRaven.setInvulnerable(true);

            fireRaven.setPos(startPos);
            level.addFreshEntity(fireRaven);
        }
    }

    private void wallOfFire(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        Vec3 targetPos = AbilityUtil.getTargetLocation(entity, 10, 1.4f);

        Vec3 lookAngle = new Vec3(entity.getLookAngle().x, 0, entity.getLookAngle().z).normalize();
        Vec3 perpendicular = VectorUtil.getPerpendicularVector(lookAngle).normalize();

        Vec3 flamePos = targetPos.add(0, 1, 0);
        BlockPos blockPos = BlockPos.containing(flamePos);

        double offsetX = flamePos.x - (blockPos.getX() + 0.5);
        double offsetY = flamePos.y - (blockPos.getY() + 0.5) + .6;
        double offsetZ = flamePos.z - (blockPos.getZ() + 0.5);

        Quaternionf rotation = new Quaternionf().rotateTo(
                new Vector3f(0, 0, 1),
                new Vector3f((float) lookAngle.x, (float) lookAngle.y, (float) lookAngle.z)
        );

        String variant = PriestFlameVariants.byId(AbilityUtil.getSeqWithArt(entity, this)).name().toLowerCase(java.util.Locale.ROOT);
        Quaternionf wallRotation = FxHandler.yawTowards(lookAngle);
        java.util.UUID wallFx = FxHandler.playCancellable((ServerLevel) level, "flame_wall_" + variant, targetPos, 1.0, wallRotation);
        level.playSound(null, targetPos.x, targetPos.y, targetPos.z, SoundEvents.FIRECHARGE_USE, entity.getSoundSource(), 2.0f, 0.5f);

        float damage = baseDamage * 0.6f / 8;

        ServerScheduler.scheduleForDuration(0, 1, 20 * 20, () -> {
            if(random.nextInt(10) == 0)
                level.playSound(null, targetPos.x, targetPos.y, targetPos.z, SoundEvents.BLAZE_SHOOT, entity.getSoundSource(), 1.0f, 1.0f);

            for(int i = -1; i < 6; i++) {
                for(int j = -7; j < 8; j++) {
                    Vec3 pos = targetPos.add(perpendicular.scale(j)).add(0, i, 0);

                    Destruction.run(() -> AbilityUtil.damageNearbyEntities((ServerLevel) level, entity, 1f, ModDamageTypes.FIRE ,damage, pos, true, false));

                    for(LivingEntity target : AbilityUtil.getNearbyEntities(entity, (ServerLevel) level, pos, 1f)) {
                        Vec3 knockback = target.position().subtract(pos).normalize().add(0, .2, 0).scale(0.8f);
                        target.setDeltaMovement(knockback);
                    }
                }
            }
        }, () -> {
            FxHandler.cancel((ServerLevel) level, wallFx);
            FxHandler.play((ServerLevel) level, "flame_wall_end_" + variant, targetPos, 1.0, wallRotation);
        }, (ServerLevel) level, () -> AbilityUtil.getTimeInArea(entity, new de.jakob.lotm.util.data.Location(targetPos, level)));
    }

    private void meteorShower(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        if (seq > METEOR_SEQUENCE) return;

        float extraCost = switch (seq) {
            case 2 -> 1400f;
            case 1 -> 2400f;
            default -> 4000f;
        };
        if (entity instanceof net.minecraft.world.entity.player.Player player && !player.hasInfiniteMaterials()) {
            if (BeyonderData.getSpirituality(player) < extraCost) {
                AbilityUtil.sendActionBar(player, net.minecraft.network.chat.Component.translatable("ability.lotmcraft.pyrokinesis.meteor_no_spirituality").withColor(0xFFff124d));
                return;
            }
            BeyonderData.reduceSpirituality(player, extraCost);
        }
        entity.getData(de.jakob.lotm.attachments.ModAttachments.COOLDOWN_COMPONENT).setCooldown(getId(), METEOR_COOLDOWN);
        de.jakob.lotm.attachments.AbilityCooldownComponent.syncToClient(entity);

        Vec3 targetPos = AbilityUtil.getTargetLocation(entity, 80, 1.5f);
        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        float damage = baseDamage * (seq <= 0 ? 0.4f : (seq == 1 ? 0.29f : 0.23f));
        float[] rgb = meteorColor(PriestFlameVariants.byId(seq));
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), net.minecraft.sounds.SoundSource.BLOCKS, 3f, 0.6f);

        for (int i = 0; i < 8; i++) {
            ServerScheduler.scheduleDelayed(i * 15, () -> {
                double ox = (random.nextDouble() - 0.5) * 14;
                double oz = (random.nextDouble() - 0.5) * 14;
                de.jakob.lotm.entity.custom.ability_entities.MeteorEntity meteor = new de.jakob.lotm.entity.custom.ability_entities.MeteorEntity(
                        serverLevel, 1.6f, damage, 2.5f, entity, griefing, 16f, 10f);
                meteor.setColor(rgb[0], rgb[1], rgb[2]);
                meteor.setCustomColor(true);
                meteor.setAbyssImpact(false);
                meteor.setPosition(targetPos.add(ox, 0, oz));
                serverLevel.addFreshEntity(meteor);
            }, serverLevel);
        }
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent(
                serverLevel, targetPos, entity, this, new String[]{"explosion", "burning"}, 12, 20 * 10));
    }

    private static float[] meteorColor(PriestFlameVariants variant) {
        return switch (variant) {
            case WHITISH_RED -> new float[]{1.0f, 0.62f, 0.5f};
            case WHITE -> new float[]{1.0f, 0.97f, 0.9f};
            case WHITISH_BLUE -> new float[]{0.7f, 0.85f, 1.0f};
            case AZURE -> new float[]{0.25f, 0.6f, 1.0f};
            case AZURE_VIOLENT -> new float[]{0.45f, 0.38f, 1.0f};
            case VIOLENT -> new float[]{0.62f, 0.22f, 1.0f};
            case DARK -> new float[]{0.3f, 0.06f, 0.4f};
            default -> new float[]{1.0f, 0.32f, 0.08f};
        };
    }

    //TODO: PLace flame blocks on griefing
    private void flameWave(Level level, LivingEntity entity) {
        if (level.isClientSide)
            return;

        Vec3 startPos = entity.getEyePosition().add(0, .5, 0);

        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.BLAZE_SHOOT, entity.getSoundSource(), 1.0f, 1.0f);

        float damage = baseDamage * 0.6f;

        ServerScheduler.scheduleDelayed(18, () -> {
            Destruction.run(() -> AbilityUtil.damageNearbyEntities((ServerLevel) level, entity, 5.5, ModDamageTypes.FIRE, damage / 2, entity.position().add(0, .2, 0), true, false));
            Destruction.run(() -> AbilityUtil.damageNearbyEntities((ServerLevel) level, entity, 5.5, ModDamageTypes.SOUL_FIRE, damage / 2, entity.position().add(0, .2, 0), true, false));
        });

        String path = switch(PriestFlameVariants.byId(BeyonderData.getSequence(entity))) {
            case WHITE -> "flame_wave_white";
            case WHITISH_BLUE, AZURE -> "flame_wave_blue";
            case VIOLENT, AZURE_VIOLENT, DARK -> "flame_wave_purple";
            default -> "flame_wave_red";
        };

        Vec3 pos = entity.position();
        BlockPos blockPos = BlockPos.containing(pos);

        double offsetX = pos.x - (blockPos.getX() + 0.5);
        double offsetY = .3;
        double offsetZ = pos.z - (blockPos.getZ() + 0.5);

        PacketHandler.sendToNearbyPlayers(
                new PlayPhotonBlockEffectPacket(path, blockPos, offsetX, offsetY, offsetZ, 1, null, -1, false, true, null),
                (ServerLevel) level, pos, 128
        );
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.attack(entity, 30)) return -1;
        if (NPCAI.within(entity, 6) && NPCAI.chance(entity, 0.5f) && npcHasSub(entity, 1)) return 1;
        return npcPick(entity, 0, 2, 3);
    }
}
