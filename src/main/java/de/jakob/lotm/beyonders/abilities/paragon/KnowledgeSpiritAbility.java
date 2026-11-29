package de.jakob.lotm.beyonders.abilities.paragon;

import de.jakob.lotm.beyonders.abilities.paragon.handler.ParagonVfx;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.paragon.handler.KnowledgeSpiritHandler;
import de.jakob.lotm.gui.custom.manufacturing.KnowledgeSpiritMenu;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class KnowledgeSpiritAbility extends SelectableAbility {
    public KnowledgeSpiritAbility(String id) {
        super(id, 3f);
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeShared = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 3));
    }

    @Override
    protected float getSpiritualityCost() {
        return 250;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.knowledge_spirit.corrupt_tome",
                "ability.lotmcraft.knowledge_spirit.infect",
                "ability.lotmcraft.knowledge_spirit.false_information"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) return;
        switch (abilityIndex) {
            case 0 -> {
                if (!KnowledgeSpiritHandler.isTome(player.getMainHandItem())) {
                    AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.knowledge_spirit.no_book").withStyle(ChatFormatting.RED));
                    return;
                }
                ParagonVfx.corruptTome(player);
                player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new KnowledgeSpiritMenu(containerId, inventory),
                        Component.translatable("ability.lotmcraft.knowledge_spirit.corrupt_tome")));
            }
            case 1 -> KnowledgeSpiritHandler.infect(player);
            case 2 -> KnowledgeSpiritHandler.prepareFalseInformation(player);
        }
    }
}
