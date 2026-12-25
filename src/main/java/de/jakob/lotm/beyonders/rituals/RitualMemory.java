package de.jakob.lotm.beyonders.rituals;

import de.jakob.lotm.attachments.MemorizedRitualsComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

public final class RitualMemory {

    private static Map<ResourceLocation, RitualRecipe> clientRituals = new HashMap<>();

    private RitualMemory() {}

    public static boolean memorize(ServerPlayer player, ResourceLocation ritualId) {
        MemorizedRitualsComponent component = player.getData(ModAttachments.MEMORIZED_RITUALS);
        if (!component.memorize(ritualId)) {
            return false;
        }
        player.syncData(ModAttachments.MEMORIZED_RITUALS);
        AbilityUtil.sendActionBar(player, Component.translatable("ritual.lotmcraft.memorized", getDisplayName(ritualId))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        return true;
    }

    @Nullable
    public static RitualRecipe lookup(ResourceLocation id) {
        RitualRecipe ritual = RitualManager.getRituals().get(id);
        return ritual != null ? ritual : clientRituals.get(id);
    }

    public static Map<ResourceLocation, RitualRecipe> getClientRituals() {
        return clientRituals;
    }

    public static void setClientRituals(Map<ResourceLocation, RitualRecipe> rituals) {
        clientRituals = rituals;
    }

    public static Component getDisplayName(ResourceLocation id) {
        String fallback = Arrays.stream(id.getPath().split("_"))
                .filter(s -> !s.isEmpty())
                .map(s -> Character.toUpperCase(s.charAt(0)) + s.substring(1))
                .collect(Collectors.joining(" "));
        return Component.translatableWithFallback("ritual.lotmcraft.name." + id.getPath(), fallback);
    }
}
