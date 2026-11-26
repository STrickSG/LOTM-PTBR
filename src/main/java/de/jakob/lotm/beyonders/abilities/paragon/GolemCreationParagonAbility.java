package de.jakob.lotm.beyonders.abilities.paragon;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.paragon.handler.BodyModifications;
import de.jakob.lotm.beyonders.abilities.paragon.handler.GolemHandler;
import de.jakob.lotm.gui.custom.manufacturing.BodyModificationMenu;
import de.jakob.lotm.gui.custom.manufacturing.GolemCreationMenu;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class GolemCreationParagonAbility extends SelectableAbility {
    private static final int RANGE = 8;

    public GolemCreationParagonAbility(String id) {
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
        return new HashMap<>(Map.of("paragon", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.golem_creation.create",
                "ability.lotmcraft.golem_creation.modify",
                "ability.lotmcraft.golem_creation.shrink",
                "ability.lotmcraft.golem_creation.control"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) return;
        if (abilityIndex == 0) {
            player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new GolemCreationMenu(containerId, inventory),
                    Component.translatable("ability.lotmcraft.golem_creation.create")));
            return;
        }
        if (abilityIndex == 3) {
            GolemHandler.manage(player);
            return;
        }
        IronGolem golem = targetGolem(player);
        if (golem == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.golem_creation.no_golem").withStyle(ChatFormatting.RED));
            return;
        }
        if (abilityIndex == 1) {
            player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new BodyModificationMenu(containerId, inventory, golem),
                    Component.translatable("ability.lotmcraft.golem_creation.modify")), buf -> buf.writeVarInt(golem.getId()));
            return;
        }
        if (!BodyModifications.installed(golem).contains("size_manipulation")) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.golem_creation.no_size_manipulation").withStyle(ChatFormatting.RED));
            return;
        }
        level.playSound(null, golem.blockPosition(), SoundEvents.SHULKER_BOX_CLOSE, SoundSource.PLAYERS, 1f, 1f);
        ItemStack figurine = GolemHandler.shrink(golem);
        if (!player.getInventory().add(figurine)) player.drop(figurine, false);
    }

    private static IronGolem targetGolem(ServerPlayer player) {
        LivingEntity target = AbilityUtil.getTargetEntity(player, RANGE, 1.5f, true, true);
        if (!(target instanceof IronGolem golem)) return null;
        return player.isCreative() || GolemHandler.isOwnedBy(golem, player) ? golem : null;
    }
}
