package de.jakob.lotm.beyonders.corruption.characteristic;

import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.PathwayPriorityResolver;
import de.jakob.lotm.gamerule.ModGameRules;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class CorruptedCharacteristics {
    private static final String KEY = "lotm_corruption";
    public record Corruption(String pathway, CorruptionTier tier) {}
    private CorruptedCharacteristics() {}
    public static boolean enabled(Level level) {
        return level.getGameRules().getBoolean(ModGameRules.DO_CORRUPT_CHAR);
    }
    //item data
    public static void attach(ItemStack stack, String pathway, CorruptionTier tier) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            CompoundTag corruption = new CompoundTag();
            corruption.putString("pathway", pathway);
            corruption.putInt("tier", tier.level());
            tag.put(KEY, corruption);
        });
    }
    @Nullable
    public static Corruption read(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        CompoundTag corruption = data.copyTag().getCompound(KEY);
        if (corruption.isEmpty()) return null;
        CorruptionTier tier = CorruptionTier.fromLevel(corruption.getInt("tier"));
        if (tier == CorruptionTier.NONE) return null;
        return new Corruption(corruption.getString("pathway"), tier);
    }
    public static boolean isCorrupted(ItemStack stack) {
        return read(stack) != null;
    }
    //moving corruption onto a characteristic
    public static boolean transferHighest(ServerPlayer player, ItemStack stack) {
        if (!enabled(player.level())) return false;

        CorruptionComponent component = CorruptionManager.get(player);
        int highest = 0;
        for (CorruptionTier tier : component.getPermanent().values()) highest = Math.max(highest, tier.level());
        if (highest == 0) return false;

        List<String> tied = new ArrayList<>();
        for (Map.Entry<String, CorruptionTier> entry : component.getPermanent().entrySet()) {
            if (entry.getValue().level() == highest) tied.add(entry.getKey());
        }
        String pathway = PathwayPriorityResolver.pickTierRecipient(player, tied, component);
        boolean result = pathway != null && transferPathway(player, stack, pathway);
        return result;
    }
    public static boolean transferPathway(ServerPlayer player, ItemStack stack, String pathway) {
        if (!enabled(player.level())) return false;
        CorruptionTier tier = CorruptionManager.get(player).getTier(pathway);
        if (tier == CorruptionTier.NONE) return false;
        attach(stack, pathway, tier);
        CorruptionManager.removePermanent(player, pathway);
        return true;
    }

    //taking it back
    public static void absorb(ServerPlayer player, ItemStack stack) {
        Corruption corruption = read(stack);
        if (corruption == null || !enabled(player.level())) return;
        CorruptionTier current = CorruptionManager.get(player).getTier(corruption.pathway());
        if (!corruption.tier().isAbove(current)) return;
        player.sendSystemMessage(Component.literal("The Remaining corruption seeps into you."));
        CorruptionManager.setPermanentTier(player, corruption.pathway(), corruption.tier());
    }
}