package de.jakob.lotm.util.helper;

import com.mojang.authlib.GameProfile;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TeamComponent;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.PendingTeamInvitePacket;
import de.jakob.lotm.network.packets.toClient.SyncSharedAbilitiesDataPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.GameProfileCache;
import net.minecraft.world.entity.LivingEntity;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class CohortUtil {

    // Pending invites: leaderUUID -> (targetUUID -> expiry time ms)
    public static final Map<UUID, Map<UUID, Long>> pendingInvites = new ConcurrentHashMap<>();
    public static final long INVITE_TIMEOUT = 30_000L;

    public static boolean checkEligible(ServerPlayer player) {
        if (!TeamUtils.isEligibleLeader(player)) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.cohort_util.only_red_priest_beyonders_at_sequence", "Only Red Priest Beyonders at Sequence %s or higher can lead a cohort.", String.valueOf(TeamUtils.LEADER_SEQUENCE)).withStyle(ChatFormatting.RED));
            return false;
        }
        return true;
    }

    private static ServerPlayer onlinePlayer(MinecraftServer server, String uuid) {
        try {
            return server.getPlayerList().getPlayer(UUID.fromString(uuid));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static boolean isActiveMember(ServerPlayer player, TeamComponent team) {
        if (!team.isInTeam()) return false;
        ServerPlayer leader = onlinePlayer(player.getServer(), team.leaderUUID());
        return leader == null || TeamUtils.get(leader).hasMember(player.getStringUUID());
    }

    public static int addMember(ServerPlayer leader, ServerPlayer target) {
        if (!checkEligible(leader)) return 0;
        if (leader.equals(target)) {
            AbilityUtil.sendActionBar(leader, Component.translatableWithFallback("lotmcraft.text.you_cannot_invite_yourself", "You cannot invite yourself.").withStyle(ChatFormatting.RED));
            return 0;
        }

        TeamComponent leaderTeam = TeamUtils.get(leader);
        if (leaderTeam.isInTeam()) {
            if (isActiveMember(leader, leaderTeam)) {
                AbilityUtil.sendActionBar(leader, Component.translatableWithFallback("lotmcraft.msg.cohort_util.you_are_part_of_another_cohort", "You are part of another cohort. Leave it before recruiting your own.").withStyle(ChatFormatting.RED));
                return 0;
            }
            leader.setData(ModAttachments.TEAM_COMPONENT.get(), new TeamComponent());
            leaderTeam = TeamUtils.get(leader);
        }

        int maxSize = TeamUtils.getMaxTeamSize(BeyonderData.getSequence(leader));
        if (leaderTeam.hasMember(target.getStringUUID())) {
            TeamComponent targetTeam = TeamUtils.get(target);
            if (!leader.getStringUUID().equals(targetTeam.leaderUUID())) {
                leader.setData(ModAttachments.TEAM_COMPONENT.get(), leaderTeam.removeMember(target.getStringUUID()));
                leaderTeam = TeamUtils.get(leader);
            } else {
                AbilityUtil.sendActionBar(leader, Component.translatableWithFallback("lotmcraft.msg.cohort_util.s_is_already_in_your_cohort", "%s is already in your cohort.", target.getName().getString()).withStyle(ChatFormatting.RED));
                return 0;
            }
        }

        if (leaderTeam.memberCount() >= maxSize) {
            AbilityUtil.sendActionBar(leader, Component.translatableWithFallback("lotmcraft.msg.cohort_util.your_cohort_is_full_s_members", "Your cohort is full (%s members max at your Sequence).", String.valueOf(maxSize)).withStyle(ChatFormatting.RED));
            return 0;
        }

        TeamComponent targetTeam = TeamUtils.get(target);
        if (targetTeam.hasMembers()) {
            AbilityUtil.sendActionBar(leader, Component.translatableWithFallback("lotmcraft.msg.cohort_util.s_leads_a_cohort_of_their", "%s leads a cohort of their own.", target.getName().getString()).withStyle(ChatFormatting.RED));
            return 0;
        }
        if (targetTeam.isInTeam()) {
            if (isActiveMember(target, targetTeam)) {
                AbilityUtil.sendActionBar(leader, Component.translatableWithFallback("lotmcraft.msg.cohort_util.s_is_already_in_another_cohort", "%s is already in another cohort.", target.getName().getString()).withStyle(ChatFormatting.RED));
                return 0;
            }
            target.setData(ModAttachments.TEAM_COMPONENT.get(), new TeamComponent());
        }

        if (hasPendingInvite(target.getUUID(), leader.getUUID())) {
            removePendingInvite(target.getUUID(), leader.getUUID());
            if (TeamUtils.addMember(leader, target)) {
                AbilityUtil.sendActionBar(leader, Component.translatableWithFallback("lotmcraft.msg.cohort_util.s_joined_your_cohort", "%s joined your cohort.", target.getName().getString()).withStyle(s -> s.withColor(0x4CAF50)));
                AbilityUtil.sendActionBar(target, Component.translatableWithFallback("lotmcraft.msg.cohort_util.you_joined_s_s_cohort", "You joined %s's cohort.", leader.getName().getString()).withStyle(s -> s.withColor(0x4CAF50)));
                return 1;
            }
            return 0;
        }

        addPendingInvite(leader.getUUID(), target.getUUID());
        PacketHandler.sendToPlayer(target, new PendingTeamInvitePacket(leader.getUUID(), leader.getName().getString()));
        AbilityUtil.sendActionBar(leader, Component.translatableWithFallback("lotmcraft.msg.cohort_util.cohort_invite_sent_to_s", "Cohort invite sent to %s.", target.getName().getString()).withStyle(s -> s.withColor(0x2196F3)));
        return 1;
    }

    public static int removeMember(ServerPlayer sender, ServerPlayer target) {
        TeamComponent senderTeam = TeamUtils.get(sender);
        if (senderTeam.hasMember(target.getStringUUID())) {
            TeamUtils.removeMember(sender, target);
            sender.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.cohort_util.removed_s_from_your_cohort", "Removed %s from your cohort.", target.getName().getString()).withStyle(s -> s.withColor(0xFF9800)), false);
            AbilityUtil.sendActionBar(target, Component.translatableWithFallback("lotmcraft.msg.cohort_util.you_were_removed_from_s_s", "You were removed from %s's cohort.", sender.getName().getString()).withStyle(s -> s.withColor(0xFF9800)));
            return 1;
        }
        AbilityUtil.sendActionBar(sender, Component.translatableWithFallback("lotmcraft.msg.cohort_util.s_is_not_in_your_cohort", "%s is not in your cohort.", target.getName().getString()).withStyle(ChatFormatting.RED));
        return 0;
    }

    public static int removeMember(ServerPlayer sender, UUID memberId) {
        ServerPlayer online = sender.getServer().getPlayerList().getPlayer(memberId);
        if (online != null) return removeMember(sender, online);

        TeamComponent senderTeam = TeamUtils.get(sender);
        if (!senderTeam.hasMember(memberId.toString())) {
            AbilityUtil.sendActionBar(sender, Component.translatableWithFallback("lotmcraft.msg.cohort_util.that_player_is_not_in_your", "That player is not in your cohort.").withStyle(ChatFormatting.RED));
            return 0;
        }
        TeamComponent updated = senderTeam.removeMember(memberId.toString());
        if (!updated.hasMembers()) updated = updated.setDamageFocus(false);
        sender.setData(ModAttachments.TEAM_COMPONENT.get(), updated);
        TeamUtils.syncToTeam(sender);
        GameProfile profile = getPlayerFromUUID(sender.getServer(), memberId.toString());
        String name = profile != null ? profile.getName() : memberId.toString();
        sender.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.cohort_util.removed_s_from_your_cohort", "Removed %s from your cohort.", String.valueOf(name)).withStyle(s -> s.withColor(0xFF9800)), false);
        return 1;
    }

    public static int removeMember(ServerPlayer sender, GameProfile target) {
        return removeMember(sender, target.getId());
    }

    public static int leave(ServerPlayer sender) {
        TeamComponent senderTeam = TeamUtils.get(sender);
        if (!senderTeam.isInTeam()) {
            if (senderTeam.hasMembers()) {
                return disband(sender);
            }
            AbilityUtil.sendActionBar(sender, Component.translatableWithFallback("lotmcraft.msg.cohort_util.you_are_not_in_a_cohort", "You are not in a cohort.").withStyle(ChatFormatting.RED));
            return 0;
        }

        ServerPlayer leader = onlinePlayer(sender.getServer(), senderTeam.leaderUUID());
        if (leader != null) {
            TeamUtils.removeMember(leader, sender);
            AbilityUtil.sendActionBar(leader, Component.translatableWithFallback("lotmcraft.msg.cohort_util.s_left_your_cohort", "%s left your cohort.", sender.getName().getString()).withStyle(s -> s.withColor(0xFF9800)));
        } else {
            sender.setData(ModAttachments.TEAM_COMPONENT.get(), new TeamComponent());
            PacketHandler.sendToPlayer(sender, emptySharedSync());
        }

        sender.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.cohort_util.you_left_the_cohort", "You left the cohort.").withStyle(s -> s.withColor(0xFF9800)), false);
        return 1;
    }

    public static int disband(ServerPlayer sender) {
        TeamComponent senderTeam = TeamUtils.get(sender);
        if (senderTeam.isInTeam()) {
            AbilityUtil.sendActionBar(sender, Component.translatableWithFallback("lotmcraft.msg.cohort_util.only_the_cohort_leader_can_disband", "Only the cohort leader can disband it. Use /rteam leave to leave.").withStyle(ChatFormatting.RED));
            return 0;
        }
        if (!senderTeam.hasMembers()) {
            AbilityUtil.sendActionBar(sender, Component.translatableWithFallback("lotmcraft.msg.cohort_util.you_do_not_have_a_cohort", "You do not have a cohort to disband.").withStyle(ChatFormatting.RED));
            return 0;
        }

        for (String uuid : senderTeam.memberUUIDs()) {
            ServerPlayer member = onlinePlayer(sender.getServer(), uuid);
            if (member != null) {
                AbilityUtil.sendActionBar(member, Component.translatableWithFallback("lotmcraft.msg.cohort_util.s_disbanded_the_cohort", "%s disbanded the cohort.", sender.getName().getString()).withStyle(s -> s.withColor(0xF44336)));
            }
        }
        TeamUtils.disbandTeam(sender, sender.getServer());
        sender.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.cohort_util.your_cohort_has_been_disbanded", "Your cohort has been disbanded.").withStyle(s -> s.withColor(0xF44336)), false);
        return 1;
    }

    // Online: {uuid, name, pathway, sequence}, offline: {uuid, name}
    public static List<String[]> getALlPlayers(LivingEntity leader) {
        List<String[]> list = new ArrayList<>();
        if (leader.getServer() == null) return list;
        TeamComponent team = leader.getData(ModAttachments.TEAM_COMPONENT.get());
        if (team.isInTeam() && !team.leaderUUID().equals(leader.getStringUUID())) return list;
        for (String uuid : team.memberUUIDs()) {
            ServerPlayer member = onlinePlayer(leader.getServer(), uuid);
            if (member != null) {
                list.add(new String[]{member.getStringUUID(), member.getName().getString(), BeyonderData.getPathway(member), String.valueOf(BeyonderData.getSequence(member))});
            } else {
                GameProfile profile = getPlayerFromUUID(leader.getServer(), uuid);
                list.add(new String[]{uuid, profile != null ? profile.getName() : uuid});
            }
        }
        return list;
    }

    public static List<ServerPlayer> getOnlineMembers(ServerPlayer leader) {
        List<ServerPlayer> list = new ArrayList<>();
        TeamComponent team = TeamUtils.get(leader);
        if (team.isInTeam()) return list;
        for (String uuid : team.memberUUIDs()) {
            ServerPlayer member = onlinePlayer(leader.getServer(), uuid);
            if (member != null && leader.getStringUUID().equals(TeamUtils.get(member).leaderUUID())) list.add(member);
        }
        return list;
    }

    // get player's name if they are offline
    public static GameProfile getPlayerFromUUID(MinecraftServer server, String uuid) {
        GameProfileCache profileCache = server.getProfileCache();
        if (profileCache == null) return null;
        try {
            return profileCache.get(UUID.fromString(uuid)).orElse(null);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    // ===== Admin commands =====

    public static int adminReset(ServerPlayer target, ServerPlayer source) {
        TeamComponent team = TeamUtils.get(target);

        if (team.hasMembers()) {
            TeamUtils.disbandTeam(target, target.getServer());
        }
        if (team.isInTeam()) {
            ServerPlayer leader = onlinePlayer(target.getServer(), team.leaderUUID());
            if (leader != null && TeamUtils.get(leader).hasMember(target.getStringUUID())) {
                TeamUtils.removeMember(leader, target);
            }
        }

        target.setData(ModAttachments.TEAM_COMPONENT.get(), new TeamComponent());
        PacketHandler.sendToPlayer(target, emptySharedSync());

        String message = "Reset team data for " + target.getName().getString() + ".";
        if (source != null) source.sendSystemMessage(Component.literal(message).withStyle(s -> s.withColor(0x4CAF50)), true);
        AbilityUtil.sendActionBar(target, Component.translatableWithFallback("lotmcraft.msg.cohort_util.an_admin_has_reset_your_cohort", "An admin has reset your cohort status.").withStyle(s -> s.withColor(0xFF9800)));
        return 1;
    }

    public static int adminInfo(ServerPlayer target, ServerPlayer source) {
        if (source == null) return 0;
        TeamComponent team = TeamUtils.get(target);
        String name = target.getName().getString();

        if (!team.isInTeam() && !team.hasMembers()) {
            source.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.cohort_util.s_is_not_in_any_cohort", "%s is not in any cohort.", String.valueOf(name)), false);
            return 1;
        }

        if (team.isInTeam()) {
            ServerPlayer leader = onlinePlayer(source.getServer(), team.leaderUUID());
            String leaderName = leader != null ? leader.getName().getString() : "offline (" + team.leaderUUID() + ")";
            source.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.cohort_util.s_is_a_member_of_s", "%s is a member of %s's cohort.", String.valueOf(name), String.valueOf(leaderName)), false);
        } else {
            StringJoiner joiner = new StringJoiner(", ");
            for (String uuid : team.memberUUIDs()) {
                ServerPlayer member = onlinePlayer(source.getServer(), uuid);
                joiner.add(member != null ? member.getName().getString() : "offline(" + uuid + ")");
            }
            source.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.cohort_util.s_leads_a_cohort_with_s", "%s leads a cohort with %s member(s): %s", String.valueOf(name), String.valueOf(team.memberCount()), String.valueOf(joiner)), false);
        }
        return 1;
    }

    // ===== Invite management =====

    public static void acceptInvite(ServerPlayer accepter, UUID leaderUUID) {
        if (!hasPendingInvite(leaderUUID, accepter.getUUID())) {
            AbilityUtil.sendActionBar(accepter, Component.translatableWithFallback("lotmcraft.text.no_pending_invite_from_that_player", "No pending invite from that player.").withStyle(s -> s.withColor(0xF44336)));
            return;
        }
        removePendingInvite(leaderUUID, accepter.getUUID());

        ServerPlayer leader = accepter.getServer().getPlayerList().getPlayer(leaderUUID);
        if (leader == null) {
            AbilityUtil.sendActionBar(accepter, Component.translatableWithFallback("lotmcraft.text.the_leader_is_no_longer_online", "The leader is no longer online.").withStyle(s -> s.withColor(0xF44336)));
            return;
        }

        TeamComponent own = TeamUtils.get(accepter);
        if (own.hasMembers()) {
            AbilityUtil.sendActionBar(accepter, Component.translatableWithFallback("lotmcraft.msg.cohort_util.disband_your_own_cohort_before_joining", "Disband your own cohort before joining another.").withStyle(s -> s.withColor(0xF44336)));
            return;
        }
        if (own.isInTeam()) {
            if (isActiveMember(accepter, own)) {
                AbilityUtil.sendActionBar(accepter, Component.translatableWithFallback("lotmcraft.msg.cohort_util.leave_your_current_cohort_before_joining", "Leave your current cohort before joining another.").withStyle(s -> s.withColor(0xF44336)));
                return;
            }
            accepter.setData(ModAttachments.TEAM_COMPONENT.get(), new TeamComponent());
        }

        if (!TeamUtils.addMember(leader, accepter)) {
            AbilityUtil.sendActionBar(accepter, Component.translatableWithFallback("lotmcraft.msg.cohort_util.could_not_join_the_cohort_it", "Could not join the cohort (it may be full).").withStyle(s -> s.withColor(0xF44336)));
            return;
        }

        AbilityUtil.sendActionBar(accepter, Component.translatableWithFallback("lotmcraft.msg.cohort_util.you_joined_s_s_cohort", "You joined %s's cohort.", leader.getName().getString()).withStyle(s -> s.withColor(0x4CAF50)));
        AbilityUtil.sendActionBar(leader, Component.translatableWithFallback("lotmcraft.msg.cohort_util.s_joined_your_cohort", "%s joined your cohort.", accepter.getName().getString()).withStyle(s -> s.withColor(0x4CAF50)));
    }

    public static void declineInvite(ServerPlayer decliner, UUID leaderUUID) {
        removePendingInvite(leaderUUID, decliner.getUUID());
        AbilityUtil.sendActionBar(decliner, Component.translatableWithFallback("lotmcraft.msg.cohort_util.cohort_invite_declined", "Cohort invite declined.").withStyle(s -> s.withColor(0xFF9800)));

        ServerPlayer leader = decliner.getServer().getPlayerList().getPlayer(leaderUUID);
        if (leader != null) {
            AbilityUtil.sendActionBar(leader, Component.translatableWithFallback("lotmcraft.msg.cohort_util.s_declined_your_cohort_invite", "%s declined your cohort invite.", decliner.getName().getString()).withStyle(s -> s.withColor(0xFF9800)));
        }
    }

    public static void addPendingInvite(UUID leader, UUID target) {
        pendingInvites.computeIfAbsent(leader, k -> new ConcurrentHashMap<>())
                .put(target, System.currentTimeMillis() + INVITE_TIMEOUT);
    }

    public static void removePendingInvite(UUID leader, UUID target) {
        Map<UUID, Long> map = pendingInvites.get(leader);
        if (map != null) {
            map.remove(target);
            if (map.isEmpty()) pendingInvites.remove(leader);
        }
    }

    public static boolean hasPendingInvite(UUID leader, UUID target) {
        cleanupExpired();
        Map<UUID, Long> map = pendingInvites.get(leader);
        if (map == null) return false;
        Long expiry = map.get(target);
        return expiry != null && System.currentTimeMillis() <= expiry;
    }

    public static void cleanupExpired() {
        long now = System.currentTimeMillis();
        pendingInvites.forEach((leader, targets) -> targets.entrySet().removeIf(e -> e.getValue() < now));
        pendingInvites.entrySet().removeIf(e -> e.getValue().isEmpty());
    }

    public static void setAlleviation(ServerPlayer player, boolean state) {
        player.setData(ModAttachments.TEAM_COMPONENT.get(), TeamUtils.get(player).setDamageAlleviation(state));
    }

    public static boolean isAlleviation(ServerPlayer player) {
        TeamComponent team = TeamUtils.get(player);
        return !team.isInTeam() && team.isDamageAlleviation();
    }

    public static void setFocus(ServerPlayer player, boolean state) {
        player.setData(ModAttachments.TEAM_COMPONENT.get(), TeamUtils.get(player).setDamageFocus(state));
    }

    public static boolean isFocus(ServerPlayer player) {
        TeamComponent team = TeamUtils.get(player);
        return !team.isInTeam() && team.isDamageFocus();
    }

    public static void resetToggles(ServerPlayer player) {
        TeamComponent team = TeamUtils.get(player);
        if (team.isDamageFocus() || team.isDamageAlleviation()) {
            player.setData(ModAttachments.TEAM_COMPONENT.get(), team.setDamageFocus(false).setDamageAlleviation(false));
        }
    }

    public static List<LivingEntity> getAllSubordinates(LivingEntity entity) {
        return SubordinateUtils.getLoadedSubordinates(entity);
    }

    private static SyncSharedAbilitiesDataPacket emptySharedSync() {
        return new SyncSharedAbilitiesDataPacket("", new ArrayList<>(), new ArrayList<>(), new HashMap<>(), 0, 0);
    }
}
