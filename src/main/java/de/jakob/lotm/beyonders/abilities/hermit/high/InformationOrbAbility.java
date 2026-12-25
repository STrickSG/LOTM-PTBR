package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.beyonders.abilities.hermit.spells.SceneMemory;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.HermitFieldEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.hermit.HermitHighPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.Vec3;

public class InformationOrbAbility extends SelectableAbility {
   private static final int RADIUS = 32;
   private static final int ORB_TICKS = 200;
   private static final Map<UUID, InformationOrbAbility.Orb> ORBS = new ConcurrentHashMap<>();

   public InformationOrbAbility(String id) {
      super(id, 2.0F);
      this.canBeCopied = false;
      this.canBeUsedInCharm = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedByNPC = false;
      this.canBeImitated = false;
      this.canBeShared = false;
      this.cannotBeStolen = true;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("hermit", 1));
   }

   @Override
   protected float getSpiritualityCost() {
      return 400.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{"ability.lotmcraft.information_orb.gather", "ability.lotmcraft.information_orb.delete", "ability.lotmcraft.information_orb.replace"};
   }

   private static InformationOrbAbility.Orb orb(LivingEntity e) {
      InformationOrbAbility.Orb o = ORBS.get(e.getUUID());
      if (o == null) {
         return null;
      } else if (e.level().getGameTime() < o.until && o.field.isAlive()) {
         return o;
      } else {
         ORBS.remove(e.getUUID());
         return null;
      }
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int index) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         if (index == 0) {
            this.gather(serverLevel, player);
         } else {
            InformationOrbAbility.Orb o = orb(entity);
            if (o == null) {
               HermitUtil.warn(entity, "lotm.hermit.orb.none");
               this.refund(entity);
            } else {
               boolean ok = index == 1 ? this.delete(serverLevel, player, o) : this.replace(serverLevel, player);
               if (!ok) {
                  this.refund(entity);
               } else {
                  o.field.discard();
                  ORBS.remove(entity.getUUID());
               }
            }
         }
      }
   }

   private void gather(ServerLevel level, ServerPlayer player) {
      InformationOrbAbility.Orb old = ORBS.remove(player.getUUID());
      if (old != null) {
         old.field.discard();
      }

      Vec3 center = player.position();
      HermitFieldEntity field = HermitFieldEntity.spawn(level, 15, center, 32.0F, 200).owner(player).follow(player, 0.0);
      ORBS.put(player.getUUID(), new InformationOrbAbility.Orb(center, level.getGameTime() + 200L, field));
      int beings = 0;
      int beyonders = 0;

      for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(32.0))) {
         if (e != player
            && !(e.distanceToSqr(center) > 1024.0)
            && (!BeyonderData.isBeyonder(e) || BeyonderData.getSequence(e) > 0 || !HermitHigh.HIDDEN.containsKey(e.getUUID()))) {
            beings++;
            String label = e.getName().getString();
            if (BeyonderData.isBeyonder(e)) {
               beyonders++;
               label = label + " · " + Component.translatable("lotm.pathway." + BeyonderData.getPathway(e)).getString() + " " + BeyonderData.getSequence(e);
            }

            PacketHandler.sendToPlayer(player, new HermitHighPacket((byte)4, e.getId(), 200, 2.0F, 0.0, 0.0, 0.0, label));
         }
      }

      SceneMemory.depict(level, player, center, 1800, 32.0, 40, false);
      player.displayClientMessage(Component.translatable("lotm.hermit.orb.title").withColor(16770984), false);
      player.displayClientMessage(line("lotm.hermit.orb.beings", beings, beyonders), false);
      List<SceneMemory.Cast> casts = SceneMemory.castsNear(level, center, 32.0, 36000L);
      if (!casts.isEmpty()) {
         Set<String> seen = new LinkedHashSet<>();

         for (SceneMemory.Cast c : casts) {
            Ability a = LOTMCraft.abilityHandler.getById(c.ability());
            seen.add(c.user() + ": " + (a == null ? c.ability() : a.getName().getString()));
            if (seen.size() >= 6) {
               break;
            }
         }

         player.displayClientMessage(line("lotm.hermit.orb.casts", String.join(", ", seen)), false);
      }

      List<String> fields = new ArrayList<>();

      for (Entity ex : level.getEntities(player, player.getBoundingBox().inflate(32.0))) {
         if (ex instanceof HermitFieldEntity f && f != field && f.kind() != 29) {
            fields.add("field");
         } else if (InformationSightAbility.isBarrier(ex)) {
            fields.add(ex.getName().getString());
         }
      }

      if (!fields.isEmpty()) {
         player.displayClientMessage(line("lotm.hermit.orb.arrangements", fields.size()), false);
      }

      Set<String> structures = new LinkedHashSet<>();
      Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
      ChunkPos c0 = player.chunkPosition();

      for (int dx = -2; dx <= 2; dx++) {
         for (int dz = -2; dz <= 2; dz++) {
            BlockPos at = new ChunkPos(c0.x + dx, c0.z + dz).getMiddleBlockPosition(player.getBlockY());

            for (Structure s : level.structureManager().getAllStructuresAt(at).keySet()) {
               ResourceLocation key = registry.getKey(s);
               if (key != null) {
                  structures.add(key.getPath().replace('_', ' '));
               }
            }
         }
      }

      if (!structures.isEmpty()) {
         player.displayClientMessage(line("lotm.hermit.orb.structures", String.join(", ", structures)), false);
      }

      level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.6F);
      level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2F, 0.6F);
      HermitUtil.act(player, "use_information_orb");
   }

   private static Component line(String key, Object... args) {
      return Component.literal("  ").append(Component.translatable(key, args)).withStyle(ChatFormatting.LIGHT_PURPLE);
   }

   private boolean delete(ServerLevel level, ServerPlayer player, InformationOrbAbility.Orb o) {
      LivingEntity target = AbilityUtil.getTargetEntity(player, 32, 1.5F);
      int removed = SceneMemory.wipe(level, o.center, 32.0, target == null ? -1 : target.getId());
      FxHandler.play(level, "hermit_knowledge_settle", o.center.add(0.0, 1.0, 0.0), 2.0);
      level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.5F, 0.5F);
      HermitUtil.message(player, "lotm.hermit.orb.deleted", removed);
      return true;
   }

   private boolean replace(ServerLevel level, ServerPlayer player) {
      LivingEntity target = AbilityUtil.getTargetEntity(player, 32, 1.5F);
      if (target == null) {
         HermitUtil.warn(player, "lotm.hermit.no_target");
         return false;
      } else {
         boolean ally = Reenactments.isAlly(player, target);

         for (MobEffectInstance inst : new ArrayList<>(target.getActiveEffects())) {
            boolean harmful = ((MobEffect)inst.getEffect().value()).getCategory() == MobEffectCategory.HARMFUL;
            if (ally == harmful) {
               target.removeEffect(inst.getEffect());
               target.addEffect(
                  new MobEffectInstance(ally ? MobEffects.REGENERATION : MobEffects.MOVEMENT_SLOWDOWN, inst.getDuration(), Math.min(1, inst.getAmplifier()))
               );
               FxHandler.playOnBody(level, "hermit_knowledge_settle", target);
               HermitUtil.message(player, "lotm.hermit.orb.swapped", target.getDisplayName());
               return true;
            }
         }

         if (target instanceof Mob mob && !ally) {
            LivingEntity next = null;
            double best = Double.MAX_VALUE;

            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(16.0))) {
               if (e != mob && e != player && (!Reenactments.isAlly(player, e) || !(e instanceof Player))) {
                  double d = e.distanceToSqr(mob);
                  if (d < best) {
                     best = d;
                     next = e;
                  }
               }
            }

            if (next == null) {
               HermitUtil.warn(player, "lotm.hermit.orb.nothing_to_replace");
               return false;
            } else {
               mob.setTarget(next);
               FxHandler.playOnBody(level, "hermit_knowledge_settle", mob);
               HermitUtil.message(player, "lotm.hermit.orb.retargeted", mob.getDisplayName(), next.getDisplayName());
               return true;
            }
         } else {
            HermitUtil.warn(player, "lotm.hermit.orb.nothing_to_replace");
            return false;
         }
      }
   }

   private void refund(LivingEntity entity) {
      if (entity instanceof Player player) {
         AbilityUtil.refund(player, this);
      }
   }

   private record Orb(Vec3 center, long until, HermitFieldEntity field) {
   }
}
