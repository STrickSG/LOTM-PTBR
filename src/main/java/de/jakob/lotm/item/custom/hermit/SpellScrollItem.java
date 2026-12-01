package de.jakob.lotm.item.custom.hermit;

import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.beyonders.abilities.hermit.spells.HermitSpell;
import de.jakob.lotm.beyonders.abilities.hermit.spells.HermitSpells;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.item.HermitItems;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class SpellScrollItem extends Item {

    public static final int CHANT_TICKS = 8;
    public static final float OUTSIDER_POWER = 0.6f;

    public SpellScrollItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(HermitSpell spell, float power, int count) {
        ItemStack stack = new ItemStack(HermitItems.SPELL_SCROLL.get(), count);
        stack.set(ModDataComponents.HERMIT_SPELL, spell.id());
        stack.set(ModDataComponents.HERMIT_SPELL_POWER, power);
        return stack;
    }

    public static HermitSpell spell(ItemStack stack) {
        String id = stack.get(ModDataComponents.HERMIT_SPELL);
        return id == null ? null : HermitSpell.byId(id);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (spell(stack) == null) return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        if (!level.isClientSide) {
            level.playSound(null, player.blockPosition(), SoundEvents.EVOKER_PREPARE_ATTACK, SoundSource.PLAYERS, 0.6f, 1.6f);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(@NotNull ItemStack stack, @NotNull LivingEntity entity) {
        return CHANT_TICKS;
    }

    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return UseAnim.TOOT_HORN;
    }

    @Override
    public @NotNull ItemStack finishUsingItem(@NotNull ItemStack stack, @NotNull Level level, @NotNull LivingEntity entity) {
        HermitSpell spell = spell(stack);
        if (spell == null || !(level instanceof ServerLevel serverLevel)) return stack;
        float power = stack.getOrDefault(ModDataComponents.HERMIT_SPELL_POWER, 1f);
        if (!HermitUtil.isHermit(entity)) power *= BeyonderData.isBeyonder(entity) ? 0.75f : OUTSIDER_POWER;

        FxHandler.playOnEntity(serverLevel, "hermit_scroll_burn", entity, -0.35, 1);
        level.playSound(null, entity.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.7f, 1.5f);
        if (!HermitSpells.cast(spell, serverLevel, entity, power)) {
            HermitUtil.warn(entity, "lotm.hermit.no_target");
            return stack;
        }
        if (entity instanceof Player player) {
            player.getCooldowns().addCooldown(this, 25);
            if (!player.hasInfiniteMaterials()) stack.shrink(1);
        } else {
            stack.shrink(1);
        }
        HermitUtil.act(entity, "use_scroll");
        return stack;
    }

    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        HermitSpell spell = spell(stack);
        return spell == null ? super.getName(stack) : Component.translatable("item.lotmcraft.spell_scroll.named", Component.translatable(spell.key()));
    }

    @Override
    public boolean isFoil(@NotNull ItemStack stack) {
        return spell(stack) != null;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        HermitSpell spell = spell(stack);
        if (spell == null) return;
        tooltip.add(Component.translatable(spell.key() + ".description").withStyle(ChatFormatting.GRAY));
        float power = stack.getOrDefault(ModDataComponents.HERMIT_SPELL_POWER, 1f);
        tooltip.add(Component.translatable("item.lotmcraft.spell_scroll.power", String.format("%.2f", power)).withStyle(ChatFormatting.DARK_PURPLE));
        tooltip.add(Component.translatable("item.lotmcraft.spell_scroll.usage").withStyle(ChatFormatting.DARK_GRAY));
    }

    public static int sealColor(ItemStack stack) {
        HermitSpell spell = spell(stack);
        if (spell == null) return 0xFF9B5CF0;
        return switch (spell.sigil()) {
            case VIOLET -> 0xFF9B5CF0;
            case SCARLET -> 0xFFE0402A;
            case GOLD -> 0xFFF2C14E;
            case BLUE -> 0xFF4C8DFF;
            case GREEN -> 0xFF5ED37A;
            case WHITE -> 0xFFE8EEF8;
        };
    }
}
