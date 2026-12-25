package de.jakob.lotm.item.custom;

import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.world.level.Level;

import java.util.List;

public class ConjuredWeaponItem extends SwordItem {

    public enum Kind {SHADOW, BONE, CULL}

    private static final String EXPIRE = "lotmcraft_conjured_expire";

    private final Kind kind;

    public ConjuredWeaponItem(Kind kind, Properties properties) {
        super(Tiers.NETHERITE, properties.attributes(SwordItem.createAttributes(Tiers.NETHERITE, damage(kind), speed(kind))));
        this.kind = kind;
    }

    private static int damage(Kind kind) {
        return switch (kind) {
            case SHADOW -> 6;
            case BONE -> 8;
            case CULL -> 13;
        };
    }

    private static float speed(Kind kind) {
        return switch (kind) {
            case SHADOW -> -2.0f;
            case BONE -> -2.6f;
            case CULL -> -2.9f;
        };
    }

    public Kind kind() {
        return kind;
    }

    public static ItemStack create(ItemStack stack, long expireTick) {
        CompoundTag tag = new CompoundTag();
        tag.putLong(EXPIRE, expireTick);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.set(DataComponents.UNBREAKABLE, new Unbreakable(false));
        return stack;
    }

    private static long expiry(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? 0 : data.copyTag().getLong(EXPIRE);
    }

    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!(level instanceof ServerLevel serverLevel) || level.getGameTime() % 10 != 0) return;
        if (level.getGameTime() > expiry(stack)) {
            stack.setCount(0);
            if (entity instanceof LivingEntity living) {
                FxHandler.play(serverLevel, kind == Kind.BONE ? "flesh_shape" : "shadow_bolt_puff",
                        living.position().add(0, living.getBbHeight() * (kind == Kind.BONE ? 0 : 0.6), 0), 0.8);
            }
        }
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (!entity.level().isClientSide) entity.discard();
        return true;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        switch (kind) {
            case SHADOW -> {
                HangedManUtil.chill(target, 50, 1);
                HangedManUtil.degenerate(target, 80, 0);
            }
            case BONE -> {
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, 40, 0));
                HangedManUtil.addReserve(attacker, 1.5f);
            }
            case CULL -> {
                if (attacker.level() instanceof ServerLevel serverLevel) {
                    HangedManUtil.addDepravity(serverLevel, target, 15f);
                    FxHandler.play(serverLevel, "cull_hit", target.position().add(0, target.getBbHeight() * 0.5, 0), Math.max(0.8, target.getBbHeight() / 1.8));
                }
            }
        }
        return true;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String id = switch (kind) {
            case SHADOW -> "shadow_blade";
            case BONE -> "bone_blade";
            case CULL -> "cull_greatsword";
        };
        tooltip.add(Component.translatable("item.lotmcraft." + id + ".tooltip").withColor(kind == Kind.BONE ? 0xD8C8A8 : kind == Kind.CULL ? 0xC8243A : 0x9F86D8));
    }

    public static boolean isConjured(ItemStack stack) {
        return stack.getItem() instanceof ConjuredWeaponItem;
    }

    public static void removeAll(Player player, ConjuredWeaponItem item) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(item)) player.getInventory().setItem(i, ItemStack.EMPTY);
        }
    }
}
