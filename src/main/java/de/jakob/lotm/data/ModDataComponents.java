package de.jakob.lotm.data;

import de.jakob.lotm.beyonders.abilities.paragon.handler.SchematicData;
import de.jakob.lotm.beyonders.abilities.paragon.handler.SchematicPlacement;
import com.mojang.serialization.Codec;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactData;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.nbt.CompoundTag;

import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public class ModDataComponents {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENT_TYPES =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, LOTMCraft.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> IS_RECORDED =
            DATA_COMPONENT_TYPES.register("is_recorded", () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> IS_REPLICATED =
            DATA_COMPONENT_TYPES.register("is_replicated", () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> IS_STOLEN =
            DATA_COMPONENT_TYPES.register("is_stolen", () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> IS_TRAP =
            DATA_COMPONENT_TYPES.register("is_trap", () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ABILITY_USES =
            DATA_COMPONENT_TYPES.register("ability_uses", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> BLOOD_OWNER =
            DATA_COMPONENT_TYPES.register("blood_owner", () -> DataComponentType.<String>builder()
                    .persistent(Codec.STRING)
                    .build());

    public static final Supplier<DataComponentType<Map<String, String>>> EXCAVATED_BLOCKS =
            DATA_COMPONENT_TYPES.register("excavated_blocks",
                    () -> DataComponentType.<Map<String, String>>builder()
                            .persistent(Codec.unboundedMap(Codec.STRING, Codec.STRING))
                            .networkSynchronized(ByteBufCodecs.map(
                                    java.util.HashMap::new,
                                    ByteBufCodecs.STRING_UTF8,
                                    ByteBufCodecs.STRING_UTF8
                            ))
                            .build()
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SealedArtifactData>> SEALED_ARTIFACT_DATA =
            DATA_COMPONENT_TYPES.register("sealed_artifact_data",
                    () -> DataComponentType.<SealedArtifactData>builder()
                            .persistent(SealedArtifactData.CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SEALED_ARTIFACT_SELECTED =
            DATA_COMPONENT_TYPES.register("sealed_artifact_selected",
                    () -> DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> SEALED_ARTIFACT_BASE_TYPE =
            DATA_COMPONENT_TYPES.register("sealed_artifact_base_type",
                    () -> DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> SEALED_ARTIFACT_GENERATED =
            DATA_COMPONENT_TYPES.register("sealed_artifact_generated",
                    () -> DataComponentType.<Boolean>builder()
                            .persistent(Codec.BOOL)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SEALED_ARTIFACT_GENERATED_SEQ =
            DATA_COMPONENT_TYPES.register("sealed_artifact_generated_seq",
                    () -> DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> SEALED_ARTIFACT_GENERATED_PATH =
            DATA_COMPONENT_TYPES.register("sealed_artifact_generated_path",
                    () -> DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> SEALED_ARTIFACT_CALMED_UNTIL =
            DATA_COMPONENT_TYPES.register("sealed_artifact_calmed_until",
                    () -> DataComponentType.<Long>builder()
                            .persistent(Codec.LONG)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> SEALED_ARTIFACT_NEXT_PULSE =
            DATA_COMPONENT_TYPES.register("sealed_artifact_next_pulse",
                    () -> DataComponentType.<Long>builder()
                            .persistent(Codec.LONG)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> SEALED_ARTIFACT_LAST_FED =
            DATA_COMPONENT_TYPES.register("sealed_artifact_last_fed",
                    () -> DataComponentType.<Long>builder()
                            .persistent(Codec.LONG)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> SEALED_ARTIFACT_NAME =
            DATA_COMPONENT_TYPES.register("sealed_artifact_name",
                    () -> DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> FORGOTTEN_ITEM =
            DATA_COMPONENT_TYPES.register("forgotten_item",
                    () -> DataComponentType.<Boolean>builder()
                            .persistent(Codec.BOOL)
                            .networkSynchronized(ByteBufCodecs.BOOL)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> SEALED_ARTIFACT_APPRAISED =
            DATA_COMPONENT_TYPES.register("sealed_artifact_appraised",
                    () -> DataComponentType.<Boolean>builder()
                            .persistent(Codec.BOOL)
                            .networkSynchronized(ByteBufCodecs.BOOL)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> SEALED_ARTIFACT_SEALED =
            DATA_COMPONENT_TYPES.register("sealed_artifact_sealed",
                    () -> DataComponentType.<Boolean>builder()
                            .persistent(Codec.BOOL)
                            .networkSynchronized(ByteBufCodecs.BOOL)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> SEALED_ARTIFACT_GENERATED_FAILED =
            DATA_COMPONENT_TYPES.register("sealed_artifact_generated_failed",
                    () -> DataComponentType.<Boolean>builder()
                            .persistent(Codec.BOOL)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> TRACKED_ID =
            DATA_COMPONENT_TYPES.register("tracked_id",
                    () -> DataComponentType.<UUID>builder()
                            .persistent(UUIDUtil.CODEC)
                            .networkSynchronized(UUIDUtil.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> CONCEALED_BUNDLE_OWNER =
            DATA_COMPONENT_TYPES.register("concealed_bundle_owner",
                    () -> DataComponentType.<UUID>builder()
                            .persistent(UUIDUtil.CODEC)
                            .networkSynchronized(UUIDUtil.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CONCEALED_BUNDLE_SIZE =
            DATA_COMPONENT_TYPES.register("concealed_bundle_size",
                    () -> DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CONCEALED_BUNDLE_OPENS =
            DATA_COMPONENT_TYPES.register("concealed_bundle_opens",
                    () -> DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CONCEALED_BUNDLE_ID =
            DATA_COMPONENT_TYPES.register("concealed_bundle_id",
                    () -> DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build());

    // Data component for storing the center position of excavation
    public static final Supplier<DataComponentType<String>> EXCAVATION_CENTER =
            DATA_COMPONENT_TYPES.register("excavation_center",
                    () -> DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                            .build()
            );

    public static final Supplier<DataComponentType<String>> RITUAL_ID =
            DATA_COMPONENT_TYPES.register("ritual_id",
                    () -> DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                            .build()
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> BLOOD_PATHWAY =
            DATA_COMPONENT_TYPES.register("blood_pathway",
                    () -> DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> BLOOD_SEQUENCE =
            DATA_COMPONENT_TYPES.register("blood_sequence",
                    () -> DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> CHARM_ABILITY =
            DATA_COMPONENT_TYPES.register("charm_ability",
                    () -> DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> CHARM_ACTIVE =
            DATA_COMPONENT_TYPES.register("charm_active",
                    () -> DataComponentType.<Boolean>builder()
                            .persistent(Codec.BOOL)
                            .networkSynchronized(ByteBufCodecs.BOOL)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHARM_SUB =
            DATA_COMPONENT_TYPES.register("charm_sub",
                    () -> DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> MYTHICAL_WEAPON =
            DATA_COMPONENT_TYPES.register("mythical_weapon",
                    () -> DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> MYTHICAL_EXPIRES =
            DATA_COMPONENT_TYPES.register("mythical_expires",
                    () -> DataComponentType.<Long>builder()
                            .persistent(Codec.LONG)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CustomData>> GOLEM_DATA =
            DATA_COMPONENT_TYPES.register("golem_data",
                    () -> DataComponentType.<CustomData>builder()
                            .persistent(CustomData.CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> KNOWLEDGE_SPIRIT =
            DATA_COMPONENT_TYPES.register("knowledge_spirit",
                    () -> DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> INSTALLED_ARTIFACT_OWNER =
            DATA_COMPONENT_TYPES.register("installed_artifact_owner",
                    () -> DataComponentType.<UUID>builder()
                            .persistent(UUIDUtil.CODEC)
                            .networkSynchronized(UUIDUtil.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> MANUFACTURED_EXPIRES =
            DATA_COMPONENT_TYPES.register("manufactured_expires",
                    () -> DataComponentType.<Long>builder()
                            .persistent(Codec.LONG)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> SEALED_ARTIFACT_BONDED =
            DATA_COMPONENT_TYPES.register("sealed_artifact_bonded",
                    () -> DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> SEALED_UNTIL =
            DATA_COMPONENT_TYPES.register("sealed_until",
                    () -> DataComponentType.<Long>builder()
                            .persistent(Codec.LONG)
                            .networkSynchronized(ByteBufCodecs.VAR_LONG)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CompoundTag>> LIVING_ARTIFACT =
            DATA_COMPONENT_TYPES.register("living_artifact",
                    () -> DataComponentType.<CompoundTag>builder()
                            .persistent(CompoundTag.CODEC)
                            .networkSynchronized(ByteBufCodecs.COMPOUND_TAG)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SEALED_ARTIFACT_DURABILITY =
            DATA_COMPONENT_TYPES.register("sealed_artifact_durability",
                    () -> DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> SEALED_ARTIFACT_LAST_STRAIN =
            DATA_COMPONENT_TYPES.register("sealed_artifact_last_strain",
                    () -> DataComponentType.<Long>builder()
                            .persistent(Codec.LONG)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> DECAY_STARTED =
            DATA_COMPONENT_TYPES.register("decay_started",
                    () -> DataComponentType.<Long>builder()
                            .persistent(Codec.LONG)
                            .networkSynchronized(ByteBufCodecs.VAR_LONG)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> NO_DECAY =
            DATA_COMPONENT_TYPES.register("no_decay",
                    () -> DataComponentType.<Boolean>builder()
                            .persistent(Codec.BOOL)
                            .networkSynchronized(ByteBufCodecs.BOOL)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> DECAY_PAUSED =
            DATA_COMPONENT_TYPES.register("decay_paused",
                    () -> DataComponentType.<Long>builder()
                            .persistent(Codec.LONG)
                            .networkSynchronized(ByteBufCodecs.VAR_LONG)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SchematicData>> SCHEMATIC_DATA =
            DATA_COMPONENT_TYPES.register("schematic_data",
                    () -> DataComponentType.<SchematicData>builder()
                            .persistent(SchematicData.CODEC)
                            .networkSynchronized(SchematicData.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SchematicPlacement>> SCHEMATIC_PLACEMENT =
            DATA_COMPONENT_TYPES.register("schematic_placement",
                    () -> DataComponentType.<SchematicPlacement>builder()
                            .persistent(SchematicPlacement.CODEC)
                            .networkSynchronized(SchematicPlacement.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> INSTALLED_TOOL =
            DATA_COMPONENT_TYPES.register("installed_tool",
                    () -> DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> MYTHICAL_EMOTION =
            DATA_COMPONENT_TYPES.register("mythical_emotion",
                    () -> DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> MYTHICAL_CREATOR =
            DATA_COMPONENT_TYPES.register("mythical_creator",
                    () -> DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                            .build());

    // Hermit: the spell inside a scroll, the power its writer gave it, and whose portrait a Mystery Pryer drew
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> HERMIT_SPELL =
            DATA_COMPONENT_TYPES.register("hermit_spell",
                    () -> DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> HERMIT_SPELL_POWER =
            DATA_COMPONENT_TYPES.register("hermit_spell_power",
                    () -> DataComponentType.<Float>builder()
                            .persistent(Codec.FLOAT)
                            .networkSynchronized(ByteBufCodecs.FLOAT)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> PORTRAIT_TARGET =
            DATA_COMPONENT_TYPES.register("portrait_target",
                    () -> DataComponentType.<UUID>builder()
                            .persistent(UUIDUtil.CODEC)
                            .networkSynchronized(UUIDUtil.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> PORTRAIT_NAME =
            DATA_COMPONENT_TYPES.register("portrait_name",
                    () -> DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> FAIRY_TALE =
            DATA_COMPONENT_TYPES.register("fairy_tale",
                    () -> DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> CARD_PATHWAY =
            DATA_COMPONENT_TYPES.register("card_pathway",
                    () -> DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                            .build());

    public static void register(IEventBus eventBus) {
        DATA_COMPONENT_TYPES.register(eventBus);
    }
}
