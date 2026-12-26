package de.jakob.lotm.beyonders.artifacts;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.data.ModDataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class ArtifactTriggerHandler {
    private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private ArtifactTriggerHandler() {
    }

    public static ArtifactAbilityType typeOf(ItemStack stack) {
        SealedArtifactData data = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
        return data == null ? null : data.type();
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) return;
        ItemStack weapon = player.getMainHandItem();
        if (!ArtifactInfluenceHandler.isArtifact(weapon) || typeOf(weapon) != ArtifactAbilityType.WEAPON) return;
        SealedArtifactItem.activate(level, player, weapon);
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level) || event.getNewDamage() <= 0) return;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack armor = player.getItemBySlot(slot);
            if (!ArtifactInfluenceHandler.isArtifact(armor) || typeOf(armor) != ArtifactAbilityType.ARMOR) continue;
            SealedArtifactItem.activate(level, player, armor);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onShieldBlock(LivingShieldBlockEvent event) {
        if (!event.getBlocked() || !(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) return;
        ItemStack shield = player.getUseItem();
        if (!ArtifactInfluenceHandler.isArtifact(shield) || !SealedArtifactItem.isShield(shield)) return;
        SealedArtifactItem.activate(level, player, shield);
    }
}
