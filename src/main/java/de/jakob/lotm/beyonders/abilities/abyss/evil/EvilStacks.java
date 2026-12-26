
package de.jakob.lotm.beyonders.abilities.abyss.evil;

import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public class EvilStacks {

    public static final float EVIL_THRESHOLD = 20f;
    public static final float MAX_STACKS = 100f;
    public static final float REGEN_PER_DAY = 5f;
    public static final int DAY_TICKS = 24000;
    private static final String KEY = "lotm_evil_stacks";
    private static final int COLOR = 0xFF8F34EB;
    public static boolean isEvilPathway(ServerPlayer player) {
        return BeyonderData.isEvilPathway(player);
    }
    public static boolean isEvil(ServerPlayer player) {
        return isEvilPathway(player) || get(player) >= EVIL_THRESHOLD;
    }
    public static float get(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData().getCompound(KEY);
        long now = now(player);
        boolean pathway = isEvilPathway(player);
        float points = tag.contains("points") ? tag.getFloat("points") : 0f;
        long last = tag.contains("tick") ? tag.getLong("tick") : now;
        if (pathway && now > last) {
            float regenerated = (now - last) / (float) DAY_TICKS * REGEN_PER_DAY;
            points = Math.min(MAX_STACKS, points + regenerated);
            store(player, points, now);
        } else if (!pathway && now > last) {
            // Evil stacks decay for non-Evil Pathway players.
            points = Math.max(0f, points - (now - last) / (float) DAY_TICKS * REGEN_PER_DAY);
            store(player, points, now);
        }
        if (!tag.contains("points")) {
            store(player, points, now);
        }
        return points;
    }
    public static void add(ServerPlayer player, float amount) {
        float before = get(player);
        float after = Math.min(MAX_STACKS, before + amount);
        store(player, after, now(player));
        if (before < EVIL_THRESHOLD && after >= EVIL_THRESHOLD) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.evil_stacks.sin_clings_to_you_you_are", "Sin clings to you. You are now considered evil by the order of the world.").withColor(COLOR));
        }
    }

    public static boolean spend(ServerPlayer player, float amount) {
        float current = get(player);
        if (current < amount) return false;
        store(player, current - amount, now(player));
        return true;
    }
    // Internals
    private static void store(ServerPlayer player, float points, long tick) {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("points", points);
        tag.putLong("tick", tick);
        player.getPersistentData().put(KEY, tag);
    }

    private static long now(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        return server == null ? 0L : server.overworld().getGameTime();
    }
}
