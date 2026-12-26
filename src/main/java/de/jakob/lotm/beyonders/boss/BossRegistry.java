package de.jakob.lotm.beyonders.boss;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import de.jakob.lotm.entity.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

public final class BossRegistry {
    private static final String INSTANCE_KEY = "neoboss_instance_config";
    private static final Map<EntityType<?>, BossDefinition> DEFINITIONS = new ConcurrentHashMap<>();
    private record Loaded(CompoundTag tag, Component name, BossDefinition definition) {}
    private static final Map<Mob, Loaded> LOADED = new java.util.WeakHashMap<>();

    private BossRegistry() {
    }

    public static <T extends Mob> void register(EntityType<T> entityType, BossDefinition definition) {
        DEFINITIONS.put(entityType, definition);
    }

    public static void unregister(EntityType<? extends Mob> entityType) {
        DEFINITIONS.remove(entityType);
    }

    public static Optional<BossDefinition> getDefinition(Mob mob) {
        CompoundTag persistent = mob.getPersistentData();
        if (persistent.contains(INSTANCE_KEY, Tag.TAG_COMPOUND)) {
            CompoundTag instance = persistent.getCompound(INSTANCE_KEY);
            if (!instance.getBoolean("enabled")) {
                return Optional.empty();
            }
            // the config is read every tick: only rebuild it (with the JSON texts) when it changes
            synchronized (LOADED) {
                Loaded cached = LOADED.get(mob);
                // without its own title the bar uses the mob's name, so renaming rebuilds it too
                if (cached == null || !cached.tag().equals(instance) || !java.util.Objects.equals(cached.name(), mob.getCustomName())) {
                    cached = new Loaded(instance.copy(), mob.getCustomName(), BossDefinition.load(mob, instance));
                    LOADED.put(mob, cached);
                }
                return Optional.of(cached.definition());
            }
        }
        return Optional.ofNullable(DEFINITIONS.get(mob.getType()));
    }

    public static Optional<BossDefinition> getRegisteredDefinition(Mob mob) {
        return Optional.ofNullable(DEFINITIONS.get(mob.getType()));
    }

    public static void setInstanceDefinition(Mob mob, BossDefinition definition) {
        mob.getPersistentData().put(INSTANCE_KEY, definition.save(mob, true));
    }

    public static void disableInstance(Mob mob) {
        CompoundTag persistent = mob.getPersistentData();
        CompoundTag disabled = new CompoundTag();
        disabled.putBoolean("enabled", false);
        persistent.put(INSTANCE_KEY, disabled);
    }

    public static void clearInstanceOverride(Mob mob) {
        mob.getPersistentData().remove(INSTANCE_KEY);
    }

    public static boolean hasInstanceOverride(Mob mob) {
        return mob.getPersistentData().contains(INSTANCE_KEY, Tag.TAG_COMPOUND);
    }

    public static void registerBosses() {
        register(
                ModEntities.FORS_WALL.get(),
                BossDefinition.builder()
                        .hostility(BossDefinition.Hostility.RETALIATE)
                        .alert(Component.translatableWithFallback("lotmcraft.msg.boss_registry.fors_wall", "Fors Wall").withColor(0x8cdeff), Component.translatableWithFallback("lotmcraft.text.the_angel_of_stars", "The Angel of Stars"), 6, 15, 5)
                        .barTitle(Component.translatableWithFallback("lotmcraft.msg.boss_registry.fors_wall", "Fors Wall"))
                        .barColor(BossEvent.BossBarColor.BLUE)
                        .barOverlay(BossEvent.BossBarOverlay.NOTCHED_10)
                        .build()
        );
        register(
                ModEntities.SASRIR.get(),
                BossDefinition.builder()
                        .hostility(BossDefinition.Hostility.ALWAYS)
                        .idleBehavior(BossDefinition.IdleBehavior.STAY, 0.0)
                        .targetRange(64.0)
                        .barRange(80.0)
                        .alert(Component.translatable("entity.lotmcraft.sasrir").withColor(0x9c7bd6), Component.translatable("entity.lotmcraft.sasrir.title"), 10, 60, 20)
                        .barTitle(Component.translatable("entity.lotmcraft.sasrir"))
                        .barColor(BossEvent.BossBarColor.PURPLE)
                        .barOverlay(BossEvent.BossBarOverlay.NOTCHED_10)
                        .build()
        );
        register(
                ModEntities.ADAM.get(),
                BossDefinition.builder()
                        .hostility(BossDefinition.Hostility.RETALIATE)
                        .idleBehavior(BossDefinition.IdleBehavior.STAY, 0.0)
                        .alert(Component.translatable("entity.lotmcraft.adam").withColor(0xf2d480), Component.translatable("entity.lotmcraft.adam.title"), 10, 50, 20)
                        .barTitle(Component.translatable("entity.lotmcraft.adam"))
                        .barColor(BossEvent.BossBarColor.YELLOW)
                        .barOverlay(BossEvent.BossBarOverlay.NOTCHED_10)
                        .build()
        );

        var lights = de.jakob.lotm.entity.custom.animated.BbMobs.sevenLights();
        var kinds = de.jakob.lotm.entity.custom.seven_lights.SevenLightEntity.Light.values();
        for (int i = 0; i < lights.size(); i++) {
            var light = kinds[i];
            Component name = Component.translatable("entity.lotmcraft." + light.id);
            register(
                    lights.get(i).get(),
                    BossDefinition.builder()
                            .hostility(BossDefinition.Hostility.RETALIATE)
                            .idleBehavior(BossDefinition.IdleBehavior.WANDER, 2.0)
                            .meleeFallback(false)
                            .alert(name.copy().withColor(light.color),
                                    Component.translatable("lotmcraft.seven_lights." + light.id + ".title"), 6, 40, 10)
                            .barTitle(name)
                            .barColor(light.bar)
                            .barOverlay(BossEvent.BossBarOverlay.NOTCHED_10)
                            .build()
            );
        }
    }
}
