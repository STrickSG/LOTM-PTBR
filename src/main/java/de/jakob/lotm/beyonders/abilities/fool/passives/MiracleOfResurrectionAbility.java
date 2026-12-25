package de.jakob.lotm.beyonders.abilities.fool.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.EntityControllingComponent;
import de.jakob.lotm.attachments.MiracleOfResurrectionComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.twilight_giant.handlers.TwilightAging;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ReviveHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Random;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class MiracleOfResurrectionAbility extends PassiveAbility {

    public MiracleOfResurrectionAbility(String id) {
        super(id);
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(
                "fool", 2
        ));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {

    }

    static Random random = new Random();

    @SubscribeEvent
    public static void beforePlayerDies(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity instanceof ServerPlayer serverPlayer)) return;
        if (entity.level().isClientSide) return;
        MiracleOfResurrectionAbility ability = (MiracleOfResurrectionAbility) PassiveAbilityHandler.getById("miracle_of_resurrection_ability");
        if (ability == null || !ability.shouldApplyTo(entity)) return;
        if (event.getAmount() < serverPlayer.getHealth()) return;
        EntityControllingComponent controllingData = serverPlayer.getData(ModAttachments.ENTITY_CONTROLLING_COMPONENT);
        if (controllingData.isControlling()) return;
        MiracleOfResurrectionComponent data = serverPlayer.getData(ModAttachments.MIRACLE_OF_RESURRECTION);
        if (data.getResurrectionAttempts() <= 0) return;
        if (!(serverPlayer.level() instanceof ServerLevel serverLevel)) return;
        ServerLevel overworld = Objects.requireNonNull(serverPlayer.getServer()).getLevel(Level.OVERWORLD);
        ServerLevel destinationLevel = overworld != null ? overworld : serverLevel;
        double x;
        double y;
        double z;
        if (overworld != null) {
            x = serverPlayer.getX() + (random.nextDouble() * 100 - 50);
            z = serverPlayer.getZ() + (random.nextDouble() * 100 - 50);
            BlockPos targetPos = overworld.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(x, 0, z));
            x = targetPos.getX() + 0.5;
            y = targetPos.getY() + 1.0;
            z = targetPos.getZ() + 0.5;
        } else {
            x = 0.5;
            y = 0.0;
            z = 0.5;
        }
        boolean revived = ReviveHelper.revive(
                serverPlayer,
                ReviveHelper.ReviveOptions.create()
                        .blockedByAbsoluteDeath(true)
                        .blockedBySolace(true)
                        .dropItems(true)
                        .health(1.0f)
                        .clearEffects(ReviveHelper.EffectClear.ALL)
                        .resetFall(true)
                        .teleportTo(destinationLevel, x, y, z)
                        .onRevive(revivedEntity -> {
                            ServerPlayer player = (ServerPlayer) revivedEntity;
                            data.setResurrectionAttempts(data.getResurrectionAttempts() - 1);
                            ToggleAbility.cleanUp(serverLevel, player);
                            BeyonderData.setSpirituality(player, BeyonderData.getMaxSpirituality(player));
                            LOTMCraft.abilityHandler.getById("historical_void_hiding_ability").useAbility(serverLevel, player, false, false, false, false);
                            player.getData(ModAttachments.SANITY_COMPONENT).setSanity(1);
                            player.getData(ModAttachments.LUCK_COMPONENT).setLuck(0);
                            TwilightAging.clear(player);
                            AbilityUtil.sealAllTargetAbilities(player, player, "miracle_of_resurrection", 10 * 60 * 20);
                        })
        );

        if (revived) {
            event.setCanceled(true);
        }
    }
}
