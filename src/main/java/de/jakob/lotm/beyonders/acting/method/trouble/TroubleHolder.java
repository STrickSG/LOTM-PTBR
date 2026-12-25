package de.jakob.lotm.beyonders.acting.method.trouble;

import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;

public class TroubleHolder {
   public Trouble trouble;
   public long cooldownUntil;
   public static final IAttachmentSerializer<CompoundTag, TroubleHolder> SERIALIZER = new IAttachmentSerializer<CompoundTag, TroubleHolder>() {
      public TroubleHolder read(IAttachmentHolder holder, CompoundTag tag, Provider provider) {
         TroubleHolder h = new TroubleHolder();
         if (tag.contains("trouble")) {
            h.trouble = Trouble.load(tag.getCompound("trouble"), provider);
         }

         h.cooldownUntil = tag.getLong("cooldown");
         return h;
      }

      public CompoundTag write(TroubleHolder h, Provider provider) {
         CompoundTag tag = new CompoundTag();
         if (h.trouble != null) {
            tag.put("trouble", h.trouble.save(provider));
         }

         tag.putLong("cooldown", h.cooldownUntil);
         return tag;
      }
   };
}
