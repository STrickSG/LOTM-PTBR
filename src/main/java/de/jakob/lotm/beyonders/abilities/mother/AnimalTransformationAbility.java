package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.common.MythicalCreatureFormAbility;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenMotherFormScreenPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.shapeShifting.ShapeShiftingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Forms are strings: {@code bear}, {@code animal:<entity id>}, {@code beyonder:<entity id>}, {@code mythic:<pathway>}. */
public class AnimalTransformationAbility extends ToggleAbility {
    public static final String ID = "animal_transformation_ability";
    private static final String CHOSEN_KEY = "lotm_mother_form";
    private static final String ACTIVE_KEY = "lotm_mother_form_active";
    private static final ResourceLocation FORM = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "mother_bear_form");
    private static final ResourceLocation BEAST = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "mother_beast_form");

    private record Boost(Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {}

    private static final List<Boost> BEAR = List.of(
            new Boost(Attributes.SCALE, 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
            new Boost(Attributes.MAX_HEALTH, 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
            new Boost(Attributes.ARMOR, 16, AttributeModifier.Operation.ADD_VALUE),
            new Boost(Attributes.ARMOR_TOUGHNESS, 8, AttributeModifier.Operation.ADD_VALUE),
            new Boost(Attributes.KNOCKBACK_RESISTANCE, 0.6, AttributeModifier.Operation.ADD_VALUE),
            new Boost(Attributes.ENTITY_INTERACTION_RANGE, 1.5, AttributeModifier.Operation.ADD_VALUE),
            new Boost(Attributes.STEP_HEIGHT, 0.6, AttributeModifier.Operation.ADD_VALUE)
    );

    private static final List<Boost> BEYONDER = List.of(
            new Boost(Attributes.MAX_HEALTH, 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
            new Boost(Attributes.ARMOR, 12, AttributeModifier.Operation.ADD_VALUE),
            new Boost(Attributes.ARMOR_TOUGHNESS, 6, AttributeModifier.Operation.ADD_VALUE),
            new Boost(Attributes.KNOCKBACK_RESISTANCE, 0.5, AttributeModifier.Operation.ADD_VALUE)
    );

    private static final List<Boost> MYTHIC = List.of(
            new Boost(Attributes.MAX_HEALTH, 2.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
            new Boost(Attributes.ARMOR, 20, AttributeModifier.Operation.ADD_VALUE),
            new Boost(Attributes.ARMOR_TOUGHNESS, 10, AttributeModifier.Operation.ADD_VALUE),
            new Boost(Attributes.KNOCKBACK_RESISTANCE, 1.0, AttributeModifier.Operation.ADD_VALUE)
    );

    private static final List<String> BEYONDER_CREATURES = List.of(
            "lavos_squid", "hornacis_goat", "faceless_hunter", "spirit_world_plunderer", "manhal_fish", "rainbow_salamander",
            "elder_tree", "mirror_dragon", "dream_catcher", "tree_mentor", "black_mosquito", "sphinx", "lionman",
            "bewitching_swarm", "crystal_threadworm", "dream_mouse", "soul_snatcher", "puppet_insect", "spirit_eater",
            "shadowless_demonic_wolf", "siskun_demon_worm", "golden_phoenix");
    private static final Set<String> FLYING_BEYONDERS = Set.of("golden_phoenix", "black_mosquito", "mirror_dragon", "bewitching_swarm");
    private static final Set<String> FLYING_MYTHIC = Set.of("visionary", "sun", "death", "wheel_of_fortune");
    private static final Set<String> EXTRA_ANIMALS = Set.of("spider", "cave_spider", "hoglin");
    private static final Set<MobCategory> ANIMAL_CATEGORIES = Set.of(MobCategory.CREATURE, MobCategory.AMBIENT, MobCategory.WATER_CREATURE,
            MobCategory.WATER_AMBIENT, MobCategory.UNDERGROUND_WATER_CREATURE, MobCategory.AXOLOTLS);
    private static final Set<MobCategory> AQUATIC = Set.of(MobCategory.WATER_CREATURE, MobCategory.WATER_AMBIENT,
            MobCategory.UNDERGROUND_WATER_CREATURE, MobCategory.AXOLOTLS);

    private static List<String> animals;

    public AnimalTransformationAbility(String id) {
        super(id);
        tickRate = 5;
        canBeUsedByNPC = false;
        canBeCopied = false;
        hasOptimalDistance = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 6;
    }

    public static boolean isBear(LivingEntity entity) {
        TransformationComponent component = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        return component.isTransformed() && component.getTransformationIndex() == TransformationComponent.TransformationType.BEAR.getIndex();
    }

    public static String activeForm(LivingEntity entity) {
        return entity.getPersistentData().getString(ACTIVE_KEY);
    }

    /** Any Animal Transformation form (bear included). The bear check also works on the client. */
    public static boolean isTransformed(LivingEntity entity) {
        return isBear(entity) || !activeForm(entity).isEmpty();
    }

    public static float clawDamage(LivingEntity entity) {
        Ability ability = LOTMCraft.abilityHandler.getById(ID);
        int seq = ability != null ? AbilityUtil.getSeqWithArt(entity, ability) : BeyonderData.getSequence(entity);
        String form = activeForm(entity);
        float scale = form.startsWith("mythic:") ? 1.4f : form.startsWith("beyonder:") ? 1.15f : isBear(entity) ? 1.25f : 1f;
        return (18f + Math.max(0, 5 - seq) * 6f) * scale * (float) BeyonderData.getMultiplier(entity);
    }

    public static boolean hasClaws(LivingEntity entity) {
        String form = activeForm(entity);
        return isBear(entity) || form.startsWith("beyonder:") || form.startsWith("mythic:");
    }

    private static List<String> vanillaAnimals() {
        if (animals != null) return animals;
        List<String> list = new ArrayList<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            ResourceLocation id = EntityType.getKey(type);
            if (!id.getNamespace().equals("minecraft") || id.getPath().equals("wandering_trader")) continue;
            if (ANIMAL_CATEGORIES.contains(type.getCategory()) || EXTRA_ANIMALS.contains(id.getPath())) list.add("animal:" + id);
        }
        list.sort(String::compareTo);
        animals = List.copyOf(list);
        return animals;
    }

    public static List<String> availableForms(LivingEntity entity) {
        Ability ability = LOTMCraft.abilityHandler.getById(ID);
        int seq = ability != null ? AbilityUtil.getSeqWithArt(entity, ability) : BeyonderData.getSequence(entity);
        List<String> forms = new ArrayList<>();
        forms.add("bear");
        forms.addAll(vanillaAnimals());
        if (seq <= 4) {
            for (String creature : BEYONDER_CREATURES) {
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, creature);
                if (BuiltInRegistries.ENTITY_TYPE.containsKey(id)) forms.add("beyonder:" + id);
            }
        }
        if (seq <= 2) {
            for (String pathway : BeyonderData.pathways) {
                if (!pathway.equals("mother")) forms.add("mythic:" + pathway);
            }
        }
        return forms;
    }

    private static String chosenForm(LivingEntity entity) {
        String form = entity.getPersistentData().getString(CHOSEN_KEY);
        return !form.isEmpty() && availableForms(entity).contains(form) ? form : "bear";
    }

    private static String entityId(String form) {
        return form.substring(form.indexOf(':') + 1);
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        Ability mythical = LOTMCraft.abilityHandler.getById("mythical_creature_form_ability");
        if (mythical instanceof ToggleAbility toggle) toggle.forceCancel(serverLevel, entity);

        apply(serverLevel, entity, chosenForm(entity));
        if (entity instanceof ServerPlayer player) {
            if (player.isShiftKeyDown()) PacketHandler.sendToPlayer(player, new OpenMotherFormScreenPacket(availableForms(player)));
            else MotherUtil.msg(player, "ability.lotmcraft.animal_transformation.hint");
        }
    }

    public static void select(ServerPlayer player, String form) {
        if (!availableForms(player).contains(form)) return;
        player.getPersistentData().putString(CHOSEN_KEY, form);
        Ability ability = LOTMCraft.abilityHandler.getById(ID);
        if (!(ability instanceof ToggleAbility toggle) || !toggle.isActiveForEntity(player)) return;
        String current = activeForm(player);
        if (current.equals(form)) return;
        ServerLevel level = player.serverLevel();
        remove(level, player, current);
        apply(level, player, form);
    }

    private static void apply(ServerLevel level, LivingEntity entity, String form) {
        if (!form.equals("bear") && !(entity instanceof ServerPlayer) && !form.startsWith("mythic:")) form = "bear";
        float health = entity.getHealth() / entity.getMaxHealth();
        TransformationComponent component = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);

        if (form.equals("bear")) {
            component.setTransformationIndexAndSync(TransformationComponent.TransformationType.BEAR, entity);
            component.setTransformedAndSync(true, entity);
            boost(entity, FORM, BEAR);
        } else if (form.startsWith("mythic:")) {
            String pathway = entityId(form);
            component.setTransformedAndSync(true, entity);
            component.setTransformationIndexAndSync(TransformationComponent.TransformationType.MYTHICAL_CREATURE, entity);
            component.setAdditionalDataAndSync(pathway, entity);
            AttributeInstance scale = entity.getAttribute(Attributes.SCALE);
            if (scale != null) {
                scale.removeModifier(BEAST);
                scale.addTransientModifier(new AttributeModifier(BEAST, MythicalCreatureFormAbility.formScale(pathway, entity), AttributeModifier.Operation.ADD_VALUE));
            }
            MythicalCreatureFormAbility.addMobility(entity, pathway);
            boost(entity, FORM, MYTHIC);
            if (FLYING_MYTHIC.contains(pathway) && entity instanceof Player player) setFlight(player, true);
        } else {
            ServerPlayer player = (ServerPlayer) entity;
            String id = entityId(form);
            ShapeShiftingUtil.performShapeShifting(player, id, false, false);
            if (form.startsWith("beyonder:")) {
                boost(entity, FORM, BEYONDER);
                if (FLYING_BEYONDERS.contains(ResourceLocation.parse(id).getPath())) setFlight(player, true);
            }
        }
        entity.getPersistentData().putString(ACTIVE_KEY, form);
        entity.setHealth(Math.max(1f, health * entity.getMaxHealth()));

        boolean big = form.equals("bear") || !form.startsWith("animal:");
        FxHandler.play(level, "bear_transform", entity.position().add(0, 0.05, 0), big ? 1.6 : 0.8);
        if (form.equals("bear")) {
            level.playSound(null, entity.blockPosition(), SoundEvents.POLAR_BEAR_WARNING, SoundSource.PLAYERS, 1.6f, 0.6f);
            level.playSound(null, entity.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 0.7f, 1.2f);
        } else {
            level.playSound(null, entity.blockPosition(), SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.PLAYERS, 1.4f, big ? 0.6f : 1.2f);
            level.playSound(null, entity.blockPosition(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 1f, big ? 0.6f : 1.1f);
        }
    }

    private static void remove(ServerLevel level, LivingEntity entity, String form) {
        TransformationComponent component = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
        float health = entity.getHealth() / entity.getMaxHealth();
        if (isBear(entity) || (component.isTransformed() && form.startsWith("mythic:")
                && component.getTransformationIndex() == TransformationComponent.TransformationType.MYTHICAL_CREATURE.getIndex())) {
            component.setTransformedAndSync(false, entity);
            component.setTransformationIndexAndSync(0, entity);
        }
        if (form.startsWith("mythic:")) MythicalCreatureFormAbility.removeMobility(entity);
        if ((form.startsWith("animal:") || form.startsWith("beyonder:")) && entity instanceof ServerPlayer player) {
            ShapeShiftingUtil.resetShape(player);
        }
        if (entity instanceof Player player && (form.startsWith("mythic:") || form.startsWith("beyonder:"))) setFlight(player, false);
        for (Holder<Attribute> attribute : List.of(Attributes.SCALE, Attributes.MAX_HEALTH, Attributes.ARMOR, Attributes.ARMOR_TOUGHNESS,
                Attributes.KNOCKBACK_RESISTANCE, Attributes.ENTITY_INTERACTION_RANGE, Attributes.STEP_HEIGHT)) {
            AttributeInstance instance = entity.getAttribute(attribute);
            if (instance == null) continue;
            instance.removeModifier(FORM);
            instance.removeModifier(BEAST);
        }
        entity.getPersistentData().remove(ACTIVE_KEY);
        entity.setHealth(Math.max(1f, health * entity.getMaxHealth()));
    }

    private static void boost(LivingEntity entity, ResourceLocation id, List<Boost> boosts) {
        for (Boost boost : boosts) {
            AttributeInstance instance = entity.getAttribute(boost.attribute());
            if (instance == null) continue;
            instance.removeModifier(id);
            instance.addTransientModifier(new AttributeModifier(id, boost.amount(), boost.operation()));
        }
    }

    private static void setFlight(Player player, boolean flying) {
        if (flying) {
            player.getAbilities().mayfly = true;
            player.getAbilities().flying = true;
        } else if (!player.isCreative() && !player.isSpectator()) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
        }
        player.onUpdateAbilities();
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        String form = activeForm(entity);
        if (form.startsWith("animal:")) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(entityId(form)));
            if (AQUATIC.contains(type.getCategory()) || type == EntityType.TURTLE || type == EntityType.FROG)
                entity.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 40, 0, false, false, false));
        }
        if (!isBear(entity) || !BeyonderData.isGriefingEnabled(entity)) return;
        AABB box = entity.getBoundingBox().inflate(0.4, 0, 0.4);
        boolean broke = false;
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.LEAVES) || state.is(BlockTags.REPLACEABLE_BY_TREES) || state.is(BlockTags.FLOWERS) || state.is(BlockTags.SAPLINGS)) {
                serverLevel.destroyBlock(pos, true, entity);
                broke = true;
            }
        }
        if (broke) level.playSound(null, entity.blockPosition(), SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.PLAYERS, 1f, 0.7f);
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        String form = activeForm(entity);
        remove(serverLevel, entity, form.isEmpty() ? "bear" : form);
        FxHandler.play(serverLevel, "bear_transform", entity.position().add(0, 0.05, 0), 0.8);
        level.playSound(null, entity.blockPosition(), form.equals("bear") || form.isEmpty() ? SoundEvents.POLAR_BEAR_AMBIENT : SoundEvents.AZALEA_LEAVES_BREAK,
                SoundSource.PLAYERS, 1f, 0.8f);
    }

    /** After a crash or relog the toggle is gone but the shape is saved: take it off again. */
    public static void dropStaleForm(ServerPlayer player) {
        Ability ability = LOTMCraft.abilityHandler.getById(ID);
        if (ability instanceof ToggleAbility toggle && toggle.isActiveForEntity(player)) return;
        String form = activeForm(player);
        if (form.isEmpty() && !isBear(player)) return;
        remove(player.serverLevel(), player, form.isEmpty() ? "bear" : form);
    }
}
