package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteApi;
import net.minecraft.server.level.ServerPlayer;

public final class Forms {
   private Forms() {
   }

   public static boolean transformed(ServerPlayer p) {
      TransformationComponent t = (TransformationComponent)p.getData(ModAttachments.TRANSFORMATION_COMPONENT);
      return t.isTransformed();
   }

   public static boolean form(ServerPlayer p, TransformationComponent.TransformationType type) {
      TransformationComponent t = (TransformationComponent)p.getData(ModAttachments.TRANSFORMATION_COMPONENT);
      return t.isTransformed() && t.getTransformationIndex() == type.getIndex();
   }

   public static boolean demonic(ServerPlayer p) {
      return form(p, TransformationComponent.TransformationType.DEVIL) || form(p, TransformationComponent.TransformationType.DESIRE_AVATAR);
   }

   public static boolean inHost(ServerPlayer p) {
      return ParasiteApi.isHiddenInHost(p.getUUID()) || form(p, TransformationComponent.TransformationType.PARASITATION);
   }
}
