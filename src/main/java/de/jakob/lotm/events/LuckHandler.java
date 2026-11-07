package de.jakob.lotm.events;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.LuckComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.attachments.TeamComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.darkness.ConcealmentAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.darkness.RequiemAbility;
import de.jakob.lotm.beyonders.abilities.fool.PuppeteeringAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.CalamityAttractionAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.FateKeeperAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.FateAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.GlobalLuckAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.MisfortuneGiftingAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.SoothsayerMythic;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Calamity;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Earthquake;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Meteor;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Tornado;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.ForesightAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.PassiveLuckAbility;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItemHandler;
import de.jakob.lotm.beyonders.potions.BeyonderPotion;
import de.jakob.lotm.beyonders.potions.PotionRecipeItem;
import de.jakob.lotm.beyonders.potions.PotionRecipeItemHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.StrongLightningEntity;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.util.AuthorityResistanceManager;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class LuckHandler {

    private static final int NON_WHEEL_CAP = 3000;
    private static final int LUCK_COLOR = 0xFFc0f6fc;
    private static final int UNLUCK_COLOR = 0xFFA17234;
    private static final long DAY = 24000L;
    private static final long HALF_HOUR = 36000L;
    private static final long HOUR = 72000L;
    private static final long COMBAT = 600L;
    private static final ResourceLocation SPEED_ID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "luck_speed");

    private static final DustParticleOptions LUCK_DUST = new DustParticleOptions(new Vector3f(192 / 255f, 246 / 255f, 252 / 255f), 1.5f);
    private static final DustParticleOptions UNLUCK_DUST = new DustParticleOptions(new Vector3f(161 / 255f, 114 / 255f, 58 / 255f), 1.5f);
    private static final List<Holder<MobEffect>> HARMFUL = List.of(
            MobEffects.WEAKNESS, MobEffects.HUNGER, MobEffects.BLINDNESS, MobEffects.MOVEMENT_SLOWDOWN, MobEffects.DIG_SLOWDOWN
    );

    private static final Map<UUID, Long> lastCombat = new HashMap<>();
    private static final Map<UUID, UUID> opponent = new HashMap<>();
    private static final Map<UUID, Integer> bandCap = new HashMap<>();
    private static final Set<UUID> healed = new HashSet<>();
    private static final Map<UUID, Integer> luckyLeft = new HashMap<>();
    private static final Map<UUID, Float> luckyMult = new HashMap<>();
    private static final Set<UUID> stealReady = new HashSet<>();
    private static final Map<UUID, Long> speedUntil = new HashMap<>();
    private static final Map<UUID, Long> lastCleanse = new HashMap<>();
    private static final Set<UUID> doubleFall = new HashSet<>();
    private static final Map<UUID, Boolean> wasGrounded = new HashMap<>();
    private static final Map<UUID, Long> stunnedUntil = new HashMap<>();
    private static final Map<UUID, Long> sinkUntil = new HashMap<>();
    private static final Map<UUID, Long> doubleUntil = new HashMap<>();
    private static final Set<UUID> nextMisfire = new HashSet<>();
    private static final Set<UUID> sealNext = new HashSet<>();
    private static final Map<UUID, Long> lastDebuff = new HashMap<>();
    private static final Map<UUID, Long> lastMisfireFlag = new HashMap<>();
    private static final Map<UUID, Long> lastSealFlag = new HashMap<>();
    private static final Map<UUID, Long> lastFullSeal = new HashMap<>();
    private static final Map<UUID, Long> lastFateCalamity = new HashMap<>();
    private static final Map<UUID, Long> lastReflect = new HashMap<>();
    private static final Map<UUID, Long> lastTrip = new HashMap<>();
    private static final Map<UUID, Long> lastHitGaze = new HashMap<>();
    private static final Set<UUID> handling = new HashSet<>();
    private static final Map<UUID, Integer> savedFood = new HashMap<>();
    private static final Map<UUID, Float> savedSat = new HashMap<>();

    private record Regen(int gainTicks, float gainChance, int gain, int lossTicks, float lossChance, int loss) {}

    private record StockSpec(int percent, int reduceHits, int reduceHours, int nullifyHits, int nullifyHours, int cost, int max) {}

    public static int capForSequence(int sequence) {
        return switch (sequence) {
            case 7 -> 100;
            case 6 -> 250;
            case 5 -> 500;
            case 4 -> 1000;
            case 3 -> 1500;
            case 2 -> 3000;
            case 1 -> 4500;
            case 0 -> LuckComponent.HARD_MAX;
            default -> 0;
        };
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity)) return;
        if (!(entity.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        tickTimers(entity, now);

        boolean surged = GlobalLuckAbility.hold(entity);
        LuckComponent component = entity.getData(ModAttachments.LUCK_COMPONENT.get());
        boolean wof = iswof(entity);
        int luck = component.getLuck();
        int held = GlobalLuckAbility.cap(entity);
        if (!surged && !wof && luck > held) {
            AbilityUtil.setTargetLuck(entity, entity, held);
            luck = entity.getData(ModAttachments.LUCK_COMPONENT.get()).getLuck();
        }
        if (wof) {
            int sequence = BeyonderData.getSequence(entity);
            int cap = capForSequence(sequence) + FateAbility.extraCap(entity);
            if (!surged && sequence != 0 && cap > 0 && luck > cap) {
                AbilityUtil.setTargetLuck(entity, entity, cap);
                luck = entity.getData(ModAttachments.LUCK_COMPONENT.get()).getLuck();
            }
            if (!surged) tickRegen(entity, component, level, sequence, now, true);
            if (entity instanceof ServerPlayer player) {
                tickFortune(player, component, level, sequence, now);
                tickDodgeStock(player, component, level, sequence, now);
            }
            luck = component.getLuck();
            tickSpeed(entity, now);
            tickHeal(entity, level, now);
            tickCleanse(entity, level, now);
        } else if (!surged) {
            tickRegen(entity, component, level, rateSequence(entity), now, false);
        }
        if (surged) GlobalLuckAbility.hold(entity);
        luck = entity.getData(ModAttachments.LUCK_COMPONENT.get()).getLuck();
        if (luck <= -75) tickJump(entity, level, luck);
        if (luck < 0) {
            tickHeldMisfortune(entity, level, luck, now);
            if (entity.tickCount >= 40 && entity.tickCount % 20 == 0) tickWorld(entity, level, luck, now);
            MisfortuneGiftingAbility.release(entity, level, luck);
        }
    }

    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) return;
        if (!handling.add(victim.getUUID())) return;
        try {
            // Misfortune -75: doubled fall
            if (event.getSource().is(DamageTypeTags.IS_FALL) && doubleFall.remove(victim.getUUID())) {
                event.setAmount(scaled(event.getAmount(), 2f));
            }
            if (event.getSource().is(ModDamageTypes.UNLUCK)) return;

            event.setAmount(scaled(event.getAmount(), incomingMultiplier(victim, level)));

            LivingEntity attacker = event.getSource().getEntity() instanceof LivingEntity living ? living : null;
            // Misfortune -4000: outgoing damage x0.5
            if (attacker != null && luckOf(attacker) <= -4000) event.setAmount(scaled(event.getAmount(), 0.5f));
            if (attacker != null && attacker != victim) {
                markCombat(attacker, victim, level.getGameTime());
                ForesightAbility.onHit(victim, level);
            }
            // Combat luck: empowered hit
            if (attacker != null && event.getAmount() > 0f) {
                event.setAmount(applyLuckyHits(attacker, event.getAmount()));
            }

            boolean projectile = event.getSource().is(DamageTypeTags.IS_PROJECTILE);
            // Combat luck 1-75: projectile keeps its damage through this handler's dodge
            boolean pierce = projectile && attacker != null && combatBand(attacker, level.getGameTime()) == 75 && level.getRandom().nextFloat() < 0.5f;
            // Combat luck 76-250: the hit still lands
            boolean salvage = attacker != null && combatBand(attacker, level.getGameTime()) == 250 && level.getRandom().nextFloat() < 0.2f;
            boolean attack = attacker != null || projectile;
            // Combat luck: dodge
            if (!pierce && !salvage && attack && combatDodge(victim, level)) {
                event.setAmount(0f);
                dust(level, victim, LUCK_DUST);
                AbilityUtil.sendActionBar(victim, Component.translatable("ability.lotmcraft.passive_luck.dodge").withColor(LUCK_COLOR));
                level.playSound(null, victim.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.6f, 1.4f);
                return;
            }
            // Dodge stock
            if (!pierce && !salvage && stockDodge(event, victim, attacker, level)) return;

            // Reflective calamity
            if (event.getAmount() > 0f && attacker instanceof Player && attacker != victim && iswof(victim) && disastersActive(victim)) {
                reflectCalamity(level, victim, attacker);
            }
            if (event.getAmount() > 0f && iswof(victim) && !PassiveLuckAbility.luckOff(victim)
                    && LOTMCraft.abilityHandler.getById("puppeteering_ability") instanceof PuppeteeringAbility puppet) {
                puppet.release(victim);
            }
        } finally {
            handling.remove(victim.getUUID());
        }
    }

    @SubscribeEvent
    public static void onHitLanded(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        if (!(attacker.level() instanceof ServerLevel level)) return;
        if (event.getSource().is(ModDamageTypes.UNLUCK)) return;
        if (luckOf(attacker) > -1000) return;
        LivingEntity victim = event.getEntity();
        if (!(BeyonderData.isBeyonder(victim) || victim instanceof Villager)) return;
        if (!ready(lastHitGaze, attacker.getUUID(), level.getGameTime(), 200)) return;
        // Misfortune -1000: gaze after hitting a beyonder or villager
        if (level.getRandom().nextFloat() < 0.08f) gaze(attacker);
    }

    @SubscribeEvent
    public static void onAbility(AbilityUseEvent event) {
        LivingEntity user = event.getEntity();
        if (!(user.level() instanceof ServerLevel level)) return;
        if (event.isCanceled() || FateKeeperAbility.hits(user)) return;
        Ability ability = event.getAbility();
        String id = ability.getId();
        int luck = luckOf(user);
        long now = level.getGameTime();

        // Misfortune -500: next ability sealed
        if (sealNext.remove(user.getUUID())) {
            payAndCancel(event, level);
            AbilityUtil.sealSpecificTargetAbility(user, user, id, "luck", 200);
            AbilityUtil.sendActionBar(user, Component.translatable("ability.lotmcraft.passive_luck.sealed").withColor(UNLUCK_COLOR));
            return;
        }
        // Misfortune -150: one ability misfires
        if (nextMisfire.remove(user.getUUID())) {
            payAndCancel(event, level);
            AbilityUtil.sendActionBar(user, Component.translatable("ability.lotmcraft.passive_luck.misfire").withColor(UNLUCK_COLOR));
            return;
        }
        // Misfortune -1000: divination fails
        if (luck <= -1000 && id.contains("divination")) {
            payAndCancel(event, level);
            hurt(user, level, 4f);
            AbilityUtil.sendActionBar(user, Component.translatable("ability.lotmcraft.passive_luck.divination").withColor(UNLUCK_COLOR));
            return;
        }
        // Misfortune -1000/-4000: own ability misfires
        float own = luck <= -4000 ? 0.35f : luck <= -1000 ? 0.15f : 0f;
        if (own > 0f && level.getRandom().nextFloat() < own) {
            payAndCancel(event, level);
            AbilityUtil.sendActionBar(user, Component.translatable("ability.lotmcraft.passive_luck.misfire").withColor(UNLUCK_COLOR));
            return;
        }
        // Misfortune -4000: ability hits self or an ally
        if (luck <= -4000 && level.getRandom().nextFloat() < 0.2f) {
            payAndCancel(event, level);
            backfire(user, level);
            return;
        }
        // Combat luck: enemy ability misfire
        if (opponentMisfire(user, level, now)) {
            payAndCancel(event, level);
            AbilityUtil.sendActionBar(user, Component.translatable("ability.lotmcraft.passive_luck.misfire").withColor(UNLUCK_COLOR));
            return;
        }
        // Combat luck 76-250: Error Steal
        if (!event.isCanceled() && iswof(user) && id.contains("steal") && combatBand(user, now) == 250) {
            stealReady.add(user.getUUID());
        }
    }

    @SubscribeEvent
    public static void onEatStart(LivingEntityUseItemEvent.Start event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!event.getItem().has(net.minecraft.core.component.DataComponents.FOOD)) return;
        savedFood.put(player.getUUID(), player.getFoodData().getFoodLevel());
        savedSat.put(player.getUUID(), player.getFoodData().getSaturationLevel());
    }

    @SubscribeEvent
    public static void onEatStop(LivingEntityUseItemEvent.Stop event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        savedFood.remove(player.getUUID());
        savedSat.remove(player.getUUID());
    }

    // Misfortune: Food
    @SubscribeEvent
    public static void onEat(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(player.level() instanceof ServerLevel level)) return;
        UUID id = player.getUUID();
        if (!savedFood.containsKey(id)) return;
        int luck = luckOf(player);
        if (luck <= -75 && level.getRandom().nextFloat() < 0.35f) {
            Integer food = savedFood.remove(id);
            Float sat = savedSat.remove(id);
            if (food != null) player.getFoodData().setFoodLevel(food);
            if (sat != null) player.getFoodData().setSaturation(sat);
            if (level.getRandom().nextBoolean()) player.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
        } else {
            savedFood.remove(id);
            savedSat.remove(id);
        }
        if (luck <= -250) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 1));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 2));
        }
    }

    // Misfortune -250: chat message fails to send
    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        if (!(player.level() instanceof ServerLevel level)) return;
        int luck = luckOf(player);
        if (luck > -250) return;
        if (BeyonderData.isBeyonder(player) && BeyonderData.getSequence(player) <= 2) return;
        if (level.getRandom().nextFloat() >= 0.1f) return;
        event.setCanceled(true);
        stun(player, 40);
        hurt(player, level, 6f);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.passive_luck.choke").withColor(UNLUCK_COLOR));
    }

    // Misfortune -250: crafting burns the items and explodes
    @SubscribeEvent
    public static void onCraft(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(player.level() instanceof ServerLevel level)) return;
        if (luckOf(player) > -250 || level.getRandom().nextFloat() >= 0.25f) return;
        ItemStack crafted = event.getCrafting();
        float power = crafted.getItem() instanceof BeyonderPotion potion ? Math.max(1.5f, (10 - potion.getSequence()) * 0.6f) : 2f;
        crafted.setCount(0);
        level.explode(player, player.getX(), player.getY(), player.getZ(), power, false, BeyonderData.isGriefingEnabled(player) ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
    }

    // Misfortune -250: beyonder potion brewing burns the items and explodes
    public static void onBeyonderBrew(ServerPlayer player, ItemStack stack, BlockPos pos) {
        if (!(stack.getItem() instanceof BeyonderPotion potion)) return;
        if (!(player.level() instanceof ServerLevel level)) return;
        if (luckOf(player) > -250) return;
        float power = Math.max(1.5f, (10 - potion.getSequence()) * 0.6f);
        stack.setCount(0);
        level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, power, false, BeyonderData.isGriefingEnabled(player) ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
    }

    // Misfortune -500: picked-up item vanishes
    @SubscribeEvent
    public static void onPickup(ItemEntityPickupEvent.Pre event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        if (!(player.level() instanceof ServerLevel level)) return;
        if (luckOf(player) > -500 || level.getRandom().nextFloat() >= 0.1f) return;
        event.setCanPickup(TriState.FALSE);
        event.getItemEntity().getItem().setCount(0);
        event.getItemEntity().discard();
    }

    // Misfortune -250: villager trade worsens reputation
    @SubscribeEvent
    public static void onTrade(TradeWithVillagerEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(player.level() instanceof ServerLevel level)) return;
        if (luckOf(player) > -250) return;
        String pathway = BeyonderData.getPathway(player);
        if ("error".equals(pathway) || "sun".equals(pathway) || "black_emperor".equals(pathway)) return;
        if (!(event.getAbstractVillager() instanceof Villager villager)) return;
        villager.getGossips().add(player.getUUID(), GossipType.MAJOR_NEGATIVE, 25);
        if (level.getRandom().nextFloat() < 0.35f) villager.hurt(ModDamageTypes.source(level, ModDamageTypes.UNLUCK, player), 4f);
    }

    private static void tickTimers(LivingEntity entity, long now) {
        UUID id = entity.getUUID();
        Long stun = stunnedUntil.get(id);
        if (stun != null) {
            if (now >= stun) stunnedUntil.remove(id);
            else {
                Vec3 move = entity.getDeltaMovement();
                entity.setDeltaMovement(0, Math.min(0, move.y), 0);
                entity.hurtMarked = true;
            }
        }
        Long sink = sinkUntil.get(id);
        if (sink != null) {
            if (now >= sink) sinkUntil.remove(id);
            else {
                Vec3 move = entity.getDeltaMovement();
                entity.setDeltaMovement(move.x * 0.15, -0.45, move.z * 0.15);
                entity.hurtMarked = true;
            }
        }
        Long speed = speedUntil.get(id);
        if (speed != null && now >= speed) {
            speedUntil.remove(id);
            setSpeed(entity, 0);
        }
        Long last = lastCombat.get(id);
        if (last != null && now - last > COMBAT) {
            lastCombat.remove(id);
            opponent.remove(id);
            bandCap.remove(id);
            healed.remove(id);
            luckyLeft.remove(id);
            luckyMult.remove(id);
        }
    }

    // Regen and cap
    private static void tickRegen(LivingEntity entity, LuckComponent component, ServerLevel level, int sequence, long now, boolean wof) {
        Regen regen = regenFor(sequence);
        if (regen == null) return;
        if (component.getNextGain() <= 0) component.setNextGain(now + regen.gainTicks());
        else if (now >= component.getNextGain()) {
            component.setNextGain(now + regen.gainTicks());
            if (!PassiveLuckAbility.luckOff(entity) && now >= component.getRegenPausedUntil() && level.getRandom().nextFloat() < GlobalLuckAbility.gainChance(entity, regen.gainChance())) {
                int amount = wof ? GlobalLuckAbility.personalAmount(entity, regen.gain(), true) : GlobalLuckAbility.passiveGain(level, entity);
                int gain = SoothsayerMythic.gain(entity, amount);
                int cap = wof ? capForSequence(sequence) + FateAbility.extraCap(entity) : GlobalLuckAbility.cap(entity);
                AbilityUtil.setTargetLuck(entity, entity, Math.min(cap, component.getLuck() + gain));
            }
        }
        float lossChance = GlobalLuckAbility.lossChance(entity, regen.lossChance());
        int lossTicks = regen.lossTicks();
        if (lossTicks <= 0) {
            if (lossChance <= 0f) return;
            lossTicks = 100;
        }
        if (component.getNextLoss() <= 0) component.setNextLoss(now + lossTicks);
        else if (now >= component.getNextLoss()) {
            component.setNextLoss(now + lossTicks);
            int loss = wof ? GlobalLuckAbility.personalAmount(entity, regen.loss(), false) : GlobalLuckAbility.passiveLoss(level, entity);
            if (level.getRandom().nextFloat() < lossChance) AbilityUtil.addTargetLuck(entity, entity, -loss);
        }
    }

    // Fortune
    private static void tickFortune(ServerPlayer player, LuckComponent component, ServerLevel level, int sequence, long now) {
        int choice = PassiveLuckAbility.fortuneChoice(player);
        if (choice == PassiveLuckAbility.FORTUNE_AUTO && (sequence < 3 || sequence > 7)) return;
        if (component.getNextFortune() <= 0) {
            component.setNextFortune(now + DAY);
            return;
        }
        if (now < component.getNextFortune()) return;
        if (now < component.getRegenPausedUntil()) {
            component.setNextFortune(component.getRegenPausedUntil());
            return;
        }
        component.setNextFortune(now + DAY);
        if (choice == PassiveLuckAbility.FORTUNE_OFF || PassiveLuckAbility.luckOff(player)) return;
        if (choice >= 3 && choice <= 7 && choice < sequence) return;
        if (level.getRandom().nextFloat() >= 0.5f) return;
        int tier = choice == PassiveLuckAbility.FORTUNE_AUTO ? rollTier(sequence, level) : rollTier(choice, level);
        if (tier < 0) return;
        int cost = fortuneCost(tier);
        int minimum = fortuneMinimum(tier);
        if (cost < 0 || component.getLuck() < minimum) return;
        AbilityUtil.addTargetLuck(player, player, -cost);
        grantFortune(player, level, tier, now);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.passive_luck.fortune", tier).withColor(LUCK_COLOR));
        dust(level, player, LUCK_DUST);
    }

    // Dodge stock
    private static void tickDodgeStock(ServerPlayer player, LuckComponent component, ServerLevel level, int sequence, long now) {
        component.purgeDodges(now);
        if (component.getNextDodge() <= 0) {
            component.setNextDodge(now + HALF_HOUR);
            return;
        }
        if (now < component.getNextDodge()) return;
        component.setNextDodge(now + HALF_HOUR);
        for (int attempt = 0; attempt < 8; attempt++) {
            int roll = level.getRandom().nextInt(100);
            int delta = roll < 40 ? 2 : roll < 65 ? 1 : roll < 90 ? 0 : -1;
            int percent = delta == 2 ? 10 : delta == 1 ? 20 : delta == 0 ? 40 : 70;
            int stockSeq = sequence + delta;
            if (stockSeq < 0 || stockSeq > 9) continue;
            StockSpec spec = stockSpec(stockSeq);
            if (spec == null) continue;
            if (spec.max() > 0 && component.countDodges(stockSeq) >= spec.max()) return;
            int luck = component.getLuck();
            if (luck <= 0) return;
            AbilityUtil.addTargetLuck(player, player, -Math.max(1, luck * percent / 100));
            boolean nullify = stockSeq <= 1 || level.getRandom().nextBoolean();
            LuckComponent.DodgeStock stock = new LuckComponent.DodgeStock();
            stock.sequence = stockSeq;
            stock.nullify = nullify;
            stock.reducePercent = spec.percent();
            stock.hitsLeft = nullify ? spec.nullifyHits() : spec.reduceHits();
            int hours = nullify ? spec.nullifyHours() : spec.reduceHours();
            stock.expiresAt = hours <= 0 ? 0 : now + hours * HOUR;
            stock.useCost = spec.cost();
            component.addDodge(stock);
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.passive_luck.stock", stockSeq).withColor(LUCK_COLOR));
            return;
        }
    }

    // Combat luck: speed
    private static void tickSpeed(LivingEntity entity, long now) {
        if (speedUntil.containsKey(entity.getUUID())) return;
        int band = combatBand(entity, now);
        double bonus = speedBonus(band);
        if (bonus <= 0) return;
        setSpeed(entity, bonus);
        speedUntil.put(entity.getUUID(), now + speedTicks(band));
    }

    // Combat luck: heal
    private static void tickHeal(LivingEntity entity, ServerLevel level, long now) {
        UUID id = entity.getUUID();
        if (healed.contains(id)) return;
        Long last = lastCombat.get(id);
        if (last == null || now - last > COMBAT) return;
        int band = combatBand(entity, now);
        float percent = healPercent(band);
        if (percent <= 0f) return;
        boolean lowHp = entity.getHealth() < entity.getMaxHealth() * 0.2f;
        float maxSpirit = 0f;
        boolean lowSpirit = false;
        if (entity instanceof Player player) {
            maxSpirit = BeyonderData.getMaxSpirituality(player);
            lowSpirit = maxSpirit > 0f && BeyonderData.getSpirituality(player) < maxSpirit * 0.2f;
        }
        if (!lowHp && !lowSpirit) return;
        entity.setHealth(entity.getHealth() + entity.getMaxHealth() * percent);
        if (entity instanceof Player player && maxSpirit > 0f) {
            BeyonderData.setSpirituality(player, Math.min(maxSpirit, BeyonderData.getSpirituality(player) + maxSpirit * percent));
        }
        healed.add(id);
        int lowered = switch (band) {
            case 4000 -> 1000;
            case 1000 -> 500;
            case 500 -> 250;
            default -> 0;
        };
        if (lowered > 0) {
            bandCap.put(id, lowered);
            int lowerBand = band(lowered);
            Integer left = luckyLeft.get(id);
            int capHits = hitCount(lowerBand);
            if (left != null && left > capHits) luckyLeft.put(id, capHits);
            luckyMult.put(id, hitMult(lowerBand));
        }
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.passive_luck.heal").withColor(LUCK_COLOR));
        dust(level, entity, LUCK_DUST);
    }

    // Combat luck: half a heart removes a harmful effect
    private static void tickCleanse(LivingEntity entity, ServerLevel level, long now) {
        if (PassiveLuckAbility.luckOff(entity)) return;
        if (combatBand(entity, now) < 250) return;
        if (!ready(lastCleanse, entity.getUUID(), now, 300)) return;
        Holder<MobEffect> harmful = null;
        for (MobEffectInstance effect : entity.getActiveEffects()) {
            if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                harmful = effect.getEffect();
                break;
            }
        }
        if (harmful == null) return;
        entity.removeEffect(harmful);
        hurt(entity, level, 1f);
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.passive_luck.effect_remove").withColor(LUCK_COLOR));
    }

    // Misfortune -75: a jump can cause fall damage from two blocks
    private static void tickJump(LivingEntity entity, ServerLevel level, int luck) {
        boolean grounded = entity.onGround();
        Boolean was = wasGrounded.put(entity.getUUID(), grounded);
        if (was == null || !was || grounded || entity.getDeltaMovement().y <= 0) return;
        float chance = luck <= -250 ? 0.5f : 0.25f;
        if (level.getRandom().nextFloat() >= chance) return;
        entity.fallDistance = Math.max(entity.fallDistance, 3f);
        doubleFall.add(entity.getUUID());
    }

    private static void tickHeldMisfortune(LivingEntity entity, ServerLevel level, int luck, long now) {
        UUID id = entity.getUUID();
        // Misfortune -4000: constant sanity drain
        if (luck <= -4000 && entity instanceof ServerPlayer player && entity.tickCount % 20 == 0) {
            SanityComponent sanity = player.getData(ModAttachments.SANITY_COMPONENT.get());
            sanity.setSanityAndSync(sanity.getSanity() - 0.01f, player);
        }
        // Trip
        if (canTrip(entity) && luck <= tripLine(entity) && ready(lastTrip, id, now, 400)) trip(entity, level);
        if (luck > -50) return;
        int interval = luck <= -1000 ? 200 : 400;
        int duration = luck <= -1000 ? 1000 : 400;
        int count = luck <= -1000 ? 5 : luck <= -500 ? 3 : luck <= -150 ? 2 : 1;
        // Misfortune on whoever hit WOF: debuffs
        if (ready(lastDebuff, id, now, interval)) {
            for (int i = 0; i < count; i++) applyRandomHarmfulEffect(entity, level, duration);
        }
        // Misfortune -150: one ability misfires
        if (luck <= -150 && !nextMisfire.contains(id) && ready(lastMisfireFlag, id, now, 500)) nextMisfire.add(id);
        // Misfortune -500: next ability sealed
        if (luck <= -500 && !sealNext.contains(id) && ready(lastSealFlag, id, now, 400)) sealNext.add(id);
        // Misfortune -1000: all abilities sealed
        if (luck <= -1000 && ready(lastFullSeal, id, now, 600)) {
            int ticks = luck <= -2000 ? 200 : 100;
            AbilityUtil.sealAllTargetAbilities(entity, entity, "luck", ticks);
        }
        int calamitySeq = luck <= -4000 ? 0 : luck <= -2000 ? 2 : luck <= -1000 ? 4 : luck <= -500 ? 6 : -1;
        // Misfortune on whoever hit WOF: calamity
        if (calamitySeq >= 0 && ready(lastFateCalamity, id, now, 600)) {
            spawnCalamity(level, entity, entity.position(), calamitySeq, null);
        }
    }

    private static void tickWorld(LivingEntity entity, ServerLevel level, int luck, long now) {
        int tick = entity.tickCount;
        // Misfortune -75: weaker stray hit
        if (luck <= -75 && tick % 200 == 0 && level.getRandom().nextFloat() < 0.1f) stray(entity, level, weakerSeq(entitySeq(entity), level));
        // Misfortune -250: stray hit of the same tier or one weaker
        if (luck <= -250 && tick % 300 == 40 && level.getRandom().nextFloat() < 0.2f) stray(entity, level, sameOrWeaker(entitySeq(entity), level));
        // Misfortune -500: stray hit up to one tier stronger
        if (luck <= -500 && tick % 300 == 80 && level.getRandom().nextFloat() < 0.2f) stray(entity, level, upToStronger(entitySeq(entity), level));
        // Misfortune -1000: stray hit stronger than own tier
        if (luck <= -1000 && tick % 400 == 120 && level.getRandom().nextFloat() < 0.25f) stray(entity, level, strongerSeq(entitySeq(entity), level));

        // Misfortune -75: boat breaks after boarding
        if (luck <= -75 && tick % 100 == 0 && entity.getVehicle() instanceof Boat boat && level.getRandom().nextFloat() < 0.25f) boat.discard();
        // Misfortune -75: mobs take the target from far away
        if (luck <= -75 && tick % 200 == 0) aggroMonsters(entity, level);
        // Misfortune -75: nearby furnace cooks slower
        if (luck <= -75 && canGrief(entity) && tick % 200 == 0) starveFurnace(entity, level);
        // Misfortune -75: gravel, sand, soul sand and leaves fall underfoot
        if (luck <= -75 && canGrief(entity) && tick % (luck <= -250 ? 40 : 100) == 0 && (luck <= -250 || level.getRandom().nextFloat() < 0.2f)) breakSoft(entity, level);
        // Misfortune -75: team allies are pushed away
        if (luck <= -75 && entity instanceof ServerPlayer player && tick % 200 == 0) pushAllies(player);

        // Misfortune -250: lightning in daylight
        if (luck <= -250 && tick % 600 == 0 && level.isDay() && level.canSeeSky(entity.blockPosition()) && level.getRandom().nextFloat() < 0.2f) lightning(entity, level);
        // Misfortune -250: 10-block pit, top sealed
        if (luck <= -250 && canGrief(entity) && tick % 900 == 0 && level.getRandom().nextFloat() < 0.15f) openHole(entity, level);
        // Misfortune -250: pulled to the bottom of water
        if (luck <= -250 && tick % 400 == 0 && level.getRandom().nextFloat() < 0.25f) trySink(entity, level, now);
        // Misfortune -250: passive mobs hit up close
        if (luck <= -250 && tick % 200 == 0) peacefulHit(entity, level);
        // Misfortune -250: torches and other light sources break
        if (luck <= -250 && canGrief(entity) && tick % 200 == 60) breakLight(entity, level);
        // Misfortune -250: location notice to non-allies
        if (luck <= -250 && tick % 600 == 200) notifyLocation(entity, level, luck <= -500 ? 0.4f : 0.2f);

        // Misfortune -500: hunting BeyonderNPC
        if (luck <= -500 && tick % 1200 == 0) spawnHunter(entity, level);
        // Misfortune -500: hostile mob spawn
        if (luck <= -500 && tick % 900 == 300) spawnBehind(entity, level);
        // Misfortune -75: forceSpiritVision
        if (tick % 600 == 0 && entity instanceof ServerPlayer player) trySpiritVision(player, level, luck);

        // Misfortune -1000: death, or -30% HP
        if (luck <= -1000 && tick % 600 == 0 && level.getRandom().nextFloat() < 0.3f) {
            boolean weak = !BeyonderData.isBeyonder(entity) || BeyonderData.getSequence(entity) > 2;
            if (weak) {
                entity.setHealth(0f);
                entity.die(ModDamageTypes.source(level, ModDamageTypes.UNLUCK));
            } else entity.setHealth(Math.max(1f, entity.getHealth() * 0.7f));
        }
        // Misfortune -1000: a share of misfortune is copied to team allies
        if (luck <= -1000 && entity instanceof ServerPlayer player && tick % 1200 == 200) spread(player, luck, level);
        // Misfortune -4000: gaze without a hit
        if (luck <= -4000 && tick % 600 == 400 && level.getRandom().nextFloat() < 0.15f) gaze(entity);
    }
    // Sequence fortune pickup thing
    private static void grantFortune(ServerPlayer player, ServerLevel level, int tier, long now) {
        grantRewards(level, player, tier);
        if (tier == 2) player.getData(ModAttachments.LUCK_COMPONENT.get()).setRegenPausedUntil(now + DAY);
    }

    public static final int GIFT_POUNDS = 0;
    public static final int GIFT_VALUABLES = 1;
    public static final int GIFT_CHARACTERISTIC = 2;
    public static final int GIFT_RECIPE = 3;
    public static final int GIFT_SUPPLEMENTARY = 4;
    public static final int GIFT_BEYONDER = 5;

    public static void grantGift(ServerLevel level, LivingEntity target, int tier) {
        grantRewards(level, target, tier);
    }

    public static void grantSelected(ServerLevel level, LivingEntity target, int kind, int sequence) {
        switch (kind) {
            case GIFT_POUNDS -> pounds(target, sequence);
            case GIFT_VALUABLES -> valuables(target, sequence);
            case GIFT_CHARACTERISTIC -> {
                BeyonderCharacteristicItem characteristic = BeyonderCharacteristicItemHandler.selectRandomCharacteristicOfSequence(level.getRandom(), sequence);
                if (characteristic != null) deliver(target, new ItemStack(characteristic));
            }
            case GIFT_RECIPE -> {
                PotionRecipeItem recipe = PotionRecipeItemHandler.selectRandomRecipeOfSequence(level.getRandom(), sequence);
                if (recipe != null) deliver(target, new ItemStack(recipe));
            }
            case GIFT_SUPPLEMENTARY -> deliver(target, supplementary(level, sequence));
            case GIFT_BEYONDER -> spawnBeyonder(level, target, sequence, false, null);
            default -> {
            }
        }
    }

    public static void grantChosen(ServerLevel level, LivingEntity target, int kind, int amount, String pathway, int sequence) {
        grantChosen(level, target, kind, amount, pathway, sequence, true);
    }

    public static void grantChosen(ServerLevel level, LivingEntity target, int kind, int amount, String pathway, int sequence, boolean limit) {
        if (target == null) return;
        int cap = kind == GIFT_BEYONDER ? 8 : kind == GIFT_POUNDS ? 64 : 16;
        int count = Math.max(1, Math.min(cap, amount));
        int floor = 0;
        if (limit) {
            floor = switch (kind) {
                case GIFT_BEYONDER, GIFT_CHARACTERISTIC, GIFT_RECIPE -> 3;
                case GIFT_SUPPLEMENTARY -> 1;
                default -> 0;
            };
        }
        int seq = Math.max(floor, Math.min(9, sequence));
        switch (kind) {
            case GIFT_POUNDS -> deliver(target, new ItemStack(ModItems.ONE_POUND.get(), count));
            case GIFT_VALUABLES -> {
                int tier = Math.max(5, Math.min(9, seq));
                for (int i = 0; i < count; i++) valuables(target, tier);
            }
            case GIFT_CHARACTERISTIC -> {
                List<BeyonderCharacteristicItem> characteristics = new ArrayList<>(BeyonderCharacteristicItemHandler.characteristicsOfSequence(seq));
                BeyonderCharacteristicItem chosen = knownPathway(pathway)
                        ? BeyonderCharacteristicItemHandler.selectCharacteristicOfPathwayAndSequence(pathway, seq) : null;
                if (chosen != null) {
                    characteristics.remove(chosen);
                    shuffle(characteristics, level.getRandom());
                    characteristics.add(0, chosen);
                } else shuffle(characteristics, level.getRandom());
                for (int i = 0; i < Math.min(count, characteristics.size()); i++) deliver(target, new ItemStack(characteristics.get(i)));
            }
            case GIFT_RECIPE -> {
                List<PotionRecipeItem> recipes = new ArrayList<>(PotionRecipeItemHandler.recipesOfSequence(seq));
                shuffle(recipes, level.getRandom());
                for (int i = 0; i < Math.min(count, recipes.size()); i++) deliver(target, new ItemStack(recipes.get(i)));
            }
            case GIFT_SUPPLEMENTARY -> {
                for (int i = 0; i < count; i++) deliver(target, supplementary(level, seq));
            }
            case GIFT_BEYONDER -> {
                if (!implementedPathway(pathway)) return;
                for (int i = 0; i < count; i++) {
                    BeyonderNPCEntity npc = new BeyonderNPCEntity(ModEntities.BEYONDER_NPC.get(), level, false, pathway, seq);
                    npc.setPos(target.getX() + 1.5 + i, target.getY(), target.getZ());
                    npc.setShouldDrop(true);
                    level.addFreshEntity(npc);
                }
            }
            default -> {
            }
        }
    }

    private static <T> void shuffle(List<T> list, RandomSource random) {
        for (int i = list.size() - 1; i > 0; i--) {
            int swap = random.nextInt(i + 1);
            T item = list.get(i);
            list.set(i, list.get(swap));
            list.set(swap, item);
        }
    }

    private static boolean knownPathway(String pathway) {
        return pathway != null && !pathway.isEmpty() && !pathway.equals("none") && !pathway.equals("placeholder")
                && BeyonderData.pathwayInfos.containsKey(pathway);
    }

    private static boolean implementedPathway(String pathway) {
        return BeyonderData.implementedPathways.contains(pathway);
    }

    private static void pounds(LivingEntity target, int sequence) {
        int count = switch (sequence) {
            case 9 -> 1;
            case 8 -> 2;
            case 7 -> 3;
            case 6 -> 4;
            case 5 -> 5;
            default -> 0;
        };
        if (count > 0) deliver(target, new ItemStack(ModItems.ONE_POUND.get(), count));
    }

    private static void valuables(LivingEntity target, int sequence) {
        switch (sequence) {
            case 9 -> {
                deliver(target, new ItemStack(Items.DIAMOND, 5));
                deliver(target, new ItemStack(Items.EMERALD, 5));
            }
            case 8 -> {
                deliver(target, new ItemStack(Items.DIAMOND_BLOCK));
                deliver(target, new ItemStack(Items.EMERALD_BLOCK));
            }
            case 7 -> deliver(target, new ItemStack(Items.GOLDEN_APPLE));
            case 6 -> deliver(target, new ItemStack(Items.WITHER_SKELETON_SKULL));
            case 5 -> deliver(target, new ItemStack(Items.ANCIENT_DEBRIS));
            default -> {
            }
        }
    }

    private static void grantRewards(ServerLevel level, LivingEntity target, int tier) {
        switch (tier) {
            case 9 -> {
                deliver(target, new ItemStack(ModItems.ONE_POUND.get(), 1));
                deliver(target, new ItemStack(Items.DIAMOND, 5));
                giveRoll(target, level, 9, true);
                deliver(target, new ItemStack(Items.EMERALD, 5));
                giveSupplementary(target, level, 9, 8);
            }
            case 8 -> {
                deliver(target, new ItemStack(ModItems.ONE_POUND.get(), 2));
                deliver(target, new ItemStack(Items.DIAMOND_BLOCK));
                giveRoll(target, level, 8, true);
                deliver(target, new ItemStack(Items.EMERALD_BLOCK));
                giveSupplementary(target, level, 8, 7);
            }
            case 7 -> {
                deliver(target, new ItemStack(ModItems.ONE_POUND.get(), 3));
                giveRoll(target, level, 7, true);
                deliver(target, new ItemStack(Items.GOLDEN_APPLE));
                giveSupplementary(target, level, 7, 6);
            }
            case 6 -> {
                deliver(target, new ItemStack(ModItems.ONE_POUND.get(), 4));
                giveRoll(target, level, 6, true);
                deliver(target, new ItemStack(Items.WITHER_SKELETON_SKULL));
                giveSupplementary(target, level, 6, 5);
            }
            case 5 -> {
                deliver(target, new ItemStack(ModItems.ONE_POUND.get(), 5));
                giveRoll(target, level, 5, true);
                deliver(target, new ItemStack(Items.ANCIENT_DEBRIS));
            }
            case 4 -> {
                giveRoll(target, level, 4, true);
                giveSupplementary(target, level, 4, 3);
            }
            case 3 -> {
                spawnBeyonder(level, target, 3, false, null);
                giveRoll(target, level, 3, false);
                giveSupplementary(target, level, 3, 2);
            }
            case 2 -> {
                spawnBeyonder(level, target, 2, false, null);
                giveRoll(target, level, 2, false);
            }
            default -> {
            }
        }
    }
    // I give up on commenting it
    private static void giveRoll(LivingEntity target, ServerLevel level, int sequence, boolean either) {
        if (!either || level.getRandom().nextBoolean()) {
            PotionRecipeItem recipe = PotionRecipeItemHandler.selectRandomRecipeOfSequence(level.getRandom(), sequence);
            if (recipe != null) {
                deliver(target, new ItemStack(recipe));
                return;
            }
        }
        BeyonderCharacteristicItem characteristic = BeyonderCharacteristicItemHandler.selectRandomCharacteristicOfSequence(level.getRandom(), sequence);
        if (characteristic != null) deliver(target, new ItemStack(characteristic));
        else {
            PotionRecipeItem recipe = PotionRecipeItemHandler.selectRandomRecipeOfSequence(level.getRandom(), sequence);
            if (recipe != null) deliver(target, new ItemStack(recipe));
        }
    }

    private static void giveSupplementary(LivingEntity target, ServerLevel level, int high, int low) {
        int first = level.getRandom().nextBoolean() ? high : low;
        int second = first == high ? low : high;
        ItemStack stack = supplementary(level, first);
        if (stack.isEmpty()) stack = supplementary(level, second);
        deliver(target, stack);
    }

    private static ItemStack supplementary(ServerLevel level, int sequence) {
        PotionRecipeItem recipe = PotionRecipeItemHandler.selectRandomRecipeOfSequence(level.getRandom(), sequence);
        if (recipe == null || recipe.getRecipe() == null) return ItemStack.EMPTY;
        List<ItemStack> extras = new ArrayList<>();
        for (ItemStack stack : recipe.getRecipe().supplementaryIngredients()) {
            if (!stack.isEmpty()) extras.add(stack);
        }
        if (extras.isEmpty()) return ItemStack.EMPTY;
        return extras.get(level.getRandom().nextInt(extras.size())).copy();
    }

    private static void deliver(LivingEntity target, ItemStack stack) {
        if (stack.isEmpty() || target == null) return;
        if (target instanceof ServerPlayer player) {
            player.getInventory().add(stack);
            if (!stack.isEmpty()) player.drop(stack, false);
            return;
        }
        target.spawnAtLocation(stack);
    }

    private static boolean combatDodge(LivingEntity victim, ServerLevel level) {
        if (CalamityAttractionAbility.guaranteesDodge(victim)) return true;
        if (!iswof(victim) || !dodgeActive(victim)) return false;
        float chance = dodgeChance(combatBand(victim, level.getGameTime()));
        return chance > 0f && level.getRandom().nextFloat() < chance;
    }

    private static boolean stockDodge(LivingIncomingDamageEvent event, LivingEntity victim, LivingEntity attacker, ServerLevel level) {
        if (!iswof(victim) || !dodgeActive(victim)) return false;
        float amount = event.getAmount();
        boolean sanity = sanityDamage(event.getSource());
        boolean big = amount > victim.getMaxHealth() * 0.1f;
        boolean lethal = amount >= victim.getHealth();
        if (!sanity && !big && !lethal) return false;
        LuckComponent component = victim.getData(ModAttachments.LUCK_COMPONENT.get());
        long now = level.getGameTime();
        component.purgeDodges(now);
        int attackerSeq = attackerSeq(attacker);
        int order = PassiveLuckAbility.dodgeOrder(victim);
        LuckComponent.DodgeStock best = null;
        for (LuckComponent.DodgeStock stock : component.getDodges()) {
            if (stock.hitsLeft <= 0) continue;
            if (stock.sequence - attackerSeq >= 3) continue;
            if (component.getLuck() < stock.useCost) continue;
            if (order == 2) {
                best = stock;
                break;
            }
            if (best == null) {
                best = stock;
                continue;
            }
            if (order == 1) {
                if (stock.sequence > best.sequence) best = stock;
            } else if (stock.sequence < best.sequence) {
                best = stock;
            }
        }
        if (best == null) return false;
        float reduce;
        if (best.sequence == 1 && attackerSeq == 0) reduce = 0.5f;
        else if (best.sequence - attackerSeq == 2) reduce = best.reducePercent / 100f * 0.5f;
        else if (best.nullify) reduce = 1f;
        else reduce = best.reducePercent / 100f;
        event.setAmount(reduce >= 1f ? 0f : scaled(amount, 1f - reduce));
        AbilityUtil.addTargetLuck(victim, victim, -best.useCost);
        best.hitsLeft--;
        component.purgeDodges(now);
        dust(level, victim, LUCK_DUST);
        AbilityUtil.sendActionBar(victim, Component.translatable("ability.lotmcraft.passive_luck.dodge").withColor(LUCK_COLOR));
        return event.getAmount() <= 0f;
    }

    private static float applyLuckyHits(LivingEntity attacker, float amount) {
        if (!iswof(attacker)) return amount;
        UUID id = attacker.getUUID();
        Integer left = luckyLeft.get(id);
        if (left != null && left > 0) {
            amount = scaled(amount, luckyMult.getOrDefault(id, 1f));
            if (left == 1) {
                luckyLeft.remove(id);
                luckyMult.remove(id);
            } else luckyLeft.put(id, left - 1);
        }
        if (stealReady.remove(id)) amount = scaled(amount, 1.5f);
        return amount;
    }

    private static void markCombat(LivingEntity attacker, LivingEntity victim, long now) {
        markOne(attacker, victim.getUUID(), now);
        markOne(victim, attacker.getUUID(), now);
    }

    private static void markOne(LivingEntity self, UUID other, long now) {
        UUID id = self.getUUID();
        Long last = lastCombat.get(id);
        boolean fresh = last == null || now - last > COMBAT;
        lastCombat.put(id, now);
        opponent.put(id, other);
        if (!fresh || !iswof(self)) return;
        bandCap.remove(id);
        healed.remove(id);
        int band = band(luckOf(self));
        if (band <= 0) return;
        luckyLeft.put(id, hitCount(band));
        luckyMult.put(id, hitMult(band));
    }

    private static void reflectCalamity(ServerLevel level, LivingEntity victim, LivingEntity attacker) {
        if (!cooled(lastReflect, victim.getUUID(), level.getGameTime(), 200)) return;
        int sequence = BeyonderData.getSequence(victim);
        int roll = level.getRandom().nextInt(100);
        int delta = roll < 50 ? 0 : roll < 90 ? -1 : -2;
        int disasterSeq = Math.max(0, sequence + delta);
        spawnCalamity(level, victim, attacker.position(), disasterSeq, null);
    }

    private static void spawnCalamity(ServerLevel level, LivingEntity owner, Vec3 pos, int sequence, LivingEntity caster) {
        Calamity calamity = switch (level.getRandom().nextInt(3)) {
            case 0 -> new Tornado();
            case 1 -> new Earthquake();
            default -> new Meteor();
        };
        boolean grief = owner instanceof Player player && BeyonderData.isGriefingEnabled(player);
        calamity.spawnCalamity(level, pos, CalamityAttractionAbility.damageFor(sequence, calamity), grief, caster);
    }

    private static void stray(LivingEntity entity, ServerLevel level, int moveSeq) {
        Ability ability = strayAbility(entity, level, moveSeq);
        if (ability == null) return;
        castNear(entity, level, ability, moveSeq);
    }

    private static Ability strayAbility(LivingEntity entity, ServerLevel level, int moveSeq) {
        List<Ability> pool = new ArrayList<>();
        for (Ability ability : LOTMCraft.abilityHandler.getAbilities()) {
            if (!ability.canBeUsedByNPC || ability instanceof ToggleAbility) continue;
            if (ability.getRequirements().containsValue(moveSeq)) pool.add(ability);
        }
        if (pool.isEmpty()) return null;

        Set<ResourceKey<DamageType>> weaknesses = weaknesses(entity, level);
        if (weaknesses.isEmpty()) return pool.get(level.getRandom().nextInt(pool.size()));

        Set<String> owners = new HashSet<>();
        for (ResourceKey<DamageType> type : weaknesses) owners.addAll(AuthorityResistanceManager.authorities(type));

        List<Ability> preferred = new ArrayList<>();
        for (Ability ability : pool) {
            if (matchesWeakness(ability, moveSeq, weaknesses, owners)) preferred.add(ability);
        }
        List<Ability> pick = preferred.isEmpty() ? pool : preferred;
        return pick.get(level.getRandom().nextInt(pick.size()));
    }

    private static Set<ResourceKey<DamageType>> weaknesses(LivingEntity entity, ServerLevel level) {
        if (!BeyonderData.isBeyonder(entity)) return Set.of();
        String path = BeyonderData.getPathway(entity);
        int sequence = BeyonderData.getSequence(entity);
        float worst = 1f;
        Set<ResourceKey<DamageType>> types = new HashSet<>();
        for (ResourceKey<DamageType> type : AuthorityResistanceManager.resistanceTypes(path)) {
            float value = AuthorityResistanceManager.getResistance(entity, ModDamageTypes.source(level, type), path, sequence);
            if (value <= 1f) continue;
            if (value > worst + 0.001f) {
                worst = value;
                types.clear();
                types.add(type);
            } else if (Math.abs(value - worst) <= 0.001f) {
                types.add(type);
            }
        }
        return types;
    }

    private static boolean matchesWeakness(Ability ability, int moveSeq, Set<ResourceKey<DamageType>> weaknesses, Set<String> owners) {
        for (String flag : ability.getInteractionFlags()) {
            for (ResourceKey<DamageType> type : weaknesses) {
                if (flagMatches(flag, type.location().getPath())) return true;
            }
        }
        for (Map.Entry<String, Integer> entry : ability.getRequirements().entrySet()) {
            if (entry.getValue() == moveSeq && owners.contains(entry.getKey())) return true;
        }
        return false;
    }

    private static boolean flagMatches(String flag, String type) {
        if (flag.equals(type) || flag.startsWith(type + "_")) return true;
        return switch (type) {
            case "fire", "soul_fire", "black_flame" -> flag.equals("burning") || flag.equals("soul_burn");
            case "plague" -> flag.equals("disease") || flag.equals("poison");
            default -> false;
        };
    }

    private static void castNear(LivingEntity target, ServerLevel level, Ability ability, int moveSeq) {
        String pathway = null;
        for (Map.Entry<String, Integer> entry : ability.getRequirements().entrySet()) {
            if (entry.getValue() == moveSeq) {
                pathway = entry.getKey();
                break;
            }
        }
        if (pathway == null) return;

        double angle = level.getRandom().nextDouble() * Math.PI * 2;
        double distance = 4 + level.getRandom().nextDouble() * 2;
        BeyonderNPCEntity caster = new BeyonderNPCEntity(ModEntities.BEYONDER_NPC.get(), level, true, pathway, moveSeq);
        caster.setPos(target.getX() + Math.cos(angle) * distance, target.getY(), target.getZ() + Math.sin(angle) * distance);
        caster.setShouldDrop(false);
        level.addFreshEntity(caster);
        caster.setTarget(target);
        caster.lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
        try {
            ability.useAbility(level, caster, false, false, false, false);
        } finally {
            caster.discard();
        }
    }

    private static void trip(LivingEntity entity, ServerLevel level) {
        stun(entity, 40);
        hurt(entity, level, 1f);
        AbilityUtil.addTargetLuck(entity, entity, 10);
        dust(level, entity, UNLUCK_DUST);
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.passive_luck.tripped").withColor(UNLUCK_COLOR));
        level.playSound(null, entity.blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 0.7f, 0.8f);
    }

    private static void gaze(LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            SanityComponent sanity = player.getData(ModAttachments.SANITY_COMPONENT.get());
            sanity.setSanityAndSync(sanity.getSanity() * 0.2f, player);
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.passive_luck.gaze").withColor(UNLUCK_COLOR));
        }
        entity.setHealth(Math.max(1f, entity.getHealth() * 0.2f));
    }

    private static void backfire(LivingEntity user, ServerLevel level) {
        LivingEntity hit = user;
        if (user instanceof ServerPlayer player) {
            List<ServerPlayer> targets = allies(player);
            targets.add(player);
            hit = targets.get(level.getRandom().nextInt(targets.size()));
        }
        hurt(hit, level, 6f);
        AbilityUtil.sendActionBar(user, Component.translatable("ability.lotmcraft.passive_luck.backfire").withColor(UNLUCK_COLOR));
    }

    private static void spread(ServerPlayer player, int luck, ServerLevel level) {
        int share = luck / 4;
        if (share == 0) share = -1;
        for (ServerPlayer ally : allies(player)) {
            AbilityUtil.addTargetLuck(player, ally, share);
            boolean weak = !BeyonderData.isBeyonder(ally) || BeyonderData.getSequence(ally) > 4;
            if (weak && level.getRandom().nextBoolean()) {
                ally.setHealth(0f);
                ally.die(ModDamageTypes.source(level, ModDamageTypes.UNLUCK));
            }
        }
    }

    private static void stun(LivingEntity entity, int ticks) {
        stunnedUntil.put(entity.getUUID(), entity.level().getGameTime() + ticks);
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 5, false, false, true));
    }

    private static void hurt(LivingEntity entity, ServerLevel level, float amount) {
        if (!handling.add(entity.getUUID())) return;
        try {
            entity.hurt(ModDamageTypes.source(level, ModDamageTypes.UNLUCK), amount);
        } finally {
            handling.remove(entity.getUUID());
        }
    }

    private static void payAndCancel(AbilityUseEvent event, ServerLevel level) {
        LivingEntity user = event.getEntity();
        Ability ability = event.getAbility();
        int sequence = AbilityUtil.getSeqWithArt(user, ability);
        float cost = ability.getInflatedSpiritualityCost(user, level, sequence) * RequiemAbility.consumption(user);
        BeyonderData.reduceSpirituality(user, cost);
        AbilityCooldownComponent cooldown = user.getData(ModAttachments.COOLDOWN_COMPONENT.get());
        cooldown.setCooldown(ability.getId(), ability.getCooldown(sequence));
        AbilityCooldownComponent.syncToClient(user);
        event.setCanceled(true);
    }

    private static boolean opponentMisfire(LivingEntity user, ServerLevel level, long now) {
        UUID otherId = opponent.get(user.getUUID());
        Long last = lastCombat.get(user.getUUID());
        if (otherId == null || last == null || now - last > COMBAT) return false;
        if (!(level.getEntity(otherId) instanceof LivingEntity other) || !iswof(other)) return false;
        float chance = misfireChance(combatBand(other, now));
        return chance > 0f && level.getRandom().nextFloat() < chance;
    }

    private static void spawnBeyonder(ServerLevel level, LivingEntity near, int sequence, boolean hostile, LivingEntity target) {
        BeyonderNPCEntity npc = new BeyonderNPCEntity(ModEntities.BEYONDER_NPC.get(), level, hostile, randomPathway(level), Math.max(2, Math.min(9, sequence)));
        npc.setPos(near.getX() + 1.5, near.getY(), near.getZ());
        npc.setShouldDrop(!hostile);
        level.addFreshEntity(npc);
        npc.setTarget(target);
    }

    private static void spawnHunter(LivingEntity entity, ServerLevel level) {
        int sequence = entitySeq(entity);
        if (level.getRandom().nextBoolean() && sequence > 0) sequence--;
        spawnBeyonder(level, entity, sequence, true, entity);
    }

    private static void spawnBehind(LivingEntity entity, ServerLevel level) {
        Mob mob = EntityType.ZOMBIE.create(level);
        if (mob == null) return;
        Vec3 look = entity.getLookAngle();
        mob.moveTo(entity.getX() - look.x * 2, entity.getY(), entity.getZ() - look.z * 2, entity.getYRot(), 0);
        mob.setTarget(entity);
        level.addFreshEntity(mob);
    }

    private static void lightning(LivingEntity entity, ServerLevel level) {
        StrongLightningEntity bolt = new StrongLightningEntity(level, entity, entity.position(), 50, 6, 26, canGrief(entity), 1, 200, 0xe0ac00);
        level.addFreshEntity(bolt);
    }

    private static void openHole(LivingEntity entity, ServerLevel level) {
        BlockPos feet = entity.blockPosition();
        int solid = 0;
        for (int i = 1; i <= 10; i++) {
            BlockPos pos = feet.below(i);
            BlockState state = level.getBlockState(pos);
            if (state.getDestroySpeed(level, pos) < 0) return;
            if (!state.isAir() && !state.canBeReplaced()) solid++;
        }
        if (solid < 6) return;
        for (int i = 1; i <= 10; i++) level.destroyBlock(feet.below(i), false, entity);
        entity.teleportTo(feet.getX() + 0.5, feet.getY() - 9, feet.getZ() + 0.5);
        level.setBlockAndUpdate(feet, Blocks.STONE.defaultBlockState());
    }

    private static void trySink(LivingEntity entity, ServerLevel level, long now) {
        if (BeyonderData.isBeyonder(entity) && "tyrant".equals(BeyonderData.getPathway(entity)) && BeyonderData.getSequence(entity) <= 4) return;
        if (sinkUntil.containsKey(entity.getUUID())) return;
        if (!nearWater(entity, level)) return;
        BlockPos pos = entity.blockPosition();
        BlockPos floor = pos;
        for (int i = 1; i <= 16; i++) {
            BlockPos below = pos.below(i);
            BlockState state = level.getBlockState(below);
            if (!state.is(Blocks.WATER) && !state.isAir()) {
                floor = below.above();
                break;
            }
        }
        entity.teleportTo(floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5);
        sinkUntil.put(entity.getUUID(), now + 200);
    }

    private static boolean nearWater(LivingEntity entity, ServerLevel level) {
        if (entity.isInWater() || level.getBlockState(entity.blockPosition()).is(Blocks.WATER)) return true;
        BlockPos pos = entity.blockPosition();
        for (BlockPos check : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 1, 2))) {
            if (level.getBlockState(check).is(Blocks.WATER)) return true;
        }
        return false;
    }

    private static void aggroMonsters(LivingEntity entity, ServerLevel level) {
        int marked = 0;
        for (Monster monster : level.getEntitiesOfClass(Monster.class, entity.getBoundingBox().inflate(40))) {
            if (marked >= 4) return;
            if (monster.getTarget() == entity) continue;
            if (level.getRandom().nextFloat() < 0.3f) {
                monster.setTarget(entity);
                marked++;
            }
        }
    }

    private static void peacefulHit(LivingEntity entity, ServerLevel level) {
        for (Animal animal : level.getEntitiesOfClass(Animal.class, entity.getBoundingBox().inflate(2))) {
            if (animal instanceof TamableAnimal tamable && tamable.isTame()) continue;
            entity.hurt(level.damageSources().mobAttack(animal), 2f);
            return;
        }
    }

    private static void starveFurnace(LivingEntity entity, ServerLevel level) {
        BlockPos center = entity.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, -2, -4), center.offset(4, 2, 4))) {
            if (level.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace && !furnace.getItem(1).isEmpty()) {
                furnace.getItem(1).shrink(1);
                furnace.setChanged();
                return;
            }
        }
    }

    private static void breakSoft(LivingEntity entity, ServerLevel level) {
        BlockPos pos = entity.blockPosition().below();
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.GRAVEL) || state.is(Blocks.SAND) || state.is(Blocks.RED_SAND) || state.is(Blocks.SOUL_SAND) || state.is(BlockTags.LEAVES)) {
            level.destroyBlock(pos, false, entity);
        }
    }

    private static void breakLight(LivingEntity entity, ServerLevel level) {
        BlockPos center = entity.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, -2, -4), center.offset(4, 3, 4))) {
            BlockState state = level.getBlockState(pos);
            if (state.getDestroySpeed(level, pos) < 0) continue;
            boolean light = state.getBlock() instanceof TorchBlock
                    || state.getBlock() instanceof LanternBlock
                    || state.getBlock() instanceof CandleBlock
                    || state.is(Blocks.GLOWSTONE)
                    || state.is(Blocks.SEA_LANTERN)
                    || state.is(Blocks.SHROOMLIGHT)
                    || state.is(Blocks.END_ROD)
                    || state.is(Blocks.REDSTONE_LAMP)
                    || state.is(Blocks.JACK_O_LANTERN);
            if (light) {
                level.destroyBlock(pos, false, entity);
                return;
            }
        }
    }

    private static void pushAllies(ServerPlayer player) {
        for (ServerPlayer other : allies(player)) {
            if (other.distanceTo(player) > 8f) continue;
            Vec3 away = other.position().subtract(player.position());
            if (away.lengthSqr() < 0.01) continue;
            other.setDeltaMovement(away.normalize().scale(0.8).add(0, 0.25, 0));
            other.hurtMarked = true;
        }
    }

    private static void notifyLocation(LivingEntity entity, ServerLevel level, float chance) {
        if (!(entity instanceof ServerPlayer player) || level.getRandom().nextFloat() >= chance) return;
        for (ServerPlayer other : level.players()) {
            if (other == player || other.distanceTo(player) > 200f || related(player, other)) continue;
            other.sendSystemMessage(Component.translatable("ability.lotmcraft.passive_luck.located", player.getName().getString(), player.getBlockX(), player.getBlockY(), player.getBlockZ()).withColor(UNLUCK_COLOR));
        }
    }

    private static void trySpiritVision(ServerPlayer player, ServerLevel level, int luck) {
        if (luck > -75) return;
        float chance = luck <= -500 ? 0.25f : luck <= -250 ? 0.12f : 0.04f;
        if (level.getRandom().nextFloat() >= chance) return;
        if (!spiritPressure(player, level)) return;
        ConcealmentAuthorityAbility.forceSpiritVision(player);
    }

    private static boolean spiritPressure(ServerPlayer player, ServerLevel level) {
        String path = level.dimension().location().getPath();
        if (path.contains("spirit") || path.contains("corrupt")) return true;
        AABB box = player.getBoundingBox().inflate(24);
        for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (other == player) continue;
            if (other.hasEffect(ModEffects.CORRODED)) return true;
            if (BeyonderData.isBeyonder(other)) {
                int sequence = BeyonderData.getSequence(other);
                if (sequence >= 0 && sequence <= 4) return true;
            }
        }
        return false;
    }

    private static void applyRandomHarmfulEffect(LivingEntity entity, ServerLevel level, int duration) {
        Holder<MobEffect> effect = HARMFUL.get(level.getRandom().nextInt(HARMFUL.size()));
        entity.addEffect(new MobEffectInstance(effect, duration, 0, false, true, true));
        dust(level, entity, UNLUCK_DUST);
    }

    // I have no idea what is happening it keeps overflowing
    private static float scaled(float amount, float multiplier) {
        float scaled = amount * multiplier;
        if (scaled > 0f && scaled < Float.MAX_VALUE) return scaled;
        return amount;
    }

    // Misfortune: incoming damage.
    private static float incomingMultiplier(LivingEntity victim, ServerLevel level) {
        int luck = luckOf(victim);
        long now = level.getGameTime();
        boolean forced = now < doubleUntil.getOrDefault(victim.getUUID(), 0L);
        if (luck <= -4000) {
            if (!forced) {
                doubleUntil.put(victim.getUUID(), now + 6000);
                forced = true;
            }
            return forced ? 3f : 1.5f;
        }
        if (forced) return 2f;
        if (luck <= -1000 && level.getRandom().nextFloat() < 0.4f) return 2f;
        if (luck <= -500 && level.getRandom().nextFloat() < 0.25f) return 2f;
        if (luck <= -250 && level.getRandom().nextFloat() < 0.15f) return 1.5f;
        if (luck <= -75 && level.getRandom().nextFloat() < 0.1f) return 1.5f;
        return 1f;
    }

    private static boolean cooled(Map<UUID, Long> times, UUID id, long now, long interval) {
        Long last = times.get(id);
        if (last != null && now - last < interval) return false;
        times.put(id, now);
        return true;
    }

    private static boolean ready(Map<UUID, Long> times, UUID id, long now, int interval) {
        Long last = times.get(id);
        if (last == null) {
            times.put(id, now);
            return false;
        }
        if (now - last < interval) return false;
        times.put(id, now);
        return true;
    }

    private static int rollTier(int sequence, ServerLevel level) {
        int[] tiers;
        int[] weights;
        switch (sequence) {
            case 7 -> { tiers = new int[]{9, 8, 7, 6}; weights = new int[]{50, 25, 15, 10}; }
            case 6 -> { tiers = new int[]{8, 7, 6, 5}; weights = new int[]{50, 25, 15, 10}; }
            case 5 -> { tiers = new int[]{7, 6, 5, 4}; weights = new int[]{50, 25, 15, 10}; }
            case 4 -> { tiers = new int[]{6, 5, 4, 3}; weights = new int[]{40, 35, 20, 5}; }
            case 3 -> { tiers = new int[]{5, 4, 3, 2}; weights = new int[]{70, 24, 5, 1}; }
            default -> { return -1; }
        }
        int roll = level.getRandom().nextInt(100);
        int acc = 0;
        for (int i = 0; i < tiers.length; i++) {
            acc += weights[i];
            if (roll < acc) return tiers[i];
        }
        return tiers[tiers.length - 1];
    }

    private static int fortuneCost(int tier) {
        return switch (tier) {
            case 9 -> 10;
            case 8 -> 20;
            case 7 -> 40;
            case 6 -> 100;
            case 5 -> 125;
            case 4 -> 475;
            case 3 -> 850;
            case 2 -> 1450;
            default -> -1;
        };
    }

    private static int fortuneMinimum(int tier) {
        return switch (tier) {
            case 9 -> 30;
            case 8 -> 50;
            case 7 -> 70;
            case 6 -> 100;
            case 5 -> 150;
            case 4 -> 500;
            case 3 -> 900;
            case 2 -> 1500;
            default -> Integer.MAX_VALUE;
        };
    }

    private static Regen regenFor(int sequence) {
        return switch (sequence) {
            case 7 -> new Regen(600, 0.70f, 5, 300, 0.30f, 5);
            case 6 -> new Regen(600, 0.70f, 10, 200, 0.30f, 20);
            case 5 -> new Regen(500, 0.70f, 25, 200, 0.30f, 10);
            case 4 -> new Regen(300, 0.85f, 50, 200, 0.15f, 10);
            case 3 -> new Regen(300, 0.85f, 75, 100, 0.15f, 5);
            case 2 -> new Regen(200, 0.90f, 150, 100, 0.10f, 5);
            case 1 -> new Regen(100, 0.95f, 300, 100, 0.05f, 5);
            case 0 -> new Regen(100, 1f, 1000, 0, 0f, 0);
            default -> null;
        };
    }

    private static StockSpec stockSpec(int sequence) {
        return switch (sequence) {
            case 9 -> new StockSpec(30, 2, 1, 1, 1, 20, 0);
            case 8 -> new StockSpec(30, 2, 3, 1, 2, 25, 0);
            case 7 -> new StockSpec(40, 3, 5, 2, 3, 40, 0);
            case 6 -> new StockSpec(45, 3, 5, 2, 3, 80, 0);
            case 5 -> new StockSpec(50, 3, 6, 2, 2, 150, 0);
            case 4 -> new StockSpec(75, 5, 15, 5, 2, 350, 0);
            case 3 -> new StockSpec(80, 6, 15, 5, 2, 500, 0);
            case 2 -> new StockSpec(95, 10, 0, 5, 2, 1250, 15);
            case 1 -> new StockSpec(100, 15, 0, 15, 0, 2000, 10);
            case 0 -> new StockSpec(100, 25, 0, 25, 0, 4000, 5);
            default -> null;
        };
    }

    private static int band(int luck) {
        if (luck <= 0) return 0;
        if (luck <= 75) return 75;
        if (luck <= 250) return 250;
        if (luck <= 500) return 500;
        if (luck <= 1000) return 1000;
        return 4000;
    }

    private static int combatBand(LivingEntity entity, long now) {
        if (!iswof(entity)) return 0;
        int luck = luckOf(entity);
        if (luck <= 0) return 0;
        Long last = lastCombat.get(entity.getUUID());
        if (last != null && now - last <= COMBAT) {
            Integer cap = bandCap.get(entity.getUUID());
            if (cap != null) luck = Math.min(luck, cap);
        }
        return band(luck);
    }

    private static int hitCount(int band) {
        return switch (band) {
            case 75 -> 1;
            case 250 -> 2;
            case 500 -> 4;
            case 1000 -> 10;
            case 4000 -> 20;
            default -> 0;
        };
    }

    private static float hitMult(int band) {
        return band == 75 ? 1.5f : band > 0 ? 2f : 1f;
    }

    private static float dodgeChance(int band) {
        return switch (band) {
            case 75 -> 0.10f;
            case 250 -> 0.20f;
            case 500 -> 0.35f;
            case 1000 -> 0.45f;
            case 4000 -> 0.50f;
            default -> 0f;
        };
    }

    private static float misfireChance(int band) {
        return switch (band) {
            case 75 -> 0.05f;
            case 250 -> 0.10f;
            case 500 -> 0.20f;
            case 1000 -> 0.30f;
            case 4000 -> 0.40f;
            default -> 0f;
        };
    }

    private static float healPercent(int band) {
        return switch (band) {
            case 500 -> 0.30f;
            case 1000 -> 0.50f;
            case 4000 -> 1f;
            default -> 0f;
        };
    }

    private static double speedBonus(int band) {
        if (band == 250) return 0.5;
        if (band >= 500) return 1.0;
        return 0;
    }

    private static int speedTicks(int band) {
        return switch (band) {
            case 250, 500 -> 2400;
            case 1000 -> 4800;
            case 4000 -> 9600;
            default -> 0;
        };
    }

    private static int tripLine(LivingEntity entity) {
        int sequence = entitySeq(entity);
        return switch (sequence) {
            case 8 -> -50;
            case 7 -> -75;
            case 6 -> -150;
            case 5 -> -250;
            case 4 -> -500;
            case 3 -> -750;
            case 2 -> -1000;
            case 1 -> -1500;
            case 0 -> -4000;
            default -> -30;
        };
    }

    private static boolean canTrip(LivingEntity entity) {
        return !(BeyonderData.isBeyonder(entity) && BeyonderData.getSequence(entity) <= 2);
    }

    private static int weakerSeq(int sequence, ServerLevel level) {
        return Math.min(9, sequence + 1 + level.getRandom().nextInt(2));
    }

    private static int sameOrWeaker(int sequence, ServerLevel level) {
        return level.getRandom().nextBoolean() ? sequence : Math.min(9, sequence + 1);
    }

    private static int upToStronger(int sequence, ServerLevel level) {
        return level.getRandom().nextBoolean() ? sequence : Math.max(0, sequence - 1);
    }

    private static int strongerSeq(int sequence, ServerLevel level) {
        return Math.max(0, sequence - 1 - level.getRandom().nextInt(2));
    }

    public static int rateSequenceOf(LivingEntity entity) {
        if (iswof(entity)) return BeyonderData.getSequence(entity);
        return rateSequence(entity);
    }

    public static float passiveGainChance(int sequence) {
        Regen regen = regenFor(sequence);
        return regen == null ? 0f : regen.gainChance();
    }

    public static float passiveLossChance(int sequence) {
        Regen regen = regenFor(sequence);
        return regen == null ? 0f : regen.lossChance();
    }

    public static boolean sequenceRegen(LivingEntity entity) {
        return iswof(entity);
    }

    public static int sequenceGain(int sequence) {
        Regen regen = regenFor(sequence);
        return regen == null ? 0 : regen.gain();
    }

    public static int sequenceLoss(int sequence) {
        Regen regen = regenFor(sequence);
        return regen == null ? 0 : regen.loss();
    }

    public static int outsiderGain() {
        Regen regen = regenFor(7);
        return regen == null ? 0 : regen.gain();
    }

    public static int outsiderLoss() {
        Regen regen = regenFor(7);
        return regen == null ? 0 : regen.loss();
    }

    private static int rateSequence(LivingEntity entity) {
        if (!BeyonderData.isBeyonder(entity)) return 7;
        int sequence = BeyonderData.getSequence(entity);
        if (sequence < 0 || sequence > 7) return 7;
        return sequence;
    }

    private static int entitySeq(LivingEntity entity) {
        if (!BeyonderData.isBeyonder(entity)) return 9;
        int sequence = BeyonderData.getSequence(entity);
        return sequence >= 0 && sequence <= 9 ? sequence : 9;
    }

    private static int attackerSeq(LivingEntity attacker) {
        return attacker == null ? 9 : entitySeq(attacker);
    }

    private static boolean dodgeActive(LivingEntity entity) {
        if (!iswof(entity)) return false;
        if (BeyonderData.getSequence(entity) > 5) return true;
        return entity.getData(ModAttachments.LUCK_COMPONENT.get()).isDodgeEnabled();
    }

    private static boolean disastersActive(LivingEntity entity) {
        if (!iswof(entity)) return false;
        return entity.getData(ModAttachments.LUCK_COMPONENT.get()).isDisastersEnabled();
    }

    private static boolean iswof(LivingEntity entity) {
        if (!BeyonderData.isBeyonder(entity)) return false;
        if (!"wheel_of_fortune".equals(BeyonderData.getPathway(entity))) return false;
        int sequence = BeyonderData.getSequence(entity);
        return sequence >= 0 && sequence <= 7;
    }

    private static int luckOf(LivingEntity entity) {
        return entity.getData(ModAttachments.LUCK_COMPONENT.get()).getLuck();
    }

    private static boolean canGrief(LivingEntity entity) {
        return !(entity instanceof Player player) || BeyonderData.isGriefingEnabled(player);
    }

    private static boolean sanityDamage(DamageSource source) {
        return source.is(ModDamageTypes.MIND_BASED)
                || source.is(ModDamageTypes.LOOSING_CONTROL)
                || source.is(ModDamageTypes.AWE)
                || source.is(ModDamageTypes.HORROR)
                || source.is(ModDamageTypes.IMAGINATION)
                || source.is(ModDamageTypes.TRIAL_OF_MADNESS);
    }

    private static boolean related(ServerPlayer a, ServerPlayer b) {
        if (a == b) return false;
        if (a.getData(ModAttachments.ALLY_COMPONENT.get()).isAlly(b.getUUID())) return true;
        if (b.getData(ModAttachments.ALLY_COMPONENT.get()).isAlly(a.getUUID())) return true;
        TeamComponent ta = a.getData(ModAttachments.TEAM_COMPONENT.get());
        TeamComponent tb = b.getData(ModAttachments.TEAM_COMPONENT.get());
        String aId = a.getStringUUID();
        String bId = b.getStringUUID();
        if (ta.leaderUUID() != null && !ta.leaderUUID().isEmpty() && (ta.leaderUUID().equals(bId) || ta.leaderUUID().equals(tb.leaderUUID()))) return true;
        if (tb.leaderUUID() != null && tb.leaderUUID().equals(aId)) return true;
        return ta.hasMember(bId) || tb.hasMember(aId);
    }

    private static List<ServerPlayer> allies(ServerPlayer player) {
        List<ServerPlayer> list = new ArrayList<>();
        if (player.level().getServer() == null) return list;
        for (ServerPlayer other : player.level().getServer().getPlayerList().getPlayers()) {
            if (related(player, other)) list.add(other);
        }
        return list;
    }

    private static String randomPathway(ServerLevel level) {
        List<String> paths = BeyonderData.implementedPathways;
        if (paths.isEmpty()) return "wheel_of_fortune";
        return paths.get(level.getRandom().nextInt(paths.size()));
    }

    /** One second of the River of Fate: the misfortune bundle and the fortune gift, then luck rests on this second's pole. */
    public static void forceMisfortune(ServerLevel level, LivingEntity entity, String id) {
        if (entity == null || id == null) return;
        long now = level.getGameTime();
        switch (id) {
            case "trip" -> trip(entity, level);
            case "debuff" -> {
                for (int i = 0; i < 5; i++) applyRandomHarmfulEffect(entity, level, 1000);
            }
            case "misfire" -> nextMisfire.add(entity.getUUID());
            case "seal" -> sealNext.add(entity.getUUID());
            case "seal_all" -> AbilityUtil.sealAllTargetAbilities(entity, entity, "luck", 100);
            case "calamity" -> spawnCalamity(level, entity, entity.position(), 0, null);
            case "stray" -> stray(entity, level, strongerSeq(entitySeq(entity), level));
            case "lightning" -> lightning(entity, level);
            case "pit" -> {
                if (canGrief(entity)) openHole(entity, level);
            }
            case "sink" -> trySink(entity, level, now);
            case "hunter" -> spawnHunter(entity, level);
            case "death" -> {
                boolean weak = !BeyonderData.isBeyonder(entity) || BeyonderData.getSequence(entity) > 2;
                if (weak) {
                    entity.setHealth(0f);
                    entity.die(ModDamageTypes.source(level, ModDamageTypes.UNLUCK));
                } else entity.setHealth(Math.max(1f, entity.getHealth() * 0.7f));
            }
            case "gaze" -> gaze(entity);
            case "aggro" -> aggroMonsters(entity, level);
            default -> {
            }
        }
    }

    public static void riverSecond(ServerLevel level, LivingEntity entity, int low, int high) {
        int sequence = entitySeq(entity);
        for (int i = 0; i < 5; i++) applyRandomHarmfulEffect(entity, level, 1000);
        nextMisfire.add(entity.getUUID());
        sealNext.add(entity.getUUID());
        AbilityUtil.sealAllTargetAbilities(entity, entity, "luck", 100);
        int calamitySeq = low <= -4000 ? 0 : low <= -2000 ? 2 : low <= -1000 ? 4 : low <= -500 ? 6 : -1;
        if (calamitySeq >= 0) spawnCalamity(level, entity, entity.position(), calamitySeq, null);
        stray(entity, level, strongerSeq(sequence, level));
        spawnHunter(entity, level);
        if (level.getRandom().nextFloat() < 0.3f) {
            boolean weak = !BeyonderData.isBeyonder(entity) || BeyonderData.getSequence(entity) > 2;
            if (weak) {
                entity.setHealth(0f);
                entity.die(ModDamageTypes.source(level, ModDamageTypes.UNLUCK));
            } else entity.setHealth(Math.max(1f, entity.getHealth() * 0.7f));
        }
        if (entity.isDeadOrDying()) return;
        grantGift(level, entity, Math.min(9, Math.max(2, sequence)));
        boolean misfortune = (level.getGameTime() / 20) % 2 == 0;
        AbilityUtil.setTargetLuck(entity, entity, misfortune ? low : high);
    }

    private static void setSpeed(LivingEntity entity, double bonus) {
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        speed.removeModifier(SPEED_ID);
        if (bonus != 0) speed.addTransientModifier(new AttributeModifier(SPEED_ID, bonus, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void dust(ServerLevel level, LivingEntity entity, DustParticleOptions dust) {
        ParticleUtil.spawnParticles(level, dust, entity.position().add(0, entity.getEyeHeight() / 2, 0), 24, 0.4);
    }

}