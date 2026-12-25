package de.jakob.lotm.beyonders.abilities.red_priest;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.red_priest.weaponize.ItemAugment;
import de.jakob.lotm.beyonders.abilities.red_priest.weaponize.Payload;
import de.jakob.lotm.entity.custom.ability_entities.red_priest_pathway.ThrownWeaponEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class WeaponizingAbility extends SelectableAbility {

    public static final String ID = "weaponizing_ability";
    public static final int CANNONBALL = 0, AUGMENTED = 1, AUGMENT_ITEM = 2;
    public static final int FULL_CHARGE = 40;
    private static final int MIN_HOLD = 5;

    public WeaponizingAbility(String id) {
        super(id, 1, "explosion");
        canBeShared = false;
        canBeUsedByNPC = false;
        optimalDistance = 12f;
        isHoldable(FULL_CHARGE, CANNONBALL, AUGMENTED);

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(900f, 600f, 420f, 300f, 180f));
        baseDamage = 31.8f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("red_priest", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 100;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.weaponizing.cannonball",
                "ability.lotmcraft.weaponizing.augmented_fireball",
                "ability.lotmcraft.weaponizing.augment_item"
        };
    }

    public static double launchSpeed(int sub, float charge) {
        return sub == AUGMENTED ? 0.8 + 1.6 * charge : 0.9 + 2.1 * charge;
    }

    private static float throwCost(int seq, int sub) {
        float base = switch (Math.max(0, Math.min(4, seq))) {
            case 4 -> 120f;
            case 3 -> 200f;
            case 2 -> 300f;
            case 1 -> 420f;
            default -> 600f;
        };
        return sub == AUGMENTED ? base * 2.5f : base;
    }

    @Override
    public void onHolding(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        if (ticks == 1) level.playSound(null, entity.blockPosition(), SoundEvents.CROSSBOW_LOADING_START.value(), SoundSource.PLAYERS, 0.8f, 0.6f);
        if (ticks == holdTime) level.playSound(null, entity.blockPosition(), SoundEvents.CROSSBOW_LOADING_END.value(), SoundSource.PLAYERS, 0.8f, 0.6f);
    }

    @Override
    public void onRelease(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        if ((subIndex != CANNONBALL && subIndex != AUGMENTED) || ticks < MIN_HOLD || !(entity instanceof Player player)) return;

        ItemStack held = player.getOffhandItem();
        if (held.isEmpty()) {
            fail(player, "ability.lotmcraft.weaponizing.empty_offhand");
            return;
        }
        int seq = AbilityUtil.getSeqWithArt(player, this);
        float cost = throwCost(seq, subIndex);
        if (!player.hasInfiniteMaterials()) {
            if (BeyonderData.getSpirituality(player) < cost) {
                fail(player, "ability.lotmcraft.weaponizing.no_spirituality");
                return;
            }
            BeyonderData.reduceSpirituality(player, cost);
        }

        float charge = Math.min(1f, ticks / (float) FULL_CHARGE);
        ItemStack thrown = player.hasInfiniteMaterials() ? held.copyWithCount(1) : held.split(1);
        float damage = baseDamage * multiplier(player) * Payload.weight(thrown) * (0.35f + 0.65f * charge) * (subIndex == AUGMENTED ? 1.2f : 1f);

        ThrownWeaponEntity projectile = new ThrownWeaponEntity(level, player, thrown,
                subIndex == AUGMENTED ? ThrownWeaponEntity.Mode.AUGMENTED : ThrownWeaponEntity.Mode.CANNONBALL, charge, damage);
        Vec3 look = player.getLookAngle();
        Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize().scale(player.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT ? -0.35 : 0.35);
        Vec3 start = player.getEyePosition().add(look.scale(0.5)).add(side).add(0, -0.15, 0);
        projectile.setPos(start.x, start.y, start.z);
        projectile.setDeltaMovement(look.scale(launchSpeed(subIndex, charge)));
        level.addFreshEntity(projectile);

        player.swing(net.minecraft.world.InteractionHand.OFF_HAND, true);
        level.playSound(null, player.blockPosition(), subIndex == AUGMENTED ? SoundEvents.BLAZE_SHOOT : SoundEvents.TRIDENT_THROW.value(),
                SoundSource.PLAYERS, 1f, 0.5f + 0.4f * charge);
        player.getData(ModAttachments.COOLDOWN_COMPONENT).setCooldown(getId(), subIndex == AUGMENTED ? 100 : 30);
        de.jakob.lotm.attachments.AbilityCooldownComponent.syncToClient(player);
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof Player player)) return;
        if (selected != AUGMENT_ITEM) {
            AbilityUtil.refund(player, this);
            return;
        }

        ItemStack held = player.getOffhandItem();
        if (held.isEmpty()) {
            fail(player, "ability.lotmcraft.weaponizing.empty_offhand");
            AbilityUtil.refund(player, this);
            return;
        }
        if (ItemAugment.alreadyDeadly(held)) {
            fail(player, "ability.lotmcraft.weaponizing.already_sharp");
            AbilityUtil.refund(player, this);
            return;
        }
        int seq = AbilityUtil.getSeqWithArt(player, this);
        int seconds = 30 + 10 * (4 - Math.min(4, seq));
        ItemAugment.augment(serverLevel, held, 20 * seconds);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, 1f, 0.8f);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.PLAYERS, 0.8f, 1.2f);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.weaponizing.augmented", held.getHoverName(), seconds).withColor(0xFFd9ae5b));
        player.getData(ModAttachments.COOLDOWN_COMPONENT).setCooldown(getId(), 20 * 20);
        de.jakob.lotm.attachments.AbilityCooldownComponent.syncToClient(player);
    }

    private void fail(Player player, String key) {
        AbilityUtil.sendActionBar(player, Component.translatable(key).withColor(0xFFff124d));
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return -1;
    }
}
