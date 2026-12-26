package de.jakob.lotm.beyonders.artifacts;

import net.minecraft.world.entity.player.Inventory;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.attachments.DoorAuthorityData;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.paragon.passives.AppraisalPassiveAbility;
import de.jakob.lotm.beyonders.acting.ActingHandler;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.events.custom.ArtifactUsedEvent;
import de.jakob.lotm.gamerule.ModGameRules;
import de.jakob.lotm.beyonders.corruption.characteristic.CorruptedCharacteristics;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItemHandler;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.NotNull;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.jetbrains.annotations.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.core.BlockPos;
import de.jakob.lotm.block.ModBlocks;
import de.jakob.lotm.block.entity.ArtifactBlockEntity;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.ItemAbility;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import java.util.function.Predicate;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class SealedArtifactItem extends Item {

    private static final float[] SANITY_COST = {0.1f, 0.06f, 0.03f, 0.01f};
    private static final float[] UNSEAL_COST = {80000f, 20000f, 5000f, 1000f};

    public static boolean holdsNoCharacteristic(ItemStack stack) {
        if (stack.has(ModDataComponents.MANUFACTURED_EXPIRES)) return true;
        CustomData tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        return tag.contains("VoidSummonTime") || tag.copyTag().getBoolean("DivineManufactured");
    }

    public SealedArtifactItem(Properties properties) {
        super(properties);
    }

    private static void unseal(Player player, ItemStack stack, int grade) {
        float cost = UNSEAL_COST[grade];
        if (!BeyonderData.isBeyonder(player) || (!player.isCreative() && BeyonderData.getSpirituality(player) < cost)) {
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.sealed_artifact.unseal_failed", (int) cost).withStyle(ChatFormatting.RED));
            return;
        }
        if (!player.isCreative()) BeyonderData.reduceSpirituality(player, cost);
        stack.remove(ModDataComponents.SEALED_ARTIFACT_SEALED);
        stack.remove(ModDataComponents.SEALED_UNTIL);
        player.level().playSound(null, player.blockPosition(), SoundEvents.CHAIN_BREAK, player.getSoundSource(), 1.0f, 0.6f);
        AbilityUtil.sendActionBar(player, Component.translatable("lotm.sealed_artifact.unsealed").withStyle(ChatFormatting.GOLD));
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (isShield(stack) && !(ArtifactInfluenceHandler.isSealed(stack) && player.isShiftKeyDown())) {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }

        if(level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }

        if(!level.getGameRules().getBoolean(ModGameRules.ALLOW_ARTIFACTS)){
            player.setItemInHand(hand, ItemStack.EMPTY);

            return InteractionResultHolder.success(ItemStack.EMPTY);
        }

        DoorAuthorityData doorData = DoorAuthorityData.get((ServerLevel) level);
        if (doorData.isActive() && doorData.getEffectId().equalsIgnoreCase("strengthen")) {
            ParticleUtil.spawnParticles((ServerLevel) level, ParticleTypes.END_ROD, player.getEyePosition(), 40, .5, .05);
            return InteractionResultHolder.fail(stack);
        }

        SealedArtifactData data = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
        if (data == null || data.abilities().isEmpty()) {
            return InteractionResultHolder.fail(stack);
        }

        int grade = SealedArtifactHandler.getGrade(data.sequence());
        if (ArtifactInfluenceHandler.isSealed(stack) && player.isShiftKeyDown()) {
            unseal(player, stack, grade);
            return InteractionResultHolder.fail(stack);
        }

        return activate((ServerLevel) level, player, stack) ? InteractionResultHolder.success(stack) : InteractionResultHolder.fail(stack);
    }

    public static boolean activate(ServerLevel level, Player player, ItemStack stack) {
        SealedArtifactData data = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
        if (data == null) return false;
        return activate(level, player, stack, ArtifactToggleTracker.carried(data));
    }

    public static boolean activate(ServerLevel level, Player player, ItemStack stack, Predicate<ServerPlayer> present) {
        SealedArtifactData data = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
        if (data == null || data.abilities().isEmpty()) return false;
        int grade = SealedArtifactHandler.getGrade(data.sequence());
        if (ArtifactInfluenceHandler.refuses(player, data)) {
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.sealed_artifact.refuses").withStyle(ChatFormatting.DARK_RED));
            return false;
        }
        if (LivingArtifacts.refusesNow(player, stack)) return false;

        // Get the currently selected ability
        int selectedIndex = Math.min(stack.getOrDefault(ModDataComponents.SEALED_ARTIFACT_SELECTED, 0), data.abilities().size() - 1);

        Ability ability = data.abilities().get(selectedIndex);

        boolean beyonder = BeyonderData.isBeyonder(player);
        if (!ability.canUse(player, false, beyonder, false)) {
            return false;
        }

        AbilityUtil.setArtifactScaling(player, data.pathway(), data.sequence());

        // Use the ability
        ability.useAbility(level, player, beyonder && !LivingArtifacts.freeCast(stack), false, true, false);
        if (ability instanceof ToggleAbility toggle && player instanceof ServerPlayer serverPlayer) ArtifactToggleTracker.onActivated(serverPlayer, toggle, present);
        LivingArtifacts.onUsed(player, stack);
        if (!beyonder) player.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityAndSync(SANITY_COST[grade], player);
        ArtifactInfluenceHandler.onArtifactUsed((ServerPlayer) player, stack, data);
        NeoForge.EVENT_BUS.post(new ArtifactUsedEvent(player, stack, ability.getId()));

        // Apply Use-Only Negative Effects
        boolean appraised = AppraisalPassiveAbility.immuneTo(player, data.sequence()) || LivingArtifacts.blocksNegatives(stack);
        for (NegativeEffect effect : data.negativeEffect()) {
            if (!appraised && NegativeEffect.useOnlyTick.contains(effect.getType())) {
                effect.apply(player, true, List.of(data.pathway()), ArtifactInfluenceHandler.isSealed(stack), ArtifactInfluenceHandler.amplification(player));
            }
        }

        return true;
    }

    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        SealedArtifactData data = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
        Player player = context.getPlayer();
        if (data == null || data.type() != ArtifactAbilityType.BLOCK || player == null || !player.isShiftKeyDown()) return InteractionResult.PASS;
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        if (!level.getBlockState(pos).canBeReplaced()) return InteractionResult.FAIL;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        level.setBlockAndUpdate(pos, ModBlocks.ARTIFACT_BLOCK.get().defaultBlockState());
        if (level.getBlockEntity(pos) instanceof ArtifactBlockEntity artifact) artifact.setArtifact(stack.copyWithCount(1));
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.BLOCKS, 1f, 0.8f);
        stack.shrink(1);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean isBarVisible(@NotNull ItemStack stack) {
        return stack.has(ModDataComponents.SEALED_ARTIFACT_DATA) && ArtifactDurability.get(stack) < ArtifactDurability.max(stack);
    }

    @Override
    public int getBarWidth(@NotNull ItemStack stack) {
        int max = ArtifactDurability.max(stack);
        return max <= 0 ? 0 : Math.round(13f * ArtifactDurability.get(stack) / max);
    }

    @Override
    public int getBarColor(@NotNull ItemStack stack) {
        int max = ArtifactDurability.max(stack);
        float fraction = max <= 0 ? 0f : Math.max(0f, (float) ArtifactDurability.get(stack) / max);
        return Mth.hsvToRgb(fraction / 3f, 1f, 1f);
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        ArtifactDurability.tickItemEntity(entity);
        LivingArtifacts.tickWandering(entity);
        return false;
    }

    @Override
    public boolean canBeHurtBy(ItemStack stack, DamageSource source) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    public static boolean isShield(ItemStack stack) {
        SealedArtifactData data = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
        return data != null && data.type() == ArtifactAbilityType.ARMOR && bondedEquipment(stack).getItem() instanceof ShieldItem;
    }

    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return isShield(stack) ? UseAnim.BLOCK : super.getUseAnimation(stack);
    }

    @Override
    public int getUseDuration(@NotNull ItemStack stack, @NotNull LivingEntity entity) {
        return isShield(stack) ? 72000 : super.getUseDuration(stack, entity);
    }

    private static final float WEAPON_DAMAGE = 5f;
    private static final float WEAPON_SPEED = -2.4f;

    public static ItemStack bondedEquipment(ItemStack stack) {
        String bonded = stack.get(ModDataComponents.SEALED_ARTIFACT_BONDED);
        ResourceLocation id = bonded == null ? null : ResourceLocation.tryParse(bonded);
        if (id == null) return ItemStack.EMPTY;
        Item item = BuiltInRegistries.ITEM.get(id);
        return SealedArtifactHandler.isTypedBaseItem(item) ? new ItemStack(item) : ItemStack.EMPTY;
    }

    @Override
    public @NotNull ItemAttributeModifiers getDefaultAttributeModifiers(@NotNull ItemStack stack) {
        ItemStack equipment = bondedEquipment(stack);
        if (!equipment.isEmpty()) return equipment.getAttributeModifiers();
        SealedArtifactData data = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
        if (data == null || data.type() != ArtifactAbilityType.WEAPON) return super.getDefaultAttributeModifiers(stack);
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, WEAPON_DAMAGE, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, WEAPON_SPEED, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build();
    }

    @Override
    public boolean shouldCauseReequipAnimation(@NotNull ItemStack oldStack, @NotNull ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }

    @Override
    public boolean shouldCauseBlockBreakReset(@NotNull ItemStack oldStack, @NotNull ItemStack newStack) {
        return !ItemStack.isSameItem(oldStack, newStack);
    }

    @Override
    public boolean isEnchantable(@NotNull ItemStack stack) {
        return !bondedEquipment(stack).isEmpty() || super.isEnchantable(stack);
    }

    @Override
    public int getEnchantmentValue(@NotNull ItemStack stack) {
        ItemStack equipment = bondedEquipment(stack);
        return equipment.isEmpty() ? super.getEnchantmentValue(stack) : equipment.getItem().getEnchantmentValue(equipment);
    }

    @Override
    public boolean supportsEnchantment(@NotNull ItemStack stack, @NotNull Holder<Enchantment> enchantment) {
        ItemStack equipment = bondedEquipment(stack);
        return equipment.isEmpty() ? super.supportsEnchantment(stack, enchantment) : equipment.getItem().supportsEnchantment(equipment, enchantment);
    }

    @Override
    public boolean isPrimaryItemFor(@NotNull ItemStack stack, @NotNull Holder<Enchantment> enchantment) {
        ItemStack equipment = bondedEquipment(stack);
        return equipment.isEmpty() ? super.isPrimaryItemFor(stack, enchantment) : equipment.getItem().isPrimaryItemFor(equipment, enchantment);
    }

    @Override
    public boolean canPerformAction(@NotNull ItemStack stack, @NotNull ItemAbility itemAbility) {
        ItemStack equipment = bondedEquipment(stack);
        return equipment.isEmpty() ? super.canPerformAction(stack, itemAbility) : equipment.getItem().canPerformAction(equipment, itemAbility);
    }

    @Override
    public boolean canDisableShield(@NotNull ItemStack stack, @NotNull ItemStack shield, @NotNull LivingEntity entity, @NotNull LivingEntity attacker) {
        ItemStack equipment = bondedEquipment(stack);
        return equipment.isEmpty() ? super.canDisableShield(stack, shield, entity, attacker) : equipment.getItem().canDisableShield(equipment, shield, entity, attacker);
    }

    @Override
    public float getDestroySpeed(@NotNull ItemStack stack, @NotNull BlockState state) {
        ItemStack equipment = bondedEquipment(stack);
        return equipment.isEmpty() ? super.getDestroySpeed(stack, state) : equipment.getDestroySpeed(state);
    }

    @Override
    public boolean isCorrectToolForDrops(@NotNull ItemStack stack, @NotNull BlockState state) {
        ItemStack equipment = bondedEquipment(stack);
        return equipment.isEmpty() ? super.isCorrectToolForDrops(stack, state) : equipment.isCorrectToolForDrops(state);
    }

    @Override
    public @Nullable EquipmentSlot getEquipmentSlot(@NotNull ItemStack stack) {
        SealedArtifactData data = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
        if (data == null || data.type() != ArtifactAbilityType.ARMOR) return super.getEquipmentSlot(stack);
        String bonded = stack.get(ModDataComponents.SEALED_ARTIFACT_BONDED);
        ResourceLocation id = bonded == null ? null : ResourceLocation.tryParse(bonded);
        if (id != null && BuiltInRegistries.ITEM.get(id) instanceof ArmorItem armor) return armor.getEquipmentSlot();
        if (id != null && BuiltInRegistries.ITEM.get(id) instanceof ShieldItem) return EquipmentSlot.OFFHAND;
        return EquipmentSlot.CHEST;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);

        SealedArtifactData data = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
        if (data == null) return;

        if (!isAppraised(stack)) {
            addDivider(tooltipComponents);
            tooltipComponents.add(Component.translatable("lotm.sealed_artifact.unappraised").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            return;
        }

        int selectedIndex = stack.getOrDefault(ModDataComponents.SEALED_ARTIFACT_SELECTED, 0);
        Ability selectedAbility = selectedIndex < data.abilities().size() ? data.abilities().get(selectedIndex) : null;
        int pathwayColor = BeyonderData.pathwayInfos.get(data.pathway()).color();

        addDivider(tooltipComponents);
        addPathwayInfo(tooltipComponents, data, pathwayColor);
        tooltipComponents.add(label("lotm.sealed_artifact.grade")
                .append(Component.literal(String.valueOf(SealedArtifactHandler.getGrade(data.sequence()))).withColor(pathwayColor)));
        tooltipComponents.add(label("lotm.sealed_artifact.durability")
                .append(Component.literal(ArtifactDurability.get(stack) + " / " + ArtifactDurability.max(stack)).withColor(pathwayColor)));
        tooltipComponents.add(label("lotm.sealed_artifact.ability_type")
                .append(Component.translatable(data.type().translationKey()).withColor(pathwayColor)));
        if (ArtifactInfluenceHandler.isSealed(stack)) {
            tooltipComponents.add(Component.translatable("lotm.sealed_artifact.sealed_state").withStyle(ChatFormatting.AQUA));
        }
        if (LivingArtifacts.isLiving(stack)) {
            LivingArtifacts.Mood mood = LivingArtifacts.moodLevel(stack);
            ChatFormatting moodColor = mood == LivingArtifacts.Mood.HIGH ? ChatFormatting.GOLD : mood == LivingArtifacts.Mood.LOW ? ChatFormatting.DARK_RED : ChatFormatting.GRAY;
            tooltipComponents.add(Component.translatable("lotm.sealed_artifact.living").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
            tooltipComponents.add(label("lotm.sealed_artifact.mood")
                    .append(Component.translatable("lotm.living_artifact.mood." + mood.name().toLowerCase(Locale.ROOT)).withStyle(moodColor))
                    .append(Component.literal(" (" + LivingArtifacts.mood(stack) + ")").withStyle(ChatFormatting.DARK_GRAY)));
            MutableComponent desires = label("lotm.sealed_artifact.desires");
            List<String> wanted = LivingArtifacts.desires(stack);
            for (int i = 0; i < wanted.size(); i++) {
                if (i > 0) desires.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
                desires.append(Component.translatable("lotm.living_artifact.desire." + wanted.get(i)).withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            tooltipComponents.add(desires);
        }
        if (selectedAbility != null) addSelectedAbility(tooltipComponents, selectedAbility, pathwayColor);
        addDivider(tooltipComponents);
        addAbilityList(tooltipComponents, data, pathwayColor);
        addDivider(tooltipComponents);
        addNegativeEffects(tooltipComponents, data);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected){
        if (level.isClientSide) return;

        if (!(entity instanceof ServerPlayer player)) return;

        if (stack.has(ModDataComponents.SEALED_ARTIFACT_DATA) && !stack.has(ModDataComponents.SEALED_ARTIFACT_NAME)) {
            stack.set(ModDataComponents.SEALED_ARTIFACT_NAME, SealedArtifactHandler.artifactName(stack));
        }
        if (player.tickCount % 20 == 0) ArtifactDurability.regen(stack, level.getGameTime());

        boolean generated = stack.getOrDefault(ModDataComponents.SEALED_ARTIFACT_GENERATED, false);
        if (generated) return;

        String baseType = stack.get(ModDataComponents.SEALED_ARTIFACT_BASE_TYPE);
        Integer sequence = stack.get(ModDataComponents.SEALED_ARTIFACT_GENERATED_SEQ);
        String path = stack.get(ModDataComponents.SEALED_ARTIFACT_GENERATED_PATH);

        if(baseType == null || sequence == null || path == null) return;

        if (ArtifactForging.active(player)) return;
        ArtifactForging.start(player, 0.9f, success -> resolve(stack, player, !success));
    }

    private static int slotOf(ServerPlayer player, ItemStack stack) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) if (inventory.getItem(i) == stack) return i;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack candidate = inventory.getItem(i);
            if (ItemStack.isSameItemSameComponents(candidate, stack) && !candidate.getOrDefault(ModDataComponents.SEALED_ARTIFACT_GENERATED, false)) return i;
        }
        return -1;
    }

    private void resolve(ItemStack original, ServerPlayer player, boolean failed) {
        int slot = slotOf(player, original);
        if (slot < 0) return;
        ItemStack stack = player.getInventory().getItem(slot);
        if (stack.getOrDefault(ModDataComponents.SEALED_ARTIFACT_GENERATED, false)) return;
        ServerLevel level = player.serverLevel();
        Integer sequence = stack.get(ModDataComponents.SEALED_ARTIFACT_GENERATED_SEQ);
        String path = stack.get(ModDataComponents.SEALED_ARTIFACT_GENERATED_PATH);
        if (sequence == null || path == null) return;

        if(!failed){
            SealedArtifactData data = stack.has(ModDataComponents.SEALED_ARTIFACT_DATA) ? stack.get(ModDataComponents.SEALED_ARTIFACT_DATA)
                    : SealedArtifactHandler.createForStack(path, sequence, stack, CorruptedCharacteristics.isCorrupted(stack) ? 1 : 0);

            stack.set(ModDataComponents.SEALED_ARTIFACT_DATA, data);
            if (!stack.has(ModDataComponents.SEALED_ARTIFACT_NAME)) stack.set(ModDataComponents.SEALED_ARTIFACT_NAME, SealedArtifactHandler.artifactName(stack));
            stack.set(ModDataComponents.SEALED_ARTIFACT_GENERATED, true);
            ActingHandler.onActingEvent(player, "create_sealed_artifact");
        }
        else{
            ItemStack newStack = new ItemStack(Objects.requireNonNull(BeyonderCharacteristicItemHandler
                    .selectCharacteristicOfPathwayAndSequence(path, sequence)));
            CorruptedCharacteristics.copy(stack, newStack);

            level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_PLACE, player.getSoundSource(), 1.0f, 1.0f);
            player.closeContainer();
            Vec3 explosionPos = player.position().add(0, player.getBbHeight() / 2, 0);
            ServerScheduler.scheduleDelayed(10, () -> EffectManager.playEffect(EffectIds.ARTIFACT_EXPLOSION, explosionPos.x, explosionPos.y, explosionPos.z, level));
            player.setDeltaMovement(new Vec3(level.random.nextDouble(), .65, level.random.nextDouble()).normalize());
            player.hurtMarked = true;
            player.getInventory().setItem(slot, newStack);
        }

    }


    private void addPathwayInfo(List<Component> tooltip, SealedArtifactData data, int pathwayColor) {
        tooltip.add(
                label("lotm.pathway")
                        .append(Component.translatable("lotm.pathway." + data.pathway()).withColor(pathwayColor))
        );
        tooltip.add(
                label("lotm.sequence")
                        .append(Component.literal(String.valueOf(data.sequence())).withColor(pathwayColor))
        );
    }

    private void addSelectedAbility(List<Component> tooltip, Ability ability, int pathwayColor) {
        tooltip.add(Component.empty());
        tooltip.add(
                Component.literal("✦ ").withColor(pathwayColor)
                        .append(Component.translatable("lotm.sealed_artifact.selected_ability")
                                .withStyle(ChatFormatting.GRAY))
                        .append(Component.literal(" › ").withStyle(ChatFormatting.DARK_GRAY))
                        .append(Component.translatable("lotmcraft." + ability.getId())
                                .withStyle(ChatFormatting.WHITE))
        );
        tooltip.add(Component.empty());
    }

    private void addAbilityList(List<Component> tooltip, SealedArtifactData data, int pathwayColor) {
        tooltip.add(sectionHeader("lotm.sealed_artifact.abilities", pathwayColor));

        for (Ability ability : data.abilities()) {
            tooltip.add(
                    Component.literal("  ▸ ").withColor(pathwayColor)
                            .append(Component.translatable("lotmcraft." + ability.getId())
                                    .withStyle(ChatFormatting.WHITE))
            );
        }
    }

    private void addNegativeEffects(List<Component> tooltip, SealedArtifactData data) {
        tooltip.add(sectionHeader("lotm.sealed_artifact.negative_effect", ChatFormatting.DARK_RED));

        for (NegativeEffect effect : data.negativeEffect()) {
            tooltip.add(
                    Component.literal("  ▸ ").withStyle(ChatFormatting.DARK_RED)
                            .append(effect.getDisplayName().copy().withStyle(ChatFormatting.RED))
            );
        }
    }

    // ── Tooltip Helpers ─────────────────────────────────────────────────

    private static void addDivider(List<Component> tooltip) {
        tooltip.add(
                Component.literal("─────────────────")
                        .withStyle(ChatFormatting.DARK_GRAY)
                        .withStyle(ChatFormatting.BOLD)
        );
    }

    private static MutableComponent sectionHeader(String key, int color) {
        return Component.literal("◆ ").withColor(color)
                .append(Component.translatable(key).withStyle(ChatFormatting.GRAY));
    }

    private static MutableComponent sectionHeader(String key, ChatFormatting color) {
        return Component.literal("◆ ").withStyle(color)
                .append(Component.translatable(key).withStyle(ChatFormatting.GRAY));
    }

    private static MutableComponent label(String key) {
        return Component.translatable(key)
                .withStyle(ChatFormatting.GRAY)
                .append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY));
    }

    private boolean itemInAnvilOutputSlot(Player player, ItemStack stack){
        if (player != null && player.containerMenu instanceof AnvilMenu anvil) {
            if (anvil.getSlot(2).getItem() == stack) {
                return true;
            }
        }
        return false;
    }


    @Override
    public @NotNull Component getName(ItemStack stack) {
        SealedArtifactData data = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
        if (data == null) {
            return Component.translatable(this.getDescriptionId(stack));
        }

        String baseType = stack.getOrDefault(ModDataComponents.SEALED_ARTIFACT_BASE_TYPE, "item");
        String randomName = stack.get(ModDataComponents.SEALED_ARTIFACT_NAME);
        MutableComponent named = SealedArtifactHandler.nameComponent(randomName, baseType, isAppraised(stack) ? data : null);
        if (named != null) {
            return isAppraised(stack) ? named.withColor(BeyonderData.pathwayInfos.get(data.pathway()).color()) : named;
        }
        if (!isAppraised(stack)) {
            return Component.translatable("lotm.sealed_artifact.unappraised_name", Component.translatable("lotm.sealed_artifact.type." + baseType));
        }
        String pathway = data.pathway();

        int color = BeyonderData.pathwayInfos.get(pathway).color();

        // Fall back to generic name if no specific translation exists
        return Component.translatable("lotm.sealed_artifact.generic",
                        Component.translatable("lotm.sealed_artifact.type." + baseType),
                        Component.translatable("lotm.sealed_artifact.pathway." + pathway + "_1"))
                .withColor(color);
    }

    public static boolean isAppraised(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.SEALED_ARTIFACT_APPRAISED, false);
    }

    /**
     * Switches to the next ability in the sealed artifact
     */
    public static void switchAbility(ItemStack stack) {
        SealedArtifactData data = stack.get(ModDataComponents.SEALED_ARTIFACT_DATA);
        if (data == null || data.abilities().size() <= 1) {
            return;
        }

        int current = stack.getOrDefault(ModDataComponents.SEALED_ARTIFACT_SELECTED, 0);
        int next = (current + 1) % data.abilities().size();
        stack.set(ModDataComponents.SEALED_ARTIFACT_SELECTED, next);
    }
}