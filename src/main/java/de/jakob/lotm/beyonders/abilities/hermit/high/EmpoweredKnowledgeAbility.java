package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.HermitComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class EmpoweredKnowledgeAbility extends SelectableAbility {
   public static final int SYMBOLS = 300;
   public static final int WITNESSED = 10;
   public static final int SLOTS = 3;
   private static final String BORROW = "ability.lotmcraft.empowered_knowledge.borrow";
   private static final String FUSE = "ability.lotmcraft.empowered_knowledge.fuse";
   private static final Map<UUID, Long> FUSING = new ConcurrentHashMap<>();
   private static final Map<String, Float> FUSED_DEALT = new ConcurrentHashMap<>();

   public EmpoweredKnowledgeAbility(String id) {
      super(id, 1.0F);
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInCharm = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedByNPC = false;
      this.canBeShared = false;
      this.cannotBeStolen = true;
      this.doesNotIncreaseDigestion = true;
      this.canBeImitated = false;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("hermit", 1));
   }

   @Override
   protected float getSpiritualityCost() {
      return 0.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{"ability.lotmcraft.empowered_knowledge.borrow", "ability.lotmcraft.empowered_knowledge.fuse"};
   }

   @Override
   public String[] getSequenceDependantAbilityNames(LivingEntity entity, int sequence) {
      List<String> out = new ArrayList<>();

      for (String slot : slots(entity)) {
         out.add(slotName(slot));
      }

      out.add("ability.lotmcraft.empowered_knowledge.borrow");
      out.add("ability.lotmcraft.empowered_knowledge.fuse");
      return out.toArray(String[]::new);
   }

   private static List<String> slots(LivingEntity entity) {
      HermitComponent data = HermitUtil.data(entity);
      List<String> out = new ArrayList<>();
      if (!data.fused().isEmpty()) {
         out.add(data.fused());
      }

      out.addAll(data.borrowed());
      return out;
   }

   private static String slotName(String slot) {
      return slot.contains("+") ? "ability.lotmcraft.empowered_knowledge.fused" : "lotmcraft." + slot;
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int index) {
      if (!(level instanceof ServerLevel serverLevel)) return;
      List slots = slots(entity);
      if (index < slots.size()) {
         this.castSlot(serverLevel, entity, (String)slots.get(index));
         return;
      }
      if (index == slots.size()) {
         this.borrow(serverLevel, entity);
      } else {
         this.fuse(serverLevel, entity);
      }
   }

   private static String pathwayOf(Ability ability) {
      Iterator var1 = ability.getRequirements().keySet().iterator();
      return var1.hasNext() ? (String)var1.next() : null;
   }

   private static boolean borrowable(Ability a, LivingEntity entity) {
      if (a != null && a.canBeCopied && !(a instanceof ToggleAbility)) {
         String pathway = pathwayOf(a);
         return pathway != null && !"hermit".equals(pathway);
      } else {
         return false;
      }
   }

   private void borrow(ServerLevel level, LivingEntity entity) {
      HermitComponent data = HermitUtil.data(entity);
      Ability pick = null;
      int best = 0;

      for (Entry<String, Integer> e : data.witnessedMap().entrySet()) {
         if (e.getValue() >= 10 && !data.borrowed().contains(e.getKey()) && !data.fused().contains(e.getKey())) {
            Ability a = LOTMCraft.abilityHandler.getById(e.getKey());
            if (borrowable(a, entity) && data.symbols(pathwayOf(a)) >= 300 && e.getValue() > best) {
               best = e.getValue();
               pick = a;
            }
         }
      }

      if (pick == null) {
         HermitUtil.warn(entity, "lotm.hermit.empowered.nothing", 300, 10);
         this.refund(entity);
      } else {
         int used = data.borrowed().size() + (data.fused().isEmpty() ? 0 : 1);
         if (used >= 3) {
            if (!data.borrowed().isEmpty()) {
               data.borrowed().remove(0);
            } else {
               data.setFused("");
            }
         }

         data.borrowed().add(pick.getId());
         HermitUtil.sync(entity);
         FxHandler.playOnBody(level, "hermit_knowledge_settle", entity);
         level.playSound(null, entity.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.2F, 0.6F);
         HermitUtil.message(entity, "lotm.hermit.empowered.borrowed", pick.getName());
         HermitUtil.act(entity, "empower_knowledge");
      }
   }

   private void fuse(ServerLevel level, LivingEntity entity) {
      HermitComponent data = HermitUtil.data(entity);
      if (data.borrowed().size() < 2) {
         HermitUtil.warn(entity, "lotm.hermit.empowered.fuse_needs");
         this.refund(entity);
      } else {
         String a = data.borrowed().remove(0);
         String b = data.borrowed().remove(0);
         if (!data.fused().isEmpty()) {
            String[] old = data.fused().split("\\+");
            if (data.borrowed().size() < 2) {
               data.borrowed().add(old[0]);
            }
         }

         data.setFused(a + "+" + b);
         HermitUtil.sync(entity);
         Ability aa = LOTMCraft.abilityHandler.getById(a);
         Ability bb = LOTMCraft.abilityHandler.getById(b);
         FxHandler.playOnBody(level, "hermit_knowledge_flood", entity);
         level.playSound(null, entity.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 1.2F, 0.6F);
         HermitUtil.message(
            entity, "lotm.hermit.empowered.fused", aa == null ? Component.literal(a) : aa.getName(), bb == null ? Component.literal(b) : bb.getName()
         );
         HermitUtil.act(entity, "empower_knowledge");
      }
   }

   private void castSlot(ServerLevel level, LivingEntity entity, String slot) {
      int seq = Math.max(3, HermitUtil.sequence(entity));
      if (!slot.contains("+")) {
         if (!castBorrowed(level, entity, slot, seq)) {
            this.refund(entity);
         }
      } else {
         String[] parts = slot.split("\\+");
         FUSING.put(entity.getUUID(), level.getGameTime() + 40L);
         boolean any = false;

         for (String id : parts) {
            any |= castBorrowed(level, entity, id, seq);
         }

         if (!any) {
            this.refund(entity);
         } else {
            FxHandler.playOnBody(level, "hermit_knowledge_flood", entity);
         }
      }
   }

   private static boolean castBorrowed(ServerLevel level, LivingEntity entity, String id, int seq) {
      Ability ability = LOTMCraft.abilityHandler.getById(id);
      if (ability == null) {
         return false;
      } else if (((AbilityCooldownComponent)entity.getData(ModAttachments.COOLDOWN_COMPONENT)).getRemainingCooldown(id) > 0) {
         HermitUtil.warn(entity, "lotm.hermit.recovering_named", ability.getName());
         return false;
      } else {
         String pathway = pathwayOf(ability);
         AbilityUtil.setArtifactScaling(entity, pathway, seq);
         ability.useAbility(level, entity, true, false, false, false);
         AbilityUtil.removeArtifactScaling(entity);
         return true;
      }
   }

   @SubscribeEvent
   public static void onAbilityUsed(AbilityUsedEvent event) {
      LivingEntity user = event.getEntity();
      Ability ability = event.getAbility();
      if (user != null && ability != null && event.getLevel() != null) {
         for (ServerPlayer p : event.getLevel().players()) {
            if (p != user && HermitUtil.atLeast(p, 1) && !(p.distanceToSqr(event.getPosition()) > 1024.0) && borrowable(ability, p)) {
               HermitUtil.data(p).witness(ability.getId());
               int n = HermitUtil.data(p).witnessed(ability.getId());
               if (n == 10) {
                  HermitUtil.message(p, "lotm.hermit.empowered.witnessed", ability.getName());
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onFusedHit(LivingIncomingDamageEvent event) {
      Entity attacker = event.getSource().getEntity();
      if (attacker != null && !attacker.level().isClientSide) {
         Long until = FUSING.get(attacker.getUUID());
         if (until != null) {
            if (attacker.level().getGameTime() > until) {
               FUSING.remove(attacker.getUUID());
               FUSED_DEALT.keySet().removeIf(k -> k.startsWith(attacker.getUUID().toString()));
            } else {
               String key = attacker.getUUID() + "|" + event.getEntity().getUUID();
               float dealt = FUSED_DEALT.getOrDefault(key, 0.0F);
               float wanted = Math.max(dealt, event.getAmount() * 1.3F);
               FUSED_DEALT.put(key, wanted);
               event.setAmount(Math.max(0.5F, wanted - dealt));
            }
         }
      }
   }

   private void refund(LivingEntity entity) {
      if (entity instanceof Player player) {
         AbilityUtil.refund(player, this);
      }
   }
}
