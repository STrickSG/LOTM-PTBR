package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.attachments.AbilityCooldownComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SeaKingdomData;
import de.jakob.lotm.attachments.ShapeShiftComponent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.fool.marionettes.ControllingUtils;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.SeaKingdom;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.StormIncarnationAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenSeaMasterMenuPacket;
import de.jakob.lotm.network.packets.toClient.OpenSeaReportsPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.shapeShifting.ShapeShiftingUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Component.Serializer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class SeaMasterAbility extends SelectableAbility {
   public static final String ID = "sea_master_ability";
   public static final int MENU_FORMS = 0;
   public static final int MENU_SUBORDINATES = 1;
   private static final String SELF = "self";
   private static final List<String> FORMS = List.of(
      "dolphin", "cod", "salmon", "tropical_fish", "pufferfish", "squid", "glow_squid", "turtle", "axolotl", "guardian", "parrot"
   );
   private static final Set<String> FLYING_FORMS = Set.of("parrot");
   private static final float ESTABLISH_COST = 5000.0F;
   private static final float MINOR_COST = 300.0F;
   private static final int ESTABLISH_COOLDOWN = 1200;
   private static final double ARMY_RING = 4.0;
   private static final double ECHO_RANGE = 8.0;
   private static final int FORM_EFFECT_TICKS = 60;
   private static final int COLOR = 3123400;
   private static final Map<UUID, String> FORMED = new ConcurrentHashMap<>();
   private static final Set<UUID> SURVEILLING = ConcurrentHashMap.newKeySet();
   private static final Set<UUID> INCARNATED = ConcurrentHashMap.newKeySet();
   private static SeaMasterAbility instance;

   public SeaMasterAbility(String id) {
      super(id, 1.0F);
      this.canBeUsedByNPC = false;
      this.canBeImitated = false;
      this.canBeShared = false;
      instance = this;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("tyrant", 3));
   }

   @Override
   protected float getSpiritualityCost() {
      return 300.0F;
   }

   @Override
   public float getInflatedSpiritualityCost(LivingEntity entity, ServerLevel level, int seq) {
      return this.getCastSubAbilityIndex(entity) == 0 && SeaKingdom.of(level.getServer(), entity.getUUID()) == null ? 5000.0F : 300.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{
         "ability.lotmcraft.sea_master.establish_kingdom",
         "ability.lotmcraft.sea_master.shapeshift",
         "ability.lotmcraft.sea_master.summon_army",
         "ability.lotmcraft.sea_master.monitor",
         "ability.lotmcraft.sea_master.surveillance",
         "ability.lotmcraft.sea_master.witness_past",
         "ability.lotmcraft.sea_master.reports"
      };
   }

   private static void message(LivingEntity entity, String key, Object... args) {
      AbilityUtil.sendActionBar(entity, Component.translatable(key, args).withColor(3123400));
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         if (SURVEILLING.contains(player.getUUID())) {
            endSurveillance(player);
         } else {
            switch (abilityIndex) {
               case 0:
                  boolean existed = SeaKingdom.of(serverLevel.getServer(), player.getUUID()) != null;
                  SeaKingdom.toggle(serverLevel, player, BeyonderData.getSequence(player));
                  if (!existed && SeaKingdom.of(serverLevel.getServer(), player.getUUID()) != null) {
                     ((AbilityCooldownComponent)player.getData(ModAttachments.COOLDOWN_COMPONENT)).setCooldown(this.getId(), 1200);
                     AbilityCooldownComponent.syncToClient(player);
                  }
                  break;
               case 1:
                  openForms(player);
                  break;
               case 2:
                  this.summonArmy(serverLevel, player);
                  break;
               case 3:
                  if (SeaKingdom.of(serverLevel.getServer(), player.getUUID()) == null) {
                     message(player, "ability.lotmcraft.sea_master.no_kingdom");
                     return;
                  }

                  message(player, SeaKingdom.toggleMonitor(player) ? "ability.lotmcraft.sea_master.monitor_on" : "ability.lotmcraft.sea_master.monitor_off");
                  break;
               case 4:
                  openSubordinates(serverLevel, player);
                  break;
               case 5:
                  this.witnessPast(serverLevel, player);
                  break;
               case 6:
                  openReports(serverLevel, player);
            }
         }
      }
   }

   private static void openReports(ServerLevel level, ServerPlayer player) {
      List<Integer> tabs = new ArrayList<>();
      List<String> texts = new ArrayList<>();
      List<Long> ages = new ArrayList<>();
      List<Boolean> located = new ArrayList<>();
      List<Integer> xs = new ArrayList<>();
      List<Integer> zs = new ArrayList<>();
      long now = System.currentTimeMillis();

      for (SeaKingdom.Report report : SeaKingdom.reports(player.getUUID())) {
         tabs.add(report.tab());
         texts.add(Serializer.toJson(report.text(), level.registryAccess()));
         ages.add(Math.max(0L, (now - report.time()) / 1000L));
         located.add(report.position() != null);
         xs.add(report.position() == null ? 0 : report.position().getX());
         zs.add(report.position() == null ? 0 : report.position().getZ());
      }

      SeaKingdomData.Kingdom kingdom = SeaKingdom.of(level.getServer(), player.getUUID());
      boolean visible = kingdom != null && kingdom.dimension == player.level().dimension();
      int centerX = visible ? kingdom.center.getX() : player.getBlockX();
      int centerZ = visible ? kingdom.center.getZ() : player.getBlockZ();
      int radius = visible ? kingdom.radius : 128;
      BlockPos body = player.blockPosition();
      PacketHandler.sendToPlayer(
         player, new OpenSeaReportsPacket(tabs, texts, ages, located, xs, zs, visible, centerX, centerZ, radius, body.getX(), body.getZ())
      );
   }

   private static void openForms(ServerPlayer player) {
      List<String> ids = new ArrayList<>();
      List<String> labels = new ArrayList<>();
      List<String> extras = new ArrayList<>();
      ids.add("self");
      labels.add("lotmcraft.sea_master.menu.own_form");
      extras.add("");

      for (String form : FORMS) {
         ids.add(form);
         labels.add("entity.minecraft." + form);
         extras.add("");
      }

      PacketHandler.sendToPlayer(player, new OpenSeaMasterMenuPacket(0, ids, labels, extras));
   }

   private static void openSubordinates(ServerLevel level, ServerPlayer player) {
      SeaKingdomData.Kingdom kingdom = SeaKingdom.of(level.getServer(), player.getUUID());
      if (kingdom == null) {
         message(player, "ability.lotmcraft.sea_master.no_kingdom");
      } else {
         ServerLevel kingdomLevel = level.getServer().getLevel(kingdom.dimension);
         if (kingdomLevel != null && kingdomLevel == level) {
            List<String> ids = new ArrayList<>();
            List<String> labels = new ArrayList<>();
            List<String> extras = new ArrayList<>();

            for (LivingEntity subordinate : SeaKingdom.loadedSubordinates(kingdomLevel, kingdom)) {
               ids.add(subordinate.getUUID().toString());
               labels.add(subordinate.hasCustomName() ? "literal:" + subordinate.getName().getString() : subordinate.getType().getDescriptionId());
               extras.add("(" + (int)player.distanceTo(subordinate) + "m)");
            }

            PacketHandler.sendToPlayer(player, new OpenSeaMasterMenuPacket(1, ids, labels, extras));
         } else {
            message(player, "ability.lotmcraft.sea_master.other_dimension");
         }
      }
   }

   public static void select(ServerPlayer player, int mode, String id) {
      if (instance != null && instance.hasAbility(player, false) && BeyonderData.getSequence(player) <= 3) {
         if (mode == 0) {
            shapeshift(player, id);
         } else if (mode == 1) {
            surveil(player, id);
         }
      }
   }

   private static void shapeshift(ServerPlayer player, String form) {
      ServerLevel level = player.serverLevel();
      level.sendParticles(ParticleTypes.SPLASH, player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.5, 0.8, 0.5, 0.2);
      level.sendParticles(ParticleTypes.BUBBLE_POP, player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.4, 0.6, 0.4, 0.05);
      level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 1.0F, 1.2F);
      if ("self".equals(form)) {
         FORMED.remove(player.getUUID());
         ShapeShiftingUtil.resetShape(player);
      } else if (FORMS.contains(form)) {
         ShapeShiftingUtil.performShapeShifting(player, "minecraft:" + form, false, false);
         FORMED.put(player.getUUID(), form);
      }
   }

   private static void surveil(ServerPlayer player, String id) {
      SeaKingdomData.Kingdom kingdom = SeaKingdom.of(player.server, player.getUUID());
      if (kingdom == null) {
         return;
      }
      UUID uuid;
      try {
         uuid = UUID.fromString(id);
      } catch (IllegalArgumentException e) {
         return;
      }

      if (!kingdom.subordinates.contains(uuid) || !(player.serverLevel().getEntity(uuid) instanceof LivingEntity subordinate) || !subordinate.isAlive()) {
         return;
      }
      if (ControllingUtils.isControlling(player)) {
         return;
      }
      boolean incarnation = StormIncarnationAbility.active(player);
      if (!ControllingUtils.startControlling(player, subordinate, incarnation, true)) {
         return;
      }
      ControllingUtils.setAllowedAbilitiesWhileControlling(player, List.of("sea_master_ability"));
      if (incarnation) {
         StormIncarnationAbility.keepOwnAbilities(player);
         INCARNATED.add(player.getUUID());
      }

      SURVEILLING.add(player.getUUID());
      message(player, "ability.lotmcraft.sea_master.surveillance_started");
   }

   private static void endSurveillance(ServerPlayer player) {
      SURVEILLING.remove(player.getUUID());
      INCARNATED.remove(player.getUUID());
      if (ControllingUtils.isControlling(player)) {
         ControllingUtils.cancel(player, 0.0F, true, false);
      }
   }

   public static boolean surveilling(Player player) {
      return SURVEILLING.contains(player.getUUID());
   }

   private void summonArmy(ServerLevel level, ServerPlayer player) {
      SeaKingdomData.Kingdom kingdom = SeaKingdom.of(level.getServer(), player.getUUID());
      if (kingdom == null) {
         message(player, "ability.lotmcraft.sea_master.no_kingdom");
      } else {
         ServerLevel kingdomLevel = level.getServer().getLevel(kingdom.dimension);
         if (kingdomLevel != level) {
            message(player, "ability.lotmcraft.sea_master.other_dimension");
         } else {
            List<LivingEntity> army = SeaKingdom.loadedSubordinates(level, kingdom);

            for (int i = 0; i < army.size(); i++) {
               LivingEntity subordinate = army.get(i);
               double angle = (Math.PI * 2) * i / Math.max(1, army.size());
               Vec3 spot = player.position().add(Math.cos(angle) * 4.0, 0.0, Math.sin(angle) * 4.0);
               level.sendParticles(ParticleTypes.SPLASH, subordinate.getX(), subordinate.getY() + 0.5, subordinate.getZ(), 15, 0.3, 0.3, 0.3, 0.1);
               subordinate.teleportTo(spot.x, spot.y, spot.z);
               level.sendParticles(ParticleTypes.BUBBLE_POP, spot.x, spot.y + 0.5, spot.z, 15, 0.3, 0.3, 0.3, 0.05);
            }

            level.playSound(null, player.blockPosition(), SoundEvents.CONDUIT_ATTACK_TARGET, SoundSource.PLAYERS, 2.0F, 0.8F);
            message(player, "ability.lotmcraft.sea_master.army_summoned", army.size());
         }
      }
   }

   private void witnessPast(ServerLevel level, ServerPlayer player) {
      SeaKingdomData.Kingdom kingdom = SeaKingdom.ownKingdom(player);
      if (kingdom == null) {
         message(player, "ability.lotmcraft.sea_master.not_in_kingdom");
      } else {
         SeaKingdomData.Echo echo = SeaKingdom.nearestEcho(kingdom, player.position(), 8.0);
         if (echo == null) {
            message(player, "ability.lotmcraft.sea_master.no_echo");
         } else {
            Vec3 at = echo.position();
            level.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 0.5, at.z, 80, 0.6, 1.2, 0.6, 0.2);
            level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, at.x, at.y, at.z, 40, 0.4, 0.2, 0.4, 0.3);
            level.sendParticles(ParticleTypes.FALLING_WATER, at.x, at.y + 2.5, at.z, 40, 0.8, 0.4, 0.8, 0.0);
            level.playSound(null, BlockPos.containing(at), SoundEvents.AMBIENT_UNDERWATER_ENTER, SoundSource.PLAYERS, 1.5F, 0.7F);
            level.playSound(null, BlockPos.containing(at), SoundEvents.CONDUIT_AMBIENT, SoundSource.PLAYERS, 1.5F, 1.2F);
            player.sendSystemMessage(
               Component.translatable("ability.lotmcraft.sea_master.witness_victim", new Object[]{SeaKingdom.readComponent(level, echo.victim())})
                  .withColor(3123400)
            );
            player.sendSystemMessage(
               Component.translatable("ability.lotmcraft.sea_master.witness_cause", new Object[]{SeaKingdom.readComponent(level, echo.cause())})
                  .withColor(3123400)
            );
            if (!echo.killer().isEmpty() && echo.killerPosition() != null) {
               Vec3 killer = echo.killerPosition();
               player.sendSystemMessage(
                  Component.translatable(
                        "ability.lotmcraft.sea_master.witness_killer",
                        new Object[]{
                           SeaKingdom.readComponent(level, echo.killer()), (int)Math.floor(killer.x), (int)Math.floor(killer.y), (int)Math.floor(killer.z)
                        }
                     )
                     .withColor(3123400)
               );
            } else {
               player.sendSystemMessage(Component.translatable("ability.lotmcraft.sea_master.witness_no_killer").withColor(3123400));
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(Post event) {
      if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0) {
         if (SURVEILLING.contains(player.getUUID()) && !ControllingUtils.isControlling(player)) {
            SURVEILLING.remove(player.getUUID());
            INCARNATED.remove(player.getUUID());
         }

         if (SURVEILLING.contains(player.getUUID()) && !SeaKingdom.inDomain(player)) {
            endSurveillance(player);
            message(player, "ability.lotmcraft.sea_master.not_in_kingdom");
         }

         String form = FORMED.get(player.getUUID());
         if (form != null) {
            String shape = ((ShapeShiftComponent)player.getData(ModAttachments.SHAPE_SHIFT)).getShape();
            if (!("minecraft:" + form).equals(shape)) {
               FORMED.remove(player.getUUID());
            } else if (!FLYING_FORMS.contains(form)) {
               player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 60, 0, false, false, false));
               player.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 60, 0, false, false, false));
               player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 60, 1, false, false, false));
            }
         }
      }
   }

   @SubscribeEvent
   public static void onAttack(AttackEntityEvent event) {
      if (SURVEILLING.contains(event.getEntity().getUUID())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onIncomingDamage(LivingIncomingDamageEvent event) {
      if (event.getSource().getEntity() instanceof Player player && SURVEILLING.contains(player.getUUID()) && !INCARNATED.contains(player.getUUID())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      FORMED.remove(event.getEntity().getUUID());
      SURVEILLING.remove(event.getEntity().getUUID());
      INCARNATED.remove(event.getEntity().getUUID());
   }
}
