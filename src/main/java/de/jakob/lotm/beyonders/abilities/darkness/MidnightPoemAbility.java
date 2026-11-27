package de.jakob.lotm.beyonders.abilities.darkness;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.beyonders.abilities.twilight_giant.passives.FadingLightAbility;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.attachments.LuckComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.AbilitySelectionPacket;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.sound.ModSounds;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.*;

public class MidnightPoemAbility extends SelectableAbility {

    private final DustParticleOptions dust = new DustParticleOptions(new Vector3f(250 / 255f, 40 / 255f, 64 / 255f), 2.5f);
    private final DustParticleOptions dustBig = new DustParticleOptions(new Vector3f(250 / 255f, 40 / 255f, 64 / 255f), 10f);

    public MidnightPoemAbility(String id) {
        super(id, 4f, "calming");
        optimalDistance = 8.0f;
        interactionRadius = 20;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(2, 3, 3, 4, 4, 5, 5, 6, 6));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(12000f, 5500f, 3200f, 1500f, 1000f, 825f, 700f, 580f, 220f));

        baseDamage = 10;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("darkness", 8));
    }

    @Override
    protected float getSpiritualityCost() {
        return 40;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[] {
                "ability.lotmcraft.midnight_poem.lullaby",
                "ability.lotmcraft.midnight_poem.wilt",
                "ability.lotmcraft.midnight_poem.agitate",
                "ability.lotmcraft.midnight_poem.console",
                "ability.lotmcraft.midnight_poem.pacify",
                "ability.lotmcraft.midnight_poem.fading_light"
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        return switch (sequence) {
            case 4 -> new String[] {
                    "ability.lotmcraft.midnight_poem.lullaby",
                    "ability.lotmcraft.midnight_poem.wilt",
                    "ability.lotmcraft.midnight_poem.agitate",
                    "ability.lotmcraft.midnight_poem.console",
                    "ability.lotmcraft.midnight_poem.fading_light",
            };
            case 5 -> new String[] {
                    "ability.lotmcraft.midnight_poem.lullaby",
                    "ability.lotmcraft.midnight_poem.wilt",
                    "ability.lotmcraft.midnight_poem.agitate",
                    "ability.lotmcraft.midnight_poem.fading_light",
            };
            case 6 -> new String[] {
                    "ability.lotmcraft.midnight_poem.lullaby",
                    "ability.lotmcraft.midnight_poem.wilt",
                    "ability.lotmcraft.midnight_poem.agitate",
            };
            case 7,8,9,10 -> new String[] {
                    "ability.lotmcraft.midnight_poem.lullaby",
                    "ability.lotmcraft.midnight_poem.wilt",
            };
            default -> getAllAbilityNames();
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        String[] names = entity instanceof Player ? getSequenceDependantAbilityNames(BeyonderData.getSequence(entity)) : getAllAbilityNames();
        if (abilityIndex < 0 || abilityIndex >= names.length) return;
        switch (names[abilityIndex].substring(names[abilityIndex].lastIndexOf('.') + 1)) {
            case "lullaby" -> lullaby(level, entity);
            case "wilt" -> wilt(level, entity);
            case "agitate" -> agitate(level,entity);
            case "console" -> console(level,entity);
            case "pacify" -> pacify(level,entity);
            case "fading_light" -> fadingLight(level, entity);
        }
    }

    private static int area(LivingEntity entity, int radius) {
        return BeyonderData.getSequence(entity) <= 3 ? radius * 8 : radius;
    }

    private void fadingLight(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        level.playSound(null, entity.blockPosition(), ModSounds.MIDNIGHT_POEM.get(), entity.getSoundSource(), 1.0f, 0.8f);
        FadingLightAbility.grant(entity, 20 * 30);
        for (LivingEntity ally : AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), area(entity, 15))) {
            if (AllyUtil.areAllies(entity, ally)) FadingLightAbility.grant(ally, 20 * 30);
        }
        serverLevel.sendParticles(ParticleTypes.ASH, entity.getX(), entity.getY() + 1, entity.getZ(), 60, 3, 1, 3, 0.02);
    }

    private void wilt(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        level.playSound(null, entity.blockPosition(), ModSounds.MIDNIGHT_POEM.get(), entity.getSoundSource(), 1.0f, 1.0f);

        ParticleUtil.spawnParticles((ServerLevel) level, dustBig, entity.getEyePosition().subtract(0, .4, 0), 800, 7, 0);
        ParticleUtil.spawnParticles((ServerLevel) level, ModParticles.CRIMSON_LEAF.get(), entity.position().subtract(0, .2, 0), 500, 7, .01, 7, 0.07);

        // Wilt damage is reduced by nearby light_source interactions
        Location loc = new Location(entity.position(), level);
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        float damageMult = InteractionHandler.
                isInteractionPossible(loc, "light_source", seq)
                ? 0.4f : 1f;

        float damage = baseDamage;

        AbilityUtil.damageNearbyEntities((ServerLevel) level, entity,
                20 , damage
                * damageMult, entity.getEyePosition(), true, false,
                ModDamageTypes.source(level, ModDamageTypes.DARKNESS, entity));
    }

    private void lullaby(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        level.playSound(null, entity.blockPosition(), ModSounds.MIDNIGHT_POEM.get(), entity.getSoundSource(), 1.0f, 1.0f);
        List<LivingEntity> targets = AbilityUtil.getNearbyEntities(entity, (ServerLevel) level, entity.position(), area(entity, 35 * (int)(Math.max(multiplier(entity)/20,1))));

        int duration = (20 * 2);

        int seq = AbilityUtil.getSeqWithArt(entity, this);

        targets.forEach(target -> {
            int actualDuration = AbilityUtil.
                    isTargetSignificantlyStronger(seq, BeyonderData.getSequence(target))
                    ? 20 :
                    AbilityUtil.isTargetSignificantlyWeaker(seq, BeyonderData.getSequence(target))
                            ? 20 * 20 : duration;

            target.addEffect(new MobEffectInstance(ModEffects.ASLEEP, actualDuration, 1, false, false, true));
            target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, actualDuration, 5, false, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, actualDuration, 4, false, false, false));

            UUID[] schedulerID = new UUID[1];
            schedulerID[0] = ServerScheduler.scheduleForDuration(0, 3, actualDuration, () -> {
                if(target.isDeadOrDying() || !target.isAlive()) {
                    ServerScheduler.cancel(schedulerID[0]);
                    return;
                }
                target.setOnGround(true);
                var pos = target.position();
                target.setDeltaMovement(new Vec3(0, 0, 0));
                target.hurtMarked = true;

                target.teleportTo(pos.x, pos.y, pos.z);
                target.hurtMarked = true;
            });
        });

        ParticleUtil.spawnParticles((ServerLevel) level, dustBig, entity.getEyePosition().subtract(0, .4, 0), 800, 7, 0);
        ParticleUtil.spawnParticles((ServerLevel) level, ModParticles.CRIMSON_LEAF.get(), entity.position().subtract(0, .2, 0), 500, 7, .01, 7, 0.07);

        ServerScheduler.scheduleForDuration(0, 2, duration, () -> {
            targets.forEach(target -> {
                if(target.isAlive())
                    ParticleUtil.spawnParticles((ServerLevel) level, dust, target.getEyePosition().subtract(0, .4, 0), 1, .5, 0);
            });
        }, null, (ServerLevel) level, () -> AbilityUtil.getTimeInArea(entity, new Location(entity.position(), level)));
    }

    private  void console (Level level, LivingEntity entity)
    {
        if(level.isClientSide || !(level instanceof ServerLevel serverLevel)) {
            return;
        }

        level.playSound(null, entity.blockPosition(), ModSounds.MIDNIGHT_POEM.get(), entity.getSoundSource(), 1.0f, 1.0f);

        ParticleUtil.spawnParticles((ServerLevel) level, dustBig, entity.getEyePosition().subtract(0, .4, 0), 800, 7, 0);
        ParticleUtil.spawnParticles((ServerLevel) level, ModParticles.CRIMSON_LEAF.get(), entity.position().subtract(0, .2, 0), 500, 7, .01, 7, 0.07);

        LuckComponent luckComponent = entity.getData(ModAttachments.LUCK_COMPONENT);
        if(luckComponent.getLuck() < 0) {
            int amplifier = 200;
            AbilityUtil.addTargetLuckWithMax(entity, entity, amplifier, 3000);
        }

        entity.getData(ModAttachments.SANITY_COMPONENT).increaseSanityAndSync(0.1f, entity);
        entity.removeEffect(ModEffects.LOOSING_CONTROL);

        AbilityUtil.getNearbyEntities(entity, serverLevel, entity.getEyePosition(), area(entity, 10)).forEach(e ->
        {
            e.getData(ModAttachments.SANITY_COMPONENT).increaseSanityAndSync(0.1f, e);
            e.removeEffect(ModEffects.LOOSING_CONTROL);

            LuckComponent luckC = e.getData(ModAttachments.LUCK_COMPONENT);
            if(luckC.getLuck() < 0) {
                int amplifier = 200;
                AbilityUtil.addTargetLuckWithMax(entity, e, amplifier, 3000);
            }
        });
    }
    private  void agitate (Level level, LivingEntity entity)
    {
        if(level.isClientSide || !(level instanceof ServerLevel serverLevel)) {
            return;
        }

        level.playSound(null, entity.blockPosition(), ModSounds.MIDNIGHT_POEM.get(), entity.getSoundSource(), 1.0f, 1.0f);

        ParticleUtil.spawnParticles((ServerLevel) level, dustBig, entity.getEyePosition().subtract(0, .4, 0), 800, 7, 0);
        ParticleUtil.spawnParticles((ServerLevel) level, ModParticles.CRIMSON_LEAF.get(), entity.position().subtract(0, .2, 0), 500, 7, .01, 7, 0.07);

        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);
        AbilityUtil.getNearbyEntities(entity, serverLevel, entity.getEyePosition(), area(entity, 10)).forEach(e ->
        {
            float multiplier_target = multiplier(e);
            float multiplier = multiplier(entity);
            int duration =  0;

            int targetEntitySeq = BeyonderData.getSequence(e);

            if(entitySeq < targetEntitySeq) {
                duration = 20 * 20;
            }
            else if (entitySeq > targetEntitySeq){
                if (!BeyonderData.getPathway(e).equals("darkness")){
                    duration = 20;
                }
            }
            else{
                duration = 20*3;
            }

            BeyonderData.addModifierWithTimeLimit(e, "poem_multiplier_reduction", 0.8, duration);

            e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, duration, 5, false, false, false));
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, duration, 4, false, false, false));
            e.addEffect(new MobEffectInstance(ModEffects.ASLEEP, duration, 4, false, false, false));

            ServerScheduler.scheduleForDuration(0, 3, duration, () -> {
                e.setOnGround(true);
                var pos = e.position();
                e.setDeltaMovement(new Vec3(0, 0, 0));
                e.hurtMarked = true;

                e.teleportTo(pos.x, pos.y, pos.z);
                e.hurtMarked = true;
            });
        });
    }
    private  void pacify (Level level, LivingEntity entity)
    {
        if(level.isClientSide || !(level instanceof ServerLevel serverLevel)) {
            return;
        }

        level.playSound(null, entity.blockPosition(), ModSounds.MIDNIGHT_POEM.get(), entity.getSoundSource(), 1.0f, 1.0f);

        ParticleUtil.spawnParticles((ServerLevel) level, dustBig, entity.getEyePosition().subtract(0, .4, 0), 800, 7, 0);
        ParticleUtil.spawnParticles((ServerLevel) level, ModParticles.CRIMSON_LEAF.get(), entity.position().subtract(0, .2, 0), 500, 7, .01, 7, 0.07);

        int seq = AbilityUtil.getSeqWithArt(entity, this);
        AbilityUtil.getNearbyEntities(entity, serverLevel, entity.getEyePosition(), area(entity, 10 * (int) (Math.max(multiplier(entity)/10,1)))).forEach(e ->
        {
            Location currentLoc = new Location(entity.position(), serverLevel);

            boolean purified = InteractionHandler.isInteractionPossible(currentLoc, "purification", seq);
            int duration =  0;

            int entitySeq = AbilityUtil.getSeqWithArt(entity, this);
            int targetEntitySeq = BeyonderData.getSequence(e);

            if(entitySeq < targetEntitySeq ) {
               return;
            }else if (entitySeq > targetEntitySeq){
                duration = 20 * 5;
            }else{
                duration = 20 * 2;
            }

            if(!BeyonderData.isBeyonder(e) || targetEntitySeq > entitySeq-1 ) {
                if(e instanceof Mob) {
                    ((Mob) e).setNoAi(true);
                    ServerScheduler.scheduleDelayed(duration, () -> ((Mob) e).setNoAi(false));
                }
                if(BeyonderData.isBeyonder(e)) {
                    AbilityUtil.sealAllTargetAbilities(entity, e, "pacify", purified ? duration/2:duration);
                }
            }

            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, duration, 4, false, false, false));
            e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, duration, 4, false, false, false));
            e.addEffect(new MobEffectInstance(ModEffects.ASLEEP, duration, 4, false, false, false));

            ServerScheduler.scheduleForDuration(0, 3, duration, () -> {
                e.setOnGround(true);
                var pos = e.position();
                e.setDeltaMovement(new Vec3(0, 0, 0));
                e.hurtMarked = true;

                e.teleportTo(pos.x, pos.y, pos.z);
                e.hurtMarked = true;
            });
        });
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.hasTarget(entity)) return -1;
        if (NPCAI.hasHarmfulEffect(entity) && NPCAI.chance(entity, 0.5f) && npcHasSub(entity, 3)) return 3;
        if (!NPCAI.within(entity, 16)) return -1;
        if (!NPCAI.targetHas(entity, ModEffects.ASLEEP) && NPCAI.chance(entity, 0.5f)) return npcFirst(entity, 0);
        return npcPick(entity, 1, 2);
    }
}
