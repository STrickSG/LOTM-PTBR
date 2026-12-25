package de.jakob.lotm.beyonders.quest;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.QuestComponent;
import de.jakob.lotm.beyonders.acting.method.trouble.TroubleManager;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenQuestAcceptanceScreenPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class QuestManager {

    public static void completeQuest(ServerPlayer player, String questId) {
        Quest quest = QuestRegistry.getQuest(questId);
        if(quest == null)
            return;

        QuestComponent component = player.getData(ModAttachments.QUEST_COMPONENT);

        if(!component.getQuestProgress().containsKey(questId))
            return;

        List<ItemStack> rewards = component.getLockedQuestRewards().getOrDefault(questId, quest.getRewards(player));
        for(ItemStack reward : rewards) {
            ItemStack rewardCopy = reward.copy();
            if(!player.addItem(rewardCopy)) {
                player.drop(rewardCopy, false);
            }
        }

        if(player.getRandom().nextFloat() < .15f) {
            ItemStack map = new ItemStack(ModItems.CITY_MAP.get());
            if(!player.addItem(map)) {
                player.drop(map, false);
            }
        }

        float digestionReward = component.getLockedQuestDigestionRewards().getOrDefault(questId, quest.getDigestionReward(player));
        if(quest.shouldScaleDigestionBySequence() && BeyonderData.getSequence(player) < quest.sequence) {
            int sequenceDifference = quest.sequence - BeyonderData.getSequence(player);
            digestionReward *= (1 / ((float) Math.pow(sequenceDifference, 2.25) + 1)) * .5f;
        }

        endQuest(player, quest, true);
        component.getQuestProgress().remove(questId);
        component.getQuestLocation().remove(questId);
        component.getLockedQuestRewards().remove(questId);
        component.getLockedQuestDigestionRewards().remove(questId);
        component.getQuestData().remove(questId);
        component.getCompletedQuests().add(questId);
        component.addQuestCredits(1);

        BeyonderData.digest(player, digestionReward, true);
        LivingEntity giver = player.level().getEntitiesOfClass(BeyonderNPCEntity.class, player.getBoundingBox().inflate(32), npc -> questId.equals(npc.getQuestId()))
                .stream().findFirst().map(n -> (LivingEntity) n).orElse(player);
        TroubleManager.questCompleted(player, giver);
        AbilityUtil.sendActionBar(player, Component.translatable("lotm.quest.completed", Component.translatable("lotm.quest.impl." + questId).getString()).withColor(0x2196F3));
    }

    public static boolean openQuestDialog(ServerPlayer player, String questId, int npcId) {
        Quest quest = QuestRegistry.getQuest(questId);
        if(quest == null)
            return false;

        QuestComponent component = player.getData(ModAttachments.QUEST_COMPONENT);

        if(!component.getQuestProgress().isEmpty()) {
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.quest.already_active").withColor(0xFF5722));
            return false;
        }

        if(!quest.canAccept(player)) {
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.quest.cannot_accept").withColor(0xFF5722));
            return false;
        }

        List<ItemStack> rewards = component.getLockedQuestRewards()
                .computeIfAbsent(questId, ignored -> quest.getRewards(player).stream().map(ItemStack::copy).toList())
                .stream()
                .map(ItemStack::copy)
                .toList();
        float digestionReward = component.getLockedQuestDigestionRewards()
                .computeIfAbsent(questId, ignored -> quest.getDigestionReward(player));
        int questSequence = quest.getSequence();

        component.getLockedQuestRewards().put(questId, rewards.stream().map(ItemStack::copy).toList());
        component.getLockedQuestDigestionRewards().put(questId, digestionReward);


        // Send packet to open the GUI on client
        PacketHandler.sendToPlayer(player, new OpenQuestAcceptanceScreenPacket(
                questId,
                rewards,
                digestionReward,
                questSequence,
                npcId
        ));

        return true;
    }

    public static boolean acceptQuestInternal(ServerPlayer player, String questId) {
        return acceptQuestInternal(player, questId, null);
    }

    public static boolean acceptQuestInternal(ServerPlayer player, String questId, @Nullable BeyonderNPCEntity giver) {
        Quest quest = QuestRegistry.getQuest(questId);
        if(quest == null)
            return false;

        QuestComponent component = player.getData(ModAttachments.QUEST_COMPONENT);

        if(!component.getQuestProgress().isEmpty()) {
            AbilityUtil.sendActionBar(player, Component.translatable("lotm.quest.already_active").withColor(0xFF5722));
            return false;
        }

        component.getQuestProgress().put(questId, 0f);
        component.getLockedQuestRewards().computeIfAbsent(questId, ignored -> quest.getRewards(player).stream().map(ItemStack::copy).toList());
        component.getLockedQuestDigestionRewards().computeIfAbsent(questId, ignored -> quest.getDigestionReward(player));
        player.sendSystemMessage(Component.translatable("lotm.quest.accepted", Component.translatable("lotm.quest.impl." + questId).getString()).withColor(0x4CAF50));
        component.getQuestData().remove(questId);
        if(giver != null)
            QuestHelper.setGiver(player, questId, giver);
        quest.startQuest(player, giver);
        if(!component.getQuestProgress().containsKey(questId))
            return false;
        player.sendSystemMessage(quest.getDescription(player).withColor(0x4CAF50));
        AbilityUtil.sendActionBar(player, Component.translatable("lotm.quest.accepted", Component.translatable("lotm.quest.impl." + questId).getString()).withColor(0x4CAF50));
        quest.startQuest(player);
        AbilityUtil.sendActionBar(player, quest.getDescription(player).withColor(0x4CAF50));

        return true;
    }

    public static void progressQuest(ServerPlayer player, String questId, float progress) {
        QuestComponent component = player.getData(ModAttachments.QUEST_COMPONENT);
        if(!component.getQuestProgress().containsKey(questId))
            return;

        float newProgress = (component.getQuestProgress().get(questId) + progress);
        component.getQuestProgress().put(questId, Math.min(1f, newProgress));
        ClientboundSetActionBarTextPacket packet = new ClientboundSetActionBarTextPacket(Component.translatable("lotm.quest.progress", (int)(newProgress * 100) + "%").withColor(0x2196F3));
        player.connection.send(packet);
        if(newProgress >= 1f) {
            completeQuest(player, questId);
        }
    }

    public static void discardQuest(ServerPlayer player, String questId) {
        QuestComponent component = player.getData(ModAttachments.QUEST_COMPONENT);
        if(!component.getQuestProgress().containsKey(questId))
            return;

        Quest quest = QuestRegistry.getQuest(questId);
        if(quest != null)
            endQuest(player, quest, false);
        component.getQuestData().remove(questId);
        component.getQuestProgress().remove(questId);
        component.getQuestLocation().remove(questId);
        component.getLockedQuestRewards().remove(questId);
        component.getLockedQuestDigestionRewards().remove(questId);
        AbilityUtil.sendActionBar(player, Component.translatable("lotm.quest.discarded", Component.translatable("lotm.quest.impl." + questId).getString()).withColor(0xFF5722));
    }

    private static void endQuest(ServerPlayer player, Quest quest, boolean completed) {
        try {
            quest.onEnd(player, completed);
        } finally {
            QuestHelper.releaseGiver(player, quest.getId());
        }
    }

    @SubscribeEvent
    public static void onServerPlayerTick(PlayerTickEvent.Post event) {
        if(event.getEntity().level().isClientSide || !(event.getEntity() instanceof ServerPlayer player))
            return;

        QuestComponent component = player.getData(ModAttachments.QUEST_COMPONENT);
        if(component.getQuestProgress().isEmpty())
            return;
        for(String questId : new ArrayList<>(component.getQuestProgress().keySet())) {
            Quest quest = QuestRegistry.getQuest(questId);
            if(quest != null && component.getQuestProgress().containsKey(questId)) {
                quest.tick(player);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingKilledByPlayer(LivingDeathEvent event) {
        if (event.getEntity().getPersistentData().getBoolean("VoidSummoned")) return;
        if(!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }

        QuestComponent component = player.getData(ModAttachments.QUEST_COMPONENT);
        for(String questId : new ArrayList<>(component.getQuestProgress().keySet())) {
            Quest quest = QuestRegistry.getQuest(questId);
            if(quest != null && component.getQuestProgress().containsKey(questId)) {
                quest.onPlayerKillLiving(player, event.getEntity());
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeathNearPlayer(LivingDeathEvent event) {
        if (event.getEntity().getPersistentData().getBoolean("VoidSummoned")) return;
        AABB area = event.getEntity().getBoundingBox().inflate(100);

        for(Player player : List.copyOf(event.getEntity().level().players())) {
            if(!(player instanceof ServerPlayer serverPlayer) || player.isSpectator() || !area.intersects(player.getBoundingBox()))
                continue;

            QuestComponent component = serverPlayer.getData(ModAttachments.QUEST_COMPONENT);
            for(String questId : new ArrayList<>(component.getQuestProgress().keySet())) {
                Quest quest = QuestRegistry.getQuest(questId);
                if(quest != null && component.getQuestProgress().containsKey(questId)) {
                    quest.onLivingDeath(serverPlayer, event.getEntity());
                }
            }
        }
    }

    @SubscribeEvent
    public static void onQuestGiverDeath(LivingDeathEvent event) {
        if(!(event.getEntity() instanceof BeyonderNPCEntity npc) || npc.level().isClientSide || !npc.getPersistentData().getBoolean("lotm_quest_keep") || npc.getServer() == null)
            return;

        for(ServerPlayer player : npc.getServer().getPlayerList().getPlayers()) {
            QuestComponent component = player.getData(ModAttachments.QUEST_COMPONENT);
            for(String questId : new ArrayList<>(component.getQuestProgress().keySet())) {
                Quest quest = QuestRegistry.getQuest(questId);
                if(quest != null && quest.needsGiver() && QuestHelper.isGiver(player, questId, npc)) {
                    player.sendSystemMessage(Component.translatable("lotm.quest.giver_died", QuestHelper.giverName(player, questId)).withColor(0xFF5722));
                    discardQuest(player, questId);
                }
            }
        }
    }

    // TODO: Add animations for quest completion and quest progress

}