package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonMobs;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.beyonders.abilities.moon.menu.MoonChoices;
import de.jakob.lotm.beyonders.abilities.moon.servants.MoonServants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class ProliferationAbility extends Ability {
   private static final String MENU = "proliferation";
   private static final Set<String> UNNATURAL = Set.of(
      "minecraft:wither",
      "minecraft:ender_dragon",
      "minecraft:giant",
      "minecraft:illusioner",
      "minecraft:zombie_horse",
      "minecraft:iron_golem",
      "minecraft:snow_golem",
      "minecraft:warden",
      "minecraft:elder_guardian",
      "minecraft:vex",
      "minecraft:evoker",
      "minecraft:vindicator",
      "minecraft:ravager",
      "minecraft:pillager"
   );
   private static final Set<String> UNSPAWNABLE = Set.of(
      "lotmcraft:adam",
      "lotmcraft:sasrir",
      "lotmcraft:iesus",
      "lotmcraft:aiur_moria",
      "lotmcraft:hilarion",
      "lotmcraft:kuthumi",
      "lotmcraft:saint_germain",
      "lotmcraft:serapis",
      "lotmcraft:venithan",
      "lotmcraft:fire_raven",
      "lotmcraft:fors_wall"
   );

   public ProliferationAbility(String id) {
      super(id, 30.0F);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeUsedInArtifact = false;
      this.hasOptimalDistance = false;
      this.canBeImitated = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 0));
   }

   @Override
   protected float getSpiritualityCost() {
      return 4000.0F;
   }

   public static List<EntityType<?>> natural() {
      List<EntityType<?>> out = new ArrayList<>();

      for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
         ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
         if (type.getCategory() != MobCategory.MISC
            && type.canSummon()
            && !UNNATURAL.contains(id.toString())
            && !UNSPAWNABLE.contains(id.toString())
            && !id.getPath().contains("angel")) {
            out.add(type);
         }
      }

      out.sort((a, b) -> a.getDescription().getString().compareToIgnoreCase(b.getDescription().getString()));
      return out;
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      if (!level.isClientSide && entity instanceof ServerPlayer player) {
         ArrayList entries = new ArrayList();

         for (EntityType<?> type : natural()) {
            entries.add(new MoonChoices.Entry(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString(), type.getDescription().copy()));
         }

         MoonChoices.open(player, "proliferation", Component.translatable("gui.lotmcraft.moon.proliferation"), entries);
      }
   }

   private static void bring(ServerPlayer player, String key) {
      ResourceLocation id = ResourceLocation.tryParse(key);
      if (id == null) {
         return;
      }

      EntityType<?> type = (EntityType<?>)BuiltInRegistries.ENTITY_TYPE.get(id);
      if (!natural().contains(type)) {
         return;
      }

      ServerLevel level = player.serverLevel();
      Entity created = type.create(level);
      if (!(created instanceof Mob mob)) {
         if (created != null) {
            created.discard();
         }
         return;
      }

      Vec3 at = player.position().add(player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(2.5));
      mob.moveTo(at.x, player.getY(), at.z, player.getYRot() + 180.0F, 0.0F);
      mob.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.MOB_SUMMONED, null);
      mob.setPersistenceRequired();
      level.addFreshEntity(mob);
      MoonMobs.markLineage(mob, true);
      MoonServants.convert(level, mob, player, true, player);
      MoonFx.send(level, MoonFx.Kind.SIGIL, mob.position(), Math.max(1.2F, mob.getBbWidth() * 1.5F), 14688314, 40);
      MoonFx.send(level, MoonFx.Kind.FLASH, mob.position().add(0.0, mob.getBbHeight() * 0.5, 0.0), Math.max(1.0F, mob.getBbHeight()), 14688314, 16);
      level.playSound(null, mob.blockPosition(), SoundEvents.SNIFFER_EGG_HATCH, SoundSource.PLAYERS, 1.2F, 0.7F);
      MoonUtil.msg(player, "lotm.moon.proliferation.born", mob.getDisplayName());
   }

   static {
      MoonChoices.register("proliferation", ProliferationAbility::bring);
   }
}
