package de.jakob.lotm.beyonders.artifacts;

import de.jakob.lotm.beyonders.abilities.paragon.handler.KnowledgeModifications;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.attachments.DisabledAbilitiesComponent;
import de.jakob.lotm.attachments.DoorAuthorityData;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.GiantLightningEntity;
import de.jakob.lotm.entity.custom.ability_entities.TimeChangeEntity;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.sound.ModSounds;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.DamageLookup;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.stream.Stream;

/**
 * Represents a negative effect that sealed artifacts inflict on their holders
 */
public class NegativeEffect {

    private final NegativeEffectType type;
    private final int sequence; // 0-9, where higher is more severe
    private final Holder<MobEffect> mobEffect; // Can be null for non-potion effects
    private final int effectAmplifier;

    // Utility variables ofr various effects
    private int loseConceptsCooldown = 0;

    public static final Codec<NegativeEffect> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.STRING.xmap(NegativeEffectType::valueOf, NegativeEffectType::name)
                            .fieldOf("type").forGetter(e -> e.type),
                    Codec.INT.fieldOf("strength").forGetter(e -> e.sequence),
                    Codec.STRING.optionalFieldOf("mob_effect", "").forGetter(e ->
                            e.mobEffect == null ? "" : e.mobEffect.unwrapKey().map(key -> key.location().toString()).orElse("")),
                    Codec.INT.fieldOf("effect_amplifier").forGetter(e -> e.effectAmplifier)
            ).apply(instance, (type, strength, effectStr, amplifier) ->
                    new NegativeEffect(type, strength, mobEffectFromId(effectStr), amplifier))
    );

    private static final Set<NegativeEffectType> GENERAL_TYPES = EnumSet.of(
            NegativeEffectType.SLOWNESS,
            NegativeEffectType.HEAR_SOUNDS,
            NegativeEffectType.MINING_FATIGUE,
            NegativeEffectType.DRAIN_HEALTH,
            NegativeEffectType.NEAR_DEATH_PULSE,
            NegativeEffectType.HEART_STOP,
            NegativeEffectType.DRAIN_HUNGER,
            NegativeEffectType.HEARING_WHISPERS
    );

    private static Holder<MobEffect> mobEffectFromId(String id) {
        ResourceLocation location = id.isEmpty() ? null : ResourceLocation.tryParse(id);
        if (location == null) return null;
        return BuiltInRegistries.MOB_EFFECT.getHolder(location).<Holder<MobEffect>>map(holder -> holder).orElse(null);
    }

    public static List<NegativeEffect> createDefault() {
        // Return a safe default negative effect
        return List.of(new NegativeEffect(NegativeEffectType.DRAIN_HEALTH, 9, null, 1));
    }

    public NegativeEffect(NegativeEffectType type, int sequence, Holder<MobEffect> mobEffect, int effectAmplifier) {
        this.type = type;
        this.sequence = Math.max(0, Math.min(9, sequence));
        this.mobEffect = mobEffect;
        this.effectAmplifier = effectAmplifier;
    }

    private void applyFoolEffects(Player player) {
        switch (type) {
            case BREATH_DEPLETION, BURN:
                applyCommonEffects(player);
                break;
            case SLOWER_IN_HOT_PLACES:
                if (pulse) {
                    if ((player.level().getBiome(player.blockPosition()).value().getBaseTemperature()) >= .8
                            || (getBlockInRadius(player, player.blockPosition(), 5 + getEffectLevelForSequence(sequence), Blocks.FIRE))) {
                        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 220, getEffectLevelForSequence(sequence), false, false));
                        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 220, getEffectLevelForSequence(sequence), false, false));
                        player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 220, getEffectLevelForSequence(sequence), false, false));
                    }
                }
                break;
            case TURN_TO_MARIONETTE:
                break;
            case WISH_CALAMITY:
                switch (player.getRandom().nextInt(5)) {
                    case 0 -> {
                        Vec3 teleportPos = player.position().offsetRandom(player.getRandom(), 30).add(0, -100, 0);
                        player.teleportTo(teleportPos.x, teleportPos.y, teleportPos.z);
                    }
                    case 1 -> {
                        SanityComponent component = player.getData(ModAttachments.SANITY_COMPONENT);
                        component.setSanityAndSync(.1f, player);
                    }
                    case 2 -> {
                        Vec3 loc = player.position();
                        ServerScheduler.scheduleForDuration(0, 20, 20 * 4, () -> {
                            Vec3 targetLoc = new Vec3(loc.x, loc.y, loc.z);
                            for(int i = 0; i < 35; i++) {
                                BlockState state = player.level().getBlockState(BlockPos.containing(targetLoc.subtract(0, 1, 0)));
                                if(state.getCollisionShape(player.level(), BlockPos.containing(targetLoc)).isEmpty())
                                    targetLoc = targetLoc.subtract(0, 1, 0);
                            }

                            GiantLightningEntity lightning = new GiantLightningEntity(player.level(), null, targetLoc, 50, 6, DamageLookup.lookupDamage(2, .4), false, 13, 200, 0x6522a8);
                            player.level().addFreshEntity(lightning);
                        });
                    }
                }
                break;

        }
    }
    private void applyErrorEffects(Player player) {
        switch (type) {
            case GOLD_ITEM_DEBUFF:
                if (pulse) {
                    for (ItemStack stack : player.getInventory().items) {
                        if (stack.is(ItemTags.PIGLIN_LOVED)) {
                            return;
                        }
                        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, getEffectLevelForSequence(sequence), false, false));
                        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, getEffectLevelForSequence(sequence), false, false));
                        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, getEffectLevelForSequence(sequence), false, false));
                    }
                }
                break;
            case LOSE_CONCEPTS:
                if(loseConceptsCooldown > 0) {
                    loseConceptsCooldown -= 1;
                    break;
                }

                switch (player.getRandom().nextInt()) {
                    // Lose Health
                    case 0 -> {
                        float healthToSteal = (float) (DamageLookup.lookupDamage(5, 1f));
                        player.hurt(ModDamageTypes.source(player.level(), ModDamageTypes.BEYONDER_GENERIC), healthToSteal);
                        loseConceptsCooldown = 20 * 5;
                    }
                    // Lose Sight
                    case 1 -> {
                        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20 * 15, 4, false, false, false));
                        loseConceptsCooldown = 20 * 16;
                    }
                    // Lose Walk
                    case 2 -> {
                        AttributeInstance movementSpeed = player.getAttribute(Attributes.MOVEMENT_SPEED);
                        if(movementSpeed == null) {
                            return;
                        }
                        if(movementSpeed.getModifier(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "mundane_conceptual_theft_walk")) != null) {
                            return;
                        }
                        movementSpeed.addTransientModifier(new AttributeModifier(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "mundane_conceptual_theft_walk"), -100, AttributeModifier.Operation.ADD_VALUE));
                        loseConceptsCooldown = 20 * 16;

                        ServerScheduler.scheduleDelayed(20 * 15, () -> {
                            AttributeInstance movementSpeedInner = player.getAttribute(Attributes.MOVEMENT_SPEED);

                            if(movementSpeedInner != null) {
                                movementSpeedInner.removeModifier(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "mundane_conceptual_theft_walk"));
                            }
                        });
                    }
                }

                break;
            case LOSE_ABILITIES:
                if(!BeyonderData.isBeyonder(player)) break;

                String pathway = BeyonderData.getPathway(player);
                int sequence = BeyonderData.getSequence(player);

                List<Ability> possibleAbilitiesToLose = LOTMCraft.abilityHandler.getByPathwayAndSequence(pathway, sequence).stream().filter(a -> !a.canAlwaysBeUsed).toList();
                if (possibleAbilitiesToLose.isEmpty()) break;

                Ability abilityToLose = possibleAbilitiesToLose.get(player.getRandom().nextInt(possibleAbilitiesToLose.size()));
                DisabledAbilitiesComponent component = player.getData(ModAttachments.DISABLED_ABILITIES_COMPONENT);
                component.disableSpecificAbilityForTime(abilityToLose.getId(), "artifact_lose_ability", 20 * 20);
                break;
            case STOP_TIME:
                TimeChangeEntity entity = new TimeChangeEntity(ModEntities.TIME_CHANGE.get(), player.level(), 20 * 5, null, 8, .001f);
                entity.setPos(player.position());
                player.level().addFreshEntity(entity);
                break;
        }
    }
    private void applyDoorEffects(Player player) {
        switch (type) {
            case FULL_MOON_WHISPERS: // Temporarily reused Whispers Code, may change later
                if (pulse) {
                    AbilityUtil.sendActionBar(player, Component.translatable("lotm.whisper." + player.getRandom().nextInt(5)));
                    SanityComponent sanityComponent = player.getData(ModAttachments.SANITY_COMPONENT);
                    sanityComponent.increaseSanityAndSync(-0.01f * (10 - sequence), player);
                }
                break;
            case RANDOM_TELEPORT:
                if (pulse) {
                    double range = 5 + (10 - sequence) * 2;
                    double x = player.getX() + (player.getRandom().nextDouble() - 0.5) * range * 2;
                    double z = player.getZ() + (player.getRandom().nextDouble() - 0.5) * range * 2;
                    player.teleportTo(x, player.getY(), z);
                }
                break;
        }
    }
    private void applySunEffects(Player player) {
        switch (type) {
            case SLOWER_IN_COLD_PLACES:
                if (pulse) {
                    if ((player.level().getBiome(player.blockPosition()).value().coldEnoughToSnow(player.blockPosition()))
                            || (getBlockInRadius(player, player.blockPosition(), 5 + getEffectLevelForSequence(sequence), Blocks.SNOW))) {
                        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 220, getEffectLevelForSequence(sequence), false, false));
                        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 220, getEffectLevelForSequence(sequence), false, false));
                        player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 220, getEffectLevelForSequence(sequence), false, false));
                    }
                }
                break;
            case BURN:
                applyCommonEffects(player);
                break;
            case CONFLICT_WITH_ARTIFACTS:
                break;

        }
    }
    private void applyTyrantEffects(Player player) {
        switch (type) {
            case BREATH_DEPLETION, TARGETED_BY_ENTITIES:
                applyCommonEffects(player);
                break;
            case STRUCK_BY_LIGHTNING:
                if (pulse) {
                    if (player instanceof ServerPlayer serverPlayer) {
                        LightningBolt lightning = EntityType.LIGHTNING_BOLT.create(serverPlayer.serverLevel());

                        if (lightning != null) {
                            lightning.moveTo(player.position());
                            player.hurt(player.damageSources().lightningBolt(), Math.max(2, getEffectLevelForSequence(sequence)));
                            serverPlayer.serverLevel().addFreshEntity(lightning);
                        }
                    }
                }
                break;
            case WEAKNESS_WHEN_ALONE:
                if (pulse) {
                    boolean entitiesNearby = !player.level().getEntitiesOfClass(
                            LivingEntity.class,
                            player.getBoundingBox().inflate(8.0),
                            e -> e != player
                    ).isEmpty();
                    if (!entitiesNearby) {
                        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 2, false, false));
                    }
                }
                break;
        }
    }
    private void applyVisionaryEffects(Player player) {
        switch (type) {
            case MENTAL_PLAGUE:
                if (pulse) {
                    player.addEffect(new MobEffectInstance(ModEffects.MENTAL_PLAGUE, 40, getEffectLevelForSequence(sequence), false, false));
                }
                break;
            case SPIRIT_HAUNTING:
                if (pulse) {
                    if (player instanceof ServerPlayer serverPlayer) {
                        double vexHealth = 14 + (getEffectLevelForSequence(sequence) * 2);
                        double vexDamage = 4.0 + getEffectLevelForSequence(sequence) * 0.5;
                        for (int i = 0; i < 5; i++) {
                            Vex vex = EntityType.VEX.create(serverPlayer.serverLevel());
                            if (vex != null) {
                                vex.moveTo(
                                        player.getX() + (player.getRandom().nextDouble() - 0.5) * 4,
                                        player.getY() + 1,
                                        player.getZ() + (player.getRandom().nextDouble() - 0.5) * 4
                                );
                                AttributeInstance maxHealth = vex.getAttribute(Attributes.MAX_HEALTH);
                                if (maxHealth != null) maxHealth.setBaseValue(vexHealth);
                                vex.setHealth((float) vexHealth);
                                AttributeInstance attackDamage = vex.getAttribute(Attributes.ATTACK_DAMAGE);
                                if (attackDamage != null) attackDamage.setBaseValue(vexDamage);
                                serverPlayer.serverLevel().addFreshEntity(vex);
                            }
                        }
                    }
                }
                break;
        }
    }
    private void applyDemonessEffects(Player player) {
        switch (type) {
            case PETRIFICATION:
                if (pulse) {
                    player.addEffect(new MobEffectInstance(ModEffects.PETRIFICATION, 40, getEffectLevelForSequence(sequence), false, false));
                }
                break;
            case CHARM_BACKLASH:
                if (pulse) {
                    player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0, false, false));
                }
                break;
            case CURSED:
                switch(player.getRandom().nextInt(3)) {
                    case 0 -> {
                        player.hurt(player.damageSources().onFire(), (float) (DamageLookup.lookupDamage(4, .6)));
                        ParticleUtil.spawnParticles((ServerLevel) player.level(), ModParticles.BLACK_FLAME.get(), player.position().add(0, player.getEyeHeight() / 2, 0), 200, .4, player.getEyeHeight() / 2, .4, 0.01);
                    }
                    case 1 -> {
                        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 2, 3));
                        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20 * 2, 3));
                    }
                }
                break;
        }
    }
    private void applyHunterEffects(Player player) {
        switch (type) {
            case TARGETED_BY_ENTITIES: applyCommonEffects(player);
                break;
            case WITHER:
                if (pulse) {
                    player.addEffect(new MobEffectInstance(MobEffects.WITHER, 40, getEffectLevelForSequence(sequence), false, false));
                }
                break;
            case CRIMSON_CHAIN:
                if (pulse) {
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, false));
                    player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, 1, false, false));
                }
                break;
        }
    }
    private void applyDarknessEffects(Player player) {
        switch (type) {
            case BLINDNESS:
                if (pulse) {
                    player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, getEffectLevelForSequence(sequence), false, false));
                }
                break;
            case ASLEEP:
                if (pulse) {
                    player.addEffect(new MobEffectInstance(ModEffects.ASLEEP, 40, getEffectLevelForSequence(sequence), false, false));
                }
                break;
        }
    }
    private void applyMotherEffects(Player player) {
        switch (type) {
            case MUTATED:
                if (pulse) {
                    player.addEffect(new MobEffectInstance(ModEffects.MUTATED, 40, getEffectLevelForSequence(sequence), false, false));
                }
                break;
            case POISON:
                if (pulse) {
                    player.addEffect(new MobEffectInstance(MobEffects.POISON, 40, getEffectLevelForSequence(sequence), false, false));
                }
                break;
            case SILK_TRAP:
                if (pulse) {
                    BlockPos feet = player.blockPosition();
                    BlockPos head = feet.above();
                    if (player.level().getBlockState(feet).isAir()) {
                        player.level().setBlock(feet, Blocks.COBWEB.defaultBlockState(), 3);
                    }
                    if (player.level().getBlockState(head).isAir()) {
                        player.level().setBlock(head, Blocks.COBWEB.defaultBlockState(), 3);
                    }
                }
                break;
        }
    }
    private void applyMonsterEffects(Player player) {
        switch (type) {
            case BAD_LUCK:
                if (pulse) {
                    player.addEffect(new MobEffectInstance(MobEffects.UNLUCK, 40, getEffectLevelForSequence(sequence), false, false));
                }
                break;
            case CALAMITY_ATTRACTION:
                break;
            case FATE_SPIN:
                if (pulse) {
                    int roll = player.getRandom().nextInt(5);
                    switch (roll) {
                        case 0 -> player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200, 0, false, false));
                        case 1 -> player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1, false, false));
                        case 2 -> player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1, false, false));
                        case 3 -> player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 1, false, false));
                        case 4 -> player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0, false, false));
                    }
                }
                break;
        }
    }
    private void applyAbyssEffects(Player player) {
        switch (type) {
            case NAUSEA:
                if (pulse) {
                    player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 40, getEffectLevelForSequence(sequence), false, false));
                }
                break;
        }
    }

    private void applyCommonEffects(Player player) {
        switch (type) {
            case BREATH_DEPLETION:
                if (pulse) {
                    player.setAirSupply(0);
                    player.hurt(player.damageSources().drown(), Math.max(1, 1 + getEffectLevelForSequence(sequence)/2));
                }
                break;
            case BURN:
                if (pulse) {
                    player.setRemainingFireTicks(40);
                    player.hurt(player.damageSources().onFire(), Math.max(1, 1 + getEffectLevelForSequence(sequence)/2));
                }
                break;
            case TARGETED_BY_ENTITIES:
                if (pulse) {
                    for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(10 + ((9 - sequence) * 3)))) {
                        mob.setTarget(player);
                    }}
                break;

        }
    }

    private void applyGeneralEffects(Player player) {
        switch (type) {
            case SLOWNESS:
                if (pulse) {
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, getEffectLevelForSequence(sequence), false, false));
                }
                break;
            case HEAR_SOUNDS:
                if (pulse) {
                    if (player instanceof ServerPlayer serverPlayer) {
                        Holder<SoundEvent> holder = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(ModSounds.LOUD_SOUND_1.get());

                        serverPlayer.connection.send(new ClientboundSoundPacket(
                                holder,
                                SoundSource.AMBIENT,
                                player.getX(),
                                player.getY(),
                                player.getZ(),
                                1.0f,
                                1.0f,
                                player.level().getRandom().nextLong()
                        ));
                    }
                }
                break;
            case MINING_FATIGUE:
                if (pulse) {
                    player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, getEffectLevelForSequence(sequence), false, false));
                }
                break;
            case DRAIN_HEALTH:
                if (pulse) {
                    player.hurt(player.damageSources().magic(), (float) DamageLookup.lookupDamage(sequence >= 0 ? Math.clamp(sequence - 1, 0, 9) : -1, 1f) * (float) BeyonderData.getMultiplierForSequence(sequence));
                }
                break;
            case NEAR_DEATH_PULSE:
                if (sequence <= 2) {
                    int ndpInterval = (sequence == 1) ? 20 * 15 : 20 * 30;
                    if (pulse) {
                        float killChance = (sequence == 1) ? 0.12f : 0.06f;
                        if (player.getRandom().nextFloat() < killChance) {
                            player.hurt(player.damageSources().magic(), player.getMaxHealth() * 2);
                        } else {
                            float damage = Math.max(0, player.getHealth() - 1.0f);
                            if (damage > 0) player.hurt(player.damageSources().magic(), damage);
                        }
                    }
                }
                break;
            case HEART_STOP:
                if (sequence <= 2) {
                    int hsInterval = (sequence == 1) ? 20 * 20 : 20 * 40;
                    if (pulse) {
                        int amplifier = (sequence == 1) ? 2 : 1;
                        player.addEffect(new MobEffectInstance(MobEffects.HARM, 1, amplifier, false, true));
                    }
                }
                break;
            case DRAIN_HUNGER:
                if (pulse) {
                    player.getFoodData().setFoodLevel(player.getFoodData().getFoodLevel() - 1);
                }
                break;
            case HEARING_WHISPERS:
                if (pulse) {
                    AbilityUtil.sendActionBar(player, Component.translatable("lotm.whisper." + player.getRandom().nextInt(5)));
                    SanityComponent sanityComponent = player.getData(ModAttachments.SANITY_COMPONENT);
                    sanityComponent.increaseSanityAndSync(-0.01f * (10 - sequence), player);
                }
                break;
        }
    }


    private static final Map<NegativeEffectType, Integer> POINT_COSTS = new EnumMap<>(NegativeEffectType.class);

    public static List<NegativeEffectType> artifactPool(List<String> pathways, int sequence) {
        List<NegativeEffectType> pool = new ArrayList<>();
        for (String pathway : pathways) {
            for (NegativeEffectType type : getPathwayEffects(pathway, sequence)) {
                if (!pool.contains(type)) pool.add(type);
            }
        }
        for (NegativeEffectType type : getPathwayEffects("default", sequence)) {
            if (!pool.contains(type)) pool.add(type);
        }
        return pool;
    }

    private static final Map<NegativeEffectType, Integer> DANGER_COSTS = Map.ofEntries(
            Map.entry(NegativeEffectType.STOP_TIME, 8),
            Map.entry(NegativeEffectType.WISH_CALAMITY, 8),
            Map.entry(NegativeEffectType.NEAR_DEATH_PULSE, 8),
            Map.entry(NegativeEffectType.LOSE_ABILITIES, 8),
            Map.entry(NegativeEffectType.HEART_STOP, 7),
            Map.entry(NegativeEffectType.LOSE_CONCEPTS, 7),
            Map.entry(NegativeEffectType.TURN_TO_MARIONETTE, 7),
            Map.entry(NegativeEffectType.STRUCK_BY_LIGHTNING, 7),
            Map.entry(NegativeEffectType.RANDOM_TELEPORT, 6),
            Map.entry(NegativeEffectType.PETRIFICATION, 6),
            Map.entry(NegativeEffectType.DRAIN_HEALTH, 6),
            Map.entry(NegativeEffectType.WITHER, 6),
            Map.entry(NegativeEffectType.BLOOD_PRICE, 6),
            Map.entry(NegativeEffectType.CALAMITY_ATTRACTION, 6),
            Map.entry(NegativeEffectType.UNDEAD_ATTRACTION, 5),
            Map.entry(NegativeEffectType.TARGETED_BY_ENTITIES, 5),
            Map.entry(NegativeEffectType.MUTATED, 5),
            Map.entry(NegativeEffectType.MENTAL_PLAGUE, 5),
            Map.entry(NegativeEffectType.CONFLICT_WITH_ARTIFACTS, 5),
            Map.entry(NegativeEffectType.JUDGEMENT, 5),
            Map.entry(NegativeEffectType.CORRODED_EQUIPMENT, 5),
            Map.entry(NegativeEffectType.WORN_EQUIPMENT, 5),
            Map.entry(NegativeEffectType.ASLEEP, 4),
            Map.entry(NegativeEffectType.POISON, 4),
            Map.entry(NegativeEffectType.CURSED, 4),
            Map.entry(NegativeEffectType.SILK_TRAP, 4),
            Map.entry(NegativeEffectType.DEPRAVITY, 4),
            Map.entry(NegativeEffectType.SPIRIT_HAUNTING, 4),
            Map.entry(NegativeEffectType.FULL_MOON_WHISPERS, 4),
            Map.entry(NegativeEffectType.BREATH_DEPLETION, 4),
            Map.entry(NegativeEffectType.LAST_STAND_FRAILTY, 4),
            Map.entry(NegativeEffectType.DEGENERATION, 4),
            Map.entry(NegativeEffectType.WEALTH_DRAIN, 4),
            Map.entry(NegativeEffectType.LAW_BINDING, 4),
            Map.entry(NegativeEffectType.BLINDNESS, 3),
            Map.entry(NegativeEffectType.BURN, 3),
            Map.entry(NegativeEffectType.CRIMSON_CHAIN, 3),
            Map.entry(NegativeEffectType.DRAIN_HUNGER, 3),
            Map.entry(NegativeEffectType.GRAVE_CHILL, 3),
            Map.entry(NegativeEffectType.TWILIGHT_DECLINE, 3),
            Map.entry(NegativeEffectType.BAD_LUCK, 3),
            Map.entry(NegativeEffectType.FATE_SPIN, 3),
            Map.entry(NegativeEffectType.DISORDER, 3),
            Map.entry(NegativeEffectType.RIGID_ORDER, 3),
            Map.entry(NegativeEffectType.INFORMATION_OVERLOAD, 3),
            Map.entry(NegativeEffectType.HEARING_WHISPERS, 3),
            Map.entry(NegativeEffectType.SLOWNESS, 2),
            Map.entry(NegativeEffectType.MINING_FATIGUE, 2),
            Map.entry(NegativeEffectType.NAUSEA, 2),
            Map.entry(NegativeEffectType.CHARM_BACKLASH, 2),
            Map.entry(NegativeEffectType.FORGETFULNESS, 2),
            Map.entry(NegativeEffectType.SHORT_BLINK, 2),
            Map.entry(NegativeEffectType.WEAKNESS_WHEN_ALONE, 2),
            Map.entry(NegativeEffectType.ROTTING_PROVISIONS, 2),
            Map.entry(NegativeEffectType.GOLD_ITEM_DEBUFF, 2),
            Map.entry(NegativeEffectType.HEAR_SOUNDS, 1),
            Map.entry(NegativeEffectType.SLOWER_IN_HOT_PLACES, 1),
            Map.entry(NegativeEffectType.SLOWER_IN_COLD_PLACES, 1)
    );

    public static int pointCost(NegativeEffectType type) {
        Integer danger = DANGER_COSTS.get(type);
        if (danger != null) return danger;
        synchronized (POINT_COSTS) {
            Integer cached = POINT_COSTS.get(type);
            if (cached != null) return cached;
            int available = 0;
            List<String> owners = new ArrayList<>(BeyonderData.pathways);
            owners.add("default");
            for (int sequence = 9; sequence >= 0 && available == 0; sequence--) {
                for (String pathway : owners) {
                    if (getRawPathwayEffects(pathway, sequence).contains(type)) {
                        available = sequence;
                        break;
                    }
                }
            }
            int cost = 1 + (9 - available) / 2;
            POINT_COSTS.put(type, cost);
            return cost;
        }
    }

    public static List<NegativeEffectType> availableEffects(String pathway, int sequence) {
        List<NegativeEffectType> effects = new ArrayList<>(getPathwayEffects(pathway, sequence));
        for (NegativeEffectType type : getPathwayEffects("default", sequence)) {
            if (!effects.contains(type)) effects.add(type);
        }
        return effects;
    }

    private static List<NegativeEffectType> getPathwayEffects(String pathway, int sequence) {
        List<NegativeEffectType> raw = getRawPathwayEffects(pathway, sequence);
        return raw.stream().filter(type -> KnowledgeModifications.negativeAllowed(sequence, type.name())).toList();
    }

    private static List<NegativeEffectType> getRawPathwayEffects(String pathway, int sequence) {
        return switch (pathway) {
            case "fool" -> Stream.of(
                    NegativeEffectType.BURN,
                    NegativeEffectType.BREATH_DEPLETION,
                    NegativeEffectType.SLOWER_IN_HOT_PLACES,
                    (sequence <= 4) ? NegativeEffectType.TURN_TO_MARIONETTE : null,
                    (sequence <= 2) ? NegativeEffectType.WISH_CALAMITY : null
            ).filter(Objects::nonNull).toList();

            case "error" -> Stream.of(
                    NegativeEffectType.GOLD_ITEM_DEBUFF,
                    (sequence <= 6) ? NegativeEffectType.LOSE_ABILITIES : null,
                    (sequence <= 4) ? NegativeEffectType.LOSE_CONCEPTS : null,
                    (sequence <= 2) ? NegativeEffectType.STOP_TIME : null
            ).filter(Objects::nonNull).toList();

            case "door" -> Stream.of(
                    (sequence <= 5) ? NegativeEffectType.RANDOM_TELEPORT : NegativeEffectType.SHORT_BLINK
            ).filter(Objects::nonNull).toList();

            case "death" -> Stream.of(
                    NegativeEffectType.GRAVE_CHILL,
                    NegativeEffectType.ROTTING_PROVISIONS,
                    (sequence <= 6) ? NegativeEffectType.UNDEAD_ATTRACTION : null
            ).filter(Objects::nonNull).toList();

            case "hanged_man" -> Stream.of(
                    NegativeEffectType.DEGENERATION,
                    NegativeEffectType.DEPRAVITY,
                    (sequence <= 6) ? NegativeEffectType.BLOOD_PRICE : null
            ).filter(Objects::nonNull).toList();

            case "twilight_giant" -> Stream.of(
                    NegativeEffectType.TWILIGHT_DECLINE,
                    NegativeEffectType.LAST_STAND_FRAILTY,
                    (sequence <= 6) ? NegativeEffectType.WORN_EQUIPMENT : null
            ).filter(Objects::nonNull).toList();

            case "justiciar" -> Stream.of(
                    NegativeEffectType.RIGID_ORDER,
                    NegativeEffectType.JUDGEMENT,
                    (sequence <= 6) ? NegativeEffectType.LAW_BINDING : null
            ).filter(Objects::nonNull).toList();

            case "black_emperor" -> Stream.of(
                    NegativeEffectType.WEALTH_DRAIN,
                    NegativeEffectType.DISORDER,
                    (sequence <= 6) ? NegativeEffectType.CORRODED_EQUIPMENT : null
            ).filter(Objects::nonNull).toList();

            case "white_tower" -> Stream.of(
                    NegativeEffectType.INFORMATION_OVERLOAD,
                    NegativeEffectType.FORGETFULNESS
            ).filter(Objects::nonNull).toList();

            case "sun" -> Stream.of(
                    NegativeEffectType.BURN,
                    NegativeEffectType.SLOWER_IN_COLD_PLACES,
                    (sequence <= 4) ? NegativeEffectType.CONFLICT_WITH_ARTIFACTS : null
            ).filter(Objects::nonNull).toList();

            case "tyrant" -> Stream.of(
                    NegativeEffectType.BREATH_DEPLETION,
                    NegativeEffectType.WEAKNESS_WHEN_ALONE,
                    (sequence <= 6) ? NegativeEffectType.TARGETED_BY_ENTITIES : null,
                    (sequence <= 4) ? NegativeEffectType.STRUCK_BY_LIGHTNING : null
            ).filter(Objects::nonNull).toList();

            case "visionary" -> Stream.of(
                    NegativeEffectType.MENTAL_PLAGUE,
                    NegativeEffectType.SPIRIT_HAUNTING
            ).filter(Objects::nonNull).toList();

            case "demoness" -> Stream.of(
                    NegativeEffectType.PETRIFICATION,
                    NegativeEffectType.CURSED,
                    NegativeEffectType.CHARM_BACKLASH
            ).filter(Objects::nonNull).toList();

            case "red_priest" -> Stream.of(
                    NegativeEffectType.TARGETED_BY_ENTITIES,
                    NegativeEffectType.WITHER,
                    NegativeEffectType.CRIMSON_CHAIN
            ).filter(Objects::nonNull).toList();

            case "darkness" -> Stream.of(
                    NegativeEffectType.BLINDNESS,
                    NegativeEffectType.ASLEEP,
                    NegativeEffectType.CURSED
            ).filter(Objects::nonNull).toList();

            case "mother" -> Stream.of(
                    NegativeEffectType.POISON,
                    NegativeEffectType.MUTATED,
                    NegativeEffectType.SILK_TRAP
            ).filter(Objects::nonNull).toList();

            case "wheel_of_fortune" -> Stream.of(
                    NegativeEffectType.BAD_LUCK,
                    NegativeEffectType.CALAMITY_ATTRACTION,
                    NegativeEffectType.FATE_SPIN
            ).filter(Objects::nonNull).toList();

            case "abyss" -> Stream.of(
                    NegativeEffectType.NAUSEA
            ).filter(Objects::nonNull).toList();

            default -> Stream.of(
                    NegativeEffectType.DRAIN_HEALTH,
                    NegativeEffectType.DRAIN_HUNGER,
                    NegativeEffectType.HEARING_WHISPERS,
                    NegativeEffectType.SLOWNESS,
                    NegativeEffectType.MINING_FATIGUE,
                    NegativeEffectType.HEAR_SOUNDS,
                    NegativeEffectType.NEAR_DEATH_PULSE,
                    NegativeEffectType.HEART_STOP,
                    (sequence <= 4) ? NegativeEffectType.FULL_MOON_WHISPERS : null
            ).filter(Objects::nonNull).toList();
        };
    }

    private int potencyMultiplier = 1;
    private boolean pulse = true;

    private static final Set<NegativeEffectType> EXTENDED_TYPES = EnumSet.of(
            NegativeEffectType.GRAVE_CHILL,
            NegativeEffectType.ROTTING_PROVISIONS,
            NegativeEffectType.UNDEAD_ATTRACTION,
            NegativeEffectType.DEGENERATION,
            NegativeEffectType.DEPRAVITY,
            NegativeEffectType.BLOOD_PRICE,
            NegativeEffectType.TWILIGHT_DECLINE,
            NegativeEffectType.LAST_STAND_FRAILTY,
            NegativeEffectType.WORN_EQUIPMENT,
            NegativeEffectType.RIGID_ORDER,
            NegativeEffectType.JUDGEMENT,
            NegativeEffectType.LAW_BINDING,
            NegativeEffectType.WEALTH_DRAIN,
            NegativeEffectType.DISORDER,
            NegativeEffectType.CORRODED_EQUIPMENT,
            NegativeEffectType.INFORMATION_OVERLOAD,
            NegativeEffectType.FORGETFULNESS,
            NegativeEffectType.SHORT_BLINK
    );

    private void applyExtendedEffects(Player player) {
        int amplifier = Math.min(getEffectLevelForSequence(sequence), 3);
        int interval = getIntervalForSequenceAndMultiplier(sequence, 2);
        switch (type) {
            case GRAVE_CHILL -> {
                if (!pulse) return;
                player.setTicksFrozen(Math.min(player.getTicksRequiredToFreeze() + 60, player.getTicksFrozen() + 80));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, amplifier, false, false));
            }
            case ROTTING_PROVISIONS -> {
                if (!pulse) return;
                for (ItemStack stack : player.getInventory().items) {
                    if (stack.isEmpty() || !stack.has(DataComponents.FOOD) || stack.is(Items.ROTTEN_FLESH)) continue;
                    stack.shrink(1);
                    if (!player.getInventory().add(new ItemStack(Items.ROTTEN_FLESH))) player.drop(new ItemStack(Items.ROTTEN_FLESH), false);
                    return;
                }
            }
            case UNDEAD_ATTRACTION -> {
                if (!pulse) return;
                for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(24), mob -> mob.getType().is(EntityTypeTags.UNDEAD))) {
                    mob.setTarget(player);
                }
            }
            case DEGENERATION -> {
                if (!pulse) return;
                player.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0, false, false));
                player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 200, amplifier, false, false));
            }
            case DEPRAVITY -> {
                if (!pulse) return;
                player.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityAndSync(0.005f * (10 - sequence), player);
            }
            case BLOOD_PRICE -> player.hurt(player.damageSources().magic(), 2f + (9 - sequence) * 0.5f);
            case TWILIGHT_DECLINE -> {
                if (!pulse) return;
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, amplifier, false, false));
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 140, amplifier, false, false));
            }
            case LAST_STAND_FRAILTY -> {
                if (!pulse || player.getHealth() > player.getMaxHealth() / 2) return;
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, amplifier, false, false));
            }
            case WORN_EQUIPMENT -> {
                if (!pulse) return;
                for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    ItemStack armor = player.getItemBySlot(slot);
                    if (armor.isDamageableItem()) armor.hurtAndBreak(1 + (9 - sequence), player, slot);
                }
            }
            case RIGID_ORDER -> {
                if (!pulse || !player.isSprinting()) return;
                player.setSprinting(false);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, amplifier, false, false));
            }
            case JUDGEMENT -> {
                player.hurt(player.damageSources().magic(), 1f + (9 - sequence) * 0.4f);
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, amplifier, false, false));
            }
            case LAW_BINDING -> player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 4, false, false));
            case WEALTH_DRAIN -> {
                if (!pulse) return;
                for (ItemStack stack : player.getInventory().items) {
                    if (stack.is(Items.EMERALD) || stack.is(Items.GOLD_INGOT) || stack.is(Items.DIAMOND)) {
                        stack.shrink(1);
                        return;
                    }
                }
            }
            case DISORDER -> {
                if (!pulse) return;
                int first = player.getRandom().nextInt(9);
                int second = player.getRandom().nextInt(9);
                ItemStack swapped = player.getInventory().getItem(first);
                player.getInventory().setItem(first, player.getInventory().getItem(second));
                player.getInventory().setItem(second, swapped);
            }
            case CORRODED_EQUIPMENT -> {
                if (!pulse) return;
                ItemStack held = player.getMainHandItem();
                if (held.isDamageableItem()) held.hurtAndBreak(2 + (9 - sequence), player, EquipmentSlot.MAINHAND);
            }
            case INFORMATION_OVERLOAD -> {
                if (!pulse) return;
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, false));
                player.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityAndSync(0.003f * (10 - sequence), player);
            }
            case FORGETFULNESS -> {
                if (!pulse) return;
                player.giveExperiencePoints(-(5 + (9 - sequence) * 5));
            }
            case SHORT_BLINK -> {
                if (!pulse) return;
                double angle = player.getRandom().nextDouble() * Math.PI * 2;
                double distance = 2 + player.getRandom().nextDouble() * 2;
                BlockPos target = BlockPos.containing(player.getX() + Math.cos(angle) * distance, player.getY(), player.getZ() + Math.sin(angle) * distance);
                if (player.level().getBlockState(target).getCollisionShape(player.level(), target).isEmpty()
                        && player.level().getBlockState(target.above()).getCollisionShape(player.level(), target.above()).isEmpty()) {
                    player.teleportTo(target.getX() + 0.5, player.getY(), target.getZ() + 0.5);
                }
            }
            default -> {
            }
        }
    }

    /**
     * Applies the negative effect to a player
     * @param player The player holding the sealed artifact
     * @param inMainHand Whether the artifact is in the main hand
     */

    public void apply(Player player, boolean inMainHand, List<String> pathway) {
        apply(player, inMainHand, pathway, false);
    }

    public void apply(Player player, boolean inMainHand, List<String> pathway, boolean sealed) {
        apply(player, inMainHand, pathway, sealed, 1);
    }

    public void apply(Player player, boolean inMainHand, List<String> pathway, boolean sealed, int amplification) {
        if (!KnowledgeModifications.negativeAllowed(sequence, type.name())) return;
        pulse = true;
        potencyMultiplier = 1;
        if(!player.level().isClientSide) {
            DoorAuthorityData doorData = DoorAuthorityData.get((ServerLevel) player.level());
            if (doorData.isActive()) {
                if(doorData.getEffectId().equalsIgnoreCase("strengthen")) return;
                if(doorData.getEffectId().equalsIgnoreCase("malfunction")) {
                    potencyMultiplier = 2;
                } else  {
                    potencyMultiplier = 1;
                }
            }
        }
        potencyMultiplier *= Math.max(1, amplification);

        if (GENERAL_TYPES.contains(type)) {
            applyGeneralEffects(player);
            return;
        }
        if (type == NegativeEffectType.FULL_MOON_WHISPERS) {
            applyDoorEffects(player);
            return;
        }
        if (EXTENDED_TYPES.contains(type)) {
            applyExtendedEffects(player);
            return;
        }

        String owner = ownerOf(type, pathway);
        if (owner.equals("fool")) applyFoolEffects(player);
        else if (owner.equals("error")) applyErrorEffects(player);
        else if (owner.equals("door")) applyDoorEffects(player);
        else if (owner.equals("sun")) applySunEffects(player);
        else if (owner.equals("tyrant")) applyTyrantEffects(player);
        else if (owner.equals("visionary")) applyVisionaryEffects(player);
        else if (owner.equals("demoness")) applyDemonessEffects(player);
        else if (owner.equals("red_priest")) applyHunterEffects(player);
        else if (owner.equals("darkness")) applyDarknessEffects(player);
        else if (owner.equals("mother")) applyMotherEffects(player);
        else if (owner.equals("wheel_of_fortune")) applyMonsterEffects(player);
        else if (owner.equals("abyss")) applyAbyssEffects(player);
        else applyGeneralEffects(player);
    }

    private int getIntervalForSequenceAndMultiplier(int sequence, int multiplier) {
        if (multiplier == 1){
            return switch (sequence) {
                case 8, 7, 6, 5 -> 20 * 10;
                case 4, 3 -> 20 * 6;
                case 2, 1 -> 20 * 3;
                default -> 20 * 10;
            } / potencyMultiplier;
        } else if(multiplier == 2){
            return switch (sequence) {
                case 8, 7 -> 20 * 10;
                case 6, 5 -> 20 * 8;
                case 4, 3 -> 20 * 6;
                case 2, 1 -> 20 * 4;
                default -> 20 * 10;
            } / potencyMultiplier;
        } else if(multiplier == 3){
            return switch (sequence) {
                case 8, 7 -> 20 * 10;
                case 6, 5 -> 20 * 8;
                case 4, 3 -> 20 * 6;
                case 2 -> 20 * 4;
                case 1 -> 20 * 2;
                default -> 20 * 10;
            } / potencyMultiplier;
        }
        return 20 / potencyMultiplier;
    }

    private int getEffectLevelForSequence(int sequence) {
        int base = switch (sequence) {
            case 8 -> 1;
            case 7 -> 2;
            case 6 -> 3;
            case 5 -> 4;
            case 4 -> 6;
            case 3 -> 8;
            case 2 -> 11;
            case 1 -> 15;
            default -> 1;
        };
        return base * potencyMultiplier;
    }

    private int getTeleportIntervalForSequence(int sequence) {
        return switch (sequence) {
            case 8 -> 20 * 25;
            case 7 -> 20 * 22;
            case 6, 5 -> 20 * 20;
            case 4, 3 -> 20 * 9;
            case 2 -> 20 * 4;
            case 1 -> 50;
            default -> 20 * 30;
        };
    }

    private int getWhisperIntervalForSequence(int sequence) {
        return switch (sequence) {
            case 8 -> 20 * 8;
            case 7 -> 20 * 7;
            case 6, 5 -> 20 * 5;
            case 4, 3 -> 20;
            case 2 -> 10;
            case 1 -> 5;
            default -> 20 * 10;
        };
    }

    private int getSpiritHauntIntervalForSequence(int sequence) {
        return switch (sequence) {
            case 8, 9 -> 20 * 120;
            case 6, 7 -> 20 * 90;
            case 4, 5 -> 20 * 60;
            case 2, 3 -> 20 * 40;
            case 1 -> 20 * 12;
            default -> 20 * 120;
        };
    }

    public Component getDisplayName() {
        return Component.translatable("lotm.negative_effect." + type.name().toLowerCase(Locale.ROOT));
    }

    public NegativeEffectType getType() {
        return type;
    }

    public int getSequence() {
        return sequence;
    }

    /**
     * Creates a random negative effect appropriate for a pathway and sequence
     */
    public static List<NegativeEffect> createRandom(String pathway, int sequence, Random random, String baseItem) {
        return createRandom(pathway, sequence, random, baseItem, 0);
    }

    private static final Map<NegativeEffectType, String> OWNERS = new EnumMap<>(NegativeEffectType.class);

    private static String ownerOf(NegativeEffectType type, List<String> pathways) {
        for (String pathway : pathways) {
            if (getRawPathwayEffects(pathway, 0).contains(type)) return pathway;
        }
        synchronized (OWNERS) {
            if (OWNERS.isEmpty()) {
                for (String pathway : BeyonderData.pathways) {
                    for (NegativeEffectType owned : getRawPathwayEffects(pathway, 0)) OWNERS.putIfAbsent(owned, pathway);
                }
            }
        }
        return OWNERS.getOrDefault(type, pathways.isEmpty() ? "" : pathways.getFirst());
    }

    public static List<NegativeEffect> createMixed(List<String> pathways, int sequence, Random random, int total) {
        List<NegativeEffectType> pathwayEffects = new ArrayList<>();
        for (String pathway : pathways) {
            for (NegativeEffectType type : getPathwayEffects(pathway, sequence)) {
                if (!pathwayEffects.contains(type)) pathwayEffects.add(type);
            }
        }
        List<NegativeEffectType> defaultEffects = new ArrayList<>(getPathwayEffects("default", sequence));
        Collections.shuffle(pathwayEffects, random);
        Collections.shuffle(defaultEffects, random);

        List<NegativeEffect> finalEffects = new ArrayList<>();
        for (int i = 0; i < Math.min(total, pathwayEffects.size()); i++) {
            finalEffects.add(new NegativeEffect(pathwayEffects.get(i), sequence, null, sequence));
        }
        for (int i = 0; finalEffects.size() < total && i < defaultEffects.size(); i++) {
            finalEffects.add(new NegativeEffect(defaultEffects.get(i), sequence, null, sequence));
        }
        return finalEffects;
    }

    public static List<NegativeEffect> createRandom(String pathway, int sequence, Random random, String baseItem, int extraNegatives) {
        List<NegativeEffectType> pathwayEffects = new ArrayList<>(getPathwayEffects(pathway, sequence));
        List<NegativeEffectType> defaultEffects = new ArrayList<>(getPathwayEffects("default", sequence));

        Collections.shuffle(pathwayEffects, random);
        Collections.shuffle(defaultEffects, random);

        int totalEffects = switch (SealedArtifactHandler.getGrade(sequence)) {
            case 0 -> 5 + random.nextInt(3);
            case 1 -> 4 + random.nextInt(2);
            case 2 -> 3 + random.nextInt(2);
            default -> 2 + random.nextInt(2);
        } + extraNegatives;

        totalEffects = Math.max(1, totalEffects);

        List<NegativeEffect> finalEffects = new ArrayList<>();

        int fromPathway = Math.min(totalEffects, pathwayEffects.size());
        for (int i = 0; i < fromPathway; i++) {
            finalEffects.add(new NegativeEffect(pathwayEffects.get(i), sequence, null, sequence));
        }

        int remainingSlots = totalEffects - fromPathway;
        if (remainingSlots > 0) {
            for (int i = 0; i < Math.min(remainingSlots, defaultEffects.size()); i++) {
                finalEffects.add(new NegativeEffect(defaultEffects.get(i), sequence, null, sequence));
            }
        }

        return finalEffects;
    }

    public enum NegativeEffectType {
        // seer
        SLOWER_IN_HOT_PLACES,
        TURN_TO_MARIONETTE,
        WISH_CALAMITY,

        // error
        GOLD_ITEM_DEBUFF,
        LOSE_CONCEPTS,
        LOSE_ABILITIES,
        STOP_TIME,

        // door
        RANDOM_TELEPORT,

        // sun
        SLOWER_IN_COLD_PLACES,
        BURN,
        CONFLICT_WITH_ARTIFACTS,

        // tyrant
        BREATH_DEPLETION,
        STRUCK_BY_LIGHTNING,
        WEAKNESS_WHEN_ALONE,

        // spectator
        MENTAL_PLAGUE,
        SPIRIT_HAUNTING,

        // demoness
        PETRIFICATION,
        CHARM_BACKLASH,

        // hunter
        WITHER,
        TARGETED_BY_ENTITIES,
        CRIMSON_CHAIN,

        // darkness
        BLINDNESS,
        ASLEEP,
        CURSED,

        // mother
        POISON,
        MUTATED,
        SILK_TRAP,

        // wheel of fortune
        BAD_LUCK,
        CALAMITY_ATTRACTION,
        FATE_SPIN,

        // abyss
        NAUSEA,

        // general
        DRAIN_HEALTH,
        DRAIN_HUNGER,
        HEARING_WHISPERS,
        SLOWNESS,
        MINING_FATIGUE,
        HEAR_SOUNDS,
        NEAR_DEATH_PULSE,
        HEART_STOP,
        FULL_MOON_WHISPERS,

        // death
        GRAVE_CHILL,
        ROTTING_PROVISIONS,
        UNDEAD_ATTRACTION,

        // hanged man
        DEGENERATION,
        DEPRAVITY,
        BLOOD_PRICE,

        // twilight giant
        TWILIGHT_DECLINE,
        LAST_STAND_FRAILTY,
        WORN_EQUIPMENT,

        // justiciar
        RIGID_ORDER,
        JUDGEMENT,
        LAW_BINDING,

        // black emperor
        WEALTH_DRAIN,
        DISORDER,
        CORRODED_EQUIPMENT,

        // white tower
        INFORMATION_OVERLOAD,
        FORGETFULNESS,

        // door
        SHORT_BLINK;
    }

    public static List<NegativeEffect.NegativeEffectType> handOnlyTick = List.of(
            NegativeEffect.NegativeEffectType.SHORT_BLINK,
            NegativeEffect.NegativeEffectType.RANDOM_TELEPORT,
            NegativeEffect.NegativeEffectType.DRAIN_HEALTH
    );

    public static List<NegativeEffect.NegativeEffectType> useOnlyTick = List.of(
            NegativeEffect.NegativeEffectType.BLOOD_PRICE,
            NegativeEffect.NegativeEffectType.JUDGEMENT,
            NegativeEffect.NegativeEffectType.LAW_BINDING,
            NegativeEffect.NegativeEffectType.TURN_TO_MARIONETTE,
            NegativeEffect.NegativeEffectType.WISH_CALAMITY,
            NegativeEffect.NegativeEffectType.STOP_TIME,
            NegativeEffect.NegativeEffectType.LOSE_ABILITIES,
            NegativeEffect.NegativeEffectType.CONFLICT_WITH_ARTIFACTS,
            NegativeEffect.NegativeEffectType.CURSED,
            NegativeEffect.NegativeEffectType.CALAMITY_ATTRACTION
    );

    public static List<NegativeEffect.NegativeEffectType> hotBarOnlyTick = List.of(
            NegativeEffect.NegativeEffectType.GRAVE_CHILL,
            NegativeEffect.NegativeEffectType.ROTTING_PROVISIONS,
            NegativeEffect.NegativeEffectType.UNDEAD_ATTRACTION,
            NegativeEffect.NegativeEffectType.DEGENERATION,
            NegativeEffect.NegativeEffectType.DEPRAVITY,
            NegativeEffect.NegativeEffectType.TWILIGHT_DECLINE,
            NegativeEffect.NegativeEffectType.LAST_STAND_FRAILTY,
            NegativeEffect.NegativeEffectType.WORN_EQUIPMENT,
            NegativeEffect.NegativeEffectType.RIGID_ORDER,
            NegativeEffect.NegativeEffectType.WEALTH_DRAIN,
            NegativeEffect.NegativeEffectType.DISORDER,
            NegativeEffect.NegativeEffectType.CORRODED_EQUIPMENT,
            NegativeEffect.NegativeEffectType.INFORMATION_OVERLOAD,
            NegativeEffect.NegativeEffectType.FORGETFULNESS,
            NegativeEffect.NegativeEffectType.SLOWER_IN_HOT_PLACES,
            NegativeEffect.NegativeEffectType.GOLD_ITEM_DEBUFF,
            NegativeEffect.NegativeEffectType.LOSE_CONCEPTS,
            NegativeEffect.NegativeEffectType.SLOWER_IN_COLD_PLACES,
            NegativeEffect.NegativeEffectType.TARGETED_BY_ENTITIES,
            NegativeEffect.NegativeEffectType.MENTAL_PLAGUE,
            NegativeEffect.NegativeEffectType.PETRIFICATION,
            NegativeEffect.NegativeEffectType.ASLEEP,
            NegativeEffect.NegativeEffectType.MUTATED,
            NegativeEffect.NegativeEffectType.BAD_LUCK,
            NegativeEffect.NegativeEffectType.SILK_TRAP,
            NegativeEffect.NegativeEffectType.FATE_SPIN,
            NegativeEffect.NegativeEffectType.SPIRIT_HAUNTING,
            NegativeEffect.NegativeEffectType.DRAIN_HUNGER,
            NegativeEffect.NegativeEffectType.CRIMSON_CHAIN,
            NegativeEffect.NegativeEffectType.HEARING_WHISPERS,
            NegativeEffect.NegativeEffectType.NEAR_DEATH_PULSE,
            NegativeEffect.NegativeEffectType.HEART_STOP
    );

    private static boolean getBlockInRadius (Player player, BlockPos center, int radius, Block block){
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius),
                center.offset(radius, radius, radius))) {

            if (player.level().getBlockState(pos).is(block)) {
                return true;
            }
        }
        return false;
    }
}
