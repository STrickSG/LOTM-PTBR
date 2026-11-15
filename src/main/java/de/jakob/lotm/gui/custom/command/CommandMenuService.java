package de.jakob.lotm.gui.custom.command;

import com.mojang.authlib.GameProfile;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TeamComponent;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.CommandMenuDataPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.CohortUtil;
import de.jakob.lotm.util.helper.TeamUtils;
import de.jakob.lotm.util.helper.subordinates.SubordinateComponent;
import de.jakob.lotm.util.helper.subordinates.SubordinateIndex;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.*;

public class CommandMenuService {

    public static final int ACTION_FOLLOW = 0;
    public static final int ACTION_STAY = 1;
    public static final int ACTION_ATTACK_ON = 2;
    public static final int ACTION_ATTACK_OFF = 3;
    public static final int ACTION_HIGHLIGHT = 4;
    public static final int ACTION_RELEASE = 5;

    public static final int COHORT_REFRESH = 0;
    public static final int COHORT_KICK = 1;
    public static final int COHORT_LEAVE = 2;
    public static final int COHORT_DISBAND = 3;

    public static void open(ServerPlayer player, int tab) {
        PacketHandler.sendToPlayer(player, new CommandMenuDataPacket(true, tab, build(player)));
    }

    public static void refresh(ServerPlayer player) {
        PacketHandler.sendToPlayer(player, new CommandMenuDataPacket(false, -1, build(player)));
    }

    public static CommandMenuData build(ServerPlayer player) {
        return new CommandMenuData(buildSubordinates(player), buildCohort(player));
    }

    private static List<CommandMenuData.SubordinateRow> buildSubordinates(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        List<CommandMenuData.SubordinateRow> rows = new ArrayList<>();
        if (server == null) return rows;

        SubordinateIndex index = SubordinateIndex.get(server);
        for (Map.Entry<UUID, SubordinateIndex.Entry> e : index.forController(player.getUUID()).entrySet()) {
            UUID id = e.getKey();
            LivingEntity entity = SubordinateUtils.findLoaded(server, id);
            if (entity != null) {
                if (!entity.isAlive()) continue;
                if (!SubordinateUtils.isSubordinateOf(entity, player.getUUID())) {
                    index.remove(id);
                    continue;
                }
                SubordinateComponent component = entity.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
                index.update(entity, component);
            }
            SubordinateIndex.Entry entry = index.getEntry(id);
            if (entry == null) continue;
            boolean sameLevel = entity != null && entity.level() == player.level();
            int distance = sameLevel ? (int) Math.round(entity.distanceTo(player)) : -1;
            rows.add(new CommandMenuData.SubordinateRow(id, entry.name, entry.typeId, entry.pathway, entry.sequence,
                    entry.health, entry.maxHealth, entry.dimension, entry.pos, entity != null, distance,
                    entry.followMode, entry.shouldAttack));
        }
        rows.sort(Comparator.comparing((CommandMenuData.SubordinateRow r) -> !r.loaded())
                .thenComparingInt(r -> r.distance() < 0 ? Integer.MAX_VALUE : r.distance()));
        return rows;
    }

    private static CommandMenuData.CohortView buildCohort(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        boolean canLead = TeamUtils.isEligibleLeader(player);
        int ownMax = TeamUtils.getMaxTeamSize(BeyonderData.getSequence(player));
        TeamComponent team = TeamUtils.get(player);

        ServerPlayer leader;
        int role;
        if (team.isInTeam()) {
            leader = server == null ? null : server.getPlayerList().getPlayer(safeUUID(team.leaderUUID()));
            if (leader != null && !TeamUtils.get(leader).hasMember(player.getStringUUID())) {
                player.setData(ModAttachments.TEAM_COMPONENT.get(), new TeamComponent());
                return CommandMenuData.CohortView.none(canLead, ownMax);
            }
            role = CommandMenuData.ROLE_MEMBER;
        } else if (team.hasMembers()) {
            leader = player;
            role = CommandMenuData.ROLE_LEADER;
        } else {
            return CommandMenuData.CohortView.none(canLead, ownMax);
        }

        if (leader == null) {
            UUID leaderId = safeUUID(team.leaderUUID());
            CommandMenuData.MemberRow leaderRow = offlineRow(server, leaderId, true);
            return new CommandMenuData.CohortView(role, canLead, leaderRow, List.of(), 0, -1, false, false);
        }

        TeamComponent leaderTeam = TeamUtils.get(leader);
        List<CommandMenuData.MemberRow> members = new ArrayList<>();
        for (String uuid : leaderTeam.memberUUIDs()) {
            UUID id = safeUUID(uuid);
            if (id == null) continue;
            ServerPlayer member = server.getPlayerList().getPlayer(id);
            members.add(member != null ? onlineRow(member, false) : offlineRow(server, id, false));
        }
        members.sort(Comparator.comparing((CommandMenuData.MemberRow r) -> !r.online()).thenComparing(CommandMenuData.MemberRow::name));
        int leaderSeq = BeyonderData.getSequence(leader);
        return new CommandMenuData.CohortView(role, canLead, onlineRow(leader, true), members,
                TeamUtils.getMaxTeamSize(leaderSeq), leaderSeq, leaderTeam.isDamageFocus(), leaderTeam.isDamageAlleviation());
    }

    private static CommandMenuData.MemberRow onlineRow(ServerPlayer player, boolean leader) {
        boolean beyonder = BeyonderData.isBeyonder(player);
        return new CommandMenuData.MemberRow(player.getUUID(), player.getName().getString(), true,
                beyonder ? BeyonderData.getPathway(player) : "", beyonder ? BeyonderData.getSequence(player) : -1,
                player.getHealth(), player.getMaxHealth(), leader);
    }

    private static CommandMenuData.MemberRow offlineRow(MinecraftServer server, UUID id, boolean leader) {
        GameProfile profile = server == null || id == null ? null : CohortUtil.getPlayerFromUUID(server, id.toString());
        String name = profile != null ? profile.getName() : (id == null ? "?" : id.toString().substring(0, 8));
        return new CommandMenuData.MemberRow(id == null ? new UUID(0, 0) : id, name, false, "", -1, 0, 0, leader);
    }

    private static UUID safeUUID(String s) {
        try {
            return UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    // An empty target applies the action to every loaded subordinate
    public static void handleSubordinateAction(ServerPlayer player, Optional<UUID> target, int action) {
        MinecraftServer server = player.getServer();
        if (server == null) return;

        if (target.isEmpty()) {
            if (action == ACTION_RELEASE || action == ACTION_HIGHLIGHT) return;
            for (LivingEntity entity : SubordinateUtils.getLoadedSubordinates(player)) {
                apply(player, entity, action);
            }
            player.displayClientMessage(Component.translatable(switch (action) {
                case ACTION_FOLLOW -> "gui.lotm.subordinates.all_follow";
                case ACTION_STAY -> "gui.lotm.subordinates.all_stay";
                case ACTION_ATTACK_ON -> "gui.lotm.subordinates.all_attack_on";
                default -> "gui.lotm.subordinates.all_attack_off";
            }).withColor(0xD9A35A), true);
            refresh(player);
            return;
        }

        UUID id = target.get();
        if (action == ACTION_RELEASE) {
            LivingEntity loaded = SubordinateUtils.findLoaded(server, id);
            String name = loaded != null ? loaded.getDisplayName().getString() : nameOf(server, id);
            if (SubordinateUtils.release(server, id, player.getUUID())) {
                player.displayClientMessage(Component.translatable("gui.lotm.subordinates.released", name).withColor(0xD9A35A), true);
            }
            refresh(player);
            return;
        }

        LivingEntity entity = SubordinateUtils.findLoaded(server, id);
        if (entity == null || !SubordinateUtils.isSubordinateOf(entity, player.getUUID())) {
            refresh(player);
            return;
        }
        apply(player, entity, action);
        refresh(player);
    }

    private static String nameOf(MinecraftServer server, UUID id) {
        SubordinateIndex.Entry entry = SubordinateIndex.get(server).getEntry(id);
        return entry != null ? entry.name : "?";
    }

    private static void apply(ServerPlayer player, LivingEntity entity, int action) {
        SubordinateComponent component = entity.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
        switch (action) {
            case ACTION_FOLLOW -> {
                component.setFollowMode(true);
                component.setStayPos(null);
            }
            case ACTION_STAY -> {
                component.setFollowMode(false);
                component.setStayPos(entity.blockPosition());
                if (entity instanceof Mob mob) mob.getNavigation().stop();
            }
            case ACTION_ATTACK_ON -> component.setShouldAttack(true);
            case ACTION_ATTACK_OFF -> {
                component.setShouldAttack(false);
                if (entity instanceof Mob mob) mob.setTarget(null);
            }
            case ACTION_HIGHLIGHT -> {
                if (entity.level() == player.level()) SubordinateUtils.highlightFor(entity, player, 100);
            }
            default -> {
                return;
            }
        }
        if (player.getServer() != null) SubordinateIndex.get(player.getServer()).update(entity, component);
    }

    public static void handleCohortAction(ServerPlayer player, int action, Optional<UUID> target) {
        switch (action) {
            case COHORT_KICK -> {
                TeamComponent team = TeamUtils.get(player);
                if (target.isPresent() && !team.isInTeam() && team.hasMember(target.get().toString())) {
                    CohortUtil.removeMember(player, target.get());
                }
            }
            case COHORT_LEAVE -> {
                if (TeamUtils.get(player).isInTeam()) CohortUtil.leave(player);
            }
            case COHORT_DISBAND -> CohortUtil.disband(player);
            default -> {
            }
        }
        refresh(player);
    }
}
