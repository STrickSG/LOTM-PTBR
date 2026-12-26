package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import java.util.List;
import java.util.Set;
import de.jakob.lotm.util.LotmText;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class SpiritMessages {
   private static final Set<String> SPEAK = Set.of(
      "spirit_communication_ability", "spirit_channeling_ability", "word_of_spirit_ability", "spirit_vision_ability"
   );
   private static final String[] LINES = new String[]{
      LotmText.reg("lotmcraft.text.spirit_message.that_i_never_stopped_loving_them", "that I never stopped loving them"),
      LotmText.reg("lotmcraft.text.spirit_message.where_i_hid_the_savings", "where I hid the savings"),
      LotmText.reg("lotmcraft.text.spirit_message.that_i_forgive_them", "that I forgive them"),
      LotmText.reg("lotmcraft.text.spirit_message.to_look_after_the_garden", "to look after the garden"),
      LotmText.reg("lotmcraft.text.spirit_message.that_the_debt_is_paid", "that the debt is paid"),
      LotmText.reg("lotmcraft.text.spirit_message.not_to_wait_for_me", "not to wait for me")
   };

   private SpiritMessages() {
   }

   static void onSubjectDeath(ServerLevel level, LivingEntity dead) {
      if (Places.inSettlement(level, dead.blockPosition())) {
         List<AbstractVillager> living = level.getEntitiesOfClass(AbstractVillager.class, dead.getBoundingBox().inflate(64.0), v -> v != dead && v.isAlive());
         if (!living.isEmpty()) {
            AbstractVillager recipient = living.get(level.random.nextInt(living.size()));
            CompoundTag s = new CompoundTag();
            s.putInt("x", dead.getBlockX());
            s.putInt("y", dead.getBlockY());
            s.putInt("z", dead.getBlockZ());
            s.putString("dim", level.dimension().location().toString());
            s.putString("name", dead.getName().getString());
            s.putUUID("to", recipient.getUUID());
            s.putString("toName", recipient.getName().getString());
            s.putString("line", LINES[level.random.nextInt(LINES.length)]);
            ActingWorldData d = ActingWorldData.get(level.getServer());
            d.spirits.add(s);

            while (d.spirits.size() > 64) {
               d.spirits.remove(0);
            }

            d.setDirty();
         }
      }
   }

   @SubscribeEvent
   public static void onAbility(AbilityUsedEvent event) {
      if (event.getEntity() instanceof ServerPlayer p && event.getAbility() != null) {
         String id = event.getAbility().getId();
         boolean speak = SPEAK.contains(id);
         boolean guide = !speak && AbilityIndex.isOf(id, "death", -1);
         if (speak || guide) {
            ActingWorldData d = ActingWorldData.get(p.server);
            String dim = p.level().dimension().location().toString();

            for (int i = 0; i < d.spirits.size(); i++) {
               CompoundTag s = d.spirits.getCompound(i);
               if (s.getString("dim").equals(dim)) {
                  double dx = s.getInt("x") - p.getX();
                  double dz = s.getInt("z") - p.getZ();
                  if (!(dx * dx + dz * dz > 144.0)) {
                     if (speak) {
                        p.sendSystemMessage(
                           Component.translatableWithFallback("lotmcraft.msg.spirit_messages.whispers", "The spirit of %s whispers: \"Tell %s %s.\"", s.getString("name"), s.getString("toName"), LotmText.trc(s.getString("line")))
                              .withStyle(new ChatFormatting[]{ChatFormatting.AQUA, ChatFormatting.ITALIC})
                        );
                        ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
                        st.misc.putUUID("carry_msg", s.getUUID("to"));
                        st.misc.putString("carry_line", s.getString("line"));
                        ActingDetectors.event(p, "spirit_message", null);
                     } else {
                        p.sendSystemMessage(
                           Component.translatableWithFallback("lotmcraft.msg.spirit_messages.passes_on", "The spirit of %s passes on.", s.getString("name"))
                              .withStyle(new ChatFormatting[]{ChatFormatting.GRAY, ChatFormatting.ITALIC})
                        );
                        d.spirits.remove(i);
                        d.setDirty();
                        ActingDetectors.event(p, "spirit_guided", null);
                     }

                     return;
                  }
               }
            }
         }
      }
   }

   static void onInteract(ServerPlayer p, LivingEntity target) {
      ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
      if (st.misc.hasUUID("carry_msg") && st.misc.getUUID("carry_msg").equals(target.getUUID())) {
         p.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.spirit_messages.you_pass_on_the_message", "You pass on the message: \"%s.\"", LotmText.trc(st.misc.getString("carry_line"))).withStyle(ChatFormatting.GRAY));
         st.misc.remove("carry_msg");
         st.misc.remove("carry_line");
         ActingDetectors.event(p, "deliver_message", target);
      }
   }
}
