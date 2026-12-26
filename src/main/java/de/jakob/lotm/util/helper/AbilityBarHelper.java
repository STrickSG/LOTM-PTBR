package de.jakob.lotm.util.helper;

import de.jakob.lotm.attachments.AbilityBarComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncAbilityBarPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;

public class AbilityBarHelper {
    public static final int MAX_SLOTS = 100;

    public static ArrayList<String> getAbilities(LivingEntity entity) {
        return entity.getData(ModAttachments.ABILITY_BAR_COMPONENT).getAbilities();
    }

    public static int getSize(LivingEntity entity) {
        AbilityBarComponent component = entity.getData(ModAttachments.ABILITY_BAR_COMPONENT);
        int used = (component.getAbilities().size() + 4) / 5 * 5;
        return Math.min(MAX_SLOTS, Math.max(component.getSize(), used));
    }
    
    public static void setAbilities(LivingEntity entity, ArrayList<String> abilities) {
        entity.getData(ModAttachments.ABILITY_BAR_COMPONENT).setAbilities(abilities);
        sync(entity);
    }

    public static void setSize(LivingEntity entity, int size) {
        AbilityBarComponent component = entity.getData(ModAttachments.ABILITY_BAR_COMPONENT);
        int clamped = Math.max(5, Math.min(MAX_SLOTS, size / 5 * 5));
        component.setSize(clamped);
        ArrayList<String> abilities = component.getAbilities();
        while (abilities.size() > clamped) {
            abilities.remove(abilities.size() - 1);
        }
        sync(entity);
    }

    public static void sync(LivingEntity entity) {
        if(entity instanceof ServerPlayer serverPlayer) {
            PacketHandler.sendToPlayer(serverPlayer, new SyncAbilityBarPacket(getAbilities(serverPlayer),
                    entity.getData(ModAttachments.ABILITY_BAR_COMPONENT).getSize()));
        }
    }
}
