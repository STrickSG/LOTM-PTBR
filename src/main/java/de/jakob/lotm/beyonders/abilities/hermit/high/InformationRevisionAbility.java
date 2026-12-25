package de.jakob.lotm.beyonders.abilities.hermit.high;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.hermit.HermitHighPacket;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class InformationRevisionAbility extends SelectableAbility {
   public static final int KNOWLEDGE = 2200;
   private static final int DURATION = 1200;
   private static final ResourceLocation HEALTH_ID = ResourceLocation.fromNamespaceAndPath("lotmcraft", "hermit_dragon_health");
   private static final ResourceLocation SCALE_ID = ResourceLocation.fromNamespaceAndPath("lotmcraft", "hermit_dragon_scale");
   private static final Map<UUID, InformationRevisionAbility.Form> FORMS = new ConcurrentHashMap<>();

   public InformationRevisionAbility(String id) {
      super(id, 60.0F);
      this.canBeCopied = false;
      this.canBeReplicated = false;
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
      return new HashMap<>(Map.of("hermit", 2));
   }

   @Override
   protected float getSpiritualityCost() {
      return 900.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{"ability.lotmcraft.information_revision.composite", "ability.lotmcraft.information_revision.draconic"};
   }

   public static boolean inRevision(LivingEntity e) {
      return FORMS.containsKey(e.getUUID());
   }

   public static boolean draconic(LivingEntity e) {
      InformationRevisionAbility.Form f = FORMS.get(e.getUUID());
      return f != null && "hermit_dragon".equals(f.data);
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int index) {
      if (!(level instanceof ServerLevel serverLevel)) return;
      if (inRevision(entity)) {
         end(serverLevel, entity);
         this.refund(entity);
         return;
      }

      if (HermitUtil.data(entity).knowledge() < 2200) {
         HermitUtil.warn(entity, "lotm.hermit.revision.knowledge", 2200);
         this.refund(entity);
         return;
      }

      TransformationComponent t = (TransformationComponent)entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
      if (t.isTransformed()) {
         HermitUtil.warn(entity, "lotm.hermit.revision.transformed");
         this.refund(entity);
         return;
      }

      if (index == 0) this.composite(serverLevel, entity);
      else this.draconicForm(serverLevel, entity);
   }

   private void composite(ServerLevel level, LivingEntity entity) {
      List<Reenactment> known = new ArrayList<>(MysticalReenactmentAbility.known(entity));
      known.removeIf(r -> r == Reenactment.AVALON || r == Reenactment.ARIADNES_THREAD);
      if (known.isEmpty()) {
         HermitUtil.warn(entity, "lotm.hermit.reenactment.none_known");
         this.refund(entity);
      } else {
         int start = 0;
         if (LOTMCraft.abilityHandler.getById("mystical_reenactment_ability") instanceof MysticalReenactmentAbility m) {
            List<Reenactment> all = MysticalReenactmentAbility.known(entity);
            int sel = m.getSelectedAbilityIndex(entity.getUUID());
            if (sel >= 0 && sel < all.size()) {
               start = Math.max(0, known.indexOf(all.get(sel)));
            }
         }

         List<Reenactment> chosen = new ArrayList<>();

         for (int i = 0; i < Math.min(3, known.size()); i++) {
            chosen.add(known.get((start + i) % known.size()));
         }

         transform(level, entity, "hermit_composite");
         FORMS.put(entity.getUUID(), new InformationRevisionAbility.Form("hermit_composite", level.getGameTime() + 1200L, chosen));
         String ids = String.join(",", chosen.stream().map(r -> r.id).toList());
         PacketHandler.sendToAllPlayers(new HermitHighPacket((byte)6, entity.getId(), 1200, 0.0F, 0.0, 0.0, 0.0, ids));
         FxHandler.play(level, "hermit_cast", entity.position().add(0.0, 0.1, 0.0), 2.0);
         level.playSound(null, entity.blockPosition(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.PLAYERS, 1.2F, 0.6F);
         HermitUtil.message(entity, "lotm.hermit.revision.composite", chosen.size());
         HermitUtil.act(entity, "revise_form");
      }
   }

   private void draconicForm(ServerLevel level, LivingEntity entity) {
      transform(level, entity, "hermit_dragon");
      FORMS.put(entity.getUUID(), new InformationRevisionAbility.Form("hermit_dragon", level.getGameTime() + 1200L, new ArrayList<>()));
      modifier(entity.getAttribute(Attributes.MAX_HEALTH), HEALTH_ID, 40.0);
      modifier(entity.getAttribute(Attributes.SCALE), SCALE_ID, 1.2);
      entity.heal(40.0F);
      entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1200, 3, false, false, true));
      if (entity instanceof Player player) {
         player.getAbilities().mayfly = true;
         player.getAbilities().setFlyingSpeed(0.09F);
         player.onUpdateAbilities();
      }

      FxHandler.play(level, "hermit_cast", entity.position().add(0.0, 0.1, 0.0), 3.0);
      level.playSound(null, entity.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.4F, 1.1F);
      level.playSound(null, entity.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 1.2F, 0.5F);
      HermitUtil.message(entity, "lotm.hermit.revision.draconic");
      HermitUtil.act(entity, "revise_form");
   }

   private static void transform(ServerLevel level, LivingEntity entity, String data) {
      TransformationComponent t = (TransformationComponent)entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
      t.setTransformedAndSync(true, entity);
      t.setTransformationIndexAndSync(TransformationComponent.TransformationType.MYTHICAL_CREATURE, entity);
      t.setAdditionalDataAndSync(data, entity);
      FxHandler.playOnBody(level, "hermit_knowledge_flood", entity);
   }

   private static void modifier(AttributeInstance attr, ResourceLocation id, double amount) {
      if (attr != null) {
         attr.removeModifier(id);
         attr.addTransientModifier(new AttributeModifier(id, amount, Operation.ADD_VALUE));
      }
   }

   public static void end(ServerLevel level, LivingEntity entity) {
      InformationRevisionAbility.Form f = FORMS.remove(entity.getUUID());
      if (f != null) {
         TransformationComponent t = (TransformationComponent)entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
         if (t.isTransformed() && f.data.equals(t.getAdditionalData())) {
            t.setTransformedAndSync(false, entity);
         }

         if ("hermit_dragon".equals(f.data)) {
            AttributeInstance hp = entity.getAttribute(Attributes.MAX_HEALTH);
            if (hp != null) {
               hp.removeModifier(HEALTH_ID);
            }

            AttributeInstance scale = entity.getAttribute(Attributes.SCALE);
            if (scale != null) {
               scale.removeModifier(SCALE_ID);
            }

            if (entity.getHealth() > entity.getMaxHealth()) {
               entity.setHealth(entity.getMaxHealth());
            }

            entity.removeEffect(MobEffects.DAMAGE_BOOST);
            if (entity instanceof Player player && !player.isCreative() && !player.isSpectator()) {
               player.getAbilities().mayfly = false;
               player.getAbilities().flying = false;
               player.getAbilities().setFlyingSpeed(0.05F);
               player.onUpdateAbilities();
            }
         }

         PacketHandler.sendToAllPlayers(new HermitHighPacket((byte)6, entity.getId(), 0, 0.0F, 0.0, 0.0, 0.0, ""));
         FxHandler.playOnBody(level, "hermit_knowledge_settle", entity);
         level.playSound(null, entity.blockPosition(), SoundEvents.ILLUSIONER_PREPARE_BLINDNESS, SoundSource.PLAYERS, 1.0F, 0.8F);
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(Post event) {
      if (!(event.getEntity().level() instanceof ServerLevel level)) return;
      Player player = event.getEntity();
      InformationRevisionAbility.Form f = FORMS.get(player.getUUID());
      if (f == null) return;
      TransformationComponent t = (TransformationComponent)player.getData(ModAttachments.TRANSFORMATION_COMPONENT);
      if (level.getGameTime() >= f.until || !player.isAlive() || !t.isTransformed() || !f.data.equals(t.getAdditionalData())) {
         end(level, player);
         return;
      }

      if (f.pending.isEmpty() || player.tickCount % 20 != 0) return;
      LivingEntity enemy = null;
      double best = 144.0;
      for (LivingEntity e : AbilityUtil.getNearbyEntities(player, level, player.position(), 12.0)) {
         if (!AbilityUtil.mayDamage(player, e) || Reenactments.isAlly(player, e)) continue;
         double d = e.distanceToSqr(player);
         if (d < best) {
            best = d;
            enemy = e;
         }
      }

      if (enemy != null) {
         Reenactment r = f.pending.remove(0);
         MysticalReenactmentAbility.castFree(level, player, r, enemy);
      }
   }

   @SubscribeEvent
   public static void onAttack(AttackEntityEvent event) {
      Player player = event.getEntity();
      if (!(player.level() instanceof ServerLevel level) || !draconic(player)) return;
      if (!(event.getTarget() instanceof LivingEntity main)) return;
      float damage = (float)player.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.6F;
      Vec3 center = main.position();
      for (LivingEntity e : AbilityUtil.getNearbyEntities(player, level, center, 4.5)) {
         if (e == main || !AbilityUtil.mayDamage(player, e) || Reenactments.isAlly(player, e)) continue;
         e.hurt(player.damageSources().playerAttack(player), damage);
         Vec3 push = e.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
         if (push.lengthSqr() > 1.0E-4) {
            e.knockback(1.0, -push.x, -push.z);
         }
      }

      FxHandler.play(level, "hermit_focus", center.add(0.0, 0.6, 0.0), 1.5);
      level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.2F, 0.6F);
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      if (event.getEntity().level() instanceof ServerLevel level) {
         end(level, event.getEntity());
      }
   }

   private void refund(LivingEntity entity) {
      if (entity instanceof Player player) {
         AbilityUtil.refund(player, this);
      }
   }

   private record Form(String data, long until, List<Reenactment> pending) {
   }
}
