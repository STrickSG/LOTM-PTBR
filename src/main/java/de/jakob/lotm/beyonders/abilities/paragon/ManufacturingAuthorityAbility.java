package de.jakob.lotm.beyonders.abilities.paragon;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.paragon.handler.ArtifactDesigns;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.gui.custom.manufacturing.ArtifactDesignMenu;
import de.jakob.lotm.gui.custom.manufacturing.ArtifactSummonMenu;
import de.jakob.lotm.gui.custom.manufacturing.IngredientSummonMenu;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ManufacturingAuthorityAbility extends SelectableAbility {
    private static final double SCHEMATIC_RADIUS = 20;
    private static final double SCHEMATIC_Y_RADIUS = 9;
    private static final int MAX_BLOCKS = 10000;

    public ManufacturingAuthorityAbility(String id) {
        super(id, 1f);
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeUsedInArtifact = false;
        canBeShared = false;
        cannotBeStolen = true;
        doesNotIncreaseDigestion = true;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.manufacturing_authority.ingredients",
                "ability.lotmcraft.manufacturing_authority.design",
                "ability.lotmcraft.manufacturing_authority.manufacture",
                "ability.lotmcraft.manufacturing_authority.schematic"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) return;
        switch (abilityIndex) {
            case 0 -> player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new IngredientSummonMenu(containerId, inventory),
                    Component.translatable("ability.lotmcraft.manufacturing_authority.ingredients")));
            case 1 -> player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new ArtifactDesignMenu(containerId, inventory),
                    Component.translatable("ability.lotmcraft.manufacturing_authority.design")));
            case 2 -> {
                if (ArtifactDesigns.get(player).isEmpty()) {
                    AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.manufacturing_authority.no_designs").withStyle(ChatFormatting.RED));
                    return;
                }
                player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new ArtifactSummonMenu(containerId, inventory),
                        Component.translatable("ability.lotmcraft.manufacturing_authority.manufacture")));
            }
            case 3 -> saveSchematic(player.serverLevel(), player);
        }
    }

    private static String encode(BlockState state) {
        StringBuilder encoded = new StringBuilder(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
        if (!state.getProperties().isEmpty()) {
            encoded.append("[");
            boolean first = true;
            for (var property : state.getProperties()) {
                if (!first) encoded.append(",");
                first = false;
                encoded.append(property.getName()).append("=").append(state.getValue(property));
            }
            encoded.append("]");
        }
        return encoded.toString();
    }

    private static void saveSchematic(ServerLevel level, ServerPlayer player) {
        Vec3 center = AbilityUtil.getTargetLocation(player, 50, 0.1f);
        List<BlockPos> blocks = AbilityUtil.getBlocksInEllipsoid(level, center, SCHEMATIC_RADIUS, SCHEMATIC_Y_RADIUS, true, true, false);
        Map<String, String> blockData = new HashMap<>();
        for (BlockPos pos : blocks) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.is(Blocks.BEDROCK)) continue;
            blockData.put(pos.getX() + "," + pos.getY() + "," + pos.getZ(), encode(state));
            if (blockData.size() >= MAX_BLOCKS) break;
        }
        if (blockData.isEmpty()) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.manufacturing_authority.empty_schematic").withStyle(ChatFormatting.RED));
            return;
        }
        ItemStack schematic = new ItemStack(ModItems.EXCAVATED_AREA_ITEM.get());
        schematic.set(ModDataComponents.EXCAVATED_BLOCKS, blockData);
        schematic.set(ModDataComponents.EXCAVATION_CENTER, center.x + "," + center.y + "," + center.z);
        if (!player.getInventory().add(schematic)) player.drop(schematic, false);
        level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.6f);
    }
}
