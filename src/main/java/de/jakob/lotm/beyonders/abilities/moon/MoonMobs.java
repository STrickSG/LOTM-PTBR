package de.jakob.lotm.beyonders.abilities.moon;

import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.custom.creatures.BeyonderCreatureEntity;
import de.jakob.lotm.entity.custom.creatures.ElderTreeEntity;
import de.jakob.lotm.entity.custom.creatures.TreeMentorEntity;
import de.jakob.lotm.entity.custom.treant.TreantEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.BeyonderMobData;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class MoonMobs {
   public static final String NO_DROP = "lotm_moon_nodrop";
   public static final String BLOOD_MOON_UNDEAD = "lotm_blood_moon_undead";
   public static final String LINEAGE = "lotm_moon_lineage";
   public static final String FORM_PREFIX = "moonform:";
   public static final List<String> SPIRIT_FORMS = List.of(
      "lotmcraft:spirit_ghost",
      "lotmcraft:spirit_dervish",
      "lotmcraft:spirit_blue_wizard",
      "lotmcraft:spirit_translucent_wizard",
      "lotmcraft:spirit_bane",
      "lotmcraft:spirit_malmouth",
      "lotmcraft:spirit_bubbles",
      "lotmcraft:spirit_bizarro_bane"
   );
   public static final List<String> ATTENTION_FORMS = List.of(
      "lotmcraft:spirit_ghost",
      "lotmcraft:spirit_bane",
      "lotmcraft:spirit_malmouth",
      "lotmcraft:spirit_bizarro_bane",
      "minecraft:wither",
      "minecraft:warden",
      "minecraft:ender_dragon"
   );
   private static final String[] NAMES = new String[]{
      "Lunelle",
      "Sanguine",
      "Vesper",
      "Cinder",
      "Ruby",
      "Nocturne",
      "Selene",
      "Crimson",
      "Hollow",
      "Ember",
      "Morrow",
      "Thistle",
      "Aster",
      "Wren",
      "Mira",
      "Dusk"
   };
   private static final ResourceLocation SERVANT_HEALTH = ResourceLocation.fromNamespaceAndPath("lotmcraft", "moon_servant_health");
   private static final ResourceLocation SERVANT_DAMAGE = ResourceLocation.fromNamespaceAndPath("lotmcraft", "moon_servant_damage");
   private static final ResourceLocation SERVANT_SPEED = ResourceLocation.fromNamespaceAndPath("lotmcraft", "moon_servant_speed");
   private static final ResourceLocation SERVANT_ARMOR = ResourceLocation.fromNamespaceAndPath("lotmcraft", "moon_servant_armor");
   private static final ResourceLocation EVOLVE_HEALTH = ResourceLocation.fromNamespaceAndPath("lotmcraft", "moon_evolve_health");
   private static final ResourceLocation EVOLVE_DAMAGE = ResourceLocation.fromNamespaceAndPath("lotmcraft", "moon_evolve_damage");
   private static final ResourceLocation EVOLVE_SPEED = ResourceLocation.fromNamespaceAndPath("lotmcraft", "moon_evolve_speed");
   private static final ResourceLocation EVOLVE_ARMOR = ResourceLocation.fromNamespaceAndPath("lotmcraft", "moon_evolve_armor");

   private MoonMobs() {
   }

   public static boolean isPlant(LivingEntity e) {
      return e instanceof TreantEntity || e instanceof ElderTreeEntity || e instanceof TreeMentorEntity;
   }

   public static boolean isBeyonderAnimal(LivingEntity e) {
      if (isPlant(e)) {
         return false;
      } else if (e instanceof BeyonderCreatureEntity) {
         return true;
      } else {
         EntityType<?> t = e.getType();
         return t == ModEntities.ASMANN.get()
            || t == ModEntities.MURLOC.get()
            || t == ModEntities.BLACK_HUNTING_GIANT_LIZARD.get()
            || t == ModEntities.SIX_WINGED_GARGOYLE.get()
            || t == ModEntities.FIRE_RAVEN.get()
            || t == ModEntities.MONSTER_BIRD.get();
      }
   }

   public static boolean hasNativeSequence(LivingEntity e) {
      return isPlant(e) || isBeyonderAnimal(e);
   }

   public static int creatureSequence(LivingEntity e) {
      if (BeyonderData.isBeyonder(e)) {
         return BeyonderData.getSequence(e);
      } else if (!hasNativeSequence(e)) {
         return 10;
      } else {
         float health = e.getMaxHealth();
         if (isPlant(e)) {
            return health <= 80.0F ? 10 : (health <= 150.0F ? 9 : (health <= 260.0F ? 8 : 7));
         } else if (health <= 40.0F) {
            return 9;
         } else if (health <= 120.0F) {
            return 8;
         } else if (health <= 250.0F) {
            return 7;
         } else if (health <= 500.0F) {
            return 6;
         } else if (health <= 900.0F) {
            return 5;
         }
         return 4;
      }
   }

   public static String randomPathway(RandomSource random) {
      List<String> list = BeyonderData.implementedPathways;
      return list.get(random.nextInt(list.size()));
   }

   public static void makeBeyonder(Mob mob, String pathway, int sequence, boolean noDrop) {
      mob.getPersistentData().putBoolean("lotmcraft_beyonder_mob_rolled", true);
      if (noDrop) {
         mob.getPersistentData().putBoolean("lotm_moon_nodrop", true);
      }

      BeyonderData.setBeyonder(mob, pathway, sequence, true, true, true, false);
      BeyonderMobData.allowBeyonderAbilities(mob);
      mob.setHealth(mob.getMaxHealth());
   }

   public static BeyonderNPCEntity spawnFormNpc(ServerLevel level, Vec3 pos, String pathway, int sequence, boolean hostile, String form) {
      BeyonderNPCEntity npc = new BeyonderNPCEntity(
         (EntityType<? extends PathfinderMob>)ModEntities.BEYONDER_NPC.get(),
         level,
         hostile,
         "moonform:" + form,
         pathway,
         Math.clamp((long)sequence, 0, 9),
         false,
         false
      );
      npc.setShouldDrop(false);
      npc.getPersistentData().putBoolean("lotm_moon_nodrop", true);
      npc.moveTo(pos.x, pos.y, pos.z, level.random.nextFloat() * 360.0F, 0.0F);
      level.addFreshEntity(npc);
      return npc;
   }

   public static String randomSpiritForm(RandomSource random) {
      return SPIRIT_FORMS.get(random.nextInt(SPIRIT_FORMS.size()));
   }

   public static void spawnBloodMoonUndead(ServerLevel level, BlockPos pos) {
      EntityType<?> type = (EntityType<?>)BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(randomSpiritForm(level.random)));
      Entity created = type.create(level);
      if (!(created instanceof Mob mob)) {
         if (created != null) {
            created.discard();
         }
         return;
      }
      mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
      mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
      mob.getPersistentData().putBoolean("lotm_blood_moon_undead", true);
      makeBeyonder(mob, randomPathway(level.random), 5, true);
      mob.targetSelector
         .addGoal(
            3,
            new NearestAttackableTargetGoal<>(
               mob,
               LivingEntity.class,
               10,
               true,
               false,
               e -> !e.getPersistentData().getBoolean("lotm_blood_moon_undead") && !(e instanceof Player p && (p.isCreative() || p.isSpectator()))
            )
         );
      mob.setCustomName(Component.translatable("lotm.moon.blood_moon_spirit"));
      level.addFreshEntity(mob);
      level.sendParticles(MoonUtil.BLOOD_DUST, mob.getX(), mob.getY() + 0.2, mob.getZ(), 30, 0.4, 0.1, 0.4, 0.02);
   }

   public static void spawnWildSpirit(ServerLevel level, BlockPos pos) {
      ResourceLocation id = ResourceLocation.parse(randomSpiritForm(level.random));
      EntityType<?> type = (EntityType<?>)BuiltInRegistries.ENTITY_TYPE.get(id);
      Entity created = type.create(level);
      if (created == null) {
         return;
      }
      created.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
      if (created instanceof Mob mob) {
         mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
      }

      level.addFreshEntity(created);
   }

   public static void markLineage(LivingEntity entity, boolean named) {
      entity.getPersistentData().putBoolean("lotm_moon_lineage", true);
      if (named && entity.getCustomName() == null) {
         entity.setCustomName(Component.literal(NAMES[entity.getRandom().nextInt(NAMES.length)]));
         if (entity instanceof Mob mob) {
            mob.setPersistenceRequired();
         }
      }
   }

   public static boolean isLineage(@Nullable Entity entity) {
      return entity != null && entity.getPersistentData().getBoolean("lotm_moon_lineage");
   }

   public static void applyServantBody(LivingEntity e) {
      modifier(e, Attributes.MAX_HEALTH, SERVANT_HEALTH, 12.0);
      modifier(e, Attributes.ATTACK_DAMAGE, SERVANT_DAMAGE, 3.0);
      modifier(e, Attributes.MOVEMENT_SPEED, SERVANT_SPEED, 0.02);
      modifier(e, Attributes.ARMOR, SERVANT_ARMOR, 2.0);
      e.getPersistentData().putBoolean("lotm_moon_servant_body", true);
   }

   public static void removeServantBody(LivingEntity e) {
      remove(e, Attributes.MAX_HEALTH, SERVANT_HEALTH);
      remove(e, Attributes.ATTACK_DAMAGE, SERVANT_DAMAGE);
      remove(e, Attributes.MOVEMENT_SPEED, SERVANT_SPEED);
      remove(e, Attributes.ARMOR, SERVANT_ARMOR);
      e.getPersistentData().remove("lotm_moon_servant_body");
      if (e.getHealth() > e.getMaxHealth()) {
         e.setHealth(e.getMaxHealth());
      }
   }

   public static void applyEvolvedBody(LivingEntity e) {
      modifier(e, Attributes.MAX_HEALTH, EVOLVE_HEALTH, 20.0);
      modifier(e, Attributes.ATTACK_DAMAGE, EVOLVE_DAMAGE, 5.0);
      modifier(e, Attributes.MOVEMENT_SPEED, EVOLVE_SPEED, 0.03);
      modifier(e, Attributes.ARMOR, EVOLVE_ARMOR, 4.0);
      e.getPersistentData().putBoolean("lotm_moon_evolved", true);
   }

   public static void removeEvolvedBody(LivingEntity e) {
      remove(e, Attributes.MAX_HEALTH, EVOLVE_HEALTH);
      remove(e, Attributes.ATTACK_DAMAGE, EVOLVE_DAMAGE);
      remove(e, Attributes.MOVEMENT_SPEED, EVOLVE_SPEED);
      remove(e, Attributes.ARMOR, EVOLVE_ARMOR);
      e.getPersistentData().remove("lotm_moon_evolved");
      if (e.getHealth() > e.getMaxHealth()) {
         e.setHealth(e.getMaxHealth());
      }
   }

   public static boolean isEvolved(LivingEntity e) {
      return e.getPersistentData().getBoolean("lotm_moon_evolved");
   }

   private static void modifier(LivingEntity e, Holder<Attribute> attribute, ResourceLocation id, double value) {
      AttributeInstance instance = e.getAttribute(attribute);
      if (instance == null) {
         return;
      }
      instance.removeModifier(id);
      instance.addPermanentModifier(new AttributeModifier(id, value, Operation.ADD_VALUE));
   }

   private static void remove(LivingEntity e, Holder<Attribute> attribute, ResourceLocation id) {
      AttributeInstance instance = e.getAttribute(attribute);
      if (instance != null) {
         instance.removeModifier(id);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onDrops(LivingDropsEvent event) {
      if (event.getEntity().getPersistentData().getBoolean("lotm_moon_nodrop")) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onXp(LivingExperienceDropEvent event) {
      if (event.getEntity().getPersistentData().getBoolean("lotm_moon_nodrop")) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onBaby(BabyEntitySpawnEvent event) {
      if (event.getChild() == null) {
         return;
      }
      if (isLineage(event.getParentA()) || isLineage(event.getParentB())) {
         markLineage(event.getChild(), false);
      }
   }
}
