package de.jakob.lotm.beyonders.abilities.paragon.handler;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import de.jakob.lotm.gui.custom.manufacturing.BodyModificationMenu;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class BodyModificationConsent {
    private static final double RANGE = 8;
    private static final long EXPIRY_TICKS = 20 * 60;
    private static final Map<UUID, Request> REQUESTS = new ConcurrentHashMap<>();

    private record Request(UUID caster, long expires) {
    }

    private BodyModificationConsent() {
    }

    public static void request(ServerPlayer caster, ServerPlayer target) {
        REQUESTS.put(target.getUUID(), new Request(caster.getUUID(), caster.level().getGameTime() + EXPIRY_TICKS));
        Component accept = Component.translatable("ability.lotmcraft.body_modification.accept")
                .withStyle(style -> style.withColor(0x4CAF50).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/lotm_bodymod_accept " + caster.getUUID())));
        Component decline = Component.translatable("ability.lotmcraft.body_modification.decline")
                .withStyle(style -> style.withColor(0xF44336).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/lotm_bodymod_decline " + caster.getUUID())));
        target.sendSystemMessage(Component.translatable("ability.lotmcraft.body_modification.request", caster.getGameProfile().getName())
                .withStyle(ChatFormatting.GOLD).append(" ").append(accept).append(" ").append(decline));
        AbilityUtil.sendActionBar(caster, Component.translatable("ability.lotmcraft.body_modification.request_sent", target.getGameProfile().getName()).withStyle(ChatFormatting.GOLD));
    }

    private static int respond(ServerPlayer target, String casterId, boolean accepted) {
        UUID id;
        try {
            id = UUID.fromString(casterId);
        }
        catch (IllegalArgumentException exception) {
            return 0;
        }
        Request request = REQUESTS.get(target.getUUID());
        if (request == null || !request.caster.equals(id) || target.level().getGameTime() > request.expires) {
            REQUESTS.remove(target.getUUID());
            AbilityUtil.sendActionBar(target, Component.translatable("ability.lotmcraft.body_modification.request_expired").withStyle(ChatFormatting.GRAY));
            return 0;
        }
        REQUESTS.remove(target.getUUID());
        ServerPlayer caster = target.server.getPlayerList().getPlayer(id);
        if (caster == null) return 0;
        if (!accepted) {
            AbilityUtil.sendActionBar(caster, Component.translatable("ability.lotmcraft.body_modification.declined", target.getGameProfile().getName()).withStyle(ChatFormatting.RED));
            return 1;
        }
        if (caster.level() != target.level() || caster.distanceTo(target) > RANGE) {
            AbilityUtil.sendActionBar(target, Component.translatable("ability.lotmcraft.body_modification.too_far", caster.getGameProfile().getName()).withStyle(ChatFormatting.RED));
            return 0;
        }
        caster.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new BodyModificationMenu(containerId, inventory, target),
                Component.translatable("ability.lotmcraft.body_modification.modify_other", target.getGameProfile().getName())), buf -> buf.writeVarInt(target.getId()));
        return 1;
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("lotm_bodymod_accept")
                .then(Commands.argument("uuid", StringArgumentType.string())
                        .executes(context -> respond(context.getSource().getPlayerOrException(), StringArgumentType.getString(context, "uuid"), true))));
        dispatcher.register(Commands.literal("lotm_bodymod_decline")
                .then(Commands.argument("uuid", StringArgumentType.string())
                        .executes(context -> respond(context.getSource().getPlayerOrException(), StringArgumentType.getString(context, "uuid"), false))));
    }
}
