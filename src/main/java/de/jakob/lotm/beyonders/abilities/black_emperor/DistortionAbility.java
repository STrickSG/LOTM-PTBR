package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Random;

//import static de.jakob.lotm.beyonders.abilities.black_emperor.DisorderAbility.*;

@EventBusSubscriber
public class DistortionAbility extends Ability {

    private static final double RADIUS        = 7.0;
    private static final Random RANDOM        = new Random();
    private static final String CASTER_TAG    = "distortion_caster";

    public static final List<Mob> DISTORTED_MOBS = new ArrayList<>();

    public DistortionAbility(String id) {
        super(id, 5);
        hasDynamicSpirituality = true;
        hasDynamicCooldown    = true;

        dynamicCooldown    = new LinkedList<>(List.of(3, 4, 4, 5, 5, 6, 6));
        dynamicSpirituality = new LinkedList<>(List.of(3000f, 1200f, 900f, 500f, 400f, 250f, 200f));
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!(entity instanceof ServerPlayer player)) return;

        LivingEntity target = AbilityUtil.getTargetEntity(entity, (int) RADIUS, 3);
        if(target != null) attemptMovementDistort(player, target);

        for (Entity e : AbilityUtil.getAllNearbyEntities(entity, serverLevel, entity.position(), RADIUS)) {
            if (e instanceof ServerPlayer target1) {
                if(AllyUtil.isAlly(target1, player.getUUID())) continue;
                shuffleInventory(target1);
            } else if (e instanceof Mob mob) {
                mob.getPersistentData().putString(CASTER_TAG, entity.getUUID().toString());
                DISTORTED_MOBS.add(mob);
                mob.setTarget(null);
            }
        }

    }
    public static boolean canDistort(LivingEntity entity, LivingEntity target) {
        RandomSource random = RandomSource.create();
        if(!BeyonderData.isBeyonder(target)) return true;
        double chance = random.nextDouble();
        return (chance < BlackEmperorEloquenceAbility.calculateMultiplier(BeyonderData.getSequence(entity), BeyonderData.getSequence(target)));
    }
    private void attemptMovementDistort(ServerPlayer distorter, LivingEntity target) {
        if (target == distorter) return;
        if (!canDistort(distorter, target)) return;

        if(!DisorderAbility.affordDistort(distorter, DisorderAbility.dynamicDistortCost.get(BeyonderData.getSequence(distorter)))) return;
        target.addEffect(new MobEffectInstance(
                ModEffects.REVERSED_CONTROLS,
                200,
                1,
                false,
                false,
                false
        ));
        target.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.distortion_ability.you_feel_distorted_as_you_begin", "You feel distorted as you begin to tremble").withStyle(ChatFormatting.DARK_GRAY));
        if (target instanceof Mob mob && mob.getTarget() == distorter) {
            mob.setTarget(null);
        }
    }

    private static boolean isInFieldOfView(ServerPlayer player, LivingEntity target, double halfAngleDegrees) {
        Vec3 look = player.getLookAngle().normalize();
        Vec3 toTarget = target.getEyePosition().subtract(player.getEyePosition());
        if (toTarget.lengthSqr() < 1.0E-6) return true;
        toTarget = toTarget.normalize();

        double dot = look.dot(toTarget);
        double cosHalfAngle = Math.cos(Math.toRadians(halfAngleDegrees));

        return dot >= cosHalfAngle;
    }


    private static void shuffleInventory(ServerPlayer player) {
        if (player.isUsingItem()) player.stopUsingItem();
        int slots = 36;
        var inv = player.getInventory();
        List<ItemStack> items = new ArrayList<>(slots);

        for (int i = 0; i < slots; i++) {
            items.add(inv.getItem(i));
        }

        Collections.shuffle(items, RANDOM);

        for (int i = 0; i < slots; i++) {
            inv.setItem(i, items.get(i));
        }

        player.inventoryMenu.broadcastChanges();
        player.connection.send(new ClientboundSetCarriedItemPacket(inv.selected));
    }
    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("black_emperor", 6);
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @SubscribeEvent
    public static void onLivingChangeTarget(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob)) return;
        if (!DISTORTED_MOBS.contains(mob)) return;

        LivingEntity newTarget = event.getNewAboutToBeSetTarget();
        if (newTarget == null) return;

        String casterStr = mob.getPersistentData().getString(CASTER_TAG);
        if (casterStr.isEmpty()) return;

        if (newTarget.getUUID().toString().equals(casterStr)) {
            event.setNewAboutToBeSetTarget(null);
        }
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return false;
    }
}