package de.jakob.lotm.beyonders.abilities.justiciar;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class IllusionaryTortureDevicesAbility extends SelectableAbility {

    public IllusionaryTortureDevicesAbility(String id) {
        super(id, 1.5f);
        optimalDistance = 10.0f;
        canBeUsedByNPC = true;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(880f, 400f, 200f, 100f, 78f, 48f, 36f, 30f));

        baseDamage = 12f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("justiciar", 7));
    }

    @Override
    protected float getSpiritualityCost() {
        return 30;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.interrogator.branding_iron",
                "ability.lotmcraft.interrogator.psychic_lashing",
                "ability.lotmcraft.interrogator.psychic_piercing",
                "ability.lotmcraft.interrogator.whip_of_pain"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int index) {
        switch (index) {
            case 0 -> brandingIron(level, entity);
            case 1 -> psychicLashing(level, entity);
            case 2 -> psychicPiercing(level, entity);
            case 3 -> whipOfPain(level, entity);
        }
    }

    private void applySanity(LivingEntity caster, LivingEntity target, float amount) {
        SanityComponent sanity = target.getData(ModAttachments.SANITY_COMPONENT);
        sanity.decreaseSanityWithSequenceDifference(amount, target, BeyonderData.getSequence(caster), BeyonderData.getSequence(target));
    }

    private int scaledRange(LivingEntity entity, int base) {
        return (int) (base * multiplier(entity));
    }

    private void brandingIron(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        if (!(entity instanceof Player player)) return;
        if (!(level instanceof ServerLevel serverLevel)) return;

        ItemStack brandingIron = new ItemStack(Items.IRON_SWORD);
        brandingIron.set(DataComponents.CUSTOM_NAME, Component.translatableWithFallback("lotmcraft.text.branding_iron", "Branding Iron").withColor(0xFFAFA3));
        if(player.getMainHandItem().isEmpty()) {
            player.setItemInHand(player.getUsedItemHand(), brandingIron);
        } else if(!player.addItem(brandingIron)) {
            player.drop(brandingIron, false);
        }

        int seq = BeyonderData.getSequence(entity);
        int durationTicks = (seq >= 5 ? (8 - seq) : (5 + (5 - seq) * 2)) * 20;

        serverLevel.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.8f, 0.5f);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 0.5f, 0.7f);
        AbilityUtil.sendActionBar(entity, Component.translatableWithFallback("lotmcraft.text.branding_iron_conjured", "§6⚖ §eBranding Iron §fconjured §6⚖"));

        FxHandler.playOnBody(serverLevel, "torture_brand_ready", player);

        float damage = baseDamage * .65f;
        UUID task = ServerScheduler.scheduleRepeating(
                0, 1, durationTicks,
                () -> {
                    if (!player.getMainHandItem().equals(brandingIron)) return;
                    if (player.getAttackStrengthScale(0) != 1.0f) return;

                    LivingEntity target = AbilityUtil.getTargetEntity(player, scaledRange(entity, 4), 0.8f);
                    if (target == null) return;

                    target.hurt(ModDamageTypes.source(level, ModDamageTypes.BEYONDER_GENERIC, entity), damage);
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0));
                    applySanity(entity, target, 0.12f);

                    serverLevel.playSound(null, target.blockPosition(), SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 1.0f, 0.8f);
                    serverLevel.playSound(null, target.blockPosition(), SoundEvents.BLAZE_HURT, SoundSource.PLAYERS, 0.6f, 1.2f);

                    FxHandler.playOnBody(serverLevel, "torture_brand_hit", target);

                    brandingIron.shrink(1);
                },
                serverLevel,
                () -> true
        );

        ServerScheduler.scheduleDelayed(durationTicks, () -> {
            if (player.getMainHandItem().equals(brandingIron)) {
                player.getMainHandItem().shrink(1);
            }
            ServerScheduler.cancel(task);
        }, serverLevel);
    }

    private void psychicLashing(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        if (!(entity instanceof Player player)) return;
        if (!(level instanceof ServerLevel serverLevel)) return;

        ItemStack weapon = player.getMainHandItem();
        if (weapon.isEmpty()) {
            AbilityUtil.sendActionBar(entity, Component.translatableWithFallback("lotmcraft.text.requires_an_item_in_your_main", "§c✗ §fRequires an item in your main hand"));
            return;
        }

        var enchantmentRegistry = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        var sharpnessHolder = enchantmentRegistry.getHolderOrThrow(Enchantments.SHARPNESS);
        int enchLevel = AbilityUtil.getSeqWithArt(entity, this) <= 4 ? 5 : 3;
        weapon.enchant(sharpnessHolder, enchLevel);

        serverLevel.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.9f, 0.7f);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5f, 1.8f);

        FxHandler.playOnBody(serverLevel, "torture_lash_ready", player);

        AbilityUtil.sendActionBar(entity, Component.translatableWithFallback("lotmcraft.text.weapon_imbued_with_psychic_lashing", "§6⚖ §eWeapon §fimbued with §ePsychic Lashing §6⚖"));
    }

    private void psychicPiercing(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        if (!(level instanceof ServerLevel serverLevel)) return;

        LivingEntity target = AbilityUtil.getTargetEntity(entity, scaledRange(entity, 18), 1.3f);
        if (target == null || target == entity) return;

        target.hurt(ModDamageTypes.source(level, ModDamageTypes.BEYONDER_GENERIC, entity),
                baseDamage);
        float percentDamage = (float) Math.min(multiplier(entity) / 100, 0.1);
        target.setHealth(target.getHealth() - (target.getMaxHealth() * percentDamage));

        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 1));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));
        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
        applySanity(entity, target, 0.1f);

        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5f, 0.6f);
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.4f);
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 0.5f, 1.2f);

        FxHandler.playBeam(serverLevel, "torture_pierce_line", entity.getEyePosition().subtract(0, 0.35, 0), target.getEyePosition());
        FxHandler.playAtHead(serverLevel, "torture_pierce_eye", target);
    }

    private void whipOfPain(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        if (!(level instanceof ServerLevel serverLevel)) return;

        LivingEntity target = AbilityUtil.getTargetEntity(entity, scaledRange(entity, 12), 1.3f);
        if (target == null || target == entity) return;

        target.hurt(ModDamageTypes.source(level, ModDamageTypes.BEYONDER_GENERIC, entity), baseDamage);
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
        applySanity(entity, target, 0.05f);

        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2f, 0.5f);
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 1.0f, 0.6f);
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6f, 1.6f);

        FxHandler.playBeam(serverLevel, "torture_whip_line", entity.getEyePosition().subtract(0, 0.45, 0), FxHandler.chest(target));
        FxHandler.playOnBody(serverLevel, "torture_whip_hit", target);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.attack(entity, 18)) return -1;
        return NPCAI.within(entity, 12) ? npcPick(entity, 2, 3) : npcFirst(entity, 2);
    }
}