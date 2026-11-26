package de.jakob.lotm.beyonders.abilities.demoness.mirror;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.demoness.MirrorSelfAbility;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class MirrorPersonas {

    private static final String KEY = "lotm_mirror_persona";

    private MirrorPersonas() {
    }

    public static void spawn(ServerPlayer owner, ResourceKey<Level> dimension, BlockPos mirror, MirrorRoom room) {
        MinecraftServer server = owner.server;
        ServerLevel mirrorLevel = MirrorWorld.level(server);
        if (mirrorLevel == null) return;
        MirrorWorld.whenBuilt(server, room, built -> {
            Vec3 spot = MirrorWorld.standNear(mirrorLevel, built.toRoom(mirror), built.origin);
            BeyonderNPCEntity persona = MirrorClones.reflection(mirrorLevel, owner, "demoness", BeyonderData.getSequence(owner), false);
            persona.moveTo(spot.x, spot.y, spot.z, -owner.getYRot(), 0);
            persona.setNoAi(true);
            persona.setInvulnerable(true);
            persona.setPersistenceRequired();
            CompoundTag tag = new CompoundTag();
            tag.putUUID("owner", owner.getUUID());
            tag.putString("dim", dimension.location().toString());
            tag.putLong("mirror", mirror.asLong());
            persona.getPersistentData().put(KEY, tag);
            if (mirrorLevel.addFreshEntity(persona)) {
                MirrorClones.shine(persona);
                MirrorClones.shatter(mirrorLevel, spot.add(0, 1, 0), 0.4f);
            }
        });
    }

    public static boolean isPersona(Entity entity) {
        return entity.getPersistentData().contains(KEY);
    }

    @Nullable
    public static UUID ownerOf(Entity entity) {
        CompoundTag tag = entity.getPersistentData().getCompound(KEY);
        return tag.hasUUID("owner") ? tag.getUUID("owner") : null;
    }

    public static List<LivingEntity> loadedPersonas(MinecraftServer server, UUID owner) {
        List<LivingEntity> out = new ArrayList<>();
        ServerLevel mirrorLevel = MirrorWorld.level(server);
        if (mirrorLevel == null) return out;
        for (Entity entity : mirrorLevel.getAllEntities()) {
            if (entity instanceof LivingEntity living && isPersona(entity) && owner.equals(ownerOf(entity))) out.add(living);
        }
        return out;
    }

    public static void remove(MinecraftServer server, UUID owner, ResourceKey<Level> dimension, BlockPos mirror) {
        for (LivingEntity persona : loadedPersonas(server, owner)) {
            CompoundTag tag = persona.getPersistentData().getCompound(KEY);
            if (tag.getLong("mirror") == mirror.asLong() && tag.getString("dim").equals(dimension.location().toString())) {
                MirrorClones.dismiss(persona);
            }
        }
    }

    public static void removeAll(MinecraftServer server, UUID owner) {
        loadedPersonas(server, owner).forEach(MirrorClones::dismiss);
    }

    static void mirrorBroken(ServerLevel real, BlockPos pos) {
        ServerLevel mirrorLevel = MirrorWorld.level(real.getServer());
        if (mirrorLevel == null) return;
        String dim = real.dimension().location().toString();
        for (Entity entity : mirrorLevel.getAllEntities()) {
            if (!(entity instanceof LivingEntity living) || !isPersona(entity)) continue;
            CompoundTag tag = entity.getPersistentData().getCompound(KEY);
            if (tag.getLong("mirror") == pos.asLong() && tag.getString("dim").equals(dim)) MirrorClones.dismiss(living);
        }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        if (event.getLevel().isClientSide() || !isPersona(entity) || !(event.getLevel() instanceof ServerLevel level)) return;
        UUID owner = ownerOf(entity);
        ServerPlayer player = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
        CompoundTag tag = entity.getPersistentData().getCompound(KEY);
        if (player != null && !MirrorSelfAbility.isMarked(player, tag.getString("dim"), tag.getLong("mirror"))) {
            event.setCanceled(true);
        }
    }
}
