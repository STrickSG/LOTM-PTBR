package de.jakob.lotm.beyonders.abilities.hermit;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.HermitComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.acting.ActingHandler;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class HermitUtil {

    public static final String PATHWAY = "hermit";

    public static final int PURPLE = 0x9B5CF0;
    public static final int PALE_PURPLE = 0xD2B8FF;
    public static final int STARLIGHT = 0xCFE6FF;
    public static final int GOLD = 0xFFE7A8;

    public static final int SYMBOLS_NEEDED = 30;

    private HermitUtil() {
    }

    public static HermitComponent data(LivingEntity entity) {
        return entity.getData(ModAttachments.HERMIT_COMPONENT);
    }

    public static void sync(LivingEntity entity) {
        if (!entity.level().isClientSide) entity.syncData(ModAttachments.HERMIT_COMPONENT);
    }

    public static boolean isHermit(LivingEntity entity) {
        return entity != null && PATHWAY.equals(BeyonderData.getPathway(entity));
    }

    public static int sequence(LivingEntity entity) {
        return BeyonderData.getSequence(entity);
    }

    /** True for a Hermit at or below (stronger than) the given Sequence. */
    public static boolean atLeast(LivingEntity entity, int sequence) {
        return isHermit(entity) && sequence(entity) <= sequence;
    }

    /** Soft cap on Knowledge per Sequence; it keeps growing but past the cap it stops adding power. */
    public static int knowledgeCap(int sequence) {
        return switch (Math.max(0, Math.min(9, sequence))) {
            case 9 -> 150;
            case 8 -> 300;
            case 7 -> 500;
            case 6 -> 750;
            case 5 -> 1000;
            case 4 -> 1500;
            case 3 -> 2000;
            case 2 -> 3000;
            case 1 -> 4000;
            default -> 5000;
        };
    }

    public static float highPower(LivingEntity entity) {
        return power(entity) / 2.2f;
    }

    public static float knowledgeFactor(LivingEntity entity) {
        int seq = sequence(entity);
        int k = Math.min(data(entity).knowledge(), knowledgeCap(seq));
        return 1f + k / 4000f;
    }

    public static float sequenceFactor(int sequence) {
        return switch (Math.max(0, Math.min(9, sequence))) {
            case 9 -> 1.0f;
            case 8 -> 1.1f;
            case 7 -> 1.25f;
            case 6 -> 1.45f;
            case 5 -> 1.7f;
            case 4 -> 2.2f;
            case 3 -> 2.6f;
            case 2 -> 3.2f;
            case 1 -> 4f;
            default -> 5f;

        };
    }

    public static float power(LivingEntity entity) {
        if (!isHermit(entity)) return sequenceFactor(Math.min(9, sequence(entity)));
        return sequenceFactor(sequence(entity)) * knowledgeFactor(entity);
    }

    public static void addKnowledge(LivingEntity entity, int amount) {
        if (amount == 0 || !(entity instanceof ServerPlayer player) || !isHermit(player)) return;
        HermitComponent data = data(player);
        int before = data.knowledge();
        data.setKnowledge(before + amount);
        sync(player);
        if (amount > 0) {
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.hermit.knowledge_gain", amount, data.knowledge()).withColor(PALE_PURPLE));
            ActingHandler.onActingEvent(player, "gain_knowledge");
        }
    }

    public static boolean spend(LivingEntity entity, float amount) {
        if (amount <= 0 || !(entity instanceof Player player) || player.hasInfiniteMaterials()) return true;
        float cost = amount * BeyonderData.getSpiritualityCostMultiplier();
        if (BeyonderData.getSpirituality(player) < cost) {
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.hermit.no_spirituality").withColor(0xFF7A7A));
            return false;
        }
        BeyonderData.reduceSpirituality(player, cost);
        return true;
    }

    public static boolean hasMyopia(LivingEntity entity) {
        return data(entity).myopiaUntil() > entity.level().getGameTime();
    }

    public static void act(LivingEntity entity, String id) {
        if (entity instanceof ServerPlayer player) ActingHandler.onActingEvent(player, id);
    }

    public static void message(LivingEntity entity, String key, Object... args) {
        if (entity instanceof Player) AbilityUtil.sendActionBar(entity, Component.translatable(key, args).withColor(PALE_PURPLE));
    }

    public static void warn(LivingEntity entity, String key, Object... args) {
        if (entity instanceof Player) AbilityUtil.sendActionBar(entity, Component.translatable(key, args).withColor(0xFF9A7A));
    }

    public static float lerp(float t, float a, float b) {
        return Mth.lerp(Mth.clamp(t, 0f, 1f), a, b);
    }

    public static boolean passiveActive(LivingEntity entity, Class<?> type) {
        return LOTMCraft.passiveAbilityHandler.getPassiveAbilitiesForEntity(entity).stream().anyMatch(type::isInstance);
    }
}
