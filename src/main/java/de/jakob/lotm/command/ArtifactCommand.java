package de.jakob.lotm.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import de.jakob.lotm.beyonders.artifacts.ArtifactAbilityType;
import de.jakob.lotm.beyonders.artifacts.ArtifactFormationHandler;
import de.jakob.lotm.beyonders.artifacts.LivingArtifacts;
import de.jakob.lotm.beyonders.artifacts.ArtifactGenerator;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactData;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactHandler;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;
import java.util.List;
import java.util.Random;

public class ArtifactCommand {
    private static final SuggestionProvider<CommandSourceStack> PATHWAY_SUGGESTIONS =
            (context, builder) -> SharedSuggestionProvider.suggest(BeyonderData.implementedPathways, builder);

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext buildContext) {
        dispatcher.register(Commands.literal("artifact")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("give")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("pathway", StringArgumentType.word()).suggests(PATHWAY_SUGGESTIONS)
                                        .then(Commands.argument("sequence", IntegerArgumentType.integer(0, 9))
                                                .executes(context -> give(context, null, false))
                                                .then(Commands.literal("living")
                                                        .executes(context -> give(context, null, true)))
                                                .then(Commands.argument("item", ItemArgument.item(buildContext))
                                                        .executes(context -> give(context, ItemArgument.getItem(context, "item").getItem(), false))
                                                        .then(Commands.literal("living")
                                                                .executes(context -> give(context, ItemArgument.getItem(context, "item").getItem(), true)))))))));
    }

    private static int give(CommandContext<CommandSourceStack> context, Item item, boolean living) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        String pathway = StringArgumentType.getString(context, "pathway");
        int sequence = IntegerArgumentType.getInteger(context, "sequence");
        if (!BeyonderData.pathwayInfos.containsKey(pathway) || !BeyonderData.implementedPathways.contains(pathway)) {
            source.sendFailure(Component.translatableWithFallback("lotmcraft.msg.apotheosis_preview_command.unknown_pathway_s", "Unknown pathway: %s", String.valueOf(pathway)));
            return 0;
        }
        for (ServerPlayer player : targets) {
            Random random = new Random(player.getRandom().nextLong());
            ItemStack bonded = item == null ? ItemStack.EMPTY : new ItemStack(item);
            ItemStack artifact = ArtifactFormationHandler.createArtifact(new ArtifactGenerator.Source(pathway, sequence), List.of(), ArtifactGenerator.Method.TIME, bonded, List.of(), random);
            if (item != null && !artifact.has(ModDataComponents.SEALED_ARTIFACT_BONDED)) {
                SealedArtifactData data = artifact.get(ModDataComponents.SEALED_ARTIFACT_DATA);
                artifact.set(ModDataComponents.SEALED_ARTIFACT_DATA, new SealedArtifactData(data.pathway(), data.sequence(), data.abilities(), data.negativeEffect(), ArtifactAbilityType.ofItem(item).name()));
                artifact.set(ModDataComponents.SEALED_ARTIFACT_BONDED, BuiltInRegistries.ITEM.getKey(item).toString());
                artifact.set(ModDataComponents.SEALED_ARTIFACT_NAME, SealedArtifactHandler.artifactName(item, random));
            }
            if (living && !LivingArtifacts.isLiving(artifact)) LivingArtifacts.init(artifact, List.of(pathway), random);
            artifact.set(ModDataComponents.SEALED_ARTIFACT_APPRAISED, true);
            if (!player.getInventory().add(artifact)) player.drop(artifact, false);
        }
        source.sendSuccess(() -> Component.translatableWithFallback("lotmcraft.msg.artifact_command.gave_a_s_sequence_s_artifact", "Gave a %s sequence %s artifact to %s player(s)", String.valueOf(pathway), String.valueOf(sequence), String.valueOf(targets.size())), true);
        return targets.size();
    }
}
