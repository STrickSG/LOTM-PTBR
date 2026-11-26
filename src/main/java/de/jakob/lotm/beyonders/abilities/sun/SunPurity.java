package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.abyss.AbyssSeeds.MaliceSeedAbility;
import de.jakob.lotm.beyonders.abilities.error.ParasitationAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.*;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class SunPurity {

    private SunPurity() {}

    public static final Set<String> EVIL_PATHWAYS = Set.of("hanged_man", "darkness", "death", "abyss", "black_emperor", "demoness", "moon");
    private static final String SPIRIT_PACKAGE = "de.jakob.lotm.entity.custom.spirits";
    public static final String JUDGED_EVIL = "lotm_sun_judged_evil";

    private record Purifier(UUID source, int sequence, long until) {}
    private record Morale(int sequence, int margin, long until) {}

    private static final Map<UUID, Purifier> PURIFIERS = new HashMap<>();
    private static final Map<UUID, List<Morale>> MORALE = new HashMap<>();

    public static boolean isEvilPathway(String pathway) {
        return EVIL_PATHWAYS.contains(pathway);
    }

    public static boolean isSpiritCreature(LivingEntity entity) {
        return entity.getClass().getPackageName().equals(SPIRIT_PACKAGE);
    }

    public static boolean isEvil(LivingEntity entity) {
        if (entity == null) return false;
        if (entity.getType().is(EntityTypeTags.UNDEAD) || isSpiritCreature(entity)) return true;
        if (BeyonderData.isBeyonder(entity) && isEvilPathway(BeyonderData.getPathway(entity))) return true;
        return isJudgedEvil(entity);
    }

    public static boolean isJudgedEvil(LivingEntity entity) {
        return entity.getPersistentData().getBoolean(JUDGED_EVIL);
    }

    public static void judgeEvil(LivingEntity entity) {
        entity.getPersistentData().putBoolean(JUDGED_EVIL, true);
    }

    public static boolean withinSequences(LivingEntity a, LivingEntity b, int range) {
        return Math.abs(BeyonderData.getSequence(a) - BeyonderData.getSequence(b)) <= range;
    }

    public static void purify(LivingEntity target, LivingEntity source, int ticks) {
        purify(target, source, ticks, 0);
    }

    public static void purify(LivingEntity target, LivingEntity source, int ticks, int amplifier) {
        if (target.level().isClientSide || target.isDeadOrDying()) return;
        int seq = source == null ? LOTMCraft.NON_BEYONDER_SEQ : BeyonderData.getSequence(source);
        MobEffectInstance current = target.getEffect(ModEffects.PURIFICATION);
        if (current == null || current.getDuration() < ticks || current.getAmplifier() < amplifier) {
            target.addEffect(new MobEffectInstance(ModEffects.PURIFICATION, ticks, amplifier, false, true, true));
        }
        long until = target.level().getGameTime() + ticks;
        Purifier old = PURIFIERS.get(target.getUUID());
        if (old == null || old.sequence >= seq || old.until < target.level().getGameTime()) {
            PURIFIERS.put(target.getUUID(), new Purifier(source == null ? null : source.getUUID(), seq, until));
        }
        if (!isHostile(target)) cleanse(target, source, seq);
    }

    public static void purifyAtSequence(LivingEntity target, int sequence, int ticks) {
        if (target.level().isClientSide || target.isDeadOrDying()) return;
        MobEffectInstance current = target.getEffect(ModEffects.PURIFICATION);
        if (current == null || current.getDuration() < ticks) {
            target.addEffect(new MobEffectInstance(ModEffects.PURIFICATION, ticks, 0, false, true, true));
        }
        Purifier old = PURIFIERS.get(target.getUUID());
        if (old == null || old.sequence >= sequence || old.until < target.level().getGameTime()) {
            PURIFIERS.put(target.getUUID(), new Purifier(null, sequence, target.level().getGameTime() + ticks));
        }
        if (!isHostile(target)) cleanse(target, null, sequence);
    }

    public static int purifierSequence(LivingEntity target) {
        Purifier p = PURIFIERS.get(target.getUUID());
        return p == null ? LOTMCraft.NON_BEYONDER_SEQ : p.sequence;
    }

    public static boolean isHostile(LivingEntity target) {
        if (!isEvil(target)) return false;
        Purifier p = PURIFIERS.get(target.getUUID());
        if (p == null || p.source == null || !(target.level() instanceof ServerLevel level)) return true;
        return !(level.getEntity(p.source) instanceof LivingEntity src) || !AllyUtil.areAllies(src, target);
    }

    private static boolean reaches(int purifierSeq, int targetSeq) {
        return purifierSeq <= targetSeq + 1;
    }

    public static void cleanse(LivingEntity target, LivingEntity purifier, int purifierSeq) {
        if (!(target.level() instanceof ServerLevel level)) return;
        target.setTicksFrozen(0);
        target.removeEffect(MobEffects.POISON);
        target.removeEffect(MobEffects.WITHER);
        target.removeEffect(MobEffects.CONFUSION);
        target.removeEffect(ModEffects.MENTAL_PLAGUE);
        de.jakob.lotm.beyonders.abilities.demoness.common.Affliction.cleanse(target, purifierSeq);

        if (purifier != null) MaliceSeedAbility.purify(purifier, target, purifierSeq, 0);

        if (target instanceof ServerPlayer player) {
            var personas = player.getData(ModAttachments.VIRTUAL_PERSONAS.get());
            for (String owner : personas.getAffectedBy(purifierSeq - 1)) {
                UUID ownerId = BeyonderData.playerMap.getKeyByName(owner);
                if (ownerId != null && level.getServer().getPlayerList().getPlayer(ownerId) instanceof ServerPlayer ownerPlayer) {
                    ownerPlayer.getData(ModAttachments.VIRTUAL_PERSONAS.get()).removeAffects(player.getGameProfile().getName(), owner, level);
                }
            }
        }

        for (ServerPlayer parasite : level.players()) {
            if (parasite == target || !reaches(purifierSeq, BeyonderData.getSequence(parasite))) continue;
            if (!ParasitationAbility.isControlling(parasite.getUUID()) && !ParasitationAbility.isConcealed(parasite.getUUID())) continue;
            if (ParasitationAbility.getHostForEntity(level, parasite) == target) ParasitationAbility.expel(level, parasite);
        }
    }

    private static boolean protectedByPurification(LivingEntity entity, LivingEntity inflictor) {
        if (!entity.hasEffect(ModEffects.PURIFICATION) || isHostile(entity)) return false;
        return inflictor == null || reaches(purifierSequence(entity), BeyonderData.getSequence(inflictor));
    }

    public static void drainDigestion(LivingEntity entity, float fraction) {
        if (!(entity instanceof Player player) || !BeyonderData.isBeyonder(player)) return;
        float current = BeyonderData.getDigestionProgress(player);
        BeyonderData.setDigestionProgress(player, Math.max(0f, Math.min(1f, current) - fraction));
    }

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        Holder<MobEffect> effect = event.getEffectInstance().getEffect();
        if (!(effect.is(MobEffects.POISON) || effect.is(MobEffects.WITHER) || effect.is(ModEffects.MENTAL_PLAGUE))) return;
        LivingEntity inflictor = event.getEffectSource() instanceof LivingEntity l ? l : null;
        if (protectedByPurification(event.getEntity(), inflictor)) event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
    }

    @SubscribeEvent
    public static void onPlagueDamage(LivingIncomingDamageEvent event) {
        if (!event.getSource().is(ModDamageTypes.PLAGUE)) return;
        LivingEntity inflictor = event.getSource().getEntity() instanceof LivingEntity l ? l : null;
        if (protectedByPurification(event.getEntity(), inflictor)) event.setCanceled(true);
    }

    public static void grantMorale(LivingEntity entity, int ticks, int margin) {
        long until = entity.level().getGameTime() + ticks;
        List<Morale> list = MORALE.computeIfAbsent(entity.getUUID(), k -> new ArrayList<>());
        list.removeIf(m -> m.margin == margin);
        list.add(new Morale(BeyonderData.getSequence(entity), margin, until));
    }

    public static boolean hasMorale(LivingEntity target, int inducerSeq) {
        List<Morale> list = MORALE.get(target.getUUID());
        if (list == null) return false;
        long now = target.level().getGameTime();
        int targetSeq = BeyonderData.getSequence(target);
        for (Morale m : list) {
            if (m.until >= now && targetSeq - m.margin <= inducerSeq) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 200 != 0) return;
        long now = event.getServer().overworld().getGameTime();
        PURIFIERS.values().removeIf(p -> p.until < now - 200);
        MORALE.values().forEach(l -> l.removeIf(m -> m.until < now - 200));
        MORALE.values().removeIf(List::isEmpty);
    }
}
