package de.jakob.lotm.gui.custom.guide.bestiary;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Plain data, safe to load on either side. */
public final class ClientBestiary {
    private static final Map<String, Integer> KILLS = new HashMap<>();
    private static final Map<String, List<String>> DROPS = new HashMap<>();

    private ClientBestiary() {}

    public static void accept(CompoundTag data) {
        KILLS.clear();
        DROPS.clear();
        CompoundTag k = data.getCompound("k");
        for (String key : k.getAllKeys()) KILLS.put(key, k.getInt(key));
        CompoundTag d = data.getCompound("d");
        for (String key : d.getAllKeys()) {
            ListTag list = d.getList(key, Tag.TAG_STRING);
            List<String> items = new ArrayList<>();
            for (int i = 0; i < list.size(); i++) items.add(list.getString(i));
            DROPS.put(key, items);
        }
    }

    public static int kills(String entity) {
        return KILLS.getOrDefault(entity, 0);
    }

    public static List<String> drops(String entity) {
        return DROPS.getOrDefault(entity, List.of());
    }
}
