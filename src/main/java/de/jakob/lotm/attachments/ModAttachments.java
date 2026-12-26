package de.jakob.lotm.attachments;

import io.netty.buffer.ByteBuf;
import java.util.List;
import com.mojang.serialization.Codec;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.acting.method.ActingState;
import de.jakob.lotm.beyonders.acting.method.trouble.TroubleHolder;
import de.jakob.lotm.faction.FactionData;
import de.jakob.lotm.util.helper.subordinates.SubordinateComponent;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import de.jakob.lotm.beyonders.permanentWounds.WoundData;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

public class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = 
        DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, LOTMCraft.MOD_ID);

    public static final Supplier<AttachmentType<MarionetteComponent>> MARIONETTE_COMPONENT =
            ATTACHMENT_TYPES.register("marionette_component", () ->
                    AttachmentType.builder(MarionetteComponent::new)
                            .serialize(MarionetteComponent.SERIALIZER)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<ActingState>> ACTING_STATE =
            ATTACHMENT_TYPES.register("acting_state", () ->
                    AttachmentType.builder(ActingState::new)
                            .serialize(ActingState.SERIALIZER)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<TroubleHolder>> TROUBLE =
            ATTACHMENT_TYPES.register("acting_trouble", () ->
                    AttachmentType.builder(TroubleHolder::new)
                            .serialize(TroubleHolder.SERIALIZER)
                            .build()
            );

    public static final Supplier<AttachmentType<Set<ResourceLocation>>> SEEN_TITLES = ATTACHMENT_TYPES.register("seen_titles",
            () -> AttachmentType.<Set<ResourceLocation>>builder(() -> new HashSet<>())
                    .serialize(ResourceLocation.CODEC.listOf().xmap(l -> (Set<ResourceLocation>) new HashSet<>(l), s -> java.util.List.copyOf(s)))
                    .copyOnDeath()
                    .build());


    public static final Supplier<AttachmentType<List<ItemStack>>> ARTIFACT_DESIGNS = ATTACHMENT_TYPES.register("artifact_designs",
            () -> AttachmentType.<List<ItemStack>>builder(() -> List.of())
                    .serialize(ItemStack.CODEC.listOf())
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<WoundData>> WOUNDS = ATTACHMENT_TYPES.register("wounds",
            () -> AttachmentType.builder(WoundData::new)
                    .serialize(WoundData.CODEC)
                    .sync(WoundData.STREAM_CODEC)
                    .build());

    public static final Supplier<AttachmentType<Set<String>>> BODY_MODIFICATIONS = ATTACHMENT_TYPES.register("body_modifications",
            () -> AttachmentType.<Set<String>>builder(() -> new HashSet<>())
                    .serialize(Codec.STRING.listOf().xmap(l -> (Set<String>) new HashSet<>(l), s -> List.copyOf(s)))
                    .sync(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.<ByteBuf, String, Set<String>>collection(HashSet::new)))
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<String>> DARKNESS_BLOODLINE = ATTACHMENT_TYPES.register("darkness_bloodline",
            () -> AttachmentType.builder(() -> "")
                    .serialize(Codec.STRING)
                    .sync(ByteBufCodecs.STRING_UTF8)
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<String>> GOLEM_DISGUISE = ATTACHMENT_TYPES.register("golem_disguise",
            () -> AttachmentType.builder(() -> "")
                    .serialize(Codec.STRING)
                    .sync(ByteBufCodecs.STRING_UTF8)
                    .build());

    public static final Supplier<AttachmentType<CompoundTag>> CIVILIZATION_ANCHOR = ATTACHMENT_TYPES.register("civilization_anchor",
            () -> AttachmentType.builder(() -> new CompoundTag())
                    .serialize(CompoundTag.CODEC)
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<List<ItemStack>>> RETURNING_ARTIFACTS = ATTACHMENT_TYPES.register("returning_artifacts",
            () -> AttachmentType.<List<ItemStack>>builder(() -> List.of())
                    .serialize(ItemStack.CODEC.listOf())
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<List<ItemStack>>> INSTALLED_TOOLS = ATTACHMENT_TYPES.register("installed_tools",
            () -> AttachmentType.<List<ItemStack>>builder(() -> List.of())
                    .serialize(ItemStack.CODEC.listOf())
                    .sync(ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()))
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<List<ItemStack>>> INSTALLED_ARTIFACTS = ATTACHMENT_TYPES.register("installed_artifacts",
            () -> AttachmentType.<List<ItemStack>>builder(() -> List.of())
                    .serialize(ItemStack.CODEC.listOf())
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<List<String>>> WRATH_GRANTED_ABILITIES = ATTACHMENT_TYPES.register("wrath_granted_abilities",
            () -> AttachmentType.<List<String>>builder(() -> List.of())
                    .serialize(Codec.STRING.listOf())
                    .sync(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()))
                    .build());

    public static final Supplier<AttachmentType<List<String>>> INSTALLED_ABILITIES = ATTACHMENT_TYPES.register("installed_abilities",
            () -> AttachmentType.<List<String>>builder(() -> List.of())
                    .serialize(Codec.STRING.listOf())
                    .sync(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()))
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<ItemStack>> INSTALLED_ARTIFACT = ATTACHMENT_TYPES.register("installed_artifact",
            () -> AttachmentType.builder(() -> ItemStack.EMPTY)
                    .serialize(ItemStack.OPTIONAL_CODEC)
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<Set<ResourceLocation>>> INSIDE_NOW = ATTACHMENT_TYPES.register("inside_now",
            () -> AttachmentType.<Set<ResourceLocation>>builder(() -> new HashSet<>()).build());

    public static final Supplier<AttachmentType<MarionetteOwnerComponent>> MARIONETTE_OWNER_COMPONENT =
            ATTACHMENT_TYPES.register("marionette_owner_component", () ->
                    AttachmentType.builder(MarionetteOwnerComponent::new)
                            .serialize(MarionetteOwnerComponent.SERIALIZER)
                            .copyOnDeath()
                            .build()
            );

    // Error parasitism: the parasite's own state (synced to that player only) and the mark on a host entity
    public static final Supplier<AttachmentType<de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteState>> PARASITE_STATE =
            ATTACHMENT_TYPES.register("parasite_state", () ->
                    AttachmentType.serializable(de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteState::new)
                            .sync((holder, to) -> holder == to, de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteState.STREAM_CODEC)
                            .build()
            );

    public static final Supplier<AttachmentType<de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteHostData>> PARASITE_HOST =
            ATTACHMENT_TYPES.register("parasite_host", () ->
                    AttachmentType.serializable(de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteHostData::new)
                            .build()
            );

    public static final Supplier<AttachmentType<RitualsComponent>> RITUALS =
            ATTACHMENT_TYPES.register("rituals", () ->
                    AttachmentType.builder(RitualsComponent::new)
                            .serialize(RitualsComponent.SERIALIZER)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<DisabledFlightComponent>> FLIGHT_DISABLE_COMPONENT =
            ATTACHMENT_TYPES.register("disabled_flight_component", () ->
                    AttachmentType.builder(DisabledFlightComponent::new)
                            .serialize(DisabledFlightComponent.SERIALIZER)
                            .build()
            );

    public static final Supplier<AttachmentType<AbilityCooldownComponent>> COOLDOWN_COMPONENT =
            ATTACHMENT_TYPES.register("cooldown_component", () ->
                    AttachmentType.serializable(AbilityCooldownComponent::new).build()
            );

    public static final Supplier<AttachmentType<AbilityWheelComponent>> ABILITY_WHEEL_COMPONENT =
            ATTACHMENT_TYPES.register("ability_wheel_component", () ->
                    AttachmentType.serializable(AbilityWheelComponent::new).copyOnDeath().build()
            );

    public static final Supplier<AttachmentType<AbilityBarComponent>> ABILITY_BAR_COMPONENT =
            ATTACHMENT_TYPES.register("ability_bar_component", () ->
                    AttachmentType.serializable(AbilityBarComponent::new).copyOnDeath().build()
            );
    public static final Supplier<AttachmentType<BloodlineComponent>>
            BLOODLINE_COMPONENT =
            ATTACHMENT_TYPES.register("bloodline_component", () ->
                    AttachmentType.serializable(BloodlineComponent::new)
                            .sync(BloodlineComponent.STREAM_CODEC)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<LuckComponent>> LUCK_COMPONENT =
            ATTACHMENT_TYPES.register("luck_component", () ->
                    AttachmentType.serializable(LuckComponent::new).copyOnDeath().build()
            );

    public static final Supplier<AttachmentType<EntityControllingComponent>> ENTITY_CONTROLLING_COMPONENT =
            ATTACHMENT_TYPES.register("entity_controlling_component", () ->
                    AttachmentType.serializable(EntityControllingComponent::new).copyOnDeath().build()
            );

    public static final Supplier<AttachmentType<DisabledAbilitiesComponent>> DISABLED_ABILITIES_COMPONENT =
            ATTACHMENT_TYPES.register("disabled_abilities_component", () ->
                    AttachmentType.serializable(DisabledAbilitiesComponent::new).build()
            );

    public static final Supplier<AttachmentType<ApotheosisComponent>> APOTHEOSIS_COMPONENT =
            ATTACHMENT_TYPES.register("apotheosis_component", () ->
                    AttachmentType.serializable(ApotheosisComponent::new).build()
            );

    public static final Supplier<AttachmentType<MultiplierModifierComponent>> MULTIPLIER_MODIFIER_COMPONENT =
            ATTACHMENT_TYPES.register("multiplier_modifier_component", () ->
                    AttachmentType.serializable(MultiplierModifierComponent::new).build()
            );

    public static final Supplier<AttachmentType<AllyComponent>> ALLY_COMPONENT = ATTACHMENT_TYPES.register(
            "ally_component",
            () -> AttachmentType.builder(() -> new AllyComponent())
                    .serialize(AllyComponent.CODEC)
                    .copyOnDeath()
                    .build()
    );

    public static final Supplier<AttachmentType<QuestComponent>> QUEST_COMPONENT = ATTACHMENT_TYPES.register(
            "quest_component",
            () -> AttachmentType.builder(QuestComponent::new)
                    .serialize(QuestComponent.SERIALIZER)
                    .copyOnDeath()
                    .build()
    );

    public static final Supplier<AttachmentType<NewPlayerComponent>> BOOK_COMPONENT =
            ATTACHMENT_TYPES.register("book_component", () ->
                    AttachmentType.builder(NewPlayerComponent::new)
                            .serialize(NewPlayerComponent.SERIALIZER)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<CosmeticRewardComponent>> COSMETIC_REWARD_COMPONENT =
            ATTACHMENT_TYPES.register("cosmetic_reward_component", () ->
                    AttachmentType.builder(CosmeticRewardComponent::new)
                            .serialize(CosmeticRewardComponent.SERIALIZER)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<SanityComponent>> SANITY_COMPONENT =
            ATTACHMENT_TYPES.register("sanity_component", () ->
                    AttachmentType.builder(SanityComponent::new)
                            .serialize(SanityComponent.SERIALIZER)
                            .build()
            );

    public static final Supplier<AttachmentType<SubordinateComponent>> SUBORDINATE_COMPONENT =
            ATTACHMENT_TYPES.register("subordinate_component", () ->
                    AttachmentType.builder(SubordinateComponent::new)
                            .serialize(SubordinateComponent.SERIALIZER)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<LuckAccumulationComponent>> LUCK_ACCUMULATION_COMPONENT =
            ATTACHMENT_TYPES.register("luck_accumulation_component", () ->
                    AttachmentType.builder(LuckAccumulationComponent::new)
                            .serialize(LuckAccumulationComponent.SERIALIZER)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<TransformationComponent>> TRANSFORMATION_COMPONENT =
            ATTACHMENT_TYPES.register("transformation_component", () ->
                    AttachmentType.builder(TransformationComponent::new)
                            .serialize(TransformationComponent.SERIALIZER)
                            .build()
            );

    public static final Supplier<AttachmentType<ActiveShaderComponent>> SHADER_COMPONENT =
            ATTACHMENT_TYPES.register("shader_component", () ->
                    AttachmentType.builder(ActiveShaderComponent::new)
                            .serialize(ActiveShaderComponent.SERIALIZER)
                            .build()
            );

    public static final Supplier<AttachmentType<FogComponent>> FOG_COMPONENT =
            ATTACHMENT_TYPES.register("fog_component", () ->
                    AttachmentType.builder(FogComponent::new)
                            .serialize(FogComponent.SERIALIZER)
                            .build()
            );

    public static final Supplier<AttachmentType<DiscernmentComponent>> DISCERNMENT_DATA =
            ATTACHMENT_TYPES.register("discernment_data", () ->
                    AttachmentType.builder(DiscernmentComponent::new)
                            .serialize(DiscernmentComponent.SERIALIZER)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<CopiedInventoryComponent>> COPIED_INVENTORY =
            ATTACHMENT_TYPES.register("copied_inventory", () ->
                    AttachmentType.builder(CopiedInventoryComponent::new)
                            .serialize(CopiedInventoryComponent.SERIALIZER)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<WaypointComponent>> WAYPOINT_COMPONENT = ATTACHMENT_TYPES.register(
            "waypoint_component",
            () -> AttachmentType.builder(WaypointComponent::new)
                    .serialize(new IAttachmentSerializer<CompoundTag, WaypointComponent>() {
                        @Override
                        public WaypointComponent read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider provider) {
                            WaypointComponent data = new WaypointComponent();
                            data.loadFromNBT(tag, holder);
                            return data;
                        }

                        @Override
                        public CompoundTag write(WaypointComponent attachment, HolderLookup.Provider provider) {
                            return attachment.saveToNBT();
                        }
                    })
                    .copyOnDeath()
                    .build()
    );

    public static final Supplier<AttachmentType<MemorisedEntities>> MEMORISED_ENTITIES =
            ATTACHMENT_TYPES.register("memorised_entities", () ->
                    AttachmentType.builder(() -> new MemorisedEntities())
                            .serialize(MemorisedEntities.CODEC)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<CopiedAbilityComponent>> COPIED_ABILITY_COMPONENT =
            ATTACHMENT_TYPES.register("copied_ability_component", () ->
                    AttachmentType.serializable(CopiedAbilityComponent::new).copyOnDeath().build()
            );

    public static final Supplier<AttachmentType<TeamComponent>> TEAM_COMPONENT =
            ATTACHMENT_TYPES.register("team_component", () ->
                    AttachmentType.builder(TeamComponent::new)
                            .serialize(TeamComponent.CODEC)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<SharedAbilitiesComponent>> SHARED_ABILITIES_COMPONENT =
            ATTACHMENT_TYPES.register("shared_abilities_component", () ->
                    AttachmentType.builder(SharedAbilitiesComponent::new)
                            .serialize(SharedAbilitiesComponent.SERIALIZER)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<BeyonderComponent>> BEYONDER_COMPONENT =
            ATTACHMENT_TYPES.register("beyonder_component", () ->
                    AttachmentType.serializable(BeyonderComponent::new).copyOnDeath().build()
            );

    public static final Supplier<AttachmentType<SkillScalingComponent>> SKILL_SCALING_COMPONENT =
            ATTACHMENT_TYPES.register("skill_scaling_component", () ->
                    AttachmentType.builder(SkillScalingComponent::new)
                            .serialize(SkillScalingComponent.SERIALIZER)
                            .build()
            );

    public static final Supplier<AttachmentType<FactionData>> FACTION_DATA =
            ATTACHMENT_TYPES.register("faction_data", () ->
                    AttachmentType.builder(FactionData::new)
                            .serialize(FactionData.CODEC)
                            .sync(FactionData.STREAM_CODEC)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<KillCountComponent>> KILL_COUNT_COMPONENT =
            ATTACHMENT_TYPES.register("kill_count_component", () ->
                    AttachmentType.builder(KillCountComponent::new)
                            .serialize(KillCountComponent.SERIALIZER)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<SacrificeRevertComponent>> SACRIFICE_REVERT_COMPONENT =
            ATTACHMENT_TYPES.register("sacrifice_revert_component", () ->
                    AttachmentType.builder(SacrificeRevertComponent::new)
                            .serialize(SacrificeRevertComponent.SERIALIZER)
                            .build()
            );

    public static final Supplier<AttachmentType<FoolingComponent>> FOOLING_COMPONENT =
            ATTACHMENT_TYPES.register("fooling_component", () ->
                    AttachmentType.serializable(FoolingComponent::new).build());
                                      
    public static final Supplier<AttachmentType<UniquenessComponent>> UNIQUENESS_COMPONENT =
            ATTACHMENT_TYPES.register("uniqueness_component", () ->
                    AttachmentType.builder(UniquenessComponent::new)
                            .serialize(UniquenessComponent.SERIALIZER)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<HistoricalVoidComponent>> HISTORICAL_VOID_COMPONENT =
            ATTACHMENT_TYPES.register("historical_void_component", () ->
                    AttachmentType.serializable(HistoricalVoidComponent::new)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<HistoricalMarkedComponent>> HISTORICAL_MARKED_ENTITIES_COMPONENT =
            ATTACHMENT_TYPES.register("historical_marked_entities_component", () ->
                    AttachmentType.builder(HistoricalMarkedComponent::new)
                            .serialize(HistoricalMarkedComponent.SERIALIZER)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<MiracleOfResurrectionComponent>> MIRACLE_OF_RESURRECTION =
            ATTACHMENT_TYPES.register("miracle_of_resurrection", () ->
                    AttachmentType.builder(MiracleOfResurrectionComponent::new)
                            .serialize(MiracleOfResurrectionComponent.SERIALIZER)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<ShapeShiftComponent>> SHAPE_SHIFT =
            ATTACHMENT_TYPES.register("shape_shift", () ->
                    AttachmentType.builder(ShapeShiftComponent::new)
                            .serialize(ShapeShiftComponent.SERIALIZER)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<RegenDisableComponent>> REGEN_DISABLER =
            ATTACHMENT_TYPES.register("regen_disabler", () ->
                    AttachmentType.builder(RegenDisableComponent::new)
                            .serialize(RegenDisableComponent.SERIALIZER)
                            .copyOnDeath()
                            .build()
            );
/*
    public static final Supplier<AttachmentType<RitualsComponent>> RITUALS =
            ATTACHMENT_TYPES.register("rituals", () ->
                    AttachmentType.builder(RitualsComponent::new)
                            .serialize(RitualsComponent.SERIALIZER)
                            .copyOnDeath()
                            .build()
            );*/

    public static final Supplier<AttachmentType<MentalPlagueComponent>> MENTAL_PLAGUE =
            ATTACHMENT_TYPES.register("mental_plague", () ->
                    AttachmentType.builder(MentalPlagueComponent::new)
                            .serialize(MentalPlagueComponent.SERIALIZER)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<VirtualPersonaComponent>> VIRTUAL_PERSONAS = ATTACHMENT_TYPES.register(
            "virtual_personas",
            () -> AttachmentType.builder(VirtualPersonaComponent::new)
                    .serialize(VirtualPersonaComponent.SERIALIZER)
                    .copyOnDeath()
                    .build()
    );

    public static final Supplier<AttachmentType<EnvisionSplitComponent>> ENVISION_SPLIT = ATTACHMENT_TYPES.register(
            "envision_split",
            () -> AttachmentType.builder(EnvisionSplitComponent::new)
                    .serialize(EnvisionSplitComponent.SERIALIZER)
                    .copyOnDeath()
                    .build()
    );
    public static final Supplier<AttachmentType<DemonicAttributeComponent>> DEMONIC_ATTRIBUTE_COMPONENT = ATTACHMENT_TYPES.register(
            "demonic_attribute_component",
            () -> AttachmentType.serializable(DemonicAttributeComponent::new)
                            .sync(DemonicAttributeComponent.STREAM_CODEC)
                            .copyOnDeath()
                            .build()
    );
    public static final Supplier<AttachmentType<CorruptionComponent>> CORRUPTION_COMPONENT =
            ATTACHMENT_TYPES.register("corruption_component", () ->
                    AttachmentType.builder(CorruptionComponent::new)
                            .serialize(CorruptionComponent.SERIALIZER)
                            .copyOnDeath()
                            .build());



    public static final Supplier<AttachmentType<SpiritHousingComponent>> SPIRIT_HOUSING =
            ATTACHMENT_TYPES.register("spirit_housing", () ->
                    AttachmentType.serializable(SpiritHousingComponent::new).copyOnDeath().build()
            );
    public static final Supplier<AttachmentType<Long>> ABSOLUTE_DEATH_UNTIL = ATTACHMENT_TYPES.register(
            "absolute_death_until",
            () -> AttachmentType.builder(() -> 0L).build()
    );

    public static final Supplier<AttachmentType<MemorizedRitualsComponent>> MEMORIZED_RITUALS =
            ATTACHMENT_TYPES.register("memorized_rituals", () ->
                    AttachmentType.serializable(MemorizedRitualsComponent::new)
                            .sync(MemorizedRitualsComponent.STREAM_CODEC)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<HermitComponent>> HERMIT_COMPONENT =
            ATTACHMENT_TYPES.register("hermit_component", () ->
                    AttachmentType.serializable(HermitComponent::new)
                            .sync(HermitComponent.STREAM_CODEC)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<HangedManComponent>> HANGED_MAN_COMPONENT =
            ATTACHMENT_TYPES.register("hanged_man_component", () ->
                    AttachmentType.serializable(HangedManComponent::new)
                            .sync(HangedManComponent.STREAM_CODEC)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<Integer>> AUTHORITY_PHASE =
            ATTACHMENT_TYPES.register("authority_phase", () ->
                    AttachmentType.builder(() -> 0)
                            .sync(ByteBufCodecs.VAR_INT)
                            .build()
            );

    public static final Supplier<AttachmentType<GrazedSoulsComponent>> GRAZED_SOULS =
            ATTACHMENT_TYPES.register("grazed_souls", () ->
                    AttachmentType.serializable(GrazedSoulsComponent::new)
                            .sync((holder, to) -> holder == to, GrazedSoulsComponent.STREAM_CODEC)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<KnowledgeComponent>> KNOWLEDGE =
            ATTACHMENT_TYPES.register("knowledge", () ->
                    AttachmentType.serializable(KnowledgeComponent::new)
                            .sync((holder, to) -> holder == to, KnowledgeComponent.STREAM_CODEC)
                            .copyOnDeath()
                            .build()
            );

    public static void register(IEventBus eventBus) {
        ATTACHMENT_TYPES.register(eventBus);
    }

    public static final Supplier<AttachmentType<BestiaryData>> BESTIARY = ATTACHMENT_TYPES.register("bestiary",
            () -> AttachmentType.serializable(BestiaryData::new).copyOnDeath().build());
}