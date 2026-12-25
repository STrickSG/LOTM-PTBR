package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.events.ConjuredWeaponHandler;
import de.jakob.lotm.item.custom.ConjuredWeaponItem;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public class ConjuredWeaponAbility extends Ability {

    private final Supplier<Item> item;
    private final int sequence;
    private final boolean flesh;

    public ConjuredWeaponAbility(String id, Supplier<Item> item, int sequence, boolean flesh) {
        super(id, 3f);
        this.item = item;
        this.sequence = sequence;
        this.flesh = flesh;
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeShared = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, sequence));
    }

    @Override
    protected float getSpiritualityCost() {
        return flesh ? 20 : sequence <= 4 ? 120 : 35;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof Player player)) return;
        Item weapon = item.get();
        if (player.getInventory().contains(held -> held.is(weapon))) {
            ConjuredWeaponItem.removeAll(player, (ConjuredWeaponItem) weapon);
            FxHandler.play(serverLevel, flesh ? "flesh_shape" : "shadow_bolt_puff", handPos(player), 0.8);
            return;
        }
        if (flesh && !HangedManUtil.consumeReserve(player, 10)) return;

        int seconds = 45 + Math.max(0, sequence - HangedManUtil.seq(player)) * 15;
        ItemStack stack = ConjuredWeaponItem.create(new ItemStack(weapon), level.getGameTime() + seconds * 20L);
        ConjuredWeaponHandler.bind(stack, player);
        if (player.getMainHandItem().isEmpty()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        } else if (!player.getInventory().add(stack)) {
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        }
        if (flesh) {
            FxHandler.play(serverLevel, "flesh_shape", player.position(), FxHandler.bodyScale(player));
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.SKELETON_HURT, SoundSource.PLAYERS, 1f, 0.5f);
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1f, 0.6f);
        } else {
            FxHandler.play(serverLevel, "shadow_form", handPos(player), 0.55);
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 1f, 1.4f);
        }
    }

    private static Vec3 handPos(Player player) {
        Vec3 look = player.getLookAngle();
        Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
        return player.getEyePosition().add(look.scale(0.7)).add(right.scale(0.35)).add(0, -0.45, 0);
    }
}
