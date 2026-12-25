package de.jakob.lotm.beyonders.abilities.white_tower.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerUtil;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Tick;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class WeaponProficiencyAbility extends PassiveAbility {
   public static final String ID = "weapon_proficiency_ability";
   public static final float DAMAGE_BONUS = 0.15F;
   public static final double ATTACK_SPEED_BONUS = 0.1;
   public static final int RELOAD_EVERY = 2;
   private static final ResourceLocation ATTACK_SPEED = ResourceLocation.fromNamespaceAndPath("lotmcraft", "white_tower_weapon_proficiency");

   public WeaponProficiencyAbility(String id) {
      super(id);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 7));
   }

   public static boolean isWeapon(ItemStack stack) {
      return stack.isEmpty()
         ? false
         : stack.getItem() instanceof SwordItem
            || stack.getItem() instanceof AxeItem
            || stack.getItem() instanceof TridentItem
            || stack.getItem() instanceof MaceItem
            || stack.is(ItemTags.WEAPON_ENCHANTABLE)
            || stack.is(ItemTags.SHARP_WEAPON_ENCHANTABLE);
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (!level.isClientSide) {
         AttributeInstance speed = entity.getAttribute(Attributes.ATTACK_SPEED);
         if (speed != null) {
            boolean armed = isWeapon(entity.getMainHandItem());
            if (armed && !speed.hasModifier(ATTACK_SPEED)) {
               speed.addTransientModifier(new AttributeModifier(ATTACK_SPEED, 0.1, Operation.ADD_MULTIPLIED_TOTAL));
            } else if (!armed && speed.hasModifier(ATTACK_SPEED)) {
               speed.removeModifier(ATTACK_SPEED);
            }
         }
      }
   }

   @Override
   public void onPassiveAbilityRemoved(LivingEntity entity, ServerLevel serverLevel) {
      AttributeInstance speed = entity.getAttribute(Attributes.ATTACK_SPEED);
      if (speed != null) {
         speed.removeModifier(ATTACK_SPEED);
      }
   }

   @SubscribeEvent
   public static void onDamage(LivingIncomingDamageEvent event) {
      if (event.getEntity().level().isClientSide) return;
      DamageSource source = event.getSource();
      if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == event.getEntity()) return;
      if (!WhiteTowerUtil.has(attacker, "weapon_proficiency_ability")) return;
      boolean melee = source.getDirectEntity() == attacker && isWeapon(attacker.getMainHandItem());
      boolean shot = source.getDirectEntity() instanceof AbstractArrow;
      if (melee || shot) {
         event.setAmount(event.getAmount() * 1.15F);
      }
   }

   @SubscribeEvent
   public static void onUseTick(Tick event) {
      LivingEntity entity = event.getEntity();
      if (!(event.getItem().getItem() instanceof CrossbowItem)) return;
      if (event.getDuration() > 1 && entity.tickCount % 2 == 0 && WhiteTowerUtil.has(entity, "weapon_proficiency_ability")) {
         event.setDuration(event.getDuration() - 1);
      }
   }
}
