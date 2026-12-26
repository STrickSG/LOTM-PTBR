package de.jakob.lotm.beyonders.abilities.paragon.handler;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class MythicalWeaponHandler {
    public static final List<String> EFFECTS = List.of("fire", "spirit", "purification", "slow", "reach", "blast", "thunder");
    private static final ResourceLocation REACH_ID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "mythical_reach");
    private static final float FIRE_BONUS = 3f;
    private static final float SPIRIT_MULTIPLIER = 1.5f;
    private static final double REACH_BONUS = 1.5;
    private static final double BLAST_RADIUS = 2.5;
    private static boolean dealingBonus = false;

    private MythicalWeaponHandler() {
    }

    public static boolean isWeapon(ItemStack stack) {
        return stack.getItem() instanceof SwordItem || stack.getItem() instanceof AxeItem || stack.getItem() instanceof TridentItem || stack.getItem() instanceof MaceItem;
    }

    public static void imbue(ItemStack weapon, String effect, long expires) {
        weapon.set(ModDataComponents.MYTHICAL_WEAPON, effect);
        weapon.set(ModDataComponents.MYTHICAL_EXPIRES, expires);
        if (effect.equals("reach")) {
            ItemAttributeModifiers modifiers = weapon.getAttributeModifiers().withModifierAdded(Attributes.ENTITY_INTERACTION_RANGE,
                    new AttributeModifier(REACH_ID, REACH_BONUS, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
            weapon.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers);
        }
    }

    private static void strip(ItemStack weapon) {
        if ("reach".equals(weapon.get(ModDataComponents.MYTHICAL_WEAPON))) weapon.remove(DataComponents.ATTRIBUTE_MODIFIERS);
        weapon.remove(ModDataComponents.MYTHICAL_WEAPON);
        weapon.remove(ModDataComponents.MYTHICAL_EXPIRES);
    }

    private static String activeEffect(ItemStack weapon, long now) {
        String effect = weapon.get(ModDataComponents.MYTHICAL_WEAPON);
        Long expires = weapon.get(ModDataComponents.MYTHICAL_EXPIRES);
        if (effect == null || expires == null || now > expires) return null;
        return effect;
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (dealingBonus || !(event.getSource().getDirectEntity() instanceof Player attacker) || event.getSource().getEntity() != attacker) return;
        if (!(attacker.level() instanceof ServerLevel level)) return;
        String effect = activeEffect(attacker.getMainHandItem(), level.getGameTime());
        if (effect == null) return;
        LivingEntity target = event.getEntity();
        switch (effect) {
            case "fire" -> {
                event.setAmount(event.getAmount() + FIRE_BONUS);
                target.igniteForSeconds(4);
            }
            case "spirit" -> {
                if (target.getType().is(EntityTypeTags.UNDEAD)) event.setAmount(event.getAmount() * SPIRIT_MULTIPLIER);
            }
            case "purification" -> {
                float purified = event.getAmount() * 0.5f;
                event.setAmount(event.getAmount() - purified);
                dealingBonus = true;
                try {
                    target.invulnerableTime = 0;
                    target.hurt(ModDamageTypes.source(level, ModDamageTypes.PURIFICATION, attacker), purified);
                } finally {
                    dealingBonus = false;
                }
            }
            case "slow" -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            case "blast" -> {
                level.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(), 1, 0, 0, 0, 0);
                level.playSound(null, target.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.6f, 1.4f);
                for (LivingEntity pushed : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(BLAST_RADIUS), e -> e != attacker)) {
                    Vec3 away = pushed.position().subtract(target.position()).add(0, 0.4, 0);
                    if (away.lengthSqr() < 1.0E-3) away = attacker.getLookAngle().add(0, 0.4, 0);
                    pushed.setDeltaMovement(pushed.getDeltaMovement().add(away.normalize().scale(1.2)));
                    pushed.hurtMarked = true;
                }
            }
            case "thunder" -> {
                if (level.isThundering() && attacker.getRandom().nextFloat() < 0.5f) {
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                    if (bolt != null) {
                        bolt.moveTo(target.position());
                        if (attacker instanceof ServerPlayer serverPlayer) bolt.setCause(serverPlayer);
                        level.addFreshEntity(bolt);
                    }
                }
            }
            default -> {
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 100 != 0) return;
        long now = player.level().getGameTime();
        for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
            ItemStack mythical = player.getInventory().items.get(slot);
            if (!(mythical.is(net.minecraft.world.item.Items.POTION) || mythical.is(net.minecraft.world.item.Items.ENCHANTED_BOOK))) continue;
            Long until = mythical.get(ModDataComponents.MYTHICAL_EXPIRES);
            if (until == null || now <= until) continue;
            ItemStack faded = mythical.is(net.minecraft.world.item.Items.POTION)
                    ? net.minecraft.world.item.alchemy.PotionContents.createItemStack(net.minecraft.world.item.Items.POTION, net.minecraft.world.item.alchemy.Potions.WATER)
                    : new ItemStack(net.minecraft.world.item.Items.BOOK);
            faded.setCount(mythical.getCount());
            AbilityUtil.sendActionBar(player, Component.translatable("item.lotmcraft.mythical_weapon.faded", mythical.getHoverName()).withStyle(ChatFormatting.GRAY));
            player.getInventory().items.set(slot, faded);
        }
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.has(ModDataComponents.MYTHICAL_WEAPON)) continue;
            Long expires = stack.get(ModDataComponents.MYTHICAL_EXPIRES);
            if (expires != null && now <= expires) continue;
            strip(stack);
            AbilityUtil.sendActionBar(player, Component.translatable("item.lotmcraft.mythical_weapon.faded", stack.getHoverName()).withStyle(ChatFormatting.GRAY));
        }
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        String effect = event.getItemStack().get(ModDataComponents.MYTHICAL_WEAPON);
        if (effect != null) event.getToolTip().add(Component.translatable("lotm.mythical.weapon." + effect).withStyle(ChatFormatting.GOLD));
    }
}
