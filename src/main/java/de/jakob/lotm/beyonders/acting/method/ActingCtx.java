package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.beyonders.acting.method.trouble.Trouble;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

public class ActingCtx {
   public final ServerPlayer player;
   public final String trigger;
   public LivingEntity target;
   public String ability = "";
   public String event = "";
   public String state = "";
   public int stateTicks;
   public Trouble trouble;
   public LivingEntity subject;
   public FightTracker.Fight fight;
   public final Set<String> tags = new HashSet<>();
   public final Map<String, String> values = new HashMap<>();
   public final Map<String, Float> nums = new HashMap<>();

   public ActingCtx(ServerPlayer player, String trigger) {
      this.player = player;
      this.trigger = trigger;
   }

   public ActingCtx tag(String... t) {
      for (String s : t) {
         this.tags.add(s);
      }

      return this;
   }

   public ActingCtx value(String key, String v) {
      this.values.put(key, v);
      return this;
   }

   public ActingCtx num(String key, float v) {
      this.nums.put(key, v);
      return this;
   }

   public ActingCtx target(LivingEntity e) {
      this.target = e;
      return this;
   }
}
