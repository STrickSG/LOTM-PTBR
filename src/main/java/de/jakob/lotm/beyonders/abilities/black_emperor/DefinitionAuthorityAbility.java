package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.WaypointComponent;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthoritySupport;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.DefinitionUtil;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.Definitions;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.PortableChest;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenDefinitionScreenPacket;
import de.jakob.lotm.network.packets.toClient.OpenSubAbilityWheelPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class DefinitionAuthorityAbility extends SelectableAbility {

    private static final int RANGE = 24;
    private static final int MAX_AREAS = 16;
    private static final String SELECT = "ability.lotmcraft.definition_authority.select";

    private static final String[] ACTIONS = {
            "ability.lotmcraft.definition_authority_edicts.real",
            "ability.lotmcraft.definition_authority_edicts.substitute",
            "ability.lotmcraft.definition_authority_edicts.mind",
            "ability.lotmcraft.definition_authority_edicts.time",
            "ability.lotmcraft.definition_authority_edicts.corruption",
            "ability.lotmcraft.definition_authority_edicts.closed_universe",
            "ability.lotmcraft.definition_authority_edicts.cast_is_mine",
            "ability.lotmcraft.definition_authority_edicts.flow_of_time",
            "ability.lotmcraft.definition_authority_edicts.chest_is_portable",
            "ability.lotmcraft.definition_authority_edicts.define_area",
            "ability.lotmcraft.definition_authority_edicts.redefine_tool"
    };

    public DefinitionAuthorityAbility(String id) {
        super(id, 5f);

        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInArtifact = false;
        cannotBeStolen = true;
        canBeShared = false;
        canBeImitated = false;
        canBeUsedByNPC = false;
        doesNotIncreaseDigestion = false;

        hasDynamicCooldown = true;
        hasDynamicSpirituality = true;
        dynamicCooldown = new LinkedList<>(List.of(3, 5));
        dynamicSpirituality = new LinkedList<>(List.of(12000f, 4500f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("black_emperor", 1);
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{SELECT, ACTIONS[0]};
    }

    @Override
    public String[] getSequenceDependantAbilityNames(LivingEntity entity, int sequence) {
        String[] names = getAllAbilityNames();
        names[1] = ACTIONS[picked(entity)];
        return names;
    }

    @Override
    public String[] getWheelOptions() {
        return ACTIONS;
    }

    private int picked(LivingEntity entity) {
        return Math.max(0, Math.min(ACTIONS.length - 1, getPickedSubAbility(entity)));
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) return;

        if (selectedAbility == 0) {
            PacketHandler.sendToPlayer(player, new OpenSubAbilityWheelPacket(getId(), getPickedSubAbility(player)));
            AbilityCooldownComponent cooldown = player.getData(ModAttachments.COOLDOWN_COMPONENT);
            cooldown.setCooldown(getId(), 0);
            AbilityCooldownComponent.syncToClient(player);
            return;
        }

        castEdict(player, picked(player));
    }

    private static int range(LivingEntity entity) {
        return BeyonderData.getSequence(entity) <= 0 ? 48 : RANGE;
    }

    private void castEdict(ServerPlayer player, int edict) {
        LivingEntity target = AbilityUtil.getTargetEntity(player, AuthoritySupport.reach(player, range(player)), 3f, false, true);
        if (target == null && edict != 0 && edict != 6 && edict != 9 && edict != 10 && edict != 11) {
            AuthoritySupport.bar(player, "lotm.black_emperor.definition_authority.invalid_target");
            return;
        }
        if (target != null && target != player && !AbilityUtil.mayTarget(player, target)) {
            AuthoritySupport.bar(player, "lotm.black_emperor.definition_authority.you_may_not_define_that");
            return;
        }

        boolean shift = player.isShiftKeyDown();
        switch (edict) {
            case 0 -> Definitions.defineReal(player, target);
            case 1 -> Definitions.defineSubstitute(player, target);
            case 2 -> Definitions.defineMind(player, target, shift);
            case 3 -> Definitions.defineTime(player, target, shift);
            case 4 -> {
                if (Definitions.holdsCorruption(player)) {
                    Definitions.placeCorruption(player, target);
                } else {
                    Definitions.takeCorruption(player, target);
                }
            }
            case 5 -> Definitions.closeUniverse(player);
            case 6 -> Definitions.takeCast(player, target);
            case 7 -> Definitions.defineFlow(player, target, shift);
            case 8 -> PortableChest.use(player);
            case 9 -> defineArea(player);
            case 10 -> openTool(player);
        }
    }

    private void defineArea(ServerPlayer player) {
        BlockPos pos = AbilityUtil.getTargetBlock(player, range(player));
        WaypointComponent waypoints = player.getData(ModAttachments.WAYPOINT_COMPONENT);
        boolean replaced = waypoints.getWaypoints().size() >= MAX_AREAS;
        if (replaced) {
            waypoints.deleteWaypoint(waypoints.getWaypoints().getFirst());
        }

        waypoints.createWaypoint(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.serverLevel());
        AuthoritySupport.bar(player, "lotm.black_emperor.definition_authority.area_defined", pos.getX() + ", " + pos.getY() + ", " + pos.getZ());
        if (replaced) {
            AuthoritySupport.bar(player, "lotm.black_emperor.definition_authority.area_full");
        }
    }

    private void openTool(ServerPlayer player) {
        if (player.getOffhandItem().isEmpty()) {
            AuthoritySupport.bar(player, "lotm.black_emperor.definition_authority.no_offhand_item");
            return;
        }
        PacketHandler.sendToPlayer(player, new OpenDefinitionScreenPacket(DefinitionUtil.view(player, 5, player)));
    }
}
