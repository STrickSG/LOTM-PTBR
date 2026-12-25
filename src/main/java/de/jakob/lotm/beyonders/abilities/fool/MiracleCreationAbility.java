package de.jakob.lotm.beyonders.abilities.fool;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import de.jakob.lotm.network.packets.handlers.PendingSelectionRequests;
import de.jakob.lotm.network.packets.handlers.PendingTeleportRequests;
import de.jakob.lotm.network.packets.handlers.TeleportUse;
import de.jakob.lotm.rendering.MiracleWheelOverlay;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;


/* IDEAS:
CATEGORIES:
- Structure Summoning
- Calamity Creation
    - Meteor
    - Tornado
    - Earthquake
- Area Manipulation
    - Slow Time
    - Make the ground hot
    - Darkness
    - Forbid Godhood
    - Reverse Gravity
- Teleportation
- Target Manipulation
    - Make Target lost
- Other
 */
public class MiracleCreationAbility extends SelectableAbility {
    public static final String MIRACLE_SELECTION = "miracle_creation";
    private static final String[] STRUCTURE_MIRACLES = {"summon_village", "summon_end_city", "summon_pillager_outpost", "summon_desert_temple", "summon_evernight_church"};
    private static final String[] CALAMITY_MIRACLES = {"summon_meteor", "summon_tornados", "summon_volcano", "summon_lightning"};
    private static final String[] AREA_MIRACLES = {"reverse_gravity", "slow_time", "make_ground_hot", "darkness"};

    public MiracleCreationAbility(String id) {
        super(id, 5);
        canBeShared = false;
        canBeImitated = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(6000f, 2620f, 2100f));

        baseDamage = 1; //needed only to hook into multiplier
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("fool", 2));
    }

    @Override
    protected float getSpiritualityCost() {
        return 2100;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.miracle_creation.summon_structure",
                "ability.lotmcraft.miracle_creation.calamity_creation",
                "ability.lotmcraft.miracle_creation.area_manipulation",
                "ability.lotmcraft.miracle_creation.teleportation"
                //"ability.lotmcraft.miracle_creation.target_manipulation"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if(!(entity instanceof Player player)) return; // Will be handled later
        if(!level.isClientSide) {
            ServerPlayer serverPlayer = (ServerPlayer) player;
            switch (abilityIndex) {
                case 0 -> {
                    if(BeyonderData.isGriefingEnabled(entity)) PendingSelectionRequests.arm(serverPlayer, MIRACLE_SELECTION, 20 * 30, List.of(STRUCTURE_MIRACLES));
                }
                case 1 -> PendingSelectionRequests.arm(serverPlayer, MIRACLE_SELECTION, 20 * 30, List.of(CALAMITY_MIRACLES));
                case 2 -> PendingSelectionRequests.arm(serverPlayer, MIRACLE_SELECTION, 20 * 30, List.of(AREA_MIRACLES));
                case 3 -> PendingTeleportRequests.arm(serverPlayer, TeleportUse.TELEPORTATION, Double.POSITIVE_INFINITY, 20 * 30);
            }
            return; // Client-side only for opening the wheel
        }
        switch (abilityIndex) {
            case 0 -> {
                if(!BeyonderData.isGriefingEnabled(entity)) {
                    AbilityUtil.sendActionBar(player, Component.translatable("lotm.griefing_required").withColor(0xFF5555));

                    return;
                }
                MiracleWheelOverlay.getInstance().open(player, STRUCTURE_MIRACLES);
            }
            case 1 -> MiracleWheelOverlay.getInstance().open(player, CALAMITY_MIRACLES);
            case 2 -> MiracleWheelOverlay.getInstance().open(player, AREA_MIRACLES);
            case 3 -> ClientHandler.openCoordinateScreen(player, "teleportation");
        }
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return -1;
    }
}
