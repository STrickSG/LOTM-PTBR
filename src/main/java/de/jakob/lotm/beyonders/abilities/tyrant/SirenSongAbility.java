package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.sound.ModSounds;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.AbilitySelectionPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.*;

public class SirenSongAbility extends SelectableAbility {
    private static final int TOTAL_SUB_ABILITIES = 3;
    public SirenSongAbility(String id) {
        super(id, 45);
        optimalDistance = 12.0f;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(20, 23, 25, 33, 35, 45));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(6500f, 3250f, 2000f, 1000f, 800f, 600f));

        baseDamage = 3.5f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 5));
    }

    @Override
    public float getSpiritualityCost() {
        return 180;
    }

    @Override
    public String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.siren_song.death_melody",
                "ability.lotmcraft.siren_song.strengthening_melody",
                "ability.lotmcraft.siren_song.dazing_song",
                "ability.lotmcraft.siren_song.sound_of_horror"};
    }
    @Override
    public void nextAbility(LivingEntity entity) {
        cycleToUnlocked(entity);
    }
    private void cycleToUnlocked(LivingEntity entity) {
        int length = getAllAbilityNames().length;
        if (length == 0) return;

        int selected = selectedAbilities.getOrDefault(entity.getUUID(), 0);
        for (int i = 0; i < length; i++) {
            selected = Math.floorMod(selected + 1, length);
            if (isSubAbilityUnlocked(entity, selected)) break;
        }
        selectedAbilities.put(entity.getUUID(), selected);
        PacketHandler.sendToServer(new AbilitySelectionPacket(getId(), selected));
    }
    public boolean isSubAbilityUnlocked(LivingEntity entity, int index) {
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        if (index == 3) return seq <= 2;
        if (seq <= 4) return true;
        if (seq == 5) return index != 0 && index == getSeq5SubAbility(entity);
        return false;
    }
    private static int getSeq5SubAbility(LivingEntity entity) {
        return 1 + Math.floorMod(entity.getUUID().hashCode(), TOTAL_SUB_ABILITIES - 1);
    }
    @Override
    public void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if(level.isClientSide)
            return;
        if(!isSubAbilityUnlocked(entity, abilityIndex))
            return;

        switch (abilityIndex) {
            case 0 -> deathMelody((ServerLevel) level, entity);
            case 1 -> buffSong((ServerLevel) level, entity);
            case 2 -> dazingSong((ServerLevel) level, entity);
            case 3 -> soundOfHorror((ServerLevel) level, entity);
        }
    }

    private void soundOfHorror(ServerLevel level, LivingEntity entity) {
        int duration = (int) (20 * 15 * multiplier(entity));
        Location supplier = new Location(entity.getEyePosition().add(0, .1, 0), level);
        ParticleUtil.createExpandingParticleSpirals((ParticleOptions) ModParticles.BLACK_NOTE.get(), supplier, 1.0, 14.0, 3.0, .4, 5.0, duration, 30, 6);

        level.playSound(null, BlockPos.containing(entity.position()), ModSounds.DEATH_MELODY.get(), SoundSource.BLOCKS, 1.5f, 0.55f);

        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);
        Map<UUID, Integer> heard = new HashMap<>();

        final UUID[] posTrackerHolder = new UUID[1];
        posTrackerHolder[0] = ServerScheduler.scheduleForDuration(0,  2, duration, () -> {
            supplier.setPosition(entity.getEyePosition().add(0, .1, 0));
            supplier.setLevel(entity.level());
        }, level);
        final UUID[] effectHolder = new UUID[1];
        effectHolder[0] = ServerScheduler.scheduleForDuration(0,  20, duration, () -> {
            if(InteractionHandler.isInteractionPossible(new Location(entity.position(), entity.level()), "explosion", entitySeq)) {
                if(posTrackerHolder[0] != null) ServerScheduler.cancel(posTrackerHolder[0]);
                if(effectHolder[0] != null) ServerScheduler.cancel(effectHolder[0]);
                return;
            }

            ServerLevel current = (ServerLevel) entity.level();
            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, current, entity.position(), 30)) {
                if (AllyUtil.areAllies(entity, target)) continue;
                int stacks = heard.merge(target.getUUID(), 1, Integer::sum);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, Math.min(stacks / 2, 3), false, true, true));
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, Math.min(stacks / 2, 3), false, true, true));
                if (stacks >= 3) {
                    target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0, false, true, true));
                    target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 30, 1, false, true, true));
                }
                if (stacks >= 5) {
                    target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40, 0, false, true, true));
                    target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, true, true));
                }
                if (stacks >= 7) {
                    AbilityUtil.sealAllTargetAbilities(entity, target, "sound_of_horror", 30);
                }
                if (stacks >= 9) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 9, false, true, true));
                    target.setDeltaMovement(0, Math.min(0, target.getDeltaMovement().y), 0);
                    target.hurtMarked = true;
                }
                current.sendParticles(ModParticles.BLACK_NOTE.get(), target.getX(), target.getEyeY() + 0.4, target.getZ(), Math.min(stacks, 8), 0.4, 0.3, 0.4, 0);
            }
        }, level);
    }

    private void dazingSong(ServerLevel level, LivingEntity entity) {
        Location supplier = new Location(entity.getEyePosition().add(0, .1, 0), level);
        ParticleUtil.createExpandingParticleSpirals((ParticleOptions) ParticleTypes.NOTE, supplier, 1.0, 10.0, 2.0, .5, 5.0, (int) (20 * 20* multiplier(entity)), 20, 5);

        level.playSound(null, BlockPos.containing(entity.position()), ModSounds.DAZING_SONG.get(), SoundSource.BLOCKS, 1, 1);

        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);

        final UUID[] posTrackerHolder = new UUID[1];
        posTrackerHolder[0] = ServerScheduler.scheduleForDuration(0,  2, (int) (20 * 20* multiplier(entity)), () -> {
            if(entity.level().isClientSide)
                return;
            supplier.setPosition(entity.position());
            supplier.setLevel(entity.level());
        }, level);
        final UUID[] effectHolder = new UUID[1];
        effectHolder[0] = ServerScheduler.scheduleForDuration(0,  18, (int) (20 * 20* multiplier(entity)), () -> {
            if(entity.level().isClientSide)
                return;

            if(InteractionHandler.isInteractionPossible(new Location(entity.position(), entity.level()), "explosion", entitySeq)) {
                if(posTrackerHolder[0] != null) ServerScheduler.cancel(posTrackerHolder[0]);
                if(effectHolder[0] != null) ServerScheduler.cancel(effectHolder[0]);
                return;
            }

            AbilityUtil.addPotionEffectToNearbyEntities((ServerLevel) entity.level(), entity, 25, entity.position(), new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 3, false, false, false), new MobEffectInstance(MobEffects.WEAKNESS, 20, 3, false, false, false), new MobEffectInstance(MobEffects.BLINDNESS, 20, 3, false, false, false));
        }, level);
    }

    private void buffSong(ServerLevel level, LivingEntity entity) {
        Location loc = new Location(entity.getEyePosition().add(0, .1, 0), level);
        ParticleUtil.createParticleSpirals((ParticleOptions) ModParticles.GOLDEN_NOTE.get(), loc, 3.0, 3.0, 4, .35, 5, (int) (20 * 20* multiplier(entity)), 15, 8);

        BeyonderData.addModifier(entity, "buff_song", 1.5);

        level.playSound(null, BlockPos.containing(entity.position()), ModSounds.SONG_OF_COURAGE.get(), SoundSource.BLOCKS, 1, 1);

        MobEffectInstance strength = entity.getEffect(MobEffects.DAMAGE_BOOST);
        MobEffectInstance speed = entity.getEffect(MobEffects.MOVEMENT_SPEED);

        int strengthLevel = strength == null ? 1 : strength.getAmplifier() + 1;
        int speedLevel = speed == null ? 1 : speed.getAmplifier() + 1;

        entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 20, strengthLevel, false, false, false));
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 20, speedLevel, false, false, false));

        ServerScheduler.scheduleForDuration(0,  2, 20 * 20, () -> {
            if(entity.level().isClientSide)
                return;
            loc.setPosition(entity.position());
            loc.setLevel(entity.level());

//            if(entity instanceof ServerPlayer playerEntity) {
//                var nearby = AbilityUtil.getNearbyEntities(playerEntity, (ServerLevel) playerEntity.level(), playerEntity.position(), 20);
//
//                for (var obj : nearby) {
//                    if(!(obj instanceof ServerPlayer target)) continue;
//
//                    if(BeyonderData.getSequence(target) == 6 && BeyonderData.getPathway(target).equals("fool")){
//                        Seq5.affected.add(target.getUUID());
//                        buff.add(target.getUUID());
//                    }
//                }
//            }

        }, level);
        ServerScheduler.scheduleDelayed(20 * 20, () -> {
            BeyonderData.removeModifier(entity, "buff_song");

//            for(var obj : buff){
//                Seq5.affected.remove(obj);
//            }
        });
    }

    private void deathMelody(ServerLevel level, LivingEntity entity) {
        Location supplier = new Location(entity.position(), level);
        ParticleUtil.createExpandingParticleSpirals((ParticleOptions) ModParticles.BLACK_NOTE.get(), supplier, 1, 11, 4, .35, 5, (int) (20 * 20* multiplier(entity)), 40, 10);

        level.playSound(null, BlockPos.containing(entity.position()), ModSounds.DEATH_MELODY.get(), SoundSource.BLOCKS, 1, 1);

        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);
        float damage = baseDamage;

        final UUID[] posTrackerHolder = new UUID[1];
        posTrackerHolder[0] = ServerScheduler.scheduleForDuration(0,  2, (int) (20 * 8* multiplier(entity)), () -> {
            if(entity.level().isClientSide)
                return;
            supplier.setPosition(entity.position());
            supplier.setLevel(entity.level());
        }, level);
        final UUID[] effectHolder = new UUID[1];
        effectHolder[0] = ServerScheduler.scheduleForDuration(0,  18, (int) (20 * 8* multiplier(entity)), () -> {
            if(entity.level().isClientSide)
                return;

            if(InteractionHandler.isInteractionPossible(new Location(entity.position(), entity.level()), "explosion", entitySeq)) {
                if(posTrackerHolder[0] != null) ServerScheduler.cancel(posTrackerHolder[0]);
                if(effectHolder[0] != null) ServerScheduler.cancel(effectHolder[0]);
                return;
            }

            if(entitySeq > 1) {
                AbilityUtil.damageNearbyEntities((ServerLevel) entity.level(), entity, 25, ModDamageTypes.AWE, damage, entity.position(), true, false, true, 0);
            }
            else{
                AbilityUtil.damageNearbyEntities((ServerLevel) entity.level(), entity, 25, ModDamageTypes.AWE, damage/2, entity.position(), true, false, true, 0);
                AbilityUtil.damageNearbyEntities((ServerLevel) entity.level(), entity, 25, ModDamageTypes.INFORMATION_DESTRUCTION, damage/2, entity.position(), true, false, true, 0);

            }
            }, level);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.within(entity, 25)) return -1;
        boolean death = isSubAbilityUnlocked(entity, 0), buff = isSubAbilityUnlocked(entity, 1), daze = isSubAbilityUnlocked(entity, 2);
        if (isSubAbilityUnlocked(entity, 3) && NPCAI.chance(entity, 0.35f)) return 3;
        if (buff && !entity.hasEffect(MobEffects.DAMAGE_BOOST) && NPCAI.chance(entity, 0.4f)) return 1;
        if (death && daze) return NPCAI.chance(entity, 0.5f) ? 0 : 2;
        if (death) return 0;
        if (daze) return 2;
        return buff && !entity.hasEffect(MobEffects.DAMAGE_BOOST) ? 1 : -1;
    }
}
