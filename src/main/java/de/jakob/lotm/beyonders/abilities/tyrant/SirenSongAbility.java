package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.addons.compat.ObninskBelly;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.beyonders.abilities.demoness.CharmAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.CharmStacks;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.HorrorBonds;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.RageHandler;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.TyrantVoice;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.FearResistanceAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.WrathPassiveAbility;
import de.jakob.lotm.beyonders.artifacts.ArtifactInfluenceHandler;
import de.jakob.lotm.beyonders.artifacts.LivingArtifacts;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.sound.ModSounds;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class SirenSongAbility extends SelectableAbility {
    private static final double SOUND_OF_HORROR_RADIUS = 48;
    private static final int HORROR_TICKS = 20 * 120;
    private static final int HORROR_WEAKER_STUN = 20 * 20;
    private static final int HORROR_SEAL = 20 * 5;
    private static final int HORROR_EQUAL_STUN = 20 * 10;
    private static final long HORROR_ARTIFACT_MILLIS = 2 * 60 * 1000L;
    private static final long HORROR_LIVING_ARTIFACT_MILLIS = 3 * 60 * 1000L;
    private static final int CHARM_INTERVAL = 20 * 3;
    private static final double CHARM_RANGE = 20;
    private static final int CHARM_OPENING = 20 * 3;
    private static final int DEATH_OPENING = 20 * 5;
    private static final double ELEMENTS_RADIUS = 6;
    private static final float ELEMENTS_STORM_CHANCE = 0.5f;
    private static final double HORROR_RADIUS = 10;
    private static final double HORROR_GROWTH = 4;
    private static final float HORROR_SANITY = 0.004f;
    private static final double HYMN_RADIUS = 20;
    private static final double INCITE_RANGE = 16;
    private static final double DEATH_KNOCKBACK = 0.9;

    public SirenSongAbility(String id) {
        super(id, 45);
        optimalDistance = 12.0f;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(20, 23, 25, 33, 35, 45));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(6500f, 2670f, 1330f, 670f, 520f, 250f));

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
                "ability.lotmcraft.siren_song.sound_of_horror",
                "ability.lotmcraft.siren_song.song_of_charm",
                "ability.lotmcraft.siren_song.song_of_elements",
                "ability.lotmcraft.siren_song.melody_of_horror",
                "ability.lotmcraft.siren_song.dissonant_hymn"};
    }

    @Override
    public String[] getSequenceDependantAbilityNames(LivingEntity entity, int sequence) {
        String[] all = getAllAbilityNames();
        if (!(entity instanceof Player)) return all;
        List<String> shown = new ArrayList<>();
        for (int index = 0; index < all.length; index++) {
            if (isSubAbilityUnlocked(entity, sequence, index)) shown.add(all[index]);
        }
        return shown.toArray(new String[0]);
    }

    private int allIndex(LivingEntity entity, int shownIndex) {
        if (!(entity instanceof Player)) return shownIndex;
        String[] shown = getSequenceDependantAbilityNames(entity, listSequence(entity));
        return shownIndex >= 0 && shownIndex < shown.length ? Arrays.asList(getAllAbilityNames()).indexOf(shown[shownIndex]) : -1;
    }

    public boolean isSubAbilityUnlocked(LivingEntity entity, int index) {
        return isSubAbilityUnlocked(entity, AbilityUtil.getSeqWithArt(entity, this), index);
    }

    private boolean isSubAbilityUnlocked(LivingEntity entity, int seq, int index) {
        if (index == 3) return seq <= 2;
        if (seq <= 4) return true;
        if (seq != 5) return false;
        int voice = TyrantVoice.get(entity);
        if (voice == 1) return index == 1 || index == 4 || index == 5;
        if (voice == 2) return index == 0 || index == 6 || index == 7;
        return false;
    }

    @Override
    public void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if(level.isClientSide)
            return;
        abilityIndex = allIndex(entity, abilityIndex);
        if(abilityIndex < 0 || !isSubAbilityUnlocked(entity, abilityIndex))
            return;

        ObninskBelly.startDuet((ServerLevel) level, entity);

        switch (abilityIndex) {
            case 0 -> deathMelody((ServerLevel) level, entity);
            case 1 -> buffSong((ServerLevel) level, entity);
            case 2 -> dazingSong((ServerLevel) level, entity);
            case 3 -> soundOfHorror((ServerLevel) level, entity);
            case 4 -> charmSong((ServerLevel) level, entity);
            case 5 -> elementsSong((ServerLevel) level, entity);
            case 6 -> horrorMelody((ServerLevel) level, entity);
            case 7 -> dissonantHymn((ServerLevel) level, entity);
        }
    }

    private boolean interrupted(ServerLevel level, LivingEntity entity, int entitySeq, UUID[] holder, UUID fx) {
        if (!InteractionHandler.isInteractionPossible(new Location(entity.position(), entity.level()), "explosion", entitySeq)) return false;
        if (holder[0] != null) ServerScheduler.cancel(holder[0]);
        FxHandler.cancelOnEntity(level, fx);
        return true;
    }

    private double songRange(LivingEntity entity, double base) {
        double range = AbilityUtil.getSeqWithArt(entity, this) <= 2 ? base * 2 : base;
        return range * ObninskBelly.duetRange(entity);
    }

    /** Duração das músicas: o multiplicador de sempre, e 50% a mais cantando em dupla com um Hullback */
    private double songTime(LivingEntity entity) {
        return multiplier(entity) * ObninskBelly.duetTime(entity);
    }

    private void charmSong(ServerLevel level, LivingEntity entity) {
        int duration = (int) (20 * 20 * songTime(entity));
        UUID fx = playSong(level, entity, "siren_charm_song", duration);
        level.playSound(null, entity.blockPosition(), ModSounds.SONG_OF_COURAGE.get(), SoundSource.BLOCKS, 1, 1.4f);

        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);
        double range = songRange(entity, CHARM_RANGE);
        if (entitySeq <= 2) {
            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, entity.position(), range)) {
                if (AllyUtil.areAllies(entity, target)) continue;
                LightningAbility.stun(target, CHARM_OPENING);
                AbilityUtil.sealAllTargetAbilities(entity, target, "charm_song", CHARM_OPENING);
            }
        }

        final UUID[] holder = new UUID[1];
        holder[0] = ServerScheduler.scheduleForDuration(0, CHARM_INTERVAL, duration, () -> {
            if (interrupted(level, entity, entitySeq, holder, fx)) return;
            ServerLevel current = (ServerLevel) entity.level();
            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, current, entity.position(), range)) {
                if (AllyUtil.areAllies(entity, target)) continue;
                if (current.random.nextDouble() < AbilityUtil.getSequenceResistanceFactor(entitySeq, BeyonderData.getSequence(target))) continue;
                if (FearResistanceAbility.resists(target)) continue;
                if (CharmStacks.charm(entity, target, entitySeq, false, false) == CharmStacks.Result.CHARMED) CharmAbility.getCharmed().put(target.getUUID(), entity.getUUID());
                current.sendParticles(ParticleTypes.HEART, target.getX(), target.getEyeY() + 0.4, target.getZ(), 2, 0.3, 0.2, 0.3, 0);
            }
        }, level);
    }

    private void elementsSong(ServerLevel level, LivingEntity entity) {
        int duration = (int) (20 * 12 * songTime(entity));
        Vec3 center = AbilityUtil.getTargetLocation(entity, 20, 2);
        double elementsRadius = songRange(entity, ELEMENTS_RADIUS);
        UUID fx = playSong(level, entity, "siren_elements_song", duration);
        level.playSound(null, entity.blockPosition(), ModSounds.DAZING_SONG.get(), SoundSource.BLOCKS, 1, 0.8f);

        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);
        boolean storm = WrathPassiveAbility.active(entity) && random.nextFloat() < ELEMENTS_STORM_CHANCE;
        float damage = baseDamage;

        final UUID[] holder = new UUID[1];
        holder[0] = ServerScheduler.scheduleForDuration(0, 20, duration, () -> {
            if (interrupted(level, entity, entitySeq, holder, fx)) return;
            level.sendParticles(ParticleTypes.SPLASH, center.x, center.y + 0.5, center.z, 60, elementsRadius / 2, 0.8, elementsRadius / 2, 0.1);
            level.sendParticles(ParticleTypes.CLOUD, center.x, center.y + 1, center.z, 25, elementsRadius / 2, 1, elementsRadius / 2, 0.05);
            level.sendParticles(ParticleTypes.BUBBLE_POP, center.x, center.y + 0.5, center.z, 30, elementsRadius / 2, 1, elementsRadius / 2, 0.05);
            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, center, elementsRadius)) {
                if (!AbilityUtil.mayDamage(entity, target)) continue;
                WaterManipulationAbility.suffocate(level, entity, target);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 9, false, true, true));
                target.setDeltaMovement(0, Math.min(0, target.getDeltaMovement().y), 0);
                target.hurtMarked = true;
                if (storm) target.hurt(ModDamageTypes.source(level, ModDamageTypes.WIND, entity), damage);
            }
        }, level);
    }

    private void horrorMelody(ServerLevel level, LivingEntity entity) {
        int duration = (int) (20 * 15 * songTime(entity));
        UUID fx = playSong(level, entity, "siren_horror_melody", duration);
        level.playSound(null, entity.blockPosition(), ModSounds.DEATH_MELODY.get(), SoundSource.BLOCKS, 1, 0.7f);

        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);

        final UUID[] holder = new UUID[1];
        holder[0] = ServerScheduler.scheduleForDuration(0, 20, duration, () -> {
            if (interrupted(level, entity, entitySeq, holder, fx)) return;
            ServerLevel current = (ServerLevel) entity.level();
            double radius = songRange(entity, HORROR_RADIUS + (WrathPassiveAbility.active(entity) ? HORROR_GROWTH * RageHandler.reachedThresholds(entity) : 0));
            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, current, entity.position(), radius)) {
                if (AllyUtil.areAllies(entity, target)) continue;
                int targetSeq = BeyonderData.isBeyonder(target) ? BeyonderData.getSequence(target) : 10;
                if (targetSeq < entitySeq) continue;
                target.addEffect(FearResistanceAbility.weaken(target, new MobEffectInstance(ModEffects.FEAR, 40, 2, false, false, false)));
                target.getData(ModAttachments.SANITY_COMPONENT.get()).decreaseSanityWithSequenceDifference(HORROR_SANITY * FearResistanceAbility.factor(target), target, entitySeq, targetSeq);
                current.sendParticles(ModParticles.BLACK_NOTE.get(), target.getX(), target.getEyeY() + 0.4, target.getZ(), 2, 0.4, 0.3, 0.4, 0);
            }
        }, level);
    }

    private void dissonantHymn(ServerLevel level, LivingEntity entity) {
        int duration = (int) (20 * 20 * songTime(entity));
        UUID fx = playSong(level, entity, "siren_dissonant_hymn", duration);
        level.playSound(null, entity.blockPosition(), ModSounds.DEATH_MELODY.get(), SoundSource.BLOCKS, 1, 1.5f);

        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);

        final UUID[] holder = new UUID[1];
        holder[0] = ServerScheduler.scheduleForDuration(0, 20, duration, () -> {
            if (interrupted(level, entity, entitySeq, holder, fx)) return;
            ServerLevel current = (ServerLevel) entity.level();
            for (LivingEntity target : AbilityUtil.getNearbyEntities(null, current, entity.position(), songRange(entity, HYMN_RADIUS), false, true)) {
                target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 0, false, true, true));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 0, false, true, true));
                if (!(target instanceof Mob mob) || target == entity || AllyUtil.areAllies(entity, target)) continue;
                Mob closest = null;
                double best = INCITE_RANGE * INCITE_RANGE;
                for (Mob other : current.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(INCITE_RANGE))) {
                    if (other == mob || !other.isAlive()) continue;
                    double distance = other.distanceToSqr(mob);
                    if (distance < best) {
                        best = distance;
                        closest = other;
                    }
                }
                if (closest != null) mob.setTarget(closest);
                current.sendParticles(ParticleTypes.ANGRY_VILLAGER, mob.getX(), mob.getEyeY() + 0.4, mob.getZ(), 1, 0.2, 0.2, 0.2, 0);
            }
        }, level);
    }

    private void soundOfHorror(ServerLevel level, LivingEntity entity) {
        Location supplier = new Location(entity.getEyePosition().add(0, .1, 0), level);
        ParticleUtil.createExpandingParticleSpirals((ParticleOptions) ModParticles.BLACK_NOTE.get(), supplier, 1.0, SOUND_OF_HORROR_RADIUS, 3.0, .4, 5.0, 60, 30, 6);

        level.playSound(null, BlockPos.containing(entity.position()), ModSounds.DEATH_MELODY.get(), SoundSource.BLOCKS, 3f, 0.45f);

        if (InteractionHandler.isInteractionPossible(new Location(entity.position(), level), "explosion", AbilityUtil.getSeqWithArt(entity, this))) return;

        int casterSeq = AbilityUtil.getSeqWithArt(entity, this);
        Vec3 center = entity.position();
        for (Player player : level.players()) {
            if (player.distanceToSqr(center) > SOUND_OF_HORROR_RADIUS * SOUND_OF_HORROR_RADIUS) continue;
            Inventory inventory = player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) calmArtifact(inventory.getItem(i));
        }
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(center, center).inflate(SOUND_OF_HORROR_RADIUS))) {
            calmArtifact(item.getItem());
        }

        for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, center, SOUND_OF_HORROR_RADIUS)) {
            if (AllyUtil.areAllies(entity, target)) continue;
            int difference = BeyonderData.getSequence(target) - casterSeq;
            if (difference >= 2) {
                int ticks = FearResistanceAbility.duration(target, HORROR_TICKS);
                if (target instanceof Player) HorrorBonds.bind(entity, target, ticks);
                else if (target instanceof Mob mob) {
                    if (SubordinateUtils.isSubordinate(mob) && !SubordinateUtils.isSubordinateOf(mob, entity.getUUID())) HorrorBonds.freeze(mob, ticks);
                    else HorrorBonds.subjugate(mob, entity, ticks);
                }
            } else if (difference == 1) {
                LightningAbility.stun(target, FearResistanceAbility.duration(target, HORROR_WEAKER_STUN));
                AbilityUtil.sealAllTargetAbilities(entity, target, "sound_of_horror", FearResistanceAbility.duration(target, HORROR_SEAL));
            } else if (difference == 0) {
                LightningAbility.stun(target, FearResistanceAbility.duration(target, HORROR_EQUAL_STUN));
            } else continue;
            level.sendParticles(ModParticles.BLACK_NOTE.get(), target.getX(), target.getEyeY() + 0.4, target.getZ(), 8, 0.4, 0.3, 0.4, 0);
        }
    }

    private static void calmArtifact(ItemStack stack) {
        if (!ArtifactInfluenceHandler.isArtifact(stack)) return;
        HorrorBonds.calm(stack, LivingArtifacts.isLiving(stack) ? HORROR_LIVING_ARTIFACT_MILLIS : HORROR_ARTIFACT_MILLIS);
    }

    private void dazingSong(ServerLevel level, LivingEntity entity) {
        int dazeDuration = (int) (20 * 20 * songTime(entity));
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

            AbilityUtil.addPotionEffectToNearbyEntities((ServerLevel) entity.level(), entity, songRange(entity, 25), entity.position(), new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 3, false, false, false), new MobEffectInstance(MobEffects.WEAKNESS, 20, 3, false, false, false), new MobEffectInstance(MobEffects.BLINDNESS, 20, 3, false, false, false));
        }, level);
    }

    private void buffSong(ServerLevel level, LivingEntity entity) {
        playSong(level, entity, "siren_courage", 20 * 20);

        // cantando em dupla com o Hullback: quem está nas costas dele também se fortalece
        if (ObninskBelly.inDuet(entity)) {
            int crewTicks = (int) (20 * 20 * ObninskBelly.duetTime(entity));
            for (Player sailor : ObninskBelly.crew(level, entity)) {
                sailor.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, crewTicks, 0, false, false, true));
                sailor.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, crewTicks, 0, false, false, true));
                sailor.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, crewTicks, 0, false, false, true));
            }
        }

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
        int deathDuration = (int) (20 * 8 * songTime(entity));
        UUID deathFx = playSong(level, entity, "siren_death_melody", deathDuration);

        level.playSound(null, BlockPos.containing(entity.position()), ModSounds.DEATH_MELODY.get(), SoundSource.BLOCKS, 1, 1);

        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);
        float damage = baseDamage;
        double range = songRange(entity, 25);

        if (entitySeq <= 2) {
            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, entity.position(), range)) {
                if (AllyUtil.areAllies(entity, target)) continue;
                target.addEffect(new MobEffectInstance(ModEffects.LOOSING_CONTROL, DEATH_OPENING, 2, false, true, true));
            }
        }

        final UUID[] effectHolder = new UUID[1];
        effectHolder[0] = ServerScheduler.scheduleForDuration(0,  18, deathDuration, () -> {
            if(entity.level().isClientSide)
                return;

            if(InteractionHandler.isInteractionPossible(new Location(entity.position(), entity.level()), "explosion", entitySeq)) {
                if(effectHolder[0] != null) ServerScheduler.cancel(effectHolder[0]);
                FxHandler.cancelOnEntity(level, deathFx);
                return;
            }

            ServerLevel current = (ServerLevel) entity.level();
            boolean wrath = WrathPassiveAbility.active(entity);
            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, current, entity.position(), range, false, true)) {
                target.invulnerableTime = 0;
                if(entitySeq > 1) {
                    target.hurt(ModDamageTypes.source(current, ModDamageTypes.AWE, entity), damage);
                }
                else{
                    target.hurt(ModDamageTypes.source(current, ModDamageTypes.AWE, entity), damage/2);
                    target.invulnerableTime = 0;
                    target.hurt(ModDamageTypes.source(current, ModDamageTypes.INFORMATION_DESTRUCTION, entity), damage/2);
                }
                target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0, false, true, true));
                if (wrath) {
                    double angle = random.nextDouble() * Math.PI * 2;
                    target.setDeltaMovement(Math.cos(angle) * DEATH_KNOCKBACK, 0.35, Math.sin(angle) * DEATH_KNOCKBACK);
                    target.hurtMarked = true;
                }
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
        boolean buff = isSubAbilityUnlocked(entity, 1) && !entity.hasEffect(MobEffects.DAMAGE_BOOST);
        if (isSubAbilityUnlocked(entity, 3) && NPCAI.chance(entity, 0.35f)) return 3;
        if (buff && NPCAI.chance(entity, 0.4f)) return 1;
        List<Integer> options = new ArrayList<>();
        for (int index : new int[]{0, 2, 4, 5, 6, 7}) {
            if (isSubAbilityUnlocked(entity, index)) options.add(index);
        }
        if (options.isEmpty()) return buff ? 1 : -1;
        return options.get(entity.getRandom().nextInt(options.size()));
    }
}
