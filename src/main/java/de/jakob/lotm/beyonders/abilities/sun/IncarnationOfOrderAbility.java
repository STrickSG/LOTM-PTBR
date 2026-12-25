package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.sun.notarization.contract.ContractSavedData;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class IncarnationOfOrderAbility extends SelectableAbility {

    public static final String ORDER = "lotm_manifested_order";
    private static final int HEAL = 0, SANITY = 1, VIEW = 2;
    private static final float PER_POINT_PER_MINUTE = 0.001f;
    private static final float RESTORE_PER_ORDER = 2f;
    private static final int COLOR = 0xffe9a0;

    public IncarnationOfOrderAbility(String id) {
        super(id, 1);
        hasOptimalDistance = false;
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 1));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.incarnation_of_order.heal", "ability.lotmcraft.incarnation_of_order.sanity",
                "ability.lotmcraft.incarnation_of_order.view"};
    }

    private static int points(ServerPlayer player) {
        ContractSavedData data = ContractSavedData.get(player.server);
        return BeyonderData.getSequence(player) == 0 ? data.totalOrderPoints() : data.orderPoints(player.getUUID());
    }

    public static float order(LivingEntity e) {
        return e.getPersistentData().getFloat(ORDER);
    }

    private static void setOrder(LivingEntity e, float value) {
        e.getPersistentData().putFloat(ORDER, Math.max(0f, Math.min(1f, value)));
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
        if (!(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel serverLevel)) return;
        float order = order(player);
        switch (selected) {
            case HEAL -> {
                float missing = (player.getMaxHealth() - player.getHealth()) / player.getMaxHealth();
                float spend = Math.min(order, missing / RESTORE_PER_ORDER);
                if (spend <= 0) { view(player); return; }
                player.heal(spend * RESTORE_PER_ORDER * player.getMaxHealth());
                setOrder(player, order - spend);
                FxHandler.playOnBody(serverLevel, "incarnation_of_order_heal", player);
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.2f, 1.6f);
            }
            case SANITY -> {
                var sanity = player.getData(ModAttachments.SANITY_COMPONENT);
                float missing = 1f - sanity.getSanity();
                float spend = Math.min(order, missing / RESTORE_PER_ORDER);
                if (spend <= 0) { view(player); return; }
                sanity.increaseSanityAndSync(spend * RESTORE_PER_ORDER, player);
                setOrder(player, order - spend);
                FxHandler.playOnBody(serverLevel, "incarnation_of_order_heal", player);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2f, 1.4f);
            }
            default -> view(player);
        }
        if (selected != VIEW) view(player);
    }

    private static void view(ServerPlayer player) {
        int points = points(player);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.incarnation_of_order.bar",
                Math.round(order(player) * 1000) / 10f, points, Math.round(points * PER_POINT_PER_MINUTE * 1000) / 10f).withColor(COLOR));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        if (!BeyonderData.isBeyonder(player) || !"sun".equals(BeyonderData.getPathway(player)) || BeyonderData.getSequence(player) > 1) return;
        int points = points(player);
        if (points <= 0) return;
        setOrder(player, order(player) + points * PER_POINT_PER_MINUTE / 60f);
    }

    @SubscribeEvent
    public static void onClone(net.neoforged.neoforge.event.entity.player.PlayerEvent.Clone event) {
        float order = order(event.getOriginal());
        if (order > 0) setOrder(event.getEntity(), order);
    }
}
