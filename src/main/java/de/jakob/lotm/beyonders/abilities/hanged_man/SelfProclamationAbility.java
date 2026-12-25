package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.playerMap.HonorificName;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public class SelfProclamationAbility extends Ability {

    private static final int MAX_WORDS = 6;
    private static final int WORD_INTERVAL = 10;
    private static final int DURATION = 20 * 60;
    private static final String MODIFIER = "self_proclamation";

    private record Proclamation(int tiers, long until) {
    }

    private static final Map<UUID, Proclamation> ACTIVE = new ConcurrentHashMap<>();

    public SelfProclamationAbility(String id) {
        super(id, 70f, "words");
        hasOptimalDistance = false;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 600;
    }

    public static int sequenceBonus(LivingEntity entity) {
        if (entity == null) return 0;
        Proclamation proclamation = ACTIVE.get(entity.getUUID());
        if (proclamation == null) return 0;
        if (proclamation.until() < entity.level().getGameTime()) {
            ACTIVE.remove(entity.getUUID());
            return 0;
        }
        return proclamation.tiers();
    }

    private static List<String> words(LivingEntity entity) {
        List<String> words = new ArrayList<>();
        HonorificName name = BeyonderData.getHonorificName(entity).orElse(HonorificName.EMPTY);
        for (String line : name.lines()) {
            words.addAll(Arrays.stream(line.trim().split("\\s+")).filter(w -> !w.isBlank()).toList());
        }
        if (words.isEmpty()) {
            words.addAll(List.of(Component.translatable("ability.lotmcraft.self_proclamation.default").getString().split("\\s+")));
        }
        return words;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        List<String> words = words(entity);
        int count = Math.min(MAX_WORDS, words.size());
        AtomicInteger spoken = new AtomicInteger();
        AtomicReference<UUID> task = new AtomicReference<>();
        float startHealth = entity.getHealth();
        float[] health = {startHealth};
        Runnable finish = () -> grant(serverLevel, entity, spoken.get());
        task.set(ServerScheduler.scheduleForDuration(0, WORD_INTERVAL, count * WORD_INTERVAL, () -> {
            if (!entity.isAlive() || entity.getHealth() < health[0] - 0.01f) {
                ServerScheduler.cancel(task.get());
                if (entity instanceof ServerPlayer player) {
                    AbilityUtil.sendChat(player, Component.translatable("ability.lotmcraft.self_proclamation.interrupted").withColor(0x8A1A2A));
                }
                finish.run();
                return;
            }
            health[0] = entity.getHealth();
            int index = spoken.getAndIncrement();
            if (index >= count) return;
            Component word = Component.literal(words.get(index)).withStyle(ChatFormatting.ITALIC).withColor(index == count - 1 ? 0xFF3A4A : 0xC8243A);
            for (ServerPlayer listener : serverLevel.players()) {
                if (listener.distanceToSqr(entity) < 64 * 64) AbilityUtil.sendChat(listener, word);
            }
            FxHandler.play(serverLevel, "profane_proclaim", entity.position(), FxHandler.bodyScale(entity) * (1 + index * 0.15));
            serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.6f + index * 0.1f, 0.5f - index * 0.04f);
        }, finish, serverLevel));
    }

    private static void grant(ServerLevel level, LivingEntity entity, int words) {
        if (words <= 0) return;
        ACTIVE.put(entity.getUUID(), new Proclamation(words, level.getGameTime() + DURATION));
        BeyonderData.removeModifier(entity, MODIFIER);
        BeyonderData.addModifier(entity, MODIFIER, 1 + 0.05 * words);
        ServerScheduler.scheduleDelayed(DURATION, () -> {
            Proclamation current = ACTIVE.get(entity.getUUID());
            if (current != null && current.until() <= level.getGameTime()) {
                ACTIVE.remove(entity.getUUID());
                BeyonderData.removeModifier(entity, MODIFIER);
            }
        }, level);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.hasTarget(entity) && NPCAI.worthy(entity);
    }
}
