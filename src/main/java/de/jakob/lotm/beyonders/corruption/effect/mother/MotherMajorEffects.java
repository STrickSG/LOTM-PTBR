package de.jakob.lotm.beyonders.corruption.effect.mother;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.ExtraCharacteristics;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MotherMajorEffects implements CorruptionEffectProvider {

    private static final int COOLDOWN_TICKS = 20 * 1200;
    private static final int PREGNANCY_TICKS = 20 * 600;
    private static final float CHANCE_PER_TICK = 0.0062f;
    private static final double HEARTS_LOST = 20 * 2.0;
    private static final ResourceLocation MODIFIER = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "corruption_pregnancy");
    private static final ResourceLocation CHILD_SCALE = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "corruption_child");

    private static final Map<UUID, Long> birthAt = new ConcurrentHashMap<>();

    @Override public String getPathway() { return "mother"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.MAJOR; }

    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        if (birthAt.containsKey(player.getUUID())) return;
        if (TriggerTimers.roll(player, "mother_pregnancy", COOLDOWN_TICKS, CHANCE_PER_TICK)) conceive(player);
    }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        Long due = birthAt.get(player.getUUID());
        if (due == null) {
            clearHealthLoss(player);
            return;
        }
        if (player.level().getGameTime() >= due) giveBirth(player);
    }
    private static boolean isMother(ServerPlayer player) {
        return "mother".equals(BeyonderData.getPathway(player, true));
    }
    private static void conceive(ServerPlayer player) {
        birthAt.put(player.getUUID(), player.level().getGameTime() + PREGNANCY_TICKS);
        AbilityUtil.sendActionBar(player, Component.literal("You feel something stirring inside you...").withColor(0x6bdb94));
        if (isMother(player)) return;
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return;
        double loss = Math.clamp(player.getMaxHealth() - 2.0, 0, HEARTS_LOST);
        health.addOrReplacePermanentModifier(new AttributeModifier(MODIFIER, -loss, AttributeModifier.Operation.ADD_VALUE));
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }
    private static void giveBirth(ServerPlayer player) {
        birthAt.remove(player.getUUID());
        clearHealthLoss(player);
        Integer sequence = ExtraCharacteristics.pick(player);
        if (sequence != null && spawnMiniBeyonder(player, sequence, !isMother(player))) ExtraCharacteristics.consume(player, sequence);
    }

    private static void clearHealthLoss(ServerPlayer player) {
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health != null && health.getModifier(MODIFIER) != null) health.removeModifier(MODIFIER);
    }
    private static boolean spawnMiniBeyonder(ServerPlayer mother, int sequence, boolean hostile) {
        ServerLevel level = mother.serverLevel();
        String[] history = BeyonderData.getPathwayHistory(mother);
        String pathway = history[sequence] != null && !history[sequence].isEmpty() ? history[sequence] : BeyonderData.getPathway(mother, true);
        BeyonderNPCEntity child = new BeyonderNPCEntity(ModEntities.BEYONDER_NPC.get(), level, hostile, BeyonderNPCEntity.getRandomBeyonderSkin(), pathway, sequence, false, false);
        child.getPersistentData().putBoolean("Initialized", true);
        child.setQuestId("");
        AttributeInstance scale = child.getAttribute(Attributes.SCALE);
        if (scale != null) scale.addPermanentModifier(new AttributeModifier(CHILD_SCALE, -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        child.moveTo(mother.getX() + 1, mother.getY(), mother.getZ(), mother.getYRot(), 0);
        child.setPersistenceRequired();
        if (!level.addFreshEntity(child)) return false;
        child.setHealth(child.getMaxHealth());
        if (hostile) child.setTarget(mother);
        else AllyUtil.makeAllies(child, mother, false);
        return true;
    }
}