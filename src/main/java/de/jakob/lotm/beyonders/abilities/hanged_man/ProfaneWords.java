package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.HangedManSummonEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.subordinates.SubordinateComponent;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class ProfaneWords {

    public static final String EXPIRES_TAG = "lotmcraft_expires_at";

    private record Mark(UUID caster, long expires) {
    }

    private static final Map<UUID, Mark> MARKED = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> PRISONED = new ConcurrentHashMap<>();
    private static final Set<String> SEPARATION = Set.of(" i am ", " i'm ", "my name", "myself");
    private static final Set<String> IMPRISONMENT = Set.of("where", "don't know", "dont know", "do not know", "no idea", "lost");

    private ProfaneWords() {
    }

    public static void mark(LivingEntity caster, LivingEntity target, long now) {
        MARKED.put(target.getUUID(), new Mark(caster.getUUID(), now + 20 * 30));
    }

    public static boolean isImprisoned(Entity entity) {
        Long until = PRISONED.get(entity.getUUID());
        return until != null && until > entity.level().getGameTime();
    }

    private static LivingEntity caster(ServerLevel level, Mark mark) {
        return level.getEntity(mark.caster()) instanceof LivingEntity living ? living : null;
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer speaker = event.getPlayer();
        Mark mark = MARKED.remove(speaker.getUUID());
        if (mark == null) return;
        ServerLevel level = speaker.serverLevel();
        if (mark.expires() < level.getGameTime()) return;
        LivingEntity caster = caster(level, mark);
        if (caster == null) return;
        String text = " " + event.getRawText().toLowerCase(Locale.ROOT).replaceAll("[^a-z' ]", " ") + " ";
        ServerScheduler.scheduleDelayed(1, () -> {
            if (SEPARATION.stream().anyMatch(text::contains)) {
                separate(level, caster, speaker);
            } else if (IMPRISONMENT.stream().anyMatch(text::contains)) {
                imprison(level, caster, speaker);
            } else {
                corrupt(level, caster, speaker);
            }
        }, level);
    }

    @SubscribeEvent
    public static void onAbilityUse(AbilityUseEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || entity instanceof ServerPlayer) return;
        Mark mark = MARKED.remove(entity.getUUID());
        if (mark == null) return;
        ServerLevel level = (ServerLevel) entity.level();
        LivingEntity caster = caster(level, mark);
        if (caster == null || mark.expires() < level.getGameTime()) return;
        event.setCanceled(true);
        corrupt(level, caster, entity);
    }

    public static void corrupt(ServerLevel level, LivingEntity caster, LivingEntity target) {
        HangedManUtil.addDepravity(level, target, 40f);
        FxHandler.playAtFeet(level, "soul_sink", target);
        level.playSound(null, target.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.HOSTILE, 0.6f, 0.4f);
        notify(caster, target, "corruption");
    }

    public static void imprison(ServerLevel level, LivingEntity caster, LivingEntity target) {
        int duration = 20 * 8;
        long until = level.getGameTime() + duration;
        PRISONED.put(target.getUUID(), until);
        Vec3 anchor = target.position();
        UUID fx = FxHandler.playAtFeet(level, "word_prison", target);
        AbilityUtil.sealAllTargetAbilities(caster, target, "word_imprisonment", duration);
        level.playSound(null, target.blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.HOSTILE, 1f, 0.5f);
        ServerScheduler.scheduleForDuration(0, 1, duration, () -> {
            if (!target.isAlive()) return;
            target.teleportTo(anchor.x, anchor.y, anchor.z);
            target.setDeltaMovement(Vec3.ZERO);
            target.hurtMarked = true;
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 25, 0, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 5, 9, false, false));
        }, () -> {
            PRISONED.remove(target.getUUID());
            FxHandler.cancelOnEntity(level, fx);
        }, level);
        notify(caster, target, "imprisonment");
    }

    public static void separate(ServerLevel level, LivingEntity caster, LivingEntity target) {
        for (Entity entity : level.getEntities(target, target.getBoundingBox().inflate(64))) {
            boolean summon = entity instanceof HangedManSummonEntity hm && hm.isOwnedBy(target);
            SubordinateComponent subordinate = entity.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
            boolean subordinateOf = subordinate.isSubordinate() && target.getStringUUID().equals(subordinate.getControllerUUID());
            if (summon || subordinateOf) {
                FxHandler.play(level, "shadow_lurk_enter", entity.position(), 1);
                entity.discard();
            }
        }
        Vec3 spot = target.position().subtract(target.getLookAngle().multiply(1, 0, 1).normalize().scale(1.5));
        FxHandler.play(level, "profane_separation", target.position(), FxHandler.bodyScale(target));
        level.playSound(null, target.blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 0.6f, 1.6f);
        if (BeyonderData.isBeyonder(target)) {
            BeyonderNPCEntity copy = new BeyonderNPCEntity(ModEntities.BEYONDER_NPC.get(), level, true,
                    BeyonderData.getPathway(target), BeyonderData.getSequence(target));
            copy.setCustomName(target.getDisplayName().copy().append(Component.translatable("ability.lotmcraft.profane_language.copy_suffix")));
            copy.moveTo(spot.x, spot.y, spot.z, target.getYRot(), 0);
            copy.getPersistentData().putLong(EXPIRES_TAG, level.getGameTime() + 20 * 30);
            HangedManUtil.data(copy).setReleasedSoul(true, 0x2A0A1A);
            level.addFreshEntity(copy);
            HangedManUtil.data(copy).sync(copy);
            copy.setTarget(target);
        } else if (target instanceof Mob) {
            corrupt(level, caster, target);
            return;
        }
        if (target instanceof ServerPlayer player) {
            player.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityAndSync(0.05f, player);
        }
        notify(caster, target, "separation");
    }

    private static void notify(LivingEntity caster, LivingEntity target, String kind) {
        AbilityUtil.sendActionBar(caster, Component.translatable("ability.lotmcraft.profane_language." + kind, target.getDisplayName()).withColor(0xC8243A));
        if (target instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable("ability.lotmcraft.profane_language.victim_" + kind).withColor(0x8A1A2A), true);
        }
    }
}
