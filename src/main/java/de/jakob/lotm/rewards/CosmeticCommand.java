package de.jakob.lotm.rewards;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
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
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.List;
import java.util.Locale;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class CosmeticCommand {

    private CosmeticCommand() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("cosmetic")
                .executes(CosmeticCommand::mine)
                .then(Commands.literal("mine").executes(CosmeticCommand::mine))
                .then(Commands.literal("wear").then(wearable().executes(ctx -> choose(ctx, true))))
                .then(Commands.literal("remove").then(wearable().executes(ctx -> choose(ctx, false))))
                .then(Commands.literal("toggle").then(wearable().executes(ctx -> choose(ctx, null))))
                .then(Commands.literal("effect")
                        .executes(ctx -> setEnabled(ctx, null))
                        .then(Commands.literal("on").executes(ctx -> setEnabled(ctx, true)))
                        .then(Commands.literal("off").executes(ctx -> setEnabled(ctx, false))))
                .then(Commands.literal("conditions")
                        .then(Commands.literal("on").executes(ctx -> setStrict(ctx, true)))
                        .then(Commands.literal("off").executes(ctx -> setStrict(ctx, false))))
                .then(Commands.literal("list")
                        .requires(source -> source.hasPermission(2))
                        .executes(CosmeticCommand::list))
                .then(Commands.literal("preview")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("effect", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(ContestRewards.allIds(), builder))
                                .executes(CosmeticCommand::preview)))
                .then(Commands.literal("spawnskin")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("skin", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                        ContestRewards.SKINS.stream().map(RewardSkin::id), builder))
                                .executes(CosmeticCommand::spawnSkin))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> wearable() {
        return Commands.argument("id", StringArgumentType.word())
                .suggests((ctx, builder) -> ctx.getSource().getEntity() instanceof ServerPlayer player
                        ? SharedSuggestionProvider.suggest(CosmeticWardrobe.available(player), builder)
                        : builder.buildFuture());
    }

    private static String describe(String id) {
        RewardCosmetic cosmetic = ContestRewards.cosmeticById(id);
        if (cosmetic != null) return cosmetic.describeConditions();
        RewardEffect effect = ContestRewards.effectById(id);
        return effect != null ? effect.describeConditions() : "";
    }

    private static int mine(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        List<String> ids = CosmeticWardrobe.available(player);
        if (ids.isEmpty()) {
            ctx.getSource().sendFailure(Component.literal("You don't have any cosmetics."));
            return 0;
        }
        CosmeticRewardComponent component = player.getData(ModAttachments.COSMETIC_REWARD_COMPONENT);
        boolean enabled = component.isEffectEnabled();
        ctx.getSource().sendSuccess(() -> Component.literal("Your cosmetics" + (enabled ? "" : " (all hidden, /cosmetic effect on)")
                + " - click one to switch it:").withStyle(ChatFormatting.GOLD), false);
        for (String id : ids) {
            boolean worn = CosmeticWardrobe.isChosen(player, id);
            MutableComponent line = Component.literal(" ")
                    .append(Component.literal(worn ? "[on] " : "[off] ").withStyle(worn ? ChatFormatting.GREEN : ChatFormatting.RED))
                    .append(Component.literal(id).withStyle(style -> style
                            .withColor(ChatFormatting.WHITE)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/cosmetic toggle " + id))
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                    Component.literal("Click to " + (worn ? "take it off" : "wear it"))))))
                    .append(Component.literal("  " + describe(id)).withStyle(ChatFormatting.GRAY));
            ctx.getSource().sendSuccess(() -> line, false);
        }
        if (CosmeticWardrobe.hasAllAccess(player)) {
            boolean strict = component.isStrictConditions();
            ctx.getSource().sendSuccess(() -> Component.literal(" All-access: pathway conditions are "
                    + (strict ? "applied (/cosmetic conditions off)" : "skipped (/cosmetic conditions on)"))
                    .withStyle(ChatFormatting.DARK_GRAY), false);
        }
        return 1;
    }

    private static int choose(CommandContext<CommandSourceStack> ctx, Boolean wear) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        String id = StringArgumentType.getString(ctx, "id");
        if (!CosmeticWardrobe.canWear(player, id)) {
            ctx.getSource().sendFailure(Component.literal("You don't have the cosmetic " + id + "."));
            return 0;
        }
        boolean worn = wear != null ? wear : !CosmeticWardrobe.isChosen(player, id);
        CosmeticWardrobe.setChosen(player, id, worn);
        boolean enabled = player.getData(ModAttachments.COSMETIC_REWARD_COMPONENT).isEffectEnabled();
        String note = !worn ? "" : "  (" + describe(id) + ")" + (enabled ? "" : " - all cosmetics are hidden, /cosmetic effect on");
        ctx.getSource().sendSuccess(() -> Component.literal(id + " ")
                .append(worn ? Component.literal("on").withStyle(ChatFormatting.GREEN) : Component.literal("off").withStyle(ChatFormatting.RED))
                .append(Component.literal(note).withStyle(ChatFormatting.GRAY)), false);
        return 1;
    }

    private static int setEnabled(CommandContext<CommandSourceStack> ctx, Boolean enable) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        List<String> ids = CosmeticWardrobe.available(player);
        if (ids.isEmpty()) {
            ctx.getSource().sendFailure(Component.literal("You don't have any cosmetics."));
            return 0;
        }
        CosmeticRewardComponent component = player.getData(ModAttachments.COSMETIC_REWARD_COMPONENT);
        boolean enabled = enable != null ? enable : !component.isEffectEnabled();
        CosmeticWardrobe.setAllEnabled(player, enabled);
        ctx.getSource().sendSuccess(() -> Component.literal("Cosmetics ")
                .append(enabled ? Component.literal("enabled").withStyle(ChatFormatting.GREEN)
                        : Component.literal("disabled").withStyle(ChatFormatting.RED)), false);
        if (enabled) {
            for (String id : ids) {
                if (!CosmeticWardrobe.isChosen(player, id)) continue;
                ctx.getSource().sendSuccess(() -> Component.literal("  " + id + ": " + describe(id)).withStyle(ChatFormatting.GRAY), false);
            }
        }
        return 1;
    }

    private static int setStrict(CommandContext<CommandSourceStack> ctx, boolean strict) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        if (!CosmeticWardrobe.hasAllAccess(player)) {
            ctx.getSource().sendFailure(Component.literal("Only all-access players can skip cosmetic conditions."));
            return 0;
        }
        CosmeticWardrobe.setStrictConditions(player, strict);
        ctx.getSource().sendSuccess(() -> Component.literal(strict
                ? "Pathway conditions now apply to the cosmetics you wear."
                : "Pathway conditions are now skipped for the cosmetics you wear."), false);
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        source.sendSuccess(() -> Component.literal("Contest effects (" + ContestRewards.EFFECTS.size() + "):").withStyle(ChatFormatting.GOLD), false);
        for (RewardEffect effect : ContestRewards.EFFECTS) {
            source.sendSuccess(() -> Component.literal(" " + effect.id + " [" + effect.fx + "] -> " + effect.owners
                    + " | " + effect.describeConditions()), false);
        }
        source.sendSuccess(() -> Component.literal("Contest cosmetics (" + ContestRewards.COSMETICS.size() + "):").withStyle(ChatFormatting.GOLD), false);
        for (RewardCosmetic cosmetic : ContestRewards.COSMETICS) {
            source.sendSuccess(() -> Component.literal(" " + cosmetic.id + " [" + cosmetic.look.name().toLowerCase(Locale.ROOT) + "] -> "
                    + cosmetic.owners + " | " + cosmetic.describeConditions()), false);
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
        if (effect == null && ContestRewards.cosmeticById(id) == null) {
            ctx.getSource().sendFailure(Component.literal("Unknown effect or cosmetic: " + id));
            return 0;
        }
        boolean on = CosmeticWardrobe.togglePreview(player, id);
        String message = !on ? "Stopped previewing " + id
                : effect != null ? "Previewing " + id + " (plays when: " + effect.describeConditions() + ")"
                : "Previewing " + id;
        ctx.getSource().sendSuccess(() -> Component.literal(message), false);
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
