package de.jakob.lotm.beyonders.abilities.paragon.handler;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class StorytellingHandler {
    private static final String BANISHED_KEY = "lotm_story_banished";
    private static final String DIMENSION_KEY = "lotm_story_dimension";
    private static final double RADIUS = 15;
    private static boolean returning = false;

    private StorytellingHandler() {
    }

    private static List<ResourceKey<Level>> dimensions(ServerLevel level) {
        List<ResourceKey<Level>> keys = new ArrayList<>();
        for (ServerLevel candidate : level.getServer().getAllLevels()) keys.add(candidate.dimension());
        keys.sort((a, b) -> a.location().toString().compareTo(b.location().toString()));
        return keys;
    }

    public static ResourceKey<Level> selectedDimension(ServerPlayer caster) {
        ResourceLocation id = ResourceLocation.tryParse(caster.getPersistentData().getString(DIMENSION_KEY));
        if (id != null) {
            ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, id);
            if (caster.server.getLevel(key) != null) return key;
        }
        return caster.server.getLevel(Level.NETHER) != null ? Level.NETHER : Level.OVERWORLD;
    }

    public static void cycleDimension(ServerPlayer caster) {
        List<ResourceKey<Level>> keys = dimensions(caster.serverLevel());
        int index = keys.indexOf(selectedDimension(caster));
        ResourceKey<Level> next = keys.get((index + 1) % keys.size());
        caster.getPersistentData().putString(DIMENSION_KEY, next.location().toString());
        AbilityUtil.sendActionBar(caster, Component.translatable("ability.lotmcraft.civilization_authority.story_world_set", next.location().toString()).withStyle(ChatFormatting.GOLD));
    }

    public static void tell(ServerLevel level, ServerPlayer caster) {
        UUID bookId = UUID.randomUUID();
        ListTag creatures = new ListTag();
        ListTag players = new ListTag();
        List<String> names = new ArrayList<>();
        ServerLevel exile = caster.server.getLevel(selectedDimension(caster));
        for (LivingEntity target : AbilityUtil.getNearbyEntities(caster, level, caster.position(), RADIUS)) {
            if (AllyUtil.areAllies(caster, target) || AbilityUtil.isTargetSignificantlyStronger(caster, target)) continue;
            if (target instanceof ServerPlayer player) {
                if (exile == null || player.isCreative() || player.isSpectator()) continue;
                int x = player.getBlockX();
                int z = player.getBlockZ();
                int y = exile.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (exile.dimension().equals(Level.NETHER)) y = 64;
                player.getPersistentData().putUUID(BANISHED_KEY, bookId);
                returning = true;
                try {
                    player.teleportTo(exile, x + 0.5, y + 1, z + 0.5, player.getYRot(), player.getXRot());
                } finally {
                    returning = false;
                }
                CompoundTag entry = new CompoundTag();
                entry.putUUID("uuid", player.getUUID());
                entry.putString("name", player.getGameProfile().getName());
                players.add(entry);
                names.add(player.getGameProfile().getName());
            }
            else {
                CompoundTag saved = new CompoundTag();
                if (!target.save(saved)) continue;
                creatures.add(saved);
                names.add(target.getName().getString());
                target.discard();
            }
        }
        if (names.isEmpty()) {
            AbilityUtil.sendActionBar(caster, Component.translatable("ability.lotmcraft.civilization_authority.no_target").withStyle(ChatFormatting.RED));
            return;
        }
        CompoundTag data = new CompoundTag();
        data.putUUID("id", bookId);
        data.put("creatures", creatures);
        data.put("players", players);
        ItemStack book = new ItemStack(ModItems.STORY_OF_CIVILIZATION.get());
        book.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        book.set(DataComponents.ITEM_NAME, Component.translatable("item.lotmcraft.story_of_civilization.named", String.join(", ", names)));
        if (!caster.getInventory().add(book)) caster.drop(book, false);
        level.sendParticles(ParticleTypes.ENCHANT, caster.getX(), caster.getY() + 1, caster.getZ(), 200, RADIUS / 2, 1, RADIUS / 2, 1);
        level.playSound(null, caster.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 2f, 0.5f);
    }

    public static boolean release(ServerLevel level, BlockPos pos, CompoundTag data) {
        boolean any = false;
        for (Tag tag : data.getList("creatures", Tag.TAG_COMPOUND)) {
            Entity creature = EntityType.loadEntityRecursive(((CompoundTag) tag).copy(), level, entity -> {
                entity.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, entity.getYRot(), entity.getXRot());
                return entity;
            });
            if (creature != null && level.tryAddFreshEntityWithPassengers(creature)) any = true;
        }
        UUID bookId = data.hasUUID("id") ? data.getUUID("id") : null;
        for (Tag tag : data.getList("players", Tag.TAG_COMPOUND)) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(((CompoundTag) tag).getUUID("uuid"));
            if (player == null || bookId == null || !player.getPersistentData().hasUUID(BANISHED_KEY)
                    || !player.getPersistentData().getUUID(BANISHED_KEY).equals(bookId)) continue;
            player.getPersistentData().remove(BANISHED_KEY);
            returning = true;
            try {
                player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYRot(), player.getXRot());
            } finally {
                returning = false;
            }
            any = true;
        }
        if (any) {
            level.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 150, 1.5, 1, 1.5, 1);
            level.playSound(null, pos, SoundEvents.BOOK_PUT, SoundSource.PLAYERS, 2f, 0.6f);
        }
        return any;
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (returning) return;
        event.getEntity().getPersistentData().remove(BANISHED_KEY);
    }
}
