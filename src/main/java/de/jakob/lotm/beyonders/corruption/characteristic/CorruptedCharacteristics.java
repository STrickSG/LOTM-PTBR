
package de.jakob.lotm.beyonders.corruption.characteristic;

import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.corruption.ability.CorruptionImmunity;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactHandler;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactItem;
import de.jakob.lotm.beyonders.corruption.handlers.CorruptionDeathHandler;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.gamerule.ModGameRules;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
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
    private static final long SECRET = 0x1F3A9C7B2E4D6A58L;
    private static final int MARK_A = 0x5A;
    private static final int MARK_B = 0x3C;
    public record Corruption(String pathway, CorruptionTier tier) {}
    private CorruptedCharacteristics() {}
    public static boolean enabled(Level level) {
        return level.getGameRules().getBoolean(ModGameRules.DO_CORRUPT_CHAR);
    }
    // Scrambled storage
    private static long mix(long x) {
        x += 0x9E3779B97F4A7C15L;
        x = (x ^ (x >>> 30)) * 0xBF58476D1CE4E5B9L;
        x = (x ^ (x >>> 27)) * 0x94D049BB133111EBL;
        return x ^ (x >>> 31);
    }
    private static String encode(String pathway, CorruptionTier tier) {
        int index = Math.max(0, BeyonderData.pathways.indexOf(pathway));
        int[] payload = {
                tier.level(),
                index,
                MARK_A,
                MARK_B
        };
        // deterministic per (pathway, tier): a random nonce made every characteristic unique, so they never stacked
        long nonce = mix(SECRET * 31 + ((long) tier.level() << 16) + index);
        long stream = mix(nonce ^ SECRET);
        StringBuilder sb = new StringBuilder(String.format("%016x", nonce));
        for (int i = 0; i < payload.length; i++) {
            sb.append(String.format("%02x", (payload[i] ^ (int) (stream >>> (8 * i))) & 0xFF));
        }
        return sb.toString();
    }
    @Nullable
    private static Corruption decode(String text) {
        if (text.length() != 24) return null;
        try {
            long nonce = Long.parseUnsignedLong(text.substring(0, 16), 16);
            long stream = mix(nonce ^ SECRET);
            int[] payload = new int[4];
            for (int i = 0; i < 4; i++) {
                payload[i] = (Integer.parseInt(text.substring(16 + 2 * i, 18 + 2 * i), 16) ^ (int) (stream >>> (8 * i))) & 0xFF;
            }
            if (payload[2] != MARK_A || payload[3] != MARK_B) return null;
            CorruptionTier tier = CorruptionTier.fromLevel(payload[0]);
            if (tier == CorruptionTier.NONE || payload[1] >= BeyonderData.pathways.size()) return null;
            return new Corruption(BeyonderData.pathways.get(payload[1]), tier);
        } catch (NumberFormatException e) {
            return null;
        }
    }
    // Item data
    public static boolean hasStamp(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().contains(KEY);
    }
    public static void stamp(ItemStack stack) {
        if (!hasStamp(stack)) {
            write(stack, "", CorruptionTier.NONE);
            return;
        }
        // stamps written before the nonce became deterministic are rewritten so old characteristics stack too
        Corruption corruption = read(stack);
        String canonical = corruption == null ? encode("", CorruptionTier.NONE) : encode(corruption.pathway(), corruption.tier());
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data != null && !canonical.equals(data.copyTag().getString(KEY))) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(KEY, canonical));
        }
    }
    public static void attach(ItemStack stack, String pathway, CorruptionTier tier) {
        if (tier == CorruptionTier.NONE) return;
        write(stack, pathway, tier);
    }
    private static void write(ItemStack stack, String pathway, CorruptionTier tier) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(KEY, encode(pathway, tier)));
    }
    @Nullable
    public static Corruption read(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        CompoundTag tag = data.copyTag();
        return tag.contains(KEY) ? decode(tag.getString(KEY)) : null;
    }
    public static boolean isCorrupted(ItemStack stack) {return read(stack) != null;}
    public static void copy(ItemStack from, ItemStack to) {
        Corruption corruption = read(from);
        if (corruption != null) attach(to, corruption.pathway(), corruption.tier());
        else if (hasStamp(from)) stamp(to);
    }
    // Moving tier corruption onto characteristics
    public static void transferHighest(ServerPlayer player, ItemStack stack) {
        if (!enabled(player.level())) return;
        CorruptionComponent component = CorruptionManager.get(player);
        int highest = 0;
        for (CorruptionTier tier : component.getPermanent().values()) highest = Math.max(highest, tier.level());
        if (highest == 0) return;
        List<String> tied = new ArrayList<>();
        for (Map.Entry<String, CorruptionTier> entry : component.getPermanent().entrySet()) {
            if (entry.getValue().level() == highest) tied.add(entry.getKey());
        }
        String pathway = PathwayPriorityResolver.pickTierRecipient(player, tied, component);
        if (pathway != null) {
            transferPathway(player, stack, pathway);
        }
    }
    public static boolean transferPathway(ServerPlayer player, ItemStack stack, String pathway) {
        if (!enabled(player.level())) return false;
        CorruptionComponent component = CorruptionManager.get(player);
        CorruptionTier tier = component.getTier(pathway);
        if (tier == CorruptionTier.NONE) return false;
        attach(stack, pathway, tier);
        CorruptionManager.removePermanent(player, pathway);
        return true;
    }
    // Taking corruption back from characteristics
    public static void absorb(ServerPlayer player, ItemStack stack) {
        if (!enabled(player.level())) return;
        Corruption corruption = read(stack);
        if (corruption == null) return;
        CorruptionComponent component = CorruptionManager.get(player);
        CorruptionTier current = component.getTier(corruption.pathway());
        if (!corruption.tier().isAbove(current)) return;
        AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.corrupted_characteristics.the_characteristic_s_corruption_seeps_into", "The characteristic's corruption seeps into you."));
        CorruptionManager.setPermanentTier(player, corruption.pathway(), corruption.tier());
    }
    // Divination
    private static int neededSequence(CorruptionTier tier) {
        return switch (tier) {
            case NONE, MINOR -> 4;
            case NORMAL -> 5;
            case MAJOR -> 6;
            case COMPLETE -> 7;
        };
    }
    private static int strength(int sequence) {
        return 10 - sequence;
    }
    private static boolean isFatalFor(ServerPlayer player, CorruptionTier tier) {
        if (CorruptionImmunity.hasImmunity(player)) return false;
        if (tier == CorruptionTier.COMPLETE) return true;
        return tier.isAbove(CorruptionDeathHandler.getSurvivableTier(BeyonderData.getSequence(player, false, true)));
    }

    public static boolean tryDivine(ServerPlayer player, Ability divination) {
        ItemStack held = player.getMainHandItem();
        if (held.getItem() instanceof SealedArtifactItem && held.has(ModDataComponents.SEALED_ARTIFACT_DATA)) {
            Corruption corruption = read(held);
            CorruptionTier tier = corruption == null ? CorruptionTier.NONE : corruption.tier();
            int grade = SealedArtifactHandler.getGrade(held.get(ModDataComponents.SEALED_ARTIFACT_DATA).sequence());
            Component text = AbilityUtil.getSeqWithArt(player, divination) > neededSequence(tier)
                    ? Component.translatableWithFallback("lotmcraft.msg.corrupted_characteristics.no_danger_was_divined", "No danger was divined.")
                    : Component.translatable(corruption == null ? "lotm.sealed_artifact.divined" : "lotm.sealed_artifact.divined_corrupted", grade);
            AbilityUtil.sendActionBar(player, text.copy().withColor(0xa3a3ff));
            return true;
        }
        if (!(held.getItem() instanceof BeyonderCharacteristicItem)) return false;

        Corruption corruption = read(held);
        CorruptionTier tier = corruption == null ? CorruptionTier.NONE : corruption.tier();
        int power = strength(AbilityUtil.getSeqWithArt(player, divination));
        int needed = strength(neededSequence(tier));

        net.minecraft.network.chat.MutableComponent text;
        if (power < needed || corruption == null) {
            text = Component.translatableWithFallback("lotmcraft.msg.corrupted_characteristics.no_danger_was_divined", "No danger was divined.");
        } else if (power >= needed * 1.5f) {
            text = isFatalFor(player, tier) ? Component.translatableWithFallback("lotmcraft.msg.corrupted_characteristics.fatal", "This characteristic is fatally corrupted to you.") : Component.translatableWithFallback("lotmcraft.msg.corrupted_characteristics.corrupted", "This characteristic is corrupted.");
        } else {
            text = Component.translatableWithFallback("lotmcraft.msg.corrupted_characteristics.is", "This characteristic is...");
        }
        AbilityUtil.sendActionBar(player, text.withColor(0xa3a3ff));
        return true;
    }
}
