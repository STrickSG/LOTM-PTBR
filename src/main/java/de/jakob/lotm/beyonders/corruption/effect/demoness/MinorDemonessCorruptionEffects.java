package de.jakob.lotm.beyonders.corruption.effect.demoness;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

//Body dysmorphic disorder: without a chestplate on you are weakened and slowed
public class MinorDemonessCorruptionEffects implements CorruptionEffectProvider {

    @Override public String getPathway() { return "demoness"; }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        boolean covered = chest.getItem() instanceof ArmorItem armor && armor.getEquipmentSlot() == EquipmentSlot.CHEST;
        if (covered) return;
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0, false, false));
    }
}