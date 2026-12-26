package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.acting.method.trouble.TroubleInteractions;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

public final class Studies {
   private Studies() {
   }

   static void tick(ServerPlayer p) {
      String pathway = BeyonderData.getPathway(p);
      if ("hermit".equals(pathway) || "mother".equals(pathway)) {
         ActingState st = (ActingState)p.getData(ModAttachments.ACTING_STATE);
         LivingEntity look = TroubleInteractions.lookedAt(p, 16.0);
         if (look != null && !Relations.isSubject(look, p)) {
            ResourceLocation key = look.getType().builtInRegistryHolder().key().location();
            boolean mythical = !key.getNamespace().equals("minecraft") || Places.dimension(look).equals("lotmcraft:forsaken_land");
            if (mythical) {
               String type = key.toString();
               String k = "study_c_" + type;
               int t = st.misc.getInt(k) + 1;
               st.misc.putInt(k, t);
               if (t == 60 && st.miscAdd("studied", type)) {
                  complete(p, "creature", type, look);
               }
            }
         }

         boolean phenomenon = Places.inDangerous(p);
         if (phenomenon && p.level().getGameTime() - st.misc.getLong("m_ability_any") < 6000L) {
            String where = Places.structureAt(p.serverLevel(), p.blockPosition());
            if (where.isEmpty()) {
               where = Places.dimension(p);
            }

            String k = "study_p_" + where;
            int t = st.misc.getInt(k) + 1;
            st.misc.putInt(k, t);
            if (t == 300 && st.miscAdd("studied", where)) {
               complete(p, "phenomenon", where, null);
            }
         }
      }
   }

   private static void complete(ServerPlayer p, String kind, String what, LivingEntity target) {
      p.sendSystemMessage(Component.translatableWithFallback("lotmcraft.msg.studies.study_complete", "Study complete: %s", what.substring(what.indexOf(58) + 1).replace('_', ' ')).withStyle(ChatFormatting.AQUA));
      ActingCtx ctx = new ActingCtx(p, "event");
      ctx.event = "study_complete";
      ctx.value("kind", kind);
      ctx.value("what", what);
      ctx.target = target;
      ActingEngine.fire(ctx);
   }
}
