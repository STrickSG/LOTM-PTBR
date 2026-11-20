package de.jakob.lotm.beyonders.abilities.paragon;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.paragon.handler.KnowledgeCraftingMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class KnowledgeParagonAbility extends Ability {
    public KnowledgeParagonAbility(String id) {
        super(id, 1f);
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeUsedInArtifact = false;
        canBeShared = false;
        doesNotIncreaseDigestion = true;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 9));
    }

    @Override
    protected float getSpiritualityCost() {
        return 5;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) return;
        player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new KnowledgeCraftingMenu(containerId, inventory, opener),
                Component.translatable("ability.lotmcraft.knowledge.crafting")));
    }
}
