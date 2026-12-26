package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.HermitComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ActiveStatusHandler;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.beyonders.abilities.hermit.spells.SceneMemory;
import de.jakob.lotm.beyonders.potions.BeyonderPotion;
import de.jakob.lotm.beyonders.potions.PotionRecipe;
import de.jakob.lotm.beyonders.potions.PotionRecipes;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.HermitFieldEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.hermit.HermitHighPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class ClairvoyanceAbility extends SelectableAbility {
   private static final Random RANDOM = new Random();
   private static final int PURPLE_VISION = -1436934516;

   public ClairvoyanceAbility(String id) {
      super(id, 2.0F);
      this.canBeCopied = false;
      this.canBeUsedInCharm = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedByNPC = false;
      this.canBeShared = false;
      ActiveStatusHandler.register((player, active) -> {
         if (HermitUtil.atLeast(player, 3) && HermitUtil.data(player).flag((byte)2)) {
            active.add(new ActiveStatusHandler.Entry(this.getId() + ":0", Component.translatable("ability.lotmcraft.clairvoyance.foresight")));
         }
      });
      this.canBeImitated = false;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("hermit", 3));
   }

   @Override
   protected float getSpiritualityCost() {
      return 60.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{
         "ability.lotmcraft.clairvoyance.foresight",
         "ability.lotmcraft.clairvoyance.choice",
         "ability.lotmcraft.clairvoyance.past",
         "ability.lotmcraft.clairvoyance.apocalypse"
      };
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int index) {
      if (level instanceof ServerLevel serverLevel) {
         switch (index) {
            case 0:
               this.foresight(serverLevel, entity);
               break;
            case 1:
               this.choice(serverLevel, entity);
               break;
            case 2:
               this.past(serverLevel, entity);
               break;
            case 3:
               this.apocalypse(serverLevel, entity);
         }
      }
   }

   public static boolean pryingCost(LivingEntity caster, LivingEntity subject) {
      if (subject != null && BeyonderData.isBeyonder(subject)) {
         int gap = BeyonderData.getSequence(caster) - BeyonderData.getSequence(subject);
         if (gap < 2) {
            return false;
         } else {
            if (!HermitUtil.atLeast(caster, 1)) {
               caster.invulnerableTime = 0;
               caster.hurt(caster.damageSources().magic(), 2.0F * gap);
            }

            ((SanityComponent)caster.getData(ModAttachments.SANITY_COMPONENT)).decreaseSanityAndSync(0.05F * gap, caster);
            HermitUtil.warn(caster, "lotm.hermit.clairvoyance.blurred");
            return true;
         }
      } else {
         return false;
      }
   }

   private static void prophecyVisual(ServerLevel level, LivingEntity caster, String caption) {
      HermitFieldEntity.spawn(level, 22, caster.position(), 3.5F, 70).owner(caster).follow(caster, 0.0);
      FxHandler.play(level, "hermit_prophecy", caster.position(), 1.0);
      if (caster instanceof ServerPlayer p) {
         PacketHandler.sendToPlayer(p, HermitHighPacket.vision(-1436934516, 2.0F, caption));
      }

      level.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2F, 0.5F);
      HermitUtil.act(caster, "use_prophecy");
   }

   private void foresight(ServerLevel level, LivingEntity entity) {
      HermitComponent data = HermitUtil.data(entity);
      boolean on = !data.flag((byte)2);
      data.setFlag((byte)2, on);
      HermitUtil.sync(entity);
      HermitFieldEntity.openEye(level, entity, on ? 3 : 2, 0.75F, on ? 40 : 22);
      if (on) {
         FxHandler.playAtHead(level, "hermit_eye_open", entity);
      }

      level.playSound(null, entity.blockPosition(), on ? SoundEvents.ENDER_EYE_LAUNCH : SoundEvents.ENDER_EYE_DEATH, SoundSource.PLAYERS, 0.7F, 1.5F);
      HermitUtil.message(entity, on ? "lotm.hermit.clairvoyance.foresight_on" : "lotm.hermit.clairvoyance.foresight_off");
   }

   public static void foresightTick(ServerPlayer player) {
      HermitComponent data = HermitUtil.data(player);
      if (data.flag((byte)2)) {
         if (HermitUtil.atLeast(player, 3) && HermitUtil.spend(player, 10.0F)) {
            foreseeDanger(player);
         } else {
            data.setFlag((byte)2, false);
            HermitUtil.sync(player);
            HermitUtil.message(player, "lotm.hermit.clairvoyance.foresight_off");
         }
      }
   }

   public static boolean dodges(LivingEntity target, DamageSource source) {
      if (!(target instanceof ServerPlayer player && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY))) {
         return false;
      } else if (!HermitUtil.atLeast(player, 3) || !HermitUtil.data(player).flag((byte)2)) {
         return false;
      } else if (player.getRandom().nextFloat() >= 0.25F) {
         return false;
      } else {
         HermitUtil.message(player, "lotm.hermit.clairvoyance.foresight_dodge");
         player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ENDER_EYE_LAUNCH, SoundSource.PLAYERS, 0.5F, 1.8F);
         return true;
      }
   }

   private static void foreseeDanger(ServerPlayer player) {
      ServerLevel level = player.serverLevel();
      Vec3 eye = player.getEyePosition();
      LivingEntity nearest = null;
      double nearestDistance = Double.MAX_VALUE;
      int threats = 0;

      for (LivingEntity e : level.getEntitiesOfClass(
         LivingEntity.class, player.getBoundingBox().inflate(32.0), ex -> ex != player && ex.isAlive() && !AllyUtil.areAllies(player, ex)
      )) {
         boolean hunting = e instanceof Mob mob && mob.getTarget() == player;
         boolean aiming = e instanceof Player && e.getLookAngle().dot(eye.subtract(e.getEyePosition()).normalize()) > 0.97 && e.hasLineOfSight(player);
         if (hunting || aiming) {
            threats++;
            SubordinateUtils.highlightFor(e, player, 30);
            double distance = e.distanceToSqr(player);
            if (distance < nearestDistance) {
               nearestDistance = distance;
               nearest = e;
            }
         }
      }

      boolean incoming = false;

      for (Projectile p : level.getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(16.0), px -> px.getOwner() != player)) {
         Vec3 motion = p.getDeltaMovement();
         if (!(motion.lengthSqr() < 0.01)
            && !(p.getOwner() instanceof LivingEntity owner && AllyUtil.areAllies(player, owner))
            && motion.normalize().dot(eye.subtract(p.position()).normalize()) > 0.9) {
            incoming = true;
            break;
         }
      }

      if (incoming) {
         HermitUtil.warn(player, "lotm.hermit.clairvoyance.foresight_projectile");
      } else if (nearest != null) {
         HermitUtil.warn(player, "lotm.hermit.clairvoyance.foresight_danger", nearest.getDisplayName(), threats);
      }
   }

   private void choice(ServerLevel level, LivingEntity entity) {
      LivingEntity target = AbilityUtil.getTargetEntity(entity, 48, 1.5F, true, true);
      ItemStack held = entity.getMainHandItem();
      Component danger = null;
      if (target != null) {
         boolean blurred = pryingCost(entity, target);
         float threat = threat(entity, target);
         Component verdict = rating(threat);
         if (!blurred && (BeyonderData.isBeyonder(target) || target.getMaxHealth() >= 100.0F)) {
            danger = dangerOf(target);
         }

         prophecyVisual(level, entity, "lotm.hermit.vision.choice_fight");
         entity.sendSystemMessage(
            Component.translatable("lotm.hermit.clairvoyance.choice_fight", new Object[]{target.getDisplayName(), verdict}).withColor(13809919)
         );
      } else if (held.getItem() instanceof BeyonderPotion potion) {
         int seq = BeyonderData.isBeyonder(entity) ? BeyonderData.getSequence(entity) : 10;
         boolean same = !BeyonderData.isBeyonder(entity) || potion.getPathway().equals(BeyonderData.getPathway(entity));
         float digestion = entity instanceof Player p ? BeyonderData.getDigestionProgress(p) : 1.0F;
         float threat;
         if (potion.getSequence() >= seq - 1 && (same || !BeyonderData.isBeyonder(entity))) {
            if (potion.getSequence() == seq - 1 && digestion < 1.0F) {
               threat = 1.5F;
            } else if (potion.getSequence() >= seq) {
               threat = 0.5F;
            } else {
               threat = 0.4F;
            }
         } else {
            threat = 3.0F;
         }

         Component verdict = rating(threat);
         prophecyVisual(level, entity, "lotm.hermit.vision.choice_use");
         entity.sendSystemMessage(Component.translatable("lotm.hermit.clairvoyance.choice_use", new Object[]{held.getHoverName(), verdict}).withColor(13809919));
      } else {
         BlockPos pos = AbilityUtil.getTargetBlock(entity, 32);
         BlockState state = level.getBlockState(pos);
         int hostiles = 0;
         LivingEntity strongest = null;

         for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(32.0))) {
            if (e instanceof Enemy || BeyonderData.isBeyonder(e) && e instanceof Mob) {
               hostiles++;
               if (strongest == null || threat(entity, e) > threat(entity, strongest)) {
                  strongest = e;
               }
            }
         }

         float threat = Math.min(3.0F, hostiles * 0.15F + (strongest == null ? 0.0F : threat(entity, strongest)));
         Component verdict = rating(threat);
         if (strongest != null && threat >= 1.0F) {
            danger = strongest.getDisplayName();
         }

         prophecyVisual(level, entity, "lotm.hermit.vision.choice_enter");
         entity.sendSystemMessage(
            Component.translatable("lotm.hermit.clairvoyance.choice_enter", new Object[]{state.getBlock().getName(), verdict}).withColor(13809919)
         );
      }

      if (danger != null) {
         entity.sendSystemMessage(
            Component.translatable("lotm.hermit.clairvoyance.danger", new Object[]{danger})
               .withStyle(new ChatFormatting[]{ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC})
         );
      }
   }

   private static float threat(LivingEntity caster, LivingEntity target) {
      int casterSeq = BeyonderData.isBeyonder(caster) ? BeyonderData.getSequence(caster) : 10;
      int targetSeq = BeyonderData.isBeyonder(target) ? BeyonderData.getSequence(target) : 10;
      float t = (casterSeq - targetSeq) * 0.6F + 0.5F;
      t += Math.max(0.0F, target.getMaxHealth() - caster.getMaxHealth()) / Math.max(20.0F, caster.getMaxHealth());
      if (!BeyonderData.isBeyonder(target) && casterSeq <= 4) {
         t = Math.min(t, 0.3F);
      }

      return t;
   }

   private static Component rating(float threat) {
      String key = threat < 0.9F ? "safe" : (threat < 1.8F ? "risky" : "deadly");
      ChatFormatting color = threat < 0.9F ? ChatFormatting.GREEN : (threat < 1.8F ? ChatFormatting.GOLD : ChatFormatting.DARK_RED);
      return Component.translatable("lotm.hermit.clairvoyance." + key).withStyle(new ChatFormatting[]{color, ChatFormatting.BOLD});
   }

   private static Component dangerOf(LivingEntity target) {
      List<Ability> abilities = LOTMCraft.abilityHandler.getAllAbilitiesForEntity(target);
      return !abilities.isEmpty()
         ? abilities.get(RANDOM.nextInt(abilities.size())).getName()
         : Component.translatable("lotm.hermit.clairvoyance.danger_strength", new Object[]{(int)target.getMaxHealth()});
   }

   private void past(ServerLevel level, LivingEntity entity) {
      Vec3 at = AbilityUtil.getTargetLocation(entity, 32, 1.5F);
      prophecyVisual(level, entity, "lotm.hermit.vision.past");
      SceneMemory.depict(level, entity, at, 600, 16.0, 64, false);
      List<SceneMemory.Cast> casts = SceneMemory.castsNear(level, at, 16.0, 12000L);
      HermitUtil.act(entity, "see_past");
      if (!casts.isEmpty()) {
         entity.sendSystemMessage(Component.translatable("lotm.hermit.clairvoyance.past_casts").withStyle(ChatFormatting.DARK_PURPLE));
         long now = level.getGameTime();
         int shown = 0;

         for (SceneMemory.Cast c : casts) {
            Ability a = LOTMCraft.abilityHandler.getById(c.ability());
            Component name = a == null ? Component.literal(c.ability()) : a.getName();
            entity.sendSystemMessage(
               Component.translatable("lotm.hermit.clairvoyance.past_cast", new Object[]{c.user(), name, (now - c.tick()) / 20L}).withColor(13809919)
            );
            if (++shown >= 8) {
               break;
            }
         }
      }
   }

   private void apocalypse(ServerLevel level, LivingEntity entity) {
      HermitComponent data = HermitUtil.data(entity);
      long day = HermitHigh.day(level);
      if (!(entity instanceof Player p && p.hasInfiniteMaterials()) && data.chargesUsed("apocalypse_sight", day) >= 1) {
         HermitUtil.warn(entity, "lotm.hermit.clairvoyance.apocalypse_used");
         if (entity instanceof Player player) {
            AbilityUtil.refund(player, this);
         }
         return;
      }

      data.useCharge("apocalypse_sight", day);
      HermitUtil.sync(entity);
      HermitFieldEntity.spawn(level, 22, entity.position(), 6.0F, 100).owner(entity).follow(entity, 0.0);
      FxHandler.play(level, "hermit_apocalypse", entity.position(), 1.0);
      if (entity instanceof ServerPlayer p) {
         PacketHandler.sendToPlayer(p, HermitHighPacket.vision(-866514422, 3.0F, "lotm.hermit.vision.apocalypse"));
      }

      level.playSound(null, entity.blockPosition(), SoundEvents.WITHER_DEATH, SoundSource.PLAYERS, 0.3F, 0.5F);
      level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2F, 0.4F);
      HermitUtil.act(entity, "use_prophecy");
      if (entity instanceof Player player) {
         int var15 = BeyonderData.getSequence(player);
         int next = Math.max(0, var15 - 1);
         player.sendSystemMessage(
            Component.translatable("lotm.hermit.clairvoyance.apocalypse_seen")
               .withStyle(new ChatFormatting[]{ChatFormatting.DARK_RED, ChatFormatting.ITALIC})
         );
         PotionRecipe recipe = null;

         for (PotionRecipe r : PotionRecipes.RECIPES) {
            if (r.potion().getPathway().equals("hermit") && r.potion().getSequence() == next) {
               recipe = r;
            }
         }

         if (recipe != null && var15 > 0) {
            player.sendSystemMessage(
               Component.translatable("lotm.hermit.clairvoyance.apocalypse_ritual", new Object[]{recipe.potion().getName(new ItemStack(recipe.potion()))})
                  .withColor(16770984)
            );
            boolean all = true;
            all &= requirement(player, recipe.mainIngredient());

            for (ItemStack s : recipe.supplementaryIngredients()) {
               all &= requirement(player, s);
            }

            boolean digested = BeyonderData.getDigestionProgress(player) >= 1.0F;
            boolean sane = ((SanityComponent)player.getData(ModAttachments.SANITY_COMPONENT)).getSanity() >= 0.6F;
            player.sendSystemMessage(check(Component.translatable("lotm.hermit.clairvoyance.req_digested"), digested));
            player.sendSystemMessage(check(Component.translatable("lotm.hermit.clairvoyance.req_sanity"), sane));
            player.sendSystemMessage(
               Component.translatable(
                     all && digested && sane ? "lotm.hermit.clairvoyance.apocalypse_ready" : "lotm.hermit.clairvoyance.apocalypse_not_ready"
                  )
                  .withStyle(new ChatFormatting[]{all && digested && sane ? ChatFormatting.GOLD : ChatFormatting.GRAY, ChatFormatting.ITALIC})
            );
         } else {
            player.sendSystemMessage(Component.translatable("lotm.hermit.clairvoyance.apocalypse_none").withColor(13809919));
         }
      }
   }

   private static boolean requirement(Player player, ItemStack wanted) {
      if (wanted != null && !wanted.isEmpty()) {
         boolean has = player.getInventory().items.stream().anyMatch(s -> PotionRecipes.areSimilar(s, wanted));
         player.sendSystemMessage(check(wanted.getHoverName().copy(), has));
         return has;
      } else {
         return true;
      }
   }

   private static Component check(Component line, boolean ok) {
      MutableComponent mark = Component.literal(ok ? " ✔ " : " ✖ ").withStyle(ok ? ChatFormatting.GREEN : ChatFormatting.RED);
      return mark.append(line.copy().withStyle(ok ? ChatFormatting.GRAY : ChatFormatting.DARK_GRAY));
   }

   public static void counterProphecy(LivingEntity user, Ability ability) {
      if (user.level() instanceof ServerLevel level && ability != null) {
         Vec3 eye = user.getEyePosition();
         Vec3 look = user.getLookAngle();

         for (ServerPlayer sage : level.players()) {
            if (sage != user && HermitUtil.atLeast(sage, 2) && !(sage.distanceToSqr(user) > 2304.0) && !Reenactments.isAlly(sage, user)) {
               Vec3 to = sage.getBoundingBox().getCenter().subtract(eye);
               double d = to.length();
               if (!(d < 0.5) && !(to.normalize().dot(look) < 0.92) && user.hasLineOfSight(sage)) {
                  boolean concealed = user.hasEffect(ModEffects.CONCEALMENT) || HermitHigh.has(user, HermitHigh.State.SNOW_WHITE);
                  PacketHandler.sendToPlayer(sage, HermitHighPacket.at((byte)2, eye, concealed ? 6 : 20, "lotmcraft." + ability.getId()));
               }
            }
         }
      }
   }
}
