package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.sound.ModSounds;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.AbilitySelectionPacket;
import net.minecraft.core.BlockPos;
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
                "ability.lotmcraft.siren_song.dazing_song"};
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
        if (seq <= 4) return true;
        if (seq == 5) return index == getSeq5SubAbility(entity);
        return false;
    }
    private static int getSeq5SubAbility(LivingEntity entity) {
        return Math.floorMod(entity.getUUID().hashCode(), TOTAL_SUB_ABILITIES);
    }
    @Override
    public void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if(level.isClientSide)
            return;

        switch (abilityIndex) {
            case 0 -> deathMelody((ServerLevel) level, entity);
            case 1 -> buffSong((ServerLevel) level, entity);
            case 2 -> dazingSong((ServerLevel) level, entity);
        }
    }

    private void dazingSong(ServerLevel level, LivingEntity entity) {
        int dazeDuration = (int) (20 * 20 * multiplier(entity));
        UUID dazeFx = playSong(level, entity, "siren_dazing_song", dazeDuration);

        level.playSound(null, BlockPos.containing(entity.position()), ModSounds.DAZING_SONG.get(), SoundSource.BLOCKS, 1, 1);

        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);

        final UUID[] effectHolder = new UUID[1];
        effectHolder[0] = ServerScheduler.scheduleForDuration(0,  18, dazeDuration, () -> {
            if(entity.level().isClientSide)
                return;

            if(InteractionHandler.isInteractionPossible(new Location(entity.position(), entity.level()), "explosion", entitySeq)) {
                if(effectHolder[0] != null) ServerScheduler.cancel(effectHolder[0]);
                FxHandler.cancelOnEntity(level, dazeFx);
                return;
            }

            AbilityUtil.addPotionEffectToNearbyEntities((ServerLevel) entity.level(), entity, 25, entity.position(), new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 3, false, false, false), new MobEffectInstance(MobEffects.WEAKNESS, 20, 3, false, false, false), new MobEffectInstance(MobEffects.BLINDNESS, 20, 3, false, false, false));
        }, level);
    }

    private void buffSong(ServerLevel level, LivingEntity entity) {
        playSong(level, entity, "siren_courage", 20 * 20);

        BeyonderData.addModifier(entity, "buff_song", 1.5);

        level.playSound(null, BlockPos.containing(entity.position()), ModSounds.SONG_OF_COURAGE.get(), SoundSource.BLOCKS, 1, 1);

        MobEffectInstance strength = entity.getEffect(MobEffects.DAMAGE_BOOST);
        MobEffectInstance speed = entity.getEffect(MobEffects.MOVEMENT_SPEED);

        int strengthLevel = strength == null ? 1 : strength.getAmplifier() + 1;
        int speedLevel = speed == null ? 1 : speed.getAmplifier() + 1;

        entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 20, strengthLevel, false, false, false));
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 20, speedLevel, false, false, false));

        /*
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
        */
        ServerScheduler.scheduleDelayed(20 * 20, () -> {
            BeyonderData.removeModifier(entity, "buff_song");

//            for(var obj : buff){
//                Seq5.affected.remove(obj);
//            }
        });
    }

    private void deathMelody(ServerLevel level, LivingEntity entity) {
        int deathDuration = (int) (20 * 8 * multiplier(entity));
        UUID deathFx = playSong(level, entity, "siren_death_melody", deathDuration);

        level.playSound(null, BlockPos.containing(entity.position()), ModSounds.DEATH_MELODY.get(), SoundSource.BLOCKS, 1, 1);

        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);
        float damage = baseDamage;

        final UUID[] effectHolder = new UUID[1];
        effectHolder[0] = ServerScheduler.scheduleForDuration(0,  18, deathDuration, () -> {
            if(entity.level().isClientSide)
                return;

            if(InteractionHandler.isInteractionPossible(new Location(entity.position(), entity.level()), "explosion", entitySeq)) {
                if(effectHolder[0] != null) ServerScheduler.cancel(effectHolder[0]);
                FxHandler.cancelOnEntity(level, deathFx);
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

    /** Starts a looping song effect on the singer and stops it when the song ends. */
    private static UUID playSong(ServerLevel level, LivingEntity entity, String fx, int duration) {
        UUID id = FxHandler.playAtFeet(level, fx, entity);
        ServerScheduler.scheduleDelayed(duration, () -> FxHandler.cancelOnEntity(level, id), level);
        return id;
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.within(entity, 25)) return -1;
        boolean death = isSubAbilityUnlocked(entity, 0), buff = isSubAbilityUnlocked(entity, 1), daze = isSubAbilityUnlocked(entity, 2);
        if (buff && !entity.hasEffect(MobEffects.DAMAGE_BOOST) && NPCAI.chance(entity, 0.4f)) return 1;
        if (death && daze) return NPCAI.chance(entity, 0.5f) ? 0 : 2;
        if (death) return 0;
        if (daze) return 2;
        return buff && !entity.hasEffect(MobEffects.DAMAGE_BOOST) ? 1 : -1;
    }
}
