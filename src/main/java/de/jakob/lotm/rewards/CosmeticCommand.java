package de.jakob.lotm.rewards;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.CosmeticRewardComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.List;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class CosmeticCommand {

    private CosmeticCommand() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("cosmetic")
                .then(Commands.literal("effect")
                        .executes(ctx -> setEffect(ctx, null))
                        .then(Commands.literal("on").executes(ctx -> setEffect(ctx, true)))
                        .then(Commands.literal("off").executes(ctx -> setEffect(ctx, false))))
                .then(Commands.literal("list")
                        .requires(source -> source.hasPermission(2))
                        .executes(CosmeticCommand::list))
                .then(Commands.literal("preview")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("effect", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                        ContestRewards.EFFECTS.stream().map(effect -> effect.id), builder))
                                .executes(CosmeticCommand::preview)))
                .then(Commands.literal("spawnskin")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("skin", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                        ContestRewards.SKINS.stream().map(RewardSkin::id), builder))
                                .executes(CosmeticCommand::spawnSkin))));
    }

    private static int setEffect(CommandContext<CommandSourceStack> ctx, Boolean enable) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        List<RewardEffect> effects = RewardEffectHandler.ownedEffects(player);
        if (effects.isEmpty()) {
            ctx.getSource().sendFailure(Component.literal("You don't have a cosmetic effect."));
            return 0;
        }
        CosmeticRewardComponent component = player.getData(ModAttachments.COSMETIC_REWARD_COMPONENT);
        boolean enabled = enable != null ? enable : !component.isEffectEnabled();
        component.setEffectEnabled(enabled);
        ctx.getSource().sendSuccess(() -> Component.literal("Cosmetic effect ")
                .append(enabled ? Component.literal("enabled").withStyle(ChatFormatting.GREEN)
                        : Component.literal("disabled").withStyle(ChatFormatting.RED)), false);
        if (enabled) {
            for (RewardEffect effect : effects) {
                ctx.getSource().sendSuccess(() -> Component.literal("  plays when: " + effect.describeConditions())
                        .withStyle(ChatFormatting.GRAY), false);
            }
        }
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        source.sendSuccess(() -> Component.literal("Contest effects (" + ContestRewards.EFFECTS.size() + "):").withStyle(ChatFormatting.GOLD), false);
        for (RewardEffect effect : ContestRewards.EFFECTS) {
            source.sendSuccess(() -> Component.literal(" " + effect.id + " [" + effect.fx + "] -> " + effect.owners
                    + " | " + effect.describeConditions()), false);
        }
        source.sendSuccess(() -> Component.literal("Contest NPC skins (" + ContestRewards.SKINS.size() + ", "
                + Math.round(ContestRewards.SKIN_CHANCE * 100) + "% chance):").withStyle(ChatFormatting.GOLD), false);
        for (RewardSkin skin : ContestRewards.SKINS) {
            source.sendSuccess(() -> Component.literal(" " + skin.id() + " by " + skin.owner() + (skin.slim() ? " (slim)" : "")
                    + (skin.pathways().isEmpty() ? " | any pathway" : " | " + String.join("/", skin.pathways()))), false);
        }
        return 1;
    }

    private static int preview(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        String id = StringArgumentType.getString(ctx, "effect");
        RewardEffect effect = ContestRewards.effectById(id);
        if (effect == null) {
            ctx.getSource().sendFailure(Component.literal("Unknown effect: " + id));
            return 0;
        }
        boolean on = RewardEffectHandler.togglePreview(player, effect);
        ctx.getSource().sendSuccess(() -> Component.literal(on
                ? "Previewing " + id + " (plays when: " + effect.describeConditions() + ")"
                : "Stopped previewing " + id), false);
        return 1;
    }

    private static int spawnSkin(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        String id = StringArgumentType.getString(ctx, "skin");
        RewardSkin skin = ContestRewards.skinById(id);
        if (skin == null) {
            ctx.getSource().sendFailure(Component.literal("Unknown skin: " + id));
            return 0;
        }
        String pathway = skin.pathways().isEmpty() ? "none" : skin.pathways().iterator().next();
        BeyonderNPCEntity npc = new BeyonderNPCEntity(ModEntities.BEYONDER_NPC.get(), player.level(), false,
                skin.skinName(), pathway, 9, false, false);
        npc.setPos(player.getX(), player.getY(), player.getZ());
        player.level().addFreshEntity(npc);
        ctx.getSource().sendSuccess(() -> Component.literal("Spawned an NPC wearing " + id), false);
        return 1;
    }
}
