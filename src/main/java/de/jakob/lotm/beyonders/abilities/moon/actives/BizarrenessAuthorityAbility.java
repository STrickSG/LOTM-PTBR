package de.jakob.lotm.beyonders.abilities.moon.actives;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.moon.MoonFx;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.SubstitutionHelper;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class BizarrenessAuthorityAbility extends SelectableAbility {
   private static final float CURSE_COST = 30.0F;
   private static final float TARGETED_GAIN = 3.0F;
   private static final float MAX_ENERGY = 300.0F;
   private static final int SEAL_TICKS = 1200;
   private static final int SWAP_HITS = 3;
   private static final int SWAP_TICKS = 600;
   private static final Map<UUID, Float> ENERGY = new ConcurrentHashMap<>();
   private static final Map<UUID, Map<UUID, Float>> TARGETED = new ConcurrentHashMap<>();
   private static final Map<UUID, BizarrenessAuthorityAbility.Swap> SWAPS = new ConcurrentHashMap<>();

   public BizarrenessAuthorityAbility(String id) {
      super(id, 4.0F, "curse");
      this.hasOptimalDistance = true;
      this.optimalDistance = 20.0F;
      this.canBeCopied = false;
      this.canBeReplicated = false;
      this.canBeImitated = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 0));
   }

   @Override
   protected float getSpiritualityCost() {
      return 600.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{
         "ability.lotmcraft.bizarreness_authority.gather",
         "ability.lotmcraft.bizarreness_authority.seal_substitutes",
         "ability.lotmcraft.bizarreness_authority.borrowed_body",
         "ability.lotmcraft.bizarreness_authority.wound"
      };
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int selected) {
      if (level instanceof ServerLevel server) {
         if (selected == 0) {
            this.gather(server, entity);
         } else {
            LivingEntity target = AbilityUtil.getTargetEntity(entity, 40, 1.5F, true);
            if (target == null) {
               MoonUtil.fail(entity, this, "lotm.moon.no_target");
            } else if (!spend(entity, target)) {
               MoonUtil.fail(entity, this, "lotm.moon.bizarre.no_energy");
            } else {
               int effectSeq = Math.min(9, AbilityUtil.getSeqWithArt(entity, this) + 2);
               MoonFx.send(server, MoonFx.Kind.EYE, target.position().add(0.0, target.getBbHeight() + 0.9, 0.0), Vec3.ZERO, 0.6F, 9059008, 40, target);
               server.playSound(null, target.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 0.7F, 1.6F);
               switch (selected) {
                  case 1:
                     SubstitutionHelper.seal(target, 1200);
                     MoonUtil.msg(entity, -706485, "lotm.moon.bizarre.sealed", target.getDisplayName());
                     MoonUtil.msg(target, -6090721, "lotm.moon.bizarre.sealed_felt");
                     break;
                  case 2:
                     SWAPS.put(entity.getUUID(), new BizarrenessAuthorityAbility.Swap(target.getUUID(), new int[]{3}, server.getGameTime() + 600L));
                     MoonUtil.msg(entity, -706485, "lotm.moon.bizarre.borrowed", target.getDisplayName());
                     break;
                  case 3:
                     float damage = 25.0F * (float)BeyonderData.getMultiplierForSequence(effectSeq);
                     target.invulnerableTime = 0;
                     SubstitutionHelper.bypass(target, () -> target.hurt(ModDamageTypes.source(server, ModDamageTypes.CURSE, entity), damage));
                     MoonFx.send(server, MoonFx.Kind.FLASH, target.position().add(0.0, target.getBbHeight() * 0.5, 0.0), 1.2F, 9059008, 12);
               }
            }
         }
      }
   }

   private void gather(ServerLevel level, LivingEntity entity) {
      float cost = entity.getMaxHealth() * 0.15F;
      entity.invulnerableTime = 0;
      entity.hurt(ModDamageTypes.source(level, ModDamageTypes.CURSE), cost);
      add(entity.getUUID(), null, cost);
      MoonFx.send(level, MoonFx.Kind.SIGIL, entity.position().add(0.0, 0.05, 0.0), 2.0F, 9059008, 24);
      level.playSound(null, entity.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 1.0F, 0.6F);
      AbilityUtil.sendActionBar(
         entity, Component.translatable("lotm.moon.bizarre.energy", new Object[]{Math.round(ENERGY.getOrDefault(entity.getUUID(), 0.0F))}).withColor(-706485)
      );
   }

   private static void add(UUID caster, UUID from, float amount) {
      if (from == null) {
         ENERGY.merge(caster, amount, (a, b) -> Math.min(300.0F, a + b));
      } else {
         TARGETED.computeIfAbsent(caster, k -> new ConcurrentHashMap<>()).merge(from, amount, (a, b) -> Math.min(300.0F, a + b));
      }
   }

   private static boolean spend(LivingEntity caster, LivingEntity target) {
      Map<UUID, Float> map = TARGETED.get(caster.getUUID());
      float targeted = map == null ? 0.0F : map.getOrDefault(target.getUUID(), 0.0F);
      if (targeted >= 30.0F) {
         map.put(target.getUUID(), targeted - 30.0F);
         return true;
      } else {
         float general = ENERGY.getOrDefault(caster.getUUID(), 0.0F);
         if (general >= 30.0F) {
            ENERGY.put(caster.getUUID(), general - 30.0F);
            return true;
         } else {
            return false;
         }
      }
   }

   @SubscribeEvent
   public static void onDamaged(Post event) {
      LivingEntity victim = event.getEntity();
      if (victim.level().isClientSide || !MoonUtil.isMoon(victim, 0)) return;
      if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != victim) {
         add(victim.getUUID(), attacker.getUUID(), event.getNewDamage() * 3.0F);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onIncoming(Pre event) {
      LivingEntity victim = event.getEntity();
      if (!victim.level().isClientSide && !(event.getNewDamage() <= 0.0F)) {
         BizarrenessAuthorityAbility.Swap swap = SWAPS.get(victim.getUUID());
         if (swap != null) {
            ServerLevel level = (ServerLevel)victim.level();
            if (level.getGameTime() > swap.until()) {
               SWAPS.remove(victim.getUUID());
            } else {
               Entity found = level.getServer().getPlayerList().getPlayer(swap.target());
               if (found == null) {
                  for (ServerLevel l : level.getServer().getAllLevels()) {
                     found = l.getEntity(swap.target());
                     if (found != null) {
                        break;
                     }
                  }
               }

               if (found instanceof LivingEntity stand && stand.isAlive()) {
                  float amount = event.getNewDamage();
                  event.setNewDamage(0.0F);
                  if (--swap.hits()[0] <= 0) {
                     SWAPS.remove(victim.getUUID());
                  }

                  stand.invulnerableTime = 0;
                  SubstitutionHelper.bypass(stand, () -> stand.hurt(ModDamageTypes.source(stand.level(), ModDamageTypes.CURSE, victim), amount));
                  SubstitutionHelper.playSubstitution(level, victim, "paper_substitute", victim.position(), victim.position());
               } else {
                  SWAPS.remove(victim.getUUID());
               }
            }
         }
      }
   }

   @Override
   public int getNPCSelectedAbility(LivingEntity entity, Level level) {
      if (!NPCAI.attack(entity, 36.0)) {
         return -1;
      } else {
         return ENERGY.getOrDefault(entity.getUUID(), 0.0F) < 30.0F ? 0 : 1 + entity.getRandom().nextInt(3);
      }
   }

   @Override
   public boolean shouldUseAbility(LivingEntity entity) {
      return BeyonderData.isBeyonder(entity) && NPCAI.attack(entity, 36.0);
   }

   private record Swap(UUID target, int[] hits, long until) {
   }
}
