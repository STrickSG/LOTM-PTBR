package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.moon.MoonCorruption;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonLife;
import de.jakob.lotm.beyonders.abilities.moon.MoonMobs;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.life.MoonLifeBody;
import de.jakob.lotm.beyonders.abilities.twilight_giant.handlers.TwilightAging;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.permanentWounds.InjuryType;
import de.jakob.lotm.beyonders.permanentWounds.WoundData;
import de.jakob.lotm.beyonders.permanentWounds.Wounds;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.item.custom.SeveredLimbItem;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.subordinates.SubordinateComponent;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class MoonLifeAuthorityAbility extends SelectableAbility {
   public static final String AGGRAVATED = "lotm_moon_aggravated";
   private static final int AGGRAVATE_TICKS = 6000;
   private static final WoundData.BodyPart[] SEALABLE = new WoundData.BodyPart[]{
      WoundData.BodyPart.LEFT_ARM, WoundData.BodyPart.RIGHT_ARM, WoundData.BodyPart.LEFT_LEG, WoundData.BodyPart.RIGHT_LEG
   };

   public MoonLifeAuthorityAbility(String id) {
      super(id, 8.0F);
      this.hasOptimalDistance = true;
      this.canBeImitated = false;
      this.optimalDistance = 10.0F;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 2));
   }

   @Override
   protected float getSpiritualityCost() {
      return 900.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{
         "ability.lotmcraft.life_authority.cleanse",
         "ability.lotmcraft.life_authority.aggravate",
         "ability.lotmcraft.life_authority.evolve",
         "ability.lotmcraft.life_authority.remove_lifespan",
         "ability.lotmcraft.life_authority.grant_lifespan",
         "ability.lotmcraft.life_authority.sever_limb",
         "ability.lotmcraft.life_authority.bring_life",
         "ability.lotmcraft.life_authority.fruit_of_life",
         "ability.lotmcraft.life_authority.take_life"
      };
   }

   @Override
   public String[] getSequenceDependantAbilityNames(int sequence) {
      String[] all = this.getAllAbilityNames();
      return sequence <= 0 ? all : Arrays.copyOf(all, 7);
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
      if (level instanceof ServerLevel server) {
         int seq = AbilityUtil.getSeqWithArt(entity, this);
         switch (selected) {
            case 0:
               LivingEntity target = AbilityUtil.getTargetEntity(entity, 20, 1.5F, false, true);
               cleanse(server, target == null ? entity : target, seq);
               break;
            case 1:
               this.withTarget(entity, t -> aggravate(server, entity, t));
               break;
            case 2:
               this.withTarget(entity, t -> evolve(server, entity, t));
               break;
            case 3:
               this.withTarget(
                  entity,
                  t -> {
                     TwilightAging.age(server, t, entity, TwilightAging.yearLimitOf(t) * 0.25F);
                     MoonFx.send(
                        server,
                        MoonFx.Kind.STRAND,
                        t.position().add(0.0, t.getBbHeight() * 0.6, 0.0),
                        entity.position().add(0.0, 1.2, 0.0),
                        1.0F,
                        8006298,
                        20,
                        null
                     );
                     server.playSound(null, t.blockPosition(), SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 0.7F, 1.6F);
                  }
               );
               break;
            case 4:
               Vec3 at = AbilityUtil.getTargetLocation(entity, 12, 1.4F);
               MoonLife.spawnBlessing(server, entity, at);
               break;
            case 5:
               this.severLimb(server, entity);
               break;
            case 6:
               this.bringLife(server, entity);
               break;
            case 7:
               this.fruit(server, entity);
               break;
            case 8:
               this.withTarget(entity, t -> this.takeLife(server, entity, t));
         }
      }
   }

   private void severLimb(ServerLevel level, LivingEntity entity) {
      if (entity instanceof ServerPlayer player) {
         WoundData data = Wounds.get(player);
         ArrayList free = new ArrayList();

         for (int part = 0; part < SEALABLE.length; part++) {
            if (!data.severed(SEALABLE[part])) {
               free.add(part);
            }
         }

         if (free.isEmpty()) {
            MoonUtil.fail(player, this, "lotm.moon.life.no_limb");
         } else {
            int partx = (Integer)free.get(level.random.nextInt(free.size()));
            UUID limb = UUID.randomUUID();
            if (Wounds.enabled(level)) {
               Wounds.inflict(player, WoundData.Injury.create(InjuryType.SEVERED.id(), SEALABLE[partx], null, WoundData.Severity.SEVERE));
            }

            MoonLifeBody.addLimb(level.getServer(), player.getUUID(), limb);
            ItemStack stack = SeveredLimbItem.sealed(player, partx, limb);
            if (!player.getInventory().add(stack)) {
               player.drop(stack, false);
            }

            player.hurt(level.damageSources().magic(), 4.0F);
            level.sendParticles(MoonUtil.BLOOD_DUST, player.getX(), player.getY(0.6), player.getZ(), 40, 0.3, 0.5, 0.3, 0.05);
            MoonFx.send(level, MoonFx.Kind.SIGIL, player.position().add(0.0, 0.05, 0.0), 1.8F, 9046554, 30);
            level.playSound(null, player.blockPosition(), SoundEvents.SLIME_BLOCK_BREAK, SoundSource.PLAYERS, 1.2F, 0.6F);
            level.playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 1.0F, 0.6F);
            MoonUtil.msg(player, -706485, "lotm.moon.life.limb_sealed", MoonLifeBody.limbCount(level.getServer(), player.getUUID()));
         }
      }
   }

   private void bringLife(ServerLevel level, LivingEntity entity) {
      if (entity instanceof ServerPlayer player) {
         int slot = MoonPaperFigurineAbility.ownSlot(player);
         if (slot < 0) {
            MoonUtil.fail(player, this, "lotm.moon.figurine.none");
         } else {
            player.getInventory().removeItem(slot, 1);
            Vec3 at = AbilityUtil.getTargetLocation(player, 6, 1.4F);
            BeyonderNPCEntity body = MoonPaperFigurineAbility.spawnClone(level, player, at, 0);
            body.setCustomNameVisible(true);
            SubordinateUtils.turnEntityIntoSubordinate(body, player);
            SubordinateComponent component = (SubordinateComponent)body.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
            component.setFollowMode(false);
            component.setStayPos(null);
            MoonFx.send(level, MoonFx.Kind.FLASH, at.add(0.0, 1.0, 0.0), 1.8F, 14688314, 18);
            level.playSound(null, BlockPos.containing(at), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);
            MoonUtil.msg(player, -706485, "lotm.moon.life.substitute_alive");
         }
      }
   }

   private void fruit(ServerLevel level, LivingEntity entity) {
      ItemStack fruit = new ItemStack((ItemLike)ModItems.FRUIT_OF_LIFE.get());
      if (!(entity instanceof Player p && p.getInventory().add(fruit))) {
         entity.spawnAtLocation(fruit);
      }

      MoonFx.send(level, MoonFx.Kind.FLASH, entity.position().add(0.0, 1.3, 0.0).add(entity.getLookAngle().scale(0.7)), 0.8F, 15755904, 24);
      level.sendParticles(MoonUtil.CRIMSON_DUST, entity.getX(), entity.getY(0.7), entity.getZ(), 24, 0.3, 0.3, 0.3, 0.02);
      level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4F, 1.2F);
   }

   private void takeLife(ServerLevel level, LivingEntity entity, LivingEntity target) {
      MoonFx.send(
         level, MoonFx.Kind.STRAND, target.position().add(0.0, target.getBbHeight() * 0.6, 0.0), entity.position().add(0.0, 1.2, 0.0), 1.0F, 8006298, 24, null
      );
      MoonFx.send(level, MoonFx.Kind.FLASH, target.position().add(0.0, target.getBbHeight() * 0.5, 0.0), 1.6F, 3803690, 16);
      level.playSound(null, target.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.6F, 1.8F);
      target.invulnerableTime = 0;
      target.hurt(ModDamageTypes.source(level, ModDamageTypes.LIFE_DEPRIVATION, entity), 600.0F * this.multiplier(entity));
   }

   private void withTarget(LivingEntity entity, Consumer<LivingEntity> action) {
      LivingEntity target = AbilityUtil.getTargetEntity(entity, 20, 1.5F, false, true);
      if (target == null) {
         MoonUtil.fail(entity, this, "lotm.moon.no_target");
      } else {
         action.accept(target);
      }
   }

   private static void cleanse(ServerLevel level, LivingEntity target, int seq) {
      CorruptionTier cap = seq <= 0 ? CorruptionTier.MAJOR : CorruptionTier.NORMAL;
      CorruptionComponent component = CorruptionManager.get(target);

      for (String path : BeyonderData.pathways) {
         CorruptionTier tier = component.getTier(path);
         if (tier != null && tier != CorruptionTier.NONE && tier.level() <= cap.level()) {
            CorruptionManager.setPermanentTier(target, path, CorruptionTier.NONE);
         }
      }

      ((SanityComponent)target.getData(ModAttachments.SANITY_COMPONENT)).increaseSanityAndSync(0.2F, target);
      MoonFx.send(level, MoonFx.Kind.FLASH, target.position().add(0.0, target.getBbHeight() * 0.5, 0.0), 1.6F, 15755904, 18);
      MoonFx.send(level, MoonFx.Kind.RING, target.position(), 2.2F, 15755904, 18);
      level.playSound(null, target.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 1.6F);
   }

   private static void aggravate(ServerLevel level, LivingEntity caster, LivingEntity target) {
      CorruptionComponent component = CorruptionManager.get(target);
      String worst = null;
      CorruptionTier worstTier = CorruptionTier.NONE;

      for (String path : BeyonderData.pathways) {
         CorruptionTier tier = component.getTier(path);
         if (tier != null && tier.level() > worstTier.level()) {
            worst = path;
            worstTier = tier;
         }
      }

      if (worst == null) {
         MoonCorruption.atLeast(target, CorruptionTier.MINOR);
      } else {
         CorruptionTier next = worstTier.next();
         if (next == CorruptionTier.COMPLETE) {
            CompoundTag tag = new CompoundTag();
            tag.putString("path", worst);
            tag.putInt("prev", worstTier.level());
            tag.putLong("until", level.getGameTime() + 6000L);
            target.getPersistentData().put("lotm_moon_aggravated", tag);
         }

         CorruptionManager.setPermanentTier(target, worst, next);
      }

      MoonFx.send(level, MoonFx.Kind.FLASH, target.position().add(0.0, target.getBbHeight() * 0.5, 0.0), 1.4F, 8006298, 18);
      level.playSound(null, target.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 1.2F, 0.6F);
   }

   public static void tickAggravated(LivingEntity e) {
      CompoundTag tag = e.getPersistentData().getCompound("lotm_moon_aggravated");
      if (!tag.isEmpty() && e.level().getGameTime() >= tag.getLong("until")) {
         e.getPersistentData().remove("lotm_moon_aggravated");
         String path = tag.getString("path");
         if (CorruptionManager.get(e).getTier(path) == CorruptionTier.COMPLETE) {
            CorruptionManager.setPermanentTier(e, path, CorruptionTier.values()[Math.clamp((long)tag.getInt("prev"), 0, 3)]);
         }
      }
   }

   private static void evolve(ServerLevel level, LivingEntity caster, LivingEntity target) {
      if (!MoonMobs.isEvolved(target)) {
         MoonMobs.applyEvolvedBody(target);
      }

      MoonCorruption.atLeast(target, CorruptionTier.NORMAL);
      MoonFx.send(level, MoonFx.Kind.SIGIL, target.position(), 1.6F, 14688314, 30);
      MoonFx.send(level, MoonFx.Kind.FLASH, target.position().add(0.0, target.getBbHeight() * 0.5, 0.0), 1.2F, 14688314, 16);
      level.playSound(null, target.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.PLAYERS, 1.0F, 0.8F);
   }

   public static void tickEvolved(LivingEntity e) {
      if (MoonMobs.isEvolved(e) && MoonCorruption.tier(e).level() < CorruptionTier.NORMAL.level()) {
         MoonMobs.removeEvolvedBody(e);
      }
   }

   @Override
   public int getNPCSelectedAbility(LivingEntity entity, Level level) {
      return NPCAI.attack(entity, 18.0) ? this.npcPick(entity, new int[]{1, 3}) : -1;
   }
}
