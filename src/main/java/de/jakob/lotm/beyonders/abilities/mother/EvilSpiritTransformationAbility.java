package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class EvilSpiritTransformationAbility extends SelectableAbility {
    public static final String KIND = "spirit";
    public static final String OFFERING = "lotm_spirit_offering";
    public static final String MASTER = "lotm_spirit_master";
    private static final int SUMMON = 0, FOOD_LINK = 1;

    public EvilSpiritTransformationAbility(String id) {
        super(id, 5);
        optimalDistance = 10;
        canBeShared = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(3, 4, 5, 6));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(3200f, 2400f, 1800f, 1300f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 3));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1300;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.evil_spirit_transformation.summon", "ability.lotmcraft.evil_spirit_transformation.food_link"};
    }

    public static int spiritLimit(int seq) {
        return seq <= 0 ? 12 : 5 + Math.max(0, 3 - seq) * 2;
    }

    public static int offeringDuration(int makerSeq) {
        return 20 * (20 + Math.max(0, 3 - makerSeq) * 7);
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        int seq = AbilityUtil.getSeqWithArt(entity, this);
        boolean done = abilityIndex == SUMMON ? summon(serverLevel, entity, seq) : foodLink(serverLevel, entity, seq);
        if (!done && entity instanceof Player player) AbilityUtil.refund(player, this);
    }

    private boolean summon(ServerLevel level, LivingEntity entity, int seq) {
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 20, 1.5f, false, true);
        String refusal = target == null ? "ability.lotmcraft.evil_spirit_transformation.no_target" : refusal(target, entity, seq);
        if (refusal != null) {
            MotherUtil.warn(entity, refusal);
            return false;
        }
        if (MotherUtil.countServants(entity, KIND) >= spiritLimit(seq)) {
            MotherUtil.warn(entity, "ability.lotmcraft.evil_spirit_transformation.limit", spiritLimit(seq));
            return false;
        }
        makeSpirit(level, target, entity);
        MotherUtil.msg(entity, "ability.lotmcraft.evil_spirit_transformation.summoned", target.getDisplayName());
        return true;
    }

    @Nullable
    public static String refusal(LivingEntity target, LivingEntity master, int masterSeq) {
        if (target instanceof Player) return "ability.lotmcraft.evil_spirit_transformation.player";
        if (!(target instanceof Mob) || MotherUtil.isBoss(target)) return "ability.lotmcraft.evil_spirit_transformation.invalid";
        if (target.hasEffect(ModEffects.EVIL_SPIRIT)) return "ability.lotmcraft.evil_spirit_transformation.already";
        if (MotherUtil.ownedBySomeoneElse(target, master)) return "ability.lotmcraft.creature_commanding.owned";
        boolean beyonder = BeyonderData.isBeyonder(target);
        if (!beyonder && !AbilityUtil.isUndead(target)) return "ability.lotmcraft.evil_spirit_transformation.not_dead";
        if (beyonder) {
            int targetSeq = BeyonderData.getSequence(target);
            boolean weakened = target.getHealth() < target.getMaxHealth() * 0.3f;
            if (targetSeq < masterSeq || (targetSeq == masterSeq && !weakened)) return "ability.lotmcraft.evil_spirit_transformation.too_strong";
        } else if (target.getHealth() > master.getMaxHealth()) {
            return "ability.lotmcraft.evil_spirit_transformation.too_strong";
        }
        return null;
    }

    public static void makeSpirit(ServerLevel level, LivingEntity target, LivingEntity master) {
        MotherUtil.addVisibleEffect(target, new MobEffectInstance(ModEffects.EVIL_SPIRIT, MobEffectInstance.INFINITE_DURATION, 0, false, false, true));
        MotherUtil.makeServant(target, master, KIND);
        if (target instanceof Mob mob) {
            mob.setTarget(null);
            mob.setPersistenceRequired();
        }
        target.setHealth(target.getMaxHealth());
        FxHandler.playOnBody(level, "evil_spirit_rise", target);
        level.playSound(null, target.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 1.6f, 0.5f);
        level.playSound(null, target.blockPosition(), SoundEvents.VEX_AMBIENT, SoundSource.HOSTILE, 1f, 0.5f);
    }

    private boolean foodLink(ServerLevel level, LivingEntity entity, int seq) {
        ItemStack held = entity.getMainHandItem();
        if (held.isEmpty() || held.get(DataComponents.FOOD) == null) {
            MotherUtil.warn(entity, "ability.lotmcraft.evil_spirit_transformation.no_food");
            return false;
        }
        if (isOffering(held)) {
            MotherUtil.warn(entity, "ability.lotmcraft.evil_spirit_transformation.already_linked");
            return false;
        }
        CompoundTag link = new CompoundTag();
        link.putUUID("maker", entity.getUUID());
        link.putInt("seq", seq);
        link.putString("makerName", entity.getName().getString());
        CustomData.update(DataComponents.CUSTOM_DATA, held, tag -> tag.put(OFFERING, link));
        held.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        held.set(DataComponents.LORE, new ItemLore(List.of(
                Component.translatable("item.lotmcraft.spirit_offering.lore").withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.ITALIC))));

        FxHandler.play(level, "food_link", entity.getEyePosition().add(entity.getLookAngle().scale(0.7)).subtract(0, 0.4, 0), 1);
        level.playSound(null, entity.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 1.2f, 0.7f);
        MotherUtil.msg(entity, "ability.lotmcraft.evil_spirit_transformation.linked", held.getCount());
        return true;
    }

    public static boolean isOffering(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.contains(OFFERING);
    }

    @Nullable
    public static CompoundTag offering(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.contains(OFFERING) ? data.copyTag().getCompound(OFFERING) : null;
    }

    public static void haunt(ServerLevel level, ServerPlayer eater, CompoundTag offering) {
        UUID maker = offering.getUUID("maker");
        int makerSeq = offering.getInt("seq");
        if (eater.getUUID().equals(maker)) return;
        if (BeyonderData.isBeyonder(eater) && AbilityUtil.isTargetSignificantlyStronger(makerSeq, BeyonderData.getSequence(eater))) {
            AbilityUtil.sendActionBar(eater, Component.translatable("ability.lotmcraft.evil_spirit_transformation.resisted").withColor(MotherUtil.COLOR));
            return;
        }
        int duration = offeringDuration(makerSeq);
        LivingEntity makerEntity = level.getEntity(maker) instanceof LivingEntity living ? living : eater;
        MotherUtil.addVisibleEffect(eater, new MobEffectInstance(ModEffects.EVIL_SPIRIT, duration, 0, false, false, true));
        eater.addEffect(new MobEffectInstance(MobEffects.WITHER, duration, 0, false, true, true));
        eater.getPersistentData().putUUID(MASTER, maker);
        AbilityUtil.sealAllTargetAbilities(makerEntity, eater, "evil_spirit", duration);
        FxHandler.playOnBody(level, "evil_spirit_rise", eater);
        level.playSound(null, eater.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.6f, 0.5f);
        AbilityUtil.sendActionBar(eater, Component.translatable("ability.lotmcraft.evil_spirit_transformation.haunted", duration / 20).withColor(0x5f8a6a));
    }
}
