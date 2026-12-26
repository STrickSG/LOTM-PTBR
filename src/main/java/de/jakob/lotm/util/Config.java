package de.jakob.lotm.util;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class Config
{
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    private static final ModConfigSpec.ConfigValue<List<? extends String>> BANNED_BIOMES = BUILDER
            .comment("A list of biomes to ban npc spawn.")
            .defineListAllowEmpty("banned_biomes", List.of("minecraft:mushroom_fields", "minecraft:deep_dark"),
                    obj -> obj instanceof String && ((String) obj).contains(":"));

    private static final ModConfigSpec.ConfigValue<List<? extends String>> BANNED_SUMMONED_ITEMS = BUILDER
            .comment("A list of items to ban from being summoned by historical summon.")
            .defineListAllowEmpty("banned_summoned_items", List.of(),
                    obj -> obj instanceof String && ((String) obj).contains(":"));


    static {
        BUILDER.comment("Spawn rates. Multipliers scale the spawn weight of this mod's natural spawns (1.0 = default, 0 = disabled).",
                "Changes take effect after a world/server restart.").push("spawning");
    }

    public static final ModConfigSpec.DoubleValue BEYONDER_SPAWN_RATE_MULTIPLIER = BUILDER
            .comment("Spawn rate multiplier for Beyonder NPCs.")
            .defineInRange("beyonder_spawn_rate_multiplier", 1.0, 0.0, 100.0);

    public static final ModConfigSpec.DoubleValue MOB_SPAWN_RATE_MULTIPLIER = BUILDER
            .comment("Spawn rate multiplier for all other mobs of this mod (spirit world creatures, grim reapers, ...).")
            .defineInRange("mob_spawn_rate_multiplier", 1.0, 0.0, 100.0);

    static {
        BUILDER.pop();
        BUILDER.push("beyonder_npcs");
    }

    public static final ModConfigSpec.DoubleValue BEYONDER_QUEST_CHANCE_MULTIPLIER = BUILDER
            .comment("Multiplier for the chance that a newly spawned rogue Beyonder offers a quest (1.0 = default 55% base chance, 0 = never).",
                    "Quests are rolled before trades, so raising this also lowers how many Beyonders can get trades.")
            .defineInRange("beyonder_quest_chance_multiplier", 1.0, 0.0, 100.0);

    public static final ModConfigSpec.DoubleValue BEYONDER_TRADE_CHANCE_MULTIPLIER = BUILDER
            .comment("Multiplier for the chance that a newly spawned rogue Beyonder offers trades (1.0 = default 7.5% base chance, 0 = never).",
                    "Only Beyonders that didn't roll a quest can get trades.")
            .defineInRange("beyonder_trade_chance_multiplier", 1.0, 0.0, 100.0);

    static {
        BUILDER.pop();
        BUILDER.comment("Law of Beyonder Characteristics Convergence.",
                "Time (in seconds) a Beyonder has to spend in the overworld before convergence can start attracting other Beyonders.").push("convergence");
    }

    public static final ModConfigSpec.IntValue CONVERGENCE_TIME_LOW_SEQUENCES = BUILDER
            .comment("Time for Sequence 9 - 7.")
            .defineInRange("convergence_time_seq_9_to_7", 60 * 35, 0, Integer.MAX_VALUE / 20);

    public static final ModConfigSpec.IntValue CONVERGENCE_TIME_MID_SEQUENCES = BUILDER
            .comment("Time for Sequence 6 - 5.")
            .defineInRange("convergence_time_seq_6_to_5", 60 * 55, 0, Integer.MAX_VALUE / 20);

    public static final ModConfigSpec.IntValue CONVERGENCE_TIME_HIGH_SEQUENCES = BUILDER
            .comment("Time for Sequence 4 - 0.")
            .defineInRange("convergence_time_seq_4_to_0", 60 * 90, 0, Integer.MAX_VALUE / 20);

    public static final ModConfigSpec.DoubleValue SLOT_HOLDER_CHANCE = BUILDER
            .comment("Chance for each pathway to get a Sequence 1 - 3 Beyonder spawned in the world when it is first created. They hold sequence slots until killed")
            .defineInRange("slot_holder_chance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SLOT_HOLDER_RADIUS = BUILDER
            .comment("Maximum distance in blocks from the world spawn at which these Beyonders are spawned.")
            .defineInRange("slot_holder_radius", 8000, 100, 999999999);

    public static final ModConfigSpec.IntValue SLOT_HOLDER_WEIGHT_OVERWORLD = BUILDER
            .comment("Weight for placing such a Beyonder in the Overworld.")
            .defineInRange("slot_holder_weight_overworld", 6, 0, 100);

    public static final ModConfigSpec.IntValue SLOT_HOLDER_WEIGHT_NETHER = BUILDER
            .comment("Weight for placing such a Beyonder in the Nether. Its distance is divided by 8.")
            .defineInRange("slot_holder_weight_nether", 3, 0, 100);

    public static final ModConfigSpec.IntValue SLOT_HOLDER_WEIGHT_END = BUILDER
            .comment("Weight for placing such a Beyonder on the outer End islands.")
            .defineInRange("slot_holder_weight_end", 1, 0, 100);

    public static final ModConfigSpec.BooleanValue OFFLINE_PENALTY_ENABLED = BUILDER
            .comment("Whether players who stay offline too long while holding Sealed Artifacts, or while at Sequence 4 or higher, lose their artifacts and Sequences. Every extra day offline lowers their Sequence by one, past Sequence 9 they stop being Beyonders. Does not work in singleplayer.")
            .define("offline_penalty_enabled", true);

    public static final ModConfigSpec.IntValue OFFLINE_PENALTY_DAYS_SEQ_0 = BUILDER
            .comment("Days a Sequence 0 player may stay offline before the penalty applies.")
            .defineInRange("offline_penalty_days_seq_0", 3, 1, 365);

    public static final ModConfigSpec.IntValue OFFLINE_PENALTY_DAYS_SEQ_1 = BUILDER
            .comment("Days a Sequence 1 player may stay offline before the penalty applies.")
            .defineInRange("offline_penalty_days_seq_1", 4, 1, 365);

    public static final ModConfigSpec.IntValue OFFLINE_PENALTY_DAYS_SEQ_2 = BUILDER
            .comment("Days a Sequence 2 player may stay offline before the penalty applies.")
            .defineInRange("offline_penalty_days_seq_2", 5, 1, 365);

    public static final ModConfigSpec.IntValue OFFLINE_PENALTY_DAYS_SEQ_3 = BUILDER
            .comment("Days a Sequence 3 player may stay offline before the penalty applies.")
            .defineInRange("offline_penalty_days_seq_3", 6, 1, 365);

    public static final ModConfigSpec.IntValue OFFLINE_PENALTY_DAYS_SEQ_4 = BUILDER
            .comment("Days a Sequence 4 player may stay offline before the penalty applies.")
            .defineInRange("offline_penalty_days_seq_4", 7, 1, 365);

    public static final ModConfigSpec.IntValue OFFLINE_PENALTY_DAYS_SEQ_5 = BUILDER
            .comment("Days a Sequence 5 player may stay offline before the penalty applies.")
            .defineInRange("offline_penalty_days_seq_5", 365, 1, 365);

    public static final ModConfigSpec.IntValue OFFLINE_PENALTY_DAYS_SEQ_6 = BUILDER
            .comment("Days a Sequence 6 player may stay offline before the penalty applies.")
            .defineInRange("offline_penalty_days_seq_6", 365, 1, 365);

    public static final ModConfigSpec.IntValue OFFLINE_PENALTY_DAYS_SEQ_7 = BUILDER
            .comment("Days a Sequence 7 player may stay offline before the penalty applies.")
            .defineInRange("offline_penalty_days_seq_7", 365, 1, 365);

    public static final ModConfigSpec.IntValue OFFLINE_PENALTY_DAYS_SEQ_8 = BUILDER
            .comment("Days a Sequence 8 player may stay offline before the penalty applies.")
            .defineInRange("offline_penalty_days_seq_8", 365, 1, 365);

    public static final ModConfigSpec.IntValue OFFLINE_PENALTY_DAYS_SEQ_9 = BUILDER
            .comment("Days a Sequence 9 player may stay offline before the penalty applies.")
            .defineInRange("offline_penalty_days_seq_9", 365, 1, 365);

    static {
        BUILDER.pop();
        BUILDER.push("spirituality");
    }

    public static final ModConfigSpec.DoubleValue SPIRITUALITY_COST_MULTIPLIER = BUILDER
            .comment("Multiplier for all spirituality players lose (ability costs, toggle upkeep, drains). 1.0 = default, 0 = free.")
            .defineInRange("spirituality_cost_multiplier", 1.0, 0.0, 100.0);

    static {
        BUILDER.pop();
        BUILDER.push("characteristic_passing");
    }

    public static final ModConfigSpec.BooleanValue ENABLE_CHARACTERISTIC_PASSING = BUILDER
            .comment("Lets a player look at another player and use /lotm_pass_characteristic to duel in minigames, share a blessing and pass on a characteristic stack.")
            .define("enable_characteristic_passing", false);

    static {
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    public static Set<ResourceLocation> biomes;
    public static Set<ResourceLocation> items;

    public static int offlinePenaltyDays(int sequence) {
        return switch (Math.max(0, Math.min(9, sequence))) {
            case 0 -> OFFLINE_PENALTY_DAYS_SEQ_0.get();
            case 1 -> OFFLINE_PENALTY_DAYS_SEQ_1.get();
            case 2 -> OFFLINE_PENALTY_DAYS_SEQ_2.get();
            case 3 -> OFFLINE_PENALTY_DAYS_SEQ_3.get();
            case 4 -> OFFLINE_PENALTY_DAYS_SEQ_4.get();
            case 5 -> OFFLINE_PENALTY_DAYS_SEQ_5.get();
            case 6 -> OFFLINE_PENALTY_DAYS_SEQ_6.get();
            case 7 -> OFFLINE_PENALTY_DAYS_SEQ_7.get();
            case 8 -> OFFLINE_PENALTY_DAYS_SEQ_8.get();
            default -> OFFLINE_PENALTY_DAYS_SEQ_9.get();
        };
    }

    @SubscribeEvent
    static void onLoad(final ModConfigEvent event)
    {
        // Other configs of this mod (e.g. the client config) fire this event too,
        // possibly before this spec is loaded.
        if (event.getConfig().getSpec() != SPEC || event instanceof ModConfigEvent.Unloading) return;

        biomes = Config.BANNED_BIOMES.get().stream()
                .map(ResourceLocation::parse)
                .collect(Collectors.toSet());

        items = Config.BANNED_SUMMONED_ITEMS.get().stream()
                .map(ResourceLocation::parse)
                .collect(Collectors.toSet());
    }
}
