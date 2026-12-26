package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.attachments.AllyComponent;
import de.jakob.lotm.attachments.MarionetteComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.boss.BossRegistry;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.story.npc.StoryNpcEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.scores.PlayerTeam;
import net.neoforged.neoforge.common.Tags.EntityTypes;

public final class Relations {
   private Relations() {
   }

   public static boolean isSubject(LivingEntity e, ServerPlayer viewer) {
      if (e == viewer || !e.isAlive()) {
         return false;
      } else if (e instanceof AbstractVillager) {
         return true;
      } else if (e instanceof BeyonderNPCEntity npc) {
         return !npc.isHostile() && ownerOf(npc) == null;
      } else {
         return e instanceof StoryNpcEntity ? true : e instanceof Player p && !p.isSpectator();
      }
   }

   public static boolean isNpcSubject(LivingEntity e) {
      if (!e.isAlive()) return false;
      if (e instanceof AbstractVillager) return true;
      if (e instanceof BeyonderNPCEntity npc) return !npc.isHostile() && ownerOf(npc) == null;
      return e instanceof StoryNpcEntity;
   }

   public static boolean isAlly(LivingEntity e, ServerPlayer player) {
      if (e == player) {
         return false;
      } else {
         if (e instanceof Player other) {
            PlayerTeam team = player.getTeam();
            if (team != null && other.getTeam() == team) {
               return true;
            }

            if (((AllyComponent)player.getData(ModAttachments.ALLY_COMPONENT)).isAlly(other.getUUID())) {
               return true;
            }
         }

         UUID owner = ownerOf(e);
         if (owner != null && owner.equals(player.getUUID())) {
            return true;
         } else {
            return ((AllyComponent)player.getData(ModAttachments.ALLY_COMPONENT)).isAlly(e.getUUID()) ? true : wasHelpedBy(e, player);
         }
      }
   }

   public static boolean wasHelpedBy(LivingEntity e, ServerPlayer player) {
      ListTag list = e.getPersistentData().getList("lotm_acting_helped", 8);
      String id = player.getUUID().toString();

      for (int i = 0; i < list.size(); i++) {
         if (list.getString(i).equals(id)) {
            return true;
         }
      }

      return false;
   }

   public static void markHelped(LivingEntity subject, ServerPlayer player) {
      ListTag list = subject.getPersistentData().getList("lotm_acting_helped", 8);
      String id = player.getUUID().toString();

      for (int i = 0; i < list.size(); i++) {
         if (list.getString(i).equals(id)) {
            return;
         }
      }

      list.add(StringTag.valueOf(id));
      subject.getPersistentData().put("lotm_acting_helped", list);
   }

   public static UUID ownerOf(Entity e) {
      if (e instanceof LivingEntity le) {
         try {
            MarionetteComponent mc = (MarionetteComponent)le.getData(ModAttachments.MARIONETTE_COMPONENT);
            if (mc.isMarionette() && mc.getControllerUUID() != null && !mc.getControllerUUID().isEmpty()) {
               return UUID.fromString(mc.getControllerUUID());
            }
         } catch (Exception var4) {
         }

         UUID sub = SubordinateUtils.getControllerUUID(le);
         if (sub != null) {
            return sub;
         } else if (e instanceof OwnableEntity own && own.getOwnerUUID() != null) {
            return own.getOwnerUUID();
         } else {
            return le.getPersistentData().hasUUID("lotm_acting_owner") ? le.getPersistentData().getUUID("lotm_acting_owner") : null;
         }
      } else {
         return null;
      }
   }

   public static boolean isMarionetteOf(Entity e, ServerPlayer player) {
      if (!(e instanceof LivingEntity le)) return false;
      try {
         MarionetteComponent mc = (MarionetteComponent)le.getData(ModAttachments.MARIONETTE_COMPONENT);
         return mc.isMarionette() && player.getUUID().toString().equals(mc.getControllerUUID());
      } catch (Exception ignored) {
         return false;
      }
   }

   public static boolean isBoss(LivingEntity e) {
      if (!(e instanceof WitherBoss) && !(e instanceof EnderDragon)) {
         return e.getType().is(EntityTypes.BOSSES) ? true : e instanceof Mob mob && BossRegistry.getDefinition(mob).isPresent();
      } else {
         return true;
      }
   }

   public static boolean isStronger(LivingEntity target, Player player) {
      if (isBoss(target)) {
         return true;
      } else if (target.getMaxHealth() >= player.getMaxHealth() * 2.0F) {
         return true;
      } else {
         return BeyonderData.isBeyonder(target) && BeyonderData.isBeyonder(player)
            ? BeyonderData.getSequence(target) < BeyonderData.getSequence(player)
            : BeyonderData.isBeyonder(target) && !BeyonderData.isBeyonder(player);
      }
   }

   public static boolean isKind(LivingEntity e, String kind, ServerPlayer player) {
      return switch (kind) {
         case "undead" -> e.getType().is(EntityTypeTags.UNDEAD);
         case "animal" -> e instanceof Animal;
         case "monster", "hostile" -> e instanceof Enemy || e instanceof BeyonderNPCEntity n && n.isHostile();
         case "raider" -> e instanceof Raider;
         case "raid_captain" -> e instanceof Raider r && r.isPatrolLeader();
         case "villager" -> e instanceof Villager;
         case "subject" -> isSubject(e, player);
         case "npc_subject" -> isNpcSubject(e);
         case "beyonder" -> BeyonderData.isBeyonder(e);
         case "beyonder_npc" -> e instanceof BeyonderNPCEntity;
         case "hostile_npc" -> e instanceof BeyonderNPCEntity n && n.isHostile();
         case "player" -> e instanceof Player;
         case "boss" -> isBoss(e);
         case "golem" -> e instanceof IronGolem;
         case "guardian" -> e instanceof Guardian;
         case "drowned" -> e instanceof Drowned;
         case "ally" -> isAlly(e, player);
         case "demonic" -> BeyonderData.isBeyonder(e) && (BeyonderData.getPathway(e).equals("abyss") || BeyonderData.getPathway(e).equals("demoness"));
         case "chaos" -> BeyonderData.isBeyonder(e)
            && (
               BeyonderData.getPathway(e).equals("demoness")
                  || BeyonderData.getPathway(e).equals("black_emperor")
                  || BeyonderData.getPathway(e).equals("error")
            );
         case "shadow" -> BeyonderData.isBeyonder(e) && (BeyonderData.getPathway(e).equals("darkness") || BeyonderData.getPathway(e).equals("hanged_man"));
         case "corrupted" -> e.getPersistentData().getBoolean("lotm_corrupted")
            || e.getType().is(EntityTypeTags.UNDEAD) && e.getPersistentData().contains("lotm_corruption");
         case "marionette" -> isMarionetteOf(e, player);
         case "owned" -> player.getUUID().equals(ownerOf(e));
         case "tamed" -> e instanceof OwnableEntity o && player.getUUID().equals(o.getOwnerUUID());
         default -> kind.startsWith("pathway=") && BeyonderData.isBeyonder(e) && BeyonderData.getPathway(e).equals(kind.substring(8))
            || kind.startsWith("type=") && typeMatches(e, kind.substring(5));
      };
   }

   public static String typeKey(LivingEntity e) {
      return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
   }

   private static boolean typeMatches(Entity e, String id) {
      ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType());
      return key.getPath().equals(id) || key.toString().equals(id);
   }
}
