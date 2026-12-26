package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.EntityCleanup;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class DivineProfaneLanguageAbility extends Ability {

    private static final double RANGE = 24;
    private static final int SPEAKING = 20 * 20;
    private static final int WAVE_COOLDOWN = 40;
    private static final int CONVULSION = 20 * 6;
    private static final Map<UUID, Long> SPEAKERS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_WAVE = EntityCleanup.track(new ConcurrentHashMap<>());
    private static final Set<UUID> CONVULSING = ConcurrentHashMap.newKeySet();

    public DivineProfaneLanguageAbility(String id) {
        super(id, 40f, "words");
        baseDamage = 50.4f;
        hasOptimalDistance = false;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 2500;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        SPEAKERS.put(entity.getUUID(), serverLevel.getGameTime() + SPEAKING);
        Component utterance = Component.translatable("ability.lotmcraft.divine_profane_language.utterance").withStyle(ChatFormatting.OBFUSCATED);
        speak(serverLevel, entity, Component.empty().append(entity.getDisplayName()).append(": ").append(utterance.copy().withColor(0xD8D0C0)), baseDamage);
        if (entity instanceof Player player) {
            AbilityUtil.sendChat(player, Component.translatable("ability.lotmcraft.divine_profane_language.speaking").withColor(0xC8243A));
        }
    }

    public static boolean onChat(ServerPlayer player, Component message) {
        ServerLevel level = player.serverLevel();
        Long until = SPEAKERS.get(player.getUUID());
        if (until == null) return false;
        if (until < level.getGameTime()) {
            SPEAKERS.remove(player.getUUID());
            return false;
        }
        if (level.getGameTime() - LAST_WAVE.getOrDefault(player.getUUID(), 0L) < WAVE_COOLDOWN) return false;
        Ability self = LOTMCraft.abilityHandler.getById("divine_profane_language_ability");
        float damage = self instanceof DivineProfaneLanguageAbility divine ? divine.baseDamage * divine.damageScale(player) : 50.4f;
        Component spoken = Component.empty().append(player.getDisplayName()).append(": ")
                .append(message.copy().withStyle(ChatFormatting.OBFUSCATED).withColor(0xD8D0C0));
        level.getServer().execute(() -> speak(level, player, spoken, damage));
        return true;
    }

    private static void speak(ServerLevel level, LivingEntity speaker, Component spoken, float damage) {
        LAST_WAVE.put(speaker.getUUID(), level.getGameTime());
        FxHandler.play(level, "divine_profane", speaker.position(), FxHandler.bodyScale(speaker));
        level.playSound(null, speaker.blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 1.2f, 0.4f);
        level.playSound(null, speaker.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.HOSTILE, 2f, 0.3f);
        for (ServerPlayer listener : level.players()) {
            if (listener.distanceToSqr(speaker) <= RANGE * RANGE) AbilityUtil.sendChat(listener, spoken);
        }
        for (LivingEntity listener : AbilityUtil.getNearbyEntities(speaker, level, speaker.position(), RANGE)) {
            if (listener == speaker || HangedManUtil.isFollower(speaker, listener) || !AbilityUtil.mayTarget(speaker, listener)) continue;
            convulse(level, speaker, listener, damage);
        }
    }

    private static void convulse(ServerLevel level, LivingEntity speaker, LivingEntity target, float damage) {
        if (!CONVULSING.add(target.getUUID())) return;
        UUID fx = FxHandler.playAtFeet(level, "profane_convulse", target);
        if (target instanceof Player player) {
            AbilityUtil.sendChat(player, Component.translatable("ability.lotmcraft.divine_profane_language.victim").withColor(0x8A1A2A));
        }
        ServerScheduler.scheduleForDuration(0, 10, CONVULSION, () -> {
            if (!target.isAlive()) return;
            target.invulnerableTime = 0;
            target.hurt(ModDamageTypes.source(level, ModDamageTypes.DEGENERATION, speaker), damage * 0.3f + target.getMaxHealth() * 0.02f);
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 3, false, false));
            target.setDeltaMovement(target.getDeltaMovement().add((level.random.nextDouble() - 0.5) * 0.3, 0.05, (level.random.nextDouble() - 0.5) * 0.3));
            target.hurtMarked = true;
            if (target instanceof Player player) {
                player.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityAndSync(0.035f, player);
            }
        }, () -> {
            CONVULSING.remove(target.getUUID());
            FxHandler.cancelOnEntity(level, fx);
        }, level);
    }
}
