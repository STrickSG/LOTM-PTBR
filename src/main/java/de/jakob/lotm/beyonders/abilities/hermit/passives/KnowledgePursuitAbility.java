package de.jakob.lotm.beyonders.abilities.hermit.passives;

import de.jakob.lotm.attachments.HermitComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.beyonders.abilities.hermit.high.IndoctrinationAbility;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.source.HermitPryingSource;
import de.jakob.lotm.beyonders.potions.PotionRecipeItem;
import de.jakob.lotm.beyonders.potions.PotionRecipeItemHandler;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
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
    private static final Map<UUID, Integer> LISTEN = new ConcurrentHashMap<>();

    private static boolean shielded(ServerLevel level, ServerPlayer player) {
        for (ServerPlayer other : level.players()) {
            if (other != player && HermitUtil.atLeast(other, 1) && other.distanceToSqr(player) <= 64 * 64) return true;
        }
        return false;
    }

    private void listen(ServerLevel level, ServerPlayer player, HermitComponent data, Pursuit pursuit) {
        ACTIVE.remove(player.getUUID());
        LISTEN.remove(player.getUUID());
        FxHandler.cancelOnEntity(level, pursuit.fx);
        schedule(player, data, level.getGameTime());

        int seq = BeyonderData.getSequence(player);
        int gain = 2 * (20 + random.nextInt(21) + 4 * (9 - seq));
        FxHandler.playOnBody(level, "hermit_knowledge_flood", player);
        level.playSound(null, player.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.6f, 0.5f);
        HermitUtil.addKnowledge(player, gain);
        CorruptionManager.applyCorruption(player, new HermitPryingSource(HermitUtil.PATHWAY, Math.max(0, seq - 3), 8f), false);
        player.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityAndSync(0.08f, player);
        player.displayClientMessage(Component.translatable("lotm.hermit.pursuit.listened", gain).withStyle(ChatFormatting.DARK_PURPLE), false);

        if (seq > 0 && random.nextFloat() < 0.1f) {
            PotionRecipeItem recipe = PotionRecipeItemHandler.selectRecipeOfPathwayAndSequence(HermitUtil.PATHWAY, seq - 1);
            if (recipe != null) {
                ItemStack stack = new ItemStack(recipe);
                if (!player.getInventory().add(stack)) player.drop(stack, false);
                player.displayClientMessage(Component.translatable("lotm.hermit.pursuit.formula").withColor(0xFFE7A8), false);
            }
        }
    }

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
        if (BeyonderData.getSequence(player) <= 1) return;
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
            if (shielded(serverLevel, player)) {
                schedule(player, data, now);
                return;
            }
            start(serverLevel, player);
            return;
        }

        boolean still = player.getDeltaMovement().horizontalDistanceSqr() < 0.0004 && player.onGround();
        boolean meditating = still && player.isCrouching();
        boolean listening = still && !player.isCrouching() && player.getXRot() < -60f && BeyonderData.getSequence(player) <= 4;
        int stillTicks = meditating ? STILL.merge(player.getUUID(), 5, Integer::sum) : 0;
        if (!meditating) STILL.put(player.getUUID(), 0);
        int listenTicks = listening ? LISTEN.merge(player.getUUID(), 5, Integer::sum) : 0;
        if (!listening) LISTEN.put(player.getUUID(), 0);
        if (stillTicks >= MEDITATE) {
            finish(serverLevel, player, data, pursuit, true);
        } else if (listenTicks >= MEDITATE) {
            listen(serverLevel, player, data, pursuit);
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
        if (BeyonderData.getSequence(player) <= 4) {
            player.displayClientMessage(Component.translatable("lotm.hermit.pursuit.listen_hint").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC), false);
        }
        AbilityUtil.sendActionBar(player, Component.translatable("lotm.hermit.pursuit.start").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    private void finish(ServerLevel level, ServerPlayer player, HermitComponent data, Pursuit pursuit, boolean meditated) {
        ACTIVE.remove(player.getUUID());
        STILL.remove(player.getUUID());
        FxHandler.cancelOnEntity(level, pursuit.fx);
        schedule(player, data, level.getGameTime());

        int seq = BeyonderData.getSequence(player);
        SanityComponent sanity = player.getData(ModAttachments.SANITY_COMPONENT);
        float chance = meditated ? Math.min(0.95f, 0.55f + 0.08f * (9 - seq)) : 0.1f;
        if (seq <= 4) chance += 0.3f;
        if (sanity.getSanity() < 0.5f) chance -= 0.2f;
        byte mode = IndoctrinationAbility.modeFor(player);
        if (mode == 1) chance = 2f;
        if (mode == 2) chance = -1f;

        if (random.nextFloat() < chance) {
            int gain = (20 + random.nextInt(21) + 4 * (9 - seq)) * (mode == 1 ? 2 : 1);
            FxHandler.playOnBody(level, "hermit_knowledge_settle", player);
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 0.6f);
            HermitUtil.addKnowledge(player, gain);
            BeyonderData.incrementSpirituality(player, BeyonderData.getMaxSpirituality(player) * 0.25f);
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.hermit.pursuit.settled", gain).withStyle(ChatFormatting.LIGHT_PURPLE));
            return;
        }

        FxHandler.playOnBody(level, "hermit_knowledge_flood", player);
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.5f, 1.6f);
        if (seq > 2) player.addEffect(new MobEffectInstance(ModEffects.KNOWLEDGE_FLOOD, 120, 0, false, true, true));
        sanity.decreaseSanityAndSync(0.06f, player);
        if (mode == 2) {
            CorruptionManager.applyCorruption(player, new HermitPryingSource(HermitUtil.PATHWAY, Math.max(0, seq - 2), 5f), false);
        }
        HermitUtil.addKnowledge(player, 5);
        AbilityUtil.sendActionBar(player, Component.translatable("lotm.hermit.pursuit.flooded").withStyle(ChatFormatting.DARK_PURPLE));

        if (sanity.getSanity() < 0.3f && random.nextFloat() < 0.15f) {
            CorruptionManager.applyCorruption(player, new HermitPryingSource(HermitUtil.PATHWAY, Math.max(0, seq - 4), 6f), false);
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.hermit.pursuit.sage").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        }
    }
}
