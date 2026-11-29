package de.jakob.lotm.beyonders.corruption.effect.demoness;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffects;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

//when taking attacks there is a 25% chance for you to drop blood.
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class DemonessMinorEffects implements CorruptionEffectProvider {

    private static final float DROP_CHANCE = 0.25f;

    @Override public String getPathway() { return "demoness"; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getNewDamage() <= 0f) return;
        // "attacks": hits that come from another living thing (melee, arrows, spells that name a caster)
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == player) return;
        if (!CorruptionEffects.has(player, "demoness")) return;
        if (player.getRandom().nextFloat() >= DROP_CHANCE) return;

        ItemStack blood = new ItemStack(ModItems.BLOOD.get());
        blood.set(ModDataComponents.BLOOD_OWNER, player.getUUID().toString());
        if (BeyonderData.isBeyonder(player)) {
            blood.set(ModDataComponents.BLOOD_PATHWAY, BeyonderData.getPathway(player));
            blood.set(ModDataComponents.BLOOD_SEQUENCE, BeyonderData.getSequence(player));
        }
        player.spawnAtLocation(blood);
    }
}