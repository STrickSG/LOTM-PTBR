package de.jakob.lotm.beyonders.quest;

import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.beyonders.quest.impl.*;
import de.jakob.lotm.beyonders.quest.impl.staged.InformantQuest;
import de.jakob.lotm.beyonders.quest.impl.staged.MissingApprenticeQuest;
import de.jakob.lotm.beyonders.quest.impl.staged.NextSequenceQuest;
import de.jakob.lotm.beyonders.quest.impl.staged.SealedArtifactQuest;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.item.Items;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class QuestRegistry {

    private static final Map<String, Quest> QUESTS = new HashMap<>();

    public static void registerQuest(Quest quest) {
        QUESTS.put(quest.getId(), quest);
    }

    public static Quest getQuest(String id) {
        return QUESTS.get(id);
    }

    public static Map<String, Quest> getQuests() {
        return QUESTS;
    }

    public static void init() {
        registerQuest(new KillZombiesQuest("kill_zombies", 25, 9));
        registerQuest(new DefendVillageQuest("defend_village", 8));
//        registerQuest(new KillTyrantSeq4Quest("kill_tyrant_seq4", 5));
//        registerQuest(new KillBeyonderGenericQuest("kill_seq4", 5, 4));
//        registerQuest(new KillBeyonderGenericQuest("kill_seq3", 4, 3));
//        registerQuest(new KillBeyonderGenericQuest("kill_seq2", 3, 2));
//        registerQuest(new KillBeyonderGenericQuest("kill_seq1", 2, 1));
        registerQuest(new CollectCharacteristicsQuest("collect_low_seq_characteristics", 6, 5));
        registerQuest(new FindStructureQuest("find_random_structures", 8));
        registerQuest(new KillPlayerQuest("kill_player_target", 1));
       // registerQuest(new HelpBeyonderQuest("help_beyonder", 8, 20));
        registerQuest(new DeliverQuest("deliver_item", 9));
        registerQuest(new KillMobsQuest("hunt_skeletons", 20, 9, AbstractSkeleton.class, 6));
        registerQuest(new KillMobsQuest("hunt_spiders", 15, 9, Spider.class, 6));
        registerQuest(new FetchItemsQuest("gather_bones", 9, Items.BONE, 16));
        registerQuest(new FetchItemsQuest("gather_amethyst", 8, Items.AMETHYST_SHARD, 8));
        registerQuest(new FetchItemsQuest("gather_ink", 9, Items.INK_SAC, 10));
        registerQuest(new MissingApprenticeQuest("missing_apprentice", 8));
        registerQuest(new NextSequenceQuest("next_sequence", 7));
        registerQuest(new InformantQuest("informant", 7));
        registerQuest(new SealedArtifactQuest("sealed_artifact", 6));
    }

    public static String getRandomQuestId() {
        if(QUESTS.isEmpty())
            return null;
        int index = (int) (Math.random() * QUESTS.size());
        return QUESTS.keySet().stream().toList().get(index);
    }

    public static String getRandomMatchingQuest(BeyonderNPCEntity npc) {
        if(QUESTS.isEmpty())
            return null;
        List<Quest> possibleQuests = QUESTS.values().stream().filter(q -> q.canGiveQuest(npc)).toList();
        if(possibleQuests.isEmpty())
            return null;

        int index = (int) (Math.random() * possibleQuests.size());
        return possibleQuests.get(index).getId();
    }
}
