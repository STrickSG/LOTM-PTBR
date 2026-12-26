package de.jakob.lotm.beyonders.abilities.darkness;

import de.jakob.lotm.item.custom.SpiritualityGemItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.InteractionHand;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.component.DataComponents;
import de.jakob.lotm.item.custom.DarknessSwordItem;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.FearResistanceAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.events.ConjuredWeaponHandler;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static de.jakob.lotm.beyonders.abilities.darkness.handlers.SwordOfDarknessTiming.*;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class SwordOfDarknessAbility extends Ability {
    private static final Set<UUID> STRIKING = new HashSet<>();

    private static final double SLASH_RADIUS = 3;
    private static final int AIM_RANGE = 60;

    private static SwordOfDarknessAbility instance;

    public SwordOfDarknessAbility(String id) {
        super(id, 8, "darkness");
        optimalDistance = 8.0f;
        autoClear = false;
        canBeShared = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(3, 5, 6, 8));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(9500f, 6750f, 3500f, 1750f));

        baseDamage = 56;
        instance = this;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!(entity instanceof Player player)) {
            fireSlash(serverLevel, entity);
            return;
        }
        Inventory inventory = player.getInventory();
        if (removeSwords(player)) return;
        ItemStack sword = new ItemStack(ModItems.SWORD_OF_DARKNESS.get());
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(DarknessSwordItem.SUMMONED, true);
        sword.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        int seq = AbilityUtil.getSeqWithArt(player, this);
        float damage = seq <= 0 ? 22 : seq == 1 ? 18 : 15;
        sword.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, damage - 1, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.6, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build());
        ConjuredWeaponHandler.bind(sword, player);
        if (player.getMainHandItem().isEmpty()) player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        else if (!inventory.add(sword)) player.drop(sword, false);
    }

    private static boolean hasSword(Player player) {
        if (player.containerMenu.getCarried().is(ModItems.SWORD_OF_DARKNESS.get())) return true;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(ModItems.SWORD_OF_DARKNESS.get())) return true;
        }
        return false;
    }

    private static boolean removeSwords(Player player) {
        boolean removed = false;
        if (player.containerMenu.getCarried().is(ModItems.SWORD_OF_DARKNESS.get())) {
            player.containerMenu.setCarried(ItemStack.EMPTY);
            removed = true;
        }
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(ModItems.SWORD_OF_DARKNESS.get())) {
                inventory.setItem(i, ItemStack.EMPTY);
                removed = true;
            }
        }
        return removed;
    }

    @Override
    protected boolean shouldConsumeSpirituality(LivingEntity entity) {
        if (entity instanceof Player player && hasSword(player)) return false;
        return super.shouldConsumeSpirituality(entity);
    }

    public static void slash(ServerPlayer player) {
        if (instance == null || !player.isAlive()) return;
        float cost = instance.spiritualityCost(AbilityUtil.getSeqWithArt(player, instance)) * 0.25f * BeyonderData.getSpiritualityCostMultiplier();
        if (!player.isCreative()) {
            if (BeyonderData.getSpirituality(player) + SpiritualityGemItem.offhandValue(player) < cost) {
                AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.sword_of_darkness_ability.not_enough_spirituality", "Not enough spirituality.").withColor(0xFFff124d));
                return;
            }
            cost -= SpiritualityGemItem.consumeFor(player, cost);
            BeyonderData.reduceSpirituality(player, cost);
        }
        instance.fireSlash(player.serverLevel(), player);
    }

    private void fireSlash(ServerLevel serverLevel, LivingEntity entity) {
        Level level = serverLevel;
        STRIKING.add(entity.getUUID());
        AbilityUtil.addPotionEffectToNearbyEntities(serverLevel, null, 25, entity.position(),
                new MobEffectInstance(MobEffects.BLINDNESS, 20, 0, false, false, false));

        Vec3 startLoc = entity.getEyePosition().add(entity.getLookAngle().scale(1.5));
        Vec3 targetLoc = AbilityUtil.getTargetLocation(entity, AIM_RANGE, 4);
        Vec3 dir = targetLoc.subtract(startLoc).normalize();
        Vec3 lateral = dir.cross(new Vec3(0, 1, 0));
        lateral = lateral.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : lateral.normalize();
        Vec3 slashUp = lateral.cross(dir).normalize();
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        double travel = slashRange(seq);
        double visualDistance = Mth.clamp(startLoc.distanceTo(targetLoc), 12, travel);
        Vec3 endLoc = startLoc.add(dir.scale(visualDistance));
        int ticks = (int) Math.ceil(travel / SLASH_SPEED);
        int visualTicks = (int) Math.ceil(visualDistance / SLASH_SPEED);

        EffectManager.playDirectionalEffect(EffectIds.DARKNESS_WORLD_CUT, startLoc.x, startLoc.y, startLoc.z,
                endLoc.x, endLoc.y, endLoc.z, visualTicks + 45, serverLevel);

        float damage = (seq <= 0 ? 140 : seq == 1 ? 101 : baseDamage) * multiplier(entity);
        AtomicInteger step = new AtomicInteger();
        Set<UUID> struck = new HashSet<>();

        ServerScheduler.scheduleForDuration(0, 1, ticks, () -> {
            int s = step.getAndIncrement();
            double from = s * SLASH_SPEED;
            double to = Math.min(travel, (s + 1) * SLASH_SPEED);
            Vec3 center = startLoc.add(dir.scale(to));

            boolean purified = InteractionHandler.isInteractionPossible(new Location(center, level), "purification", seq);
            float damageMult = purified ? 0.5f : 1f;

            for (double y = -SLASH_HALF_HEIGHT; y <= SLASH_HALF_HEIGHT; y += 2) {
                Vec3 point = center.add(slashUp.scale(y));
                for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, serverLevel, point, SLASH_RADIUS)) {
                    if (!struck.add(target.getUUID())) continue;
                    target.invulnerableTime = 0;
                    target.hurt(ModDamageTypes.source(level, ModDamageTypes.DARKNESS, entity), damage / 2 * damageMult);
                    target.invulnerableTime = 0;
                    target.hurt(ModDamageTypes.source(level, ModDamageTypes.HORROR, entity), damage / 2 * damageMult);
                }
            }

            if (seq <= 1) {
                AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), 20).forEach(e -> {
                    int actualDuration = 20;
                    e.addEffect(FearResistanceAbility.weaken(e, new MobEffectInstance(ModEffects.ASLEEP, actualDuration, 1, false, false, true)));
                    e.addEffect(FearResistanceAbility.weaken(e, new MobEffectInstance(MobEffects.DARKNESS, actualDuration, 5, false, false, false)));
                    e.addEffect(FearResistanceAbility.weaken(e, new MobEffectInstance(MobEffects.BLINDNESS, actualDuration, 4, false, false, false)));
                    var pos = e.position();
                    e.setDeltaMovement(Vec3.ZERO);
                    e.setOnGround(true);
                    e.hurtMarked = true;
                    e.teleportTo(pos.x, pos.y, pos.z);

                    Location eLoc = new Location(e.position(), serverLevel);
                    boolean hasMorale = InteractionHandler.isInteractionPossibleForEntity(eLoc, "morale_boost", seq, e);
                    int duration = hasMorale ? 20 : 20 * 2;
                    BeyonderData.addModifierWithTimeLimit(e, "sword_of_darkness_multiplier_reduction", 0.7, duration);
                });
            }

            if (BeyonderData.isGriefingEnabled(entity)) {
                Set<BlockPos> cleared = new HashSet<>();
                for (double d = from; d <= to; d += 0.5) {
                    Vec3 col = startLoc.add(dir.scale(d));
                    for (double y = -SLASH_HALF_HEIGHT; y <= SLASH_HALF_HEIGHT; y += 0.5) {
                        BlockPos bp = BlockPos.containing(col.add(slashUp.scale(y)));
                        if (!cleared.add(bp)) continue;
                        if (serverLevel.getBlockState(bp).getDestroySpeed(level, bp) < 0) continue;
                        serverLevel.setBlockAndUpdate(bp, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }, () -> {
            STRIKING.remove(entity.getUUID());
            clearArtifactScaling(entity);
        }, serverLevel, () -> AbilityUtil.getTimeInArea(entity, new Location(entity.position(), serverLevel)));
    }

    private static double slashRange(int seq) {
        return switch (seq) {
            case 0 -> 180;
            case 1 -> 150;
            case 2 -> 120;
            default -> SLASH_RANGE;
        };
    }

    public static boolean strikes(DamageSource source) {
        if (!(source.getEntity() instanceof LivingEntity attacker) || !STRIKING.contains(attacker.getUUID())) return false;
        return source.is(ModDamageTypes.DARKNESS) || source.is(ModDamageTypes.HORROR);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void weaken(LivingIncomingDamageEvent event) {
        if (!strikes(event.getSource())) return;
        String path = BeyonderData.getPathway(event.getEntity());
        if (!path.equals("twilight_giant") && !path.equals("sun") && !path.equals("tyrant")) return;
        event.setAmount(event.getAmount() * 0.3f);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("darkness", 3));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1750;
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 20);
    }
}
