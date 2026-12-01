package de.jakob.lotm.beyonders.abilities.hermit.passives;

import de.jakob.lotm.attachments.HermitComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.source.HermitPryingSource;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class KnowledgePursuitAbility extends PassiveAbility {

    private static final int WINDOW = 200;
    private static final int MEDITATE = 60;
    private static final int MIN_GAP = 20 * 60 * 20;
    private static final int MAX_GAP = 20 * 60 * 40;

    private record Pursuit(long deadline, UUID fx) {
    }

    private static final Map<UUID, Pursuit> ACTIVE = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> STILL = new ConcurrentHashMap<>();

    public KnowledgePursuitAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HermitUtil.PATHWAY, 9));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player) || player.isCreative()) return;
        HermitComponent data = HermitUtil.data(player);
        long now = level.getGameTime();
        if (data.nextPursuit() == 0 || data.nextPursuit() - now > MAX_GAP * 2L) schedule(player, data, now);

        Pursuit pursuit = ACTIVE.get(player.getUUID());
        if (pursuit == null) {
            if (now < data.nextPursuit()) return;
            if (player.tickCount - player.getLastHurtByMobTimestamp() < 200 && player.getLastHurtByMob() != null) {
                data.setNextPursuit(now + 20 * 60);
                return;
            }
            start(serverLevel, player);
            return;
        }

        boolean meditating = player.isCrouching() && player.getDeltaMovement().horizontalDistanceSqr() < 0.0004 && player.onGround();
        int still = meditating ? STILL.merge(player.getUUID(), 5, Integer::sum) : 0;
        if (!meditating) STILL.put(player.getUUID(), 0);
        if (still >= MEDITATE) {
            finish(serverLevel, player, data, pursuit, true);
        } else if (now >= pursuit.deadline) {
            finish(serverLevel, player, data, pursuit, false);
        }
    }

    @Override
    public void onPassiveAbilityRemoved(LivingEntity entity, ServerLevel serverLevel) {
        Pursuit pursuit = ACTIVE.remove(entity.getUUID());
        if (pursuit != null) FxHandler.cancelOnEntity(serverLevel, pursuit.fx);
    }

    private void schedule(ServerPlayer player, HermitComponent data, long now) {
        data.setNextPursuit(now + MIN_GAP + random.nextInt(MAX_GAP - MIN_GAP));
    }

    private void start(ServerLevel level, ServerPlayer player) {
        UUID fx = FxHandler.playOnEntity(level, "hermit_knowledge_pursuit", player, -player.getEyeHeight(), 1);
        ACTIVE.put(player.getUUID(), new Pursuit(level.getGameTime() + WINDOW, fx));
        STILL.put(player.getUUID(), 0);
        level.playSound(null, player.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.4f, 1.8f);
        level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1f, 0.5f);
        player.displayClientMessage(Component.translatable("lotm.hermit.pursuit.start").withStyle(ChatFormatting.LIGHT_PURPLE), false);
    }

    private void finish(ServerLevel level, ServerPlayer player, HermitComponent data, Pursuit pursuit, boolean meditated) {
        ACTIVE.remove(player.getUUID());
        STILL.remove(player.getUUID());
        FxHandler.cancelOnEntity(level, pursuit.fx);
        schedule(player, data, level.getGameTime());

        int seq = BeyonderData.getSequence(player);
        SanityComponent sanity = player.getData(ModAttachments.SANITY_COMPONENT);
        float chance = meditated ? Math.min(0.95f, 0.55f + 0.08f * (9 - seq)) : 0.1f;
        if (sanity.getSanity() < 0.5f) chance -= 0.2f;

        if (random.nextFloat() < chance) {
            int gain = 20 + random.nextInt(21) + 4 * (9 - seq);
            FxHandler.playOnBody(level, "hermit_knowledge_settle", player);
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 0.6f);
            HermitUtil.addKnowledge(player, gain);
            BeyonderData.incrementSpirituality(player, BeyonderData.getMaxSpirituality(player) * 0.25f);
            player.displayClientMessage(Component.translatable("lotm.hermit.pursuit.settled", gain).withStyle(ChatFormatting.LIGHT_PURPLE), false);
            return;
        }

        FxHandler.playOnBody(level, "hermit_knowledge_flood", player);
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.5f, 1.6f);
        player.addEffect(new MobEffectInstance(ModEffects.KNOWLEDGE_FLOOD, 120, 0, false, true, true));
        sanity.decreaseSanityAndSync(0.06f, player);
        HermitUtil.addKnowledge(player, 5);
        player.displayClientMessage(Component.translatable("lotm.hermit.pursuit.flooded").withStyle(ChatFormatting.DARK_PURPLE), false);

        if (sanity.getSanity() < 0.3f && random.nextFloat() < 0.15f) {
            CorruptionManager.applyCorruption(player, new HermitPryingSource(HermitUtil.PATHWAY, Math.max(0, seq - 4), 6f), false);
            player.displayClientMessage(Component.translatable("lotm.hermit.pursuit.sage").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC), false);
        }
    }
}
