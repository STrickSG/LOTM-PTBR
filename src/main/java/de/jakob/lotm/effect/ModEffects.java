package de.jakob.lotm.effect;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModEffects {

    public static final DeferredRegister<MobEffect> MOB_EFFECTS = DeferredRegister.create(BuiltInRegistries.MOB_EFFECT, LOTMCraft.MOD_ID);

    public static final Holder<MobEffect> REVERSED_CONTROLS =
            MOB_EFFECTS.register("reversed_controls", ReversedControlsEffect::new);

    public static final Holder<MobEffect> ASLEEP = MOB_EFFECTS.register("asleep",
            () -> new AsleepEffect(MobEffectCategory.HARMFUL, 0x2E2E5C)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "asleep"), -10f, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)); // Dark blue color

    public static final Holder<MobEffect> MENTAL_PLAGUE = MOB_EFFECTS.register("mental_plague",
            () -> new MentalPlagueEffect(MobEffectCategory.HARMFUL, 0xf0b05d));

    public static final Holder<MobEffect> PURIFICATION = MOB_EFFECTS.register("purification",
            () -> new PurificationEffect(MobEffectCategory.BENEFICIAL, 0xffd04f));

    public static final Holder<MobEffect> PETRIFICATION = MOB_EFFECTS.register("petrification",
            () -> new PetrificationEffect(MobEffectCategory.HARMFUL, 0x7532a8));

    public static final Holder<MobEffect> MUTATED = MOB_EFFECTS.register("mutation",
            () -> new MutationEffect(MobEffectCategory.HARMFUL, 0x7532a8));

    public static final Holder<MobEffect> CONQUERED = MOB_EFFECTS.register("conquered",
            () -> new ConqueredEffect(MobEffectCategory.HARMFUL, 0x701010)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "conquered"), -20f, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));


    public static final Holder<MobEffect> LOOSING_CONTROL = MOB_EFFECTS.register("loosing_control",
            () -> new LoosingControlEffect(MobEffectCategory.HARMFUL, 0x493269)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "loosing_control"), -.45f, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> CORRODED = MOB_EFFECTS.register("corroded", CorrodedEffect::new);
    public static final Holder<MobEffect> KNOWLEDGE_FLOOD = MOB_EFFECTS.register("knowledge_flood", KnowledgeFloodEffect::new);

    public static final Holder<MobEffect> CONCEALMENT = MOB_EFFECTS.register("concealment",
            () -> new ConcealmentEffect(MobEffectCategory.BENEFICIAL, 0x161718));

    public static final Holder<MobEffect> SPIRIT_CALLED = MOB_EFFECTS.register("spirit_called",
            () -> new SpiritCalledEffect(MobEffectCategory.HARMFUL, 0x7ECFCF));

    public static final Holder<MobEffect> FOOLING = MOB_EFFECTS.register("fooling",
            () -> new FoolingEffect(MobEffectCategory.HARMFUL, 0xE040FB));

    public static final Holder<MobEffect> COMBAT_MASTERY = MOB_EFFECTS.register("combat_mastery",
            () -> new CombatMasteryEffect(MobEffectCategory.BENEFICIAL, 0x944b16));

    public static final Holder<MobEffect> INCREASED_INTELLIGENCE = MOB_EFFECTS.register("increased_intelligence",
            () -> new IncreasedIntelligenceEffect(MobEffectCategory.BENEFICIAL, 0xf58e40));
    public static final Holder<MobEffect> VENOMOUS = MOB_EFFECTS.register("venomous",
            () -> new MotherInfusionEffect(0x6fae3a));

    public static final Holder<MobEffect> HARDENED = MOB_EFFECTS.register("hardened",
            () -> new MotherInfusionEffect(0x6b5a3a)
                    .addAttributeModifier(Attributes.ARMOR, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "hardened_armor"), 6, AttributeModifier.Operation.ADD_VALUE)
                    .addAttributeModifier(Attributes.ARMOR_TOUGHNESS, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "hardened_toughness"), 3, AttributeModifier.Operation.ADD_VALUE)
                    .addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "hardened_knockback"), 0.3, AttributeModifier.Operation.ADD_VALUE));

    public static final Holder<MobEffect> BONE_PLATED = MOB_EFFECTS.register("bone_plated",
            () -> new MotherInfusionEffect(0xe8e2c8)
                    .addAttributeModifier(Attributes.ARMOR, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "bone_plated_armor"), 10, AttributeModifier.Operation.ADD_VALUE));

    public static final Holder<MobEffect> VIGOR = MOB_EFFECTS.register("vigor",
            () -> new MotherInfusionEffect(0xf2c84b)
                    .addAttributeModifier(Attributes.MAX_HEALTH, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "vigor_health"), 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    public static final Holder<MobEffect> EVIL_SPIRIT = MOB_EFFECTS.register("evil_spirit",
            () -> new EvilSpiritEffect(0x5f8a6a));

    public static final Holder<MobEffect> OVERGROWN = MOB_EFFECTS.register("overgrown",
            () -> new OvergrownEffect(0x7fb342));

    public static final Holder<MobEffect> GESTATION = MOB_EFFECTS.register("gestation",
            () -> new GestationEffect(0xc98a8a));

    public static final Holder<MobEffect> HYMN_OF_COURAGE = MOB_EFFECTS.register("hymn_of_courage",
            () -> new HymnEffect(0xffc94a));

    public static final Holder<MobEffect> HYMN_OF_RECOVERY = MOB_EFFECTS.register("hymn_of_recovery",
            () -> new HymnEffect(0x9cff9c));

    public static final Holder<MobEffect> BLACK_FLAME = MOB_EFFECTS.register("black_flame",
            () -> new DemonessEffect(MobEffectCategory.HARMFUL, 0x2a1238));

    public static final Holder<MobEffect> PLEASURE = MOB_EFFECTS.register("pleasure",
            () -> new DemonessEffect(MobEffectCategory.HARMFUL, 0xf27ac8));

    public static final Holder<MobEffect> DISEASE = MOB_EFFECTS.register("disease",
            () -> new DemonessEffect(MobEffectCategory.HARMFUL, 0x7d8c3a));

    public static final Holder<MobEffect> PLAGUE = MOB_EFFECTS.register("plague",
            () -> new DemonessEffect(MobEffectCategory.HARMFUL, 0x3d4a1c));

    public static final Holder<MobEffect> PETRIFYING = MOB_EFFECTS.register("petrifying",
            () -> new DemonessEffect(MobEffectCategory.HARMFUL, 0x8a8a84));

    public static final Holder<MobEffect> FROSTBITE = MOB_EFFECTS.register("frostbite",
            () -> new FrostbiteEffect(MobEffectCategory.HARMFUL, 0xbfe9ff)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "frostbite"), -0.05f, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.ATTACK_SPEED, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "frostbite_attack"), -0.04f, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    public static final Holder<MobEffect> FROST_SEALED = MOB_EFFECTS.register("frost_sealed",
            () -> new DemonessEffect(MobEffectCategory.NEUTRAL, 0x9fd8ff));

    public static final Holder<MobEffect> FEAR = MOB_EFFECTS.register("fear",
            () -> new DemonessEffect(MobEffectCategory.HARMFUL, 0x3b1d4f)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "fear_speed"), -0.25f, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.ATTACK_DAMAGE, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "fear_damage"), -0.3f, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    public static final Holder<MobEffect> BLOOD_SERVITUDE = MOB_EFFECTS.register("blood_servitude",
            () -> new DemonessEffect(MobEffectCategory.HARMFUL, 0x8a0a1a));

    public static final Holder<MobEffect> DIVINE_HEALING = MOB_EFFECTS.register("divine_healing",
            () -> new DemonessEffect(MobEffectCategory.BENEFICIAL, 0xffb0c0));

    public static final Holder<MobEffect> SHADOW_PHANTOM = MOB_EFFECTS.register("shadow_phantom",
            () -> new DemonessEffect(MobEffectCategory.BENEFICIAL, 0x1a0f24));

    public static final Holder<MobEffect> DRAGONS_BREATH = MOB_EFFECTS.register("dragons_breath",
            () -> new DemonessEffect(MobEffectCategory.BENEFICIAL, 0xd9441a));

    public static final Holder<MobEffect> SCENT_MASKING = MOB_EFFECTS.register("scent_masking",
            () -> new DemonessEffect(MobEffectCategory.BENEFICIAL, 0x6a7a5a));

    public static final Holder<MobEffect> ANTI_DREAMING = MOB_EFFECTS.register("anti_dreaming",
            () -> new DemonessEffect(MobEffectCategory.BENEFICIAL, 0x9fb0ff));

    public static final Holder<MobEffect> MOON_BLESSING = MOB_EFFECTS.register("moon_blessing",
            () -> new DemonessEffect(MobEffectCategory.BENEFICIAL, 0xf5384b));

    public static final Holder<MobEffect> BLOOD_MOON_SPIRIT = MOB_EFFECTS.register("blood_moon_spirit",
            () -> new DemonessEffect(MobEffectCategory.BENEFICIAL, 0x7a0614));

    public static final Holder<MobEffect> SPIRITUAL_DRAIN = MOB_EFFECTS.register("spiritual_drain",
            () -> new DemonessEffect(MobEffectCategory.HARMFUL, 0x5a2a7a));

    public static void register(IEventBus eventBus) {
        MOB_EFFECTS.register(eventBus);
    }

}
