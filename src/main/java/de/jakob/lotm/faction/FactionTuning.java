package de.jakob.lotm.faction;

public final class FactionTuning {
   public static final float CHANCE_INSIDE = 1.0F;
   public static final float CHANCE_UNDER_256 = 0.8F;
   public static final float CHANCE_UNDER_1000 = 0.5F;
   public static final float CHANCE_BASE = 0.2F;
   public static final int MIN_REPUTATION = -1000;
   public static final int MAX_REPUTATION = 1000;
   public static final int JOIN_REPUTATION = 0;
   public static final int KILL_MEMBER_LOSS = 25;
   public static final int KILL_MEMBER_ENEMY_GAIN = 10;
   public static final int MISSION_GAIN = 20;
   public static final int MISSION_ENEMY_LOSS = 5;
   public static final int RANK_MARGIN = 2;
   public static final int ATTACK_OWN_MEMBER_LOSS = 10;
   public static final int ATTACK_OWN_MEMBER_LOSS_OUTRANKED = 2;
   public static final float HONORED_DISCOUNT = 0.15F;
   public static final int GARRISON_MIN = 3;
   public static final int GARRISON_MAX = 6;
   public static final long GARRISON_REFILL_TICKS = 24000L;
   public static final int GARRISON_LEASH = 10;
   public static final int LEADER_LEASH = 4;
   public static final int GARRISON_STRONGEST_SEQUENCE = 2;
   public static final long GARRISON_ROTATE_TICKS = 2400L;
   public static final long VAULT_RESTOCK_TICKS = 72000L;
   public static final int TRADER_SPAWN_INTERVAL = 2400;
   public static final float TRADER_SPAWN_CHANCE = 0.25F;
   public static final int TRADER_SPACING = 96;
   public static final int TRADER_LIFETIME = 48000;
   public static final long HELP_COOLDOWN = 12000L;
   public static final int HELP_LIFETIME = 1200;
   public static final long LOAN_TICKS = 72000L;
   public static final float LOAN_FEE = 0.25F;
   public static final int LOAN_UNRETURNED_LOSS = 60;
   public static final float FACTION_NPC_QUEST_CHANCE = 0.25F;

   private FactionTuning() {
   }
}
