package de.jakob.lotm.rendering.moon;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

public final class MoonFormClient {
   private static final Map<Integer, Entity> PROXIES = new HashMap<>();

   private MoonFormClient() {
   }

   public static boolean render(BeyonderNPCEntity npc, float yaw, float partial, PoseStack poseStack, MultiBufferSource buffers, int light) {
      String skin = npc.getSkinName();
      if (skin != null && skin.startsWith("moonform:")) {
         Entity proxy = proxy(npc, skin.substring("moonform:".length()));
         if (proxy == null) {
            return false;
         } else {
            mirror(npc, proxy);
            float scale = switch (BuiltInRegistries.ENTITY_TYPE.getKey(proxy.getType()).getPath()) {
               case "ender_dragon" -> 0.3F;
               case "wither" -> 0.75F;
               case "warden" -> 0.7F;
               default -> 1.0F;
            };
            EntityRenderer<? super Entity> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(proxy);
            poseStack.pushPose();
            poseStack.scale(scale, scale, scale);

            try {
               renderer.render(proxy, yaw, partial, poseStack, buffers, light);
            } catch (RuntimeException var11) {
               PROXIES.remove(npc.getId());
               poseStack.popPose();
               return false;
            }

            poseStack.popPose();
            return true;
         }
      } else {
         return false;
      }
   }

   private static Entity proxy(BeyonderNPCEntity npc, String id) {
      Entity existing = PROXIES.get(npc.getId());
      ResourceLocation key = ResourceLocation.tryParse(id);
      if (existing != null && key != null && key.equals(BuiltInRegistries.ENTITY_TYPE.getKey(existing.getType()))) {
         return existing;
      } else if (key != null && BuiltInRegistries.ENTITY_TYPE.containsKey(key)) {
         EntityType<?> type = (EntityType<?>)BuiltInRegistries.ENTITY_TYPE.get(key);
         Entity created = type.create(npc.level());
         if (created == null) {
            return null;
         } else {
            if (created instanceof Mob mob) {
               mob.setNoAi(true);
            }

            if (PROXIES.size() > 64) {
               PROXIES.clear();
            }

            PROXIES.put(npc.getId(), created);
            return created;
         }
      } else {
         return null;
      }
   }

   private static void mirror(LivingEntity from, Entity to) {
      to.setPos(from.getX(), from.getY(), from.getZ());
      to.xo = from.xo;
      to.yo = from.yo;
      to.zo = from.zo;
      to.setYRot(from.getYRot());
      to.yRotO = from.yRotO;
      to.setXRot(from.getXRot());
      to.xRotO = from.xRotO;
      to.tickCount = from.tickCount;
      to.setOnGround(from.onGround());
      if (to instanceof LivingEntity living) {
         living.yBodyRot = from.yBodyRot;
         living.yBodyRotO = from.yBodyRotO;
         living.yHeadRot = from.yHeadRot;
         living.yHeadRotO = from.yHeadRotO;
         living.hurtTime = from.hurtTime;
         living.deathTime = from.deathTime;
         living.walkAnimation.setSpeed(from.walkAnimation.speed());
         living.attackAnim = from.attackAnim;
         living.oAttackAnim = from.oAttackAnim;
         living.swinging = from.swinging;
      }
   }
}
