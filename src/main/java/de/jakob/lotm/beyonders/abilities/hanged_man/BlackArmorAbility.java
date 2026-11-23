package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class BlackArmorAbility extends ToggleAbility {

    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "black_armor");
    private static final int REGROW_TICKS = 20 * 20;

    public BlackArmorAbility(String id) {
        super(id);
        hasOptimalDistance = false;
    }

    public static boolean isArmored(LivingEntity entity) {
        return HangedManUtil.data(entity).hasBlackArmor();
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 2f;
    }

    private static void modify(LivingEntity entity, Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) return;
        instance.removeModifier(ID);
        if (amount != 0) instance.addTransientModifier(new AttributeModifier(ID, amount, operation));
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        HangedManComponent data = HangedManUtil.data(entity);
        data.setBlackArmor(true);
        data.setArmorCharges(3);
        data.sync(entity);
        modify(entity, Attributes.SCALE, 0.4, AttributeModifier.Operation.ADD_VALUE);
        modify(entity, Attributes.ARMOR, 10, AttributeModifier.Operation.ADD_VALUE);
        modify(entity, Attributes.ARMOR_TOUGHNESS, 4, AttributeModifier.Operation.ADD_VALUE);
        modify(entity, Attributes.KNOCKBACK_RESISTANCE, 1, AttributeModifier.Operation.ADD_VALUE);
        FxHandler.play(serverLevel, "black_armor_form", entity.position(), FxHandler.bodyScale(entity) * 1.3);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.PLAYERS, 1.5f, 0.5f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_EMERGE, SoundSource.PLAYERS, 0.8f, 0.8f);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide || entity.tickCount % REGROW_TICKS >= tickRate) return;
        HangedManComponent data = HangedManUtil.data(entity);
        if (data.getArmorCharges() < 3) {
            data.setArmorCharges(data.getArmorCharges() + 1);
            data.sync(entity);
            ((ServerLevel) level).playSound(null, entity.blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.PLAYERS, 0.8f, 0.7f);
        }
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        HangedManComponent data = HangedManUtil.data(entity);
        if (!data.hasBlackArmor()) return;
        data.setBlackArmor(false);
        data.sync(entity);
        modify(entity, Attributes.SCALE, 0, AttributeModifier.Operation.ADD_VALUE);
        modify(entity, Attributes.ARMOR, 0, AttributeModifier.Operation.ADD_VALUE);
        modify(entity, Attributes.ARMOR_TOUGHNESS, 0, AttributeModifier.Operation.ADD_VALUE);
        modify(entity, Attributes.KNOCKBACK_RESISTANCE, 0, AttributeModifier.Operation.ADD_VALUE);
        FxHandler.play(serverLevel, "armor_fracture", entity.position(), FxHandler.bodyScale(entity));
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.SCULK_CATALYST_BREAK, SoundSource.PLAYERS, 1.2f, 0.6f);
    }

    public static boolean fracture(ServerLevel level, LivingEntity entity, float amount) {
        HangedManComponent data = HangedManUtil.data(entity);
        if (!data.hasBlackArmor() || data.getArmorCharges() <= 0 || amount <= entity.getMaxHealth() * 0.3f) return false;
        data.setArmorCharges(data.getArmorCharges() - 1);
        data.sync(entity);
        FxHandler.play(level, "armor_fracture", entity.position(), FxHandler.bodyScale(entity));
        level.playSound(null, entity.blockPosition(), SoundEvents.ANVIL_BREAK, SoundSource.PLAYERS, 1f, 0.5f);
        return true;
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.hasTarget(entity);
    }
}
