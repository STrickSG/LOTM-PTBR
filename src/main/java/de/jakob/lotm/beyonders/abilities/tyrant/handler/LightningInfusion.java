package de.jakob.lotm.beyonders.abilities.tyrant.handler;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.sun.SunPurity;
import de.jakob.lotm.beyonders.abilities.twilight_giant.ArsenalOfDawnAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class LightningInfusion {
    private static final String INFUSED_TAG = "lotm_lightning_infused";
    private static final String EXPIRES_TAG = "lotm_lightning_expires";
    private static final String BOLT_TAG = "lotm_lightning_infusion";
    private static final int DURATION = 20 * 60 * 3;
    private static final float CHANCE = 0.3f;
    private static final int EXPIRY_CHECK_INTERVAL = 100;
    private static final int PURIFY_TICKS = 100;
    private static final float BOLT_DAMAGE = 6f;

    private LightningInfusion() {
    }

    public static void infuse(ItemStack weapon, long now) {
        CustomData.update(DataComponents.CUSTOM_DATA, weapon, tag -> {
            tag.putBoolean(INFUSED_TAG, true);
            tag.putLong(EXPIRES_TAG, now + DURATION);
        });
        weapon.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        weapon.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.lotmcraft.lightning_infused").withStyle(ChatFormatting.AQUA))));
    }

    public static boolean infused(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.contains(INFUSED_TAG);
    }

    private static boolean expired(ItemStack stack, long now) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null || data.copyTag().getLong(EXPIRES_TAG) < now;
    }

    private static void clear(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.remove(INFUSED_TAG);
            tag.remove(EXPIRES_TAG);
        });
        stack.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
        stack.remove(DataComponents.LORE);
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().is(ModDamageTypes.HOLY_BASED)) return;
        if (!ArsenalOfDawnAbility.isMeleeHit(event) || !(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        if (!(attacker.level() instanceof ServerLevel level)) return;
        ItemStack weapon = attacker.getMainHandItem();
        if (!infused(weapon)) return;
        if (expired(weapon, level.getGameTime())) {
            clear(weapon);
            return;
        }
        LivingEntity target = event.getEntity();
        ArsenalOfDawnAbility.purify(event, attacker, level);
        SunPurity.purify(target, attacker, PURIFY_TICKS);
        if (attacker.getRandom().nextFloat() >= CHANCE) return;
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null) return;
        bolt.moveTo(target.position());
        bolt.addTag(BOLT_TAG);
        bolt.setVisualOnly(true);
        if (attacker instanceof ServerPlayer player) bolt.setCause(player);
        level.addFreshEntity(bolt);
        ServerScheduler.scheduleDelayed(1, () -> {
            if (!target.isAlive()) return;
            target.invulnerableTime = 0;
            target.hurt(ModDamageTypes.source(level, ModDamageTypes.HOLY_BASED, attacker), BOLT_DAMAGE);
        }, level);
    }

    @SubscribeEvent
    public static void onStruckByLightning(EntityStruckByLightningEvent event) {
        LightningBolt bolt = event.getLightning();
        if (bolt.getTags().contains(BOLT_TAG) && bolt.getCause() == event.getEntity()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % EXPIRY_CHECK_INTERVAL != 0) return;
        long now = player.level().getGameTime();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (infused(stack) && expired(stack, now)) clear(stack);
        }
    }
}
