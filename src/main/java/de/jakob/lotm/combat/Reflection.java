package de.jakob.lotm.combat;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent.Post;
import net.neoforged.neoforge.event.tick.EntityTickEvent.Pre;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class Reflection {
   private static final ThreadLocal<Reflection.Swap> CURRENT = new ThreadLocal<>();
   private static final Map<Projectile, Reflection.Swap> PROJECTILES = new WeakHashMap<>();

   @Nullable
   public static LivingEntity resolve(@Nullable LivingEntity entity) {
      Reflection.Swap swap = CURRENT.get();
      return swap != null && entity == swap.caster ? swap.holder : entity;
   }

   @Nullable
   public static Entity resolveAttacker(@Nullable Entity entity) {
      return (Entity)(entity instanceof LivingEntity living ? resolve(living) : entity);
   }

   public static void run(Reflection.Swap swap, Runnable body) {
      Reflection.Swap previous = CURRENT.get();
      CURRENT.set(swap);

      try {
         body.run();
      } finally {
         CURRENT.set(previous);
      }
   }

   public static void pass(Projectile projectile, LivingEntity from, LivingEntity to) {
      PROJECTILES.computeIfAbsent(projectile, key -> new Reflection.Swap(from)).pass(to);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void beforeTick(Pre event) {
      if (event.getEntity() instanceof Projectile projectile && !projectile.level().isClientSide) {
         Reflection.Swap swap = PROJECTILES.get(projectile);
         if (swap != null) {
            CURRENT.set(swap);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void afterTick(Post event) {
      if (event.getEntity() instanceof Projectile projectile && !projectile.level().isClientSide) {
         CURRENT.remove();
      }
   }

   public static class Swap {
      private final LivingEntity caster;
      private LivingEntity holder;

      public Swap(LivingEntity caster) {
         this.caster = caster;
         this.holder = caster;
      }

      public LivingEntity holder() {
         return this.holder;
      }

      public void pass(LivingEntity next) {
         this.holder = next;
      }
   }
}
