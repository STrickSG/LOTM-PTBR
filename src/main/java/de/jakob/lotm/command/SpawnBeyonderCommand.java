package de.jakob.lotm.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import de.jakob.lotm.beyonders.quest.QuestRegistry;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.SetBeyonderAuditLog;
import de.jakob.lotm.util.playerMap.StoredData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class SpawnBeyonderCommand {
    
    private static final SuggestionProvider<CommandSourceStack> PATHWAY_SUGGESTIONS =
        (context, builder) -> SharedSuggestionProvider.suggest(BeyonderData.implementedPathways, builder);
    private static final SuggestionProvider<CommandSourceStack> QUEST_SUGGESTIONS =
        (context, builder) -> SharedSuggestionProvider.suggest(QuestRegistry.getQuests().keySet(), builder);

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("spawn_beyonder")
            .requires(source -> source.hasPermission(2)) // Requires OP level 2
            .then(Commands.argument("pathway", StringArgumentType.string())
                .suggests(PATHWAY_SUGGESTIONS)
                .then(Commands.argument("sequence", IntegerArgumentType.integer(0, 9))
                    .executes(context -> run(context, false, false, null))
                    .then(Commands.argument("hasQuest", BoolArgumentType.bool())
                        .executes(context -> run(context, BoolArgumentType.getBool(context, "hasQuest"), false, null))
                        .then(Commands.argument("hasTrades", BoolArgumentType.bool())
                            .executes(context -> run(context, BoolArgumentType.getBool(context, "hasQuest"),
                                    BoolArgumentType.getBool(context, "hasTrades"), null))
                            .then(Commands.argument("quest", StringArgumentType.word())
                                .suggests(QUEST_SUGGESTIONS)
                                .executes(context -> run(context, true, BoolArgumentType.getBool(context, "hasTrades"),
                                        StringArgumentType.getString(context, "quest")))
                            )
                        )
                    )
                )
            )
        );
    }

    private static int run(CommandContext<CommandSourceStack> context, boolean hasQuest, boolean hasTrades, String questId) {
        CommandSourceStack source = context.getSource();
        if (!(source.getEntity() instanceof LivingEntity livingEntity)) {
            source.sendFailure(Component.translatableWithFallback("lotmcraft.text.only_living_entities_can_use_this", "Only living entities can use this command!"));
            return 0;
        }

        String pathway = StringArgumentType.getString(context, "pathway");
        int sequence = IntegerArgumentType.getInteger(context, "sequence");

        return executeBeyonderCommand(source, livingEntity, pathway, sequence, hasQuest, hasTrades, questId);
    }
    
    private static int executeBeyonderCommand(CommandSourceStack source, LivingEntity target, String pathway, int sequence, boolean hasQuest, boolean hasTrades, String questId) {
        try {
            if (!BeyonderData.pathways.contains(pathway)) {
                source.sendFailure(Component.translatableWithFallback("lotmcraft.text.invalid_pathway", "Invalid pathway: %s", String.valueOf(pathway)));
                return 0;
            }
            if (questId != null && QuestRegistry.getQuest(questId) == null) {
                source.sendFailure(Component.translatableWithFallback("lotmcraft.msg.spawn_beyonder_command.unknown_quest", "Unknown quest: %s", String.valueOf(questId)));
                return 0;
            }

            BeyonderNPCEntity beyonder = new BeyonderNPCEntity(ModEntities.BEYONDER_NPC.get(), target.level(), false, BeyonderNPCEntity.RANDOM_SKIN, pathway, sequence, hasQuest, hasTrades);
            beyonder.setPlacedByCommand(questId);
            beyonder.setPos(target.getX(), target.getY(), target.getZ());
            target.level().addFreshEntity(beyonder);

            String quest = beyonder.getQuestId();
            net.minecraft.network.chat.MutableComponent message = Component.translatableWithFallback("lotmcraft.text.spawned_beyonder_with_pathway_and_sequence", "Spawned Beyonder with pathway: %s and sequence: %s", String.valueOf(pathway), String.valueOf(sequence));
            if (!quest.isEmpty()) message.append(Component.translatableWithFallback("lotmcraft.msg.spawn_beyonder_command.offering_quest", ", offering quest: %s", quest));
            if (beyonder.hasTrades()) message.append(Component.translatableWithFallback("lotmcraft.msg.spawn_beyonder_command.with_trades", ", with trades"));
            source.sendSuccess(() -> message, false);
            if (hasQuest && quest.isEmpty()) {
                source.sendFailure(Component.translatableWithFallback("lotmcraft.msg.spawn_beyonder_command.no_quest_can_be_given", "No quest can be given by a Sequence %s %s Beyonder; pass a quest id to force one.", sequence, pathway));
            }

            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.translatableWithFallback("lotmcraft.text.failed_to_spawn_beyonder", "Failed to spawn Beyonder: %s", String.valueOf(e.getMessage())));
            return 0;
        }
    }
}